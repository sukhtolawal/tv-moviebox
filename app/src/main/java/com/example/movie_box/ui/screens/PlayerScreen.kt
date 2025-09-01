package com.example.movie_box.ui.screens

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.view.KeyEvent as AndroidKeyEvent
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.compose.ui.text.font.FontWeight
import com.example.movie_box.utils.Logger
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.example.movie_box.data.api.RetrofitClient
import com.example.movie_box.data.model.ApiSeason
import com.example.movie_box.data.model.SubjectDetailResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    subjectId: String,
    seasonIndex: Int,
    episodeNumber: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Maintain current selectable season/episode so user can switch from within player
    var currentSeason by remember { mutableStateOf(seasonIndex.coerceAtLeast(0)) }
    var currentEpisode by remember { mutableStateOf(episodeNumber.coerceAtLeast(0)) }

    // Build stream URL using current selection
    val streamUrl = remember(subjectId, currentSeason, currentEpisode) {
        "https://sidhusukh.ggff.net/api/play?subjectId=${subjectId}&se=${currentSeason}&ep=${currentEpisode}"
    }

    val exoPlayer = remember {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("SidhuBox/1.0 (Android TV)")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(httpFactory))
            .build()
    }

    // Networking and parsing helpers
    data class StreamDto(
        @SerializedName("codecName") val codecName: String?,
        @SerializedName("duration") val duration: Long?,
        @SerializedName("format") val format: String?,
        @SerializedName("id") val id: String?,
        @SerializedName("resolutions") val resolutions: String?,
        @SerializedName("signCookie") val signCookie: String?,
        @SerializedName("size") val size: String?,
        @SerializedName("url") val url: String?
    )
    data class DataDto(@SerializedName("streams") val streams: List<StreamDto>?, @SerializedName("title") val title: String?)
    data class StreamsResponse(@SerializedName("code") val code: Int, @SerializedName("message") val message: String?, @SerializedName("data") val data: DataDto?)

    val client = remember { OkHttpClient() }
    val gson = remember { Gson() }

    var streams by remember { mutableStateOf<List<StreamDto>>(emptyList()) }
    var selectedStreamIndex by remember { mutableStateOf(0) }
    var isBuffering by remember { mutableStateOf(true) }
    var apiError by remember { mutableStateOf<String?>(null) }
    // Subject seasons for episodes tray
    var subjectSeasons by remember { mutableStateOf<List<ApiSeason>>(emptyList()) }
    var selectedSeasonIndex by remember { mutableStateOf(0) }

    suspend fun fetchStreams(url: String): List<StreamDto> = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${'$'}{resp.code}")
            val body = resp.body?.string() ?: error("Empty body")
            val parsed = gson.fromJson(body, StreamsResponse::class.java)
            parsed.data?.streams?.filter { !it.url.isNullOrBlank() }.orEmpty()
        }
    }

    fun playStreamAt(index: Int) {
        val list = streams
        if (index in list.indices) {
            val wasPlaying = exoPlayer.isPlaying
            val url = list[index].url!!
            isBuffering = true
            exoPlayer.setMediaItem(MediaItem.fromUri(url))
            exoPlayer.prepare()
            // Start new episode from the beginning, do not carry over last position
            exoPlayer.seekTo(0)
            exoPlayer.playWhenReady = wasPlaying || true
        }
    }

    LaunchedEffect(streamUrl) {
        try {
            isBuffering = true
            apiError = null
            streams = fetchStreams(streamUrl)
            // Prefer highest resolution if available
            selectedStreamIndex = streams.indices.maxByOrNull { idx ->
                streams[idx].resolutions?.toIntOrNull() ?: 0
            } ?: 0
            playStreamAt(selectedStreamIndex)
        } catch (t: Throwable) {
            apiError = t.message
        } finally {
            isBuffering = false
        }
    }

    // Fetch subject details to populate seasons/episodes for tray
    LaunchedEffect(subjectId) {
        try {
            val resp = RetrofitClient.apiService.getSubject(subjectId)
            val body: SubjectDetailResponse? = resp.body()
            val seasons = body?.data?.seasons.orEmpty()
            subjectSeasons = seasons
            // Try to align selectedSeasonIndex with currentSeason (1-based from nav for series)
            selectedSeasonIndex = seasons.indexOfFirst { it.seasonNumber == currentSeason }.let { if (it >= 0) it else (currentSeason - 1).coerceAtLeast(0) }
        } catch (_: Throwable) {
            // Ignore; episodes tray will just not show
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var interactionTick by remember { mutableStateOf(0) }
    var playButtonFocused by remember { mutableStateOf(false) }
    var settingsExpanded by remember { mutableStateOf(false) }
    var episodesExpanded by remember { mutableStateOf(false) }
    var episodesShowSeasons by remember { mutableStateOf(false) }

    // Auto-hide controls after inactivity when playing
    LaunchedEffect(controlsVisible, isPlaying, interactionTick, settingsExpanded, episodesExpanded) {
        if (controlsVisible && isPlaying && !settingsExpanded && !episodesExpanded) {
            delay(5000) // Longer delay for TV
            if (isPlaying && !settingsExpanded && !episodesExpanded) controlsVisible = false
        }
    }

    val playButtonFocusRequester = remember { FocusRequester() }
    val backButtonFocusRequester = remember { FocusRequester() }
    val episodesButtonFocusRequester = remember { FocusRequester() }
    val settingsButtonFocusRequester = remember { FocusRequester() }
    val overlayFocusRequester = remember { FocusRequester() }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying_: Boolean) {
                isPlaying = isPlaying_
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                // Update buffering state based on ExoPlayer state
                isBuffering = playbackState == Player.STATE_BUFFERING
                Logger.player("Playback state changed: $playbackState")
                
                if (playbackState == Player.STATE_ENDED) {
                    Logger.player("Episode ended, checking for next episode")
                    // Auto play next episode if available
                    val season = subjectSeasons.getOrNull(selectedSeasonIndex)
                    val maxEp = season?.maxEp ?: 0
                    val isLastEpInSeason = currentEpisode >= maxEp && maxEp > 0
                    
                    if (!isLastEpInSeason) {
                        // Next episode in the same season
                        val nextEpisode = (currentEpisode + 1).coerceAtMost(maxEp)
                        Logger.player("Auto-playing next episode: S${currentSeason}E${nextEpisode}")
                        currentEpisode = nextEpisode
                    } else {
                        // Move to next season if exists
                        val nextSeasonIndex = selectedSeasonIndex + 1
                        val nextSeason = subjectSeasons.getOrNull(nextSeasonIndex)
                        if (nextSeason != null) {
                            selectedSeasonIndex = nextSeasonIndex
                            currentSeason = nextSeason.seasonNumber ?: (nextSeasonIndex + 1)
                            currentEpisode = 1
                            Logger.player("Auto-playing next season: S${currentSeason}E${currentEpisode}")
                        } else {
                            Logger.player("No more episodes available")
                        }
                    }
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                val errorMessage = error.message ?: "Unknown playback error"
                Logger.e("Player error: $errorMessage", error)
                playerError = errorMessage
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(overlayFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                // Any D-Pad interaction shows controls and resets the timer
                when (event.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                    AndroidKeyEvent.KEYCODE_ENTER,
                    AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                    AndroidKeyEvent.KEYCODE_DPAD_UP,
                    AndroidKeyEvent.KEYCODE_DPAD_DOWN,
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT,
                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY,
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        if (!controlsVisible) {
                            controlsVisible = true
                            interactionTick++
                            true // consume to avoid double-acting when just revealing
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
    ) {
        // Video surface
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false // We'll render custom TV controls
                    player = exoPlayer
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            }
        )

        // Top bar overlay (Back + Settings) - TV Friendly
        if (controlsVisible) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                Button(
                    onClick = onBack,
                    modifier = Modifier
                        .focusRequester(backButtonFocusRequester)
                        .focusProperties {
                            // Explicit DPAD focus order on TV
                            right = if (subjectSeasons.isNotEmpty()) episodesButtonFocusRequester else settingsButtonFocusRequester
                            down = playButtonFocusRequester
                        }
                        .onFocusChanged { controlsVisible = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    )
                ) {
                    Text("\u2190 Back")
                }

                // Center title: current playing Season/Episode
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val seText = "S${currentSeason} · E${currentEpisode}"
                    Text(
                        text = seText,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                // Episodes button (if we have seasons info)
                if (subjectSeasons.isNotEmpty()) {
                    Box {
                        Button(
                            onClick = {
                                episodesShowSeasons = subjectSeasons.size > 1
                                episodesExpanded = true
                            },
                            modifier = Modifier
                                .focusRequester(episodesButtonFocusRequester)
                                .focusProperties {
                                    left = backButtonFocusRequester
                                    right = settingsButtonFocusRequester
                                    down = playButtonFocusRequester
                                }
                                .onFocusChanged { controlsVisible = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.ViewList, contentDescription = "Episodes")
                            Spacer(Modifier.width(4.dp))
                            Text("Episodes")
                        }
                        DropdownMenu(
                            expanded = episodesExpanded,
                            onDismissRequest = { episodesExpanded = false },
                            modifier = Modifier.background(Color.Transparent),
                            offset = androidx.compose.ui.unit.DpOffset(0.dp, 8.dp)
                        ) {
                            if (episodesShowSeasons) {
                                subjectSeasons.forEachIndexed { idx, s ->
                                    val label = "Season ${s.seasonNumber ?: (idx + 1)}"
                                    DropdownMenuItem(
                                        text = { Text(text = label, color = Color.White) },
                                        onClick = {
                                            selectedSeasonIndex = idx
                                            episodesShowSeasons = false
                                        }
                                    )
                                }
                            } else {
                                if (subjectSeasons.size > 1) {
                                    DropdownMenuItem(
                                        text = { Text(text = "\u2190 Change season", color = Color.White) },
                                        onClick = { episodesShowSeasons = true }
                                    )
                                }
                                val season = subjectSeasons.getOrNull(selectedSeasonIndex)
                                val maxEp = season?.maxEp ?: 0
                                for (ep in 1..maxEp) {
                                    val isSelected = (season?.seasonNumber ?: (selectedSeasonIndex + 1)) == currentSeason && ep == currentEpisode
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "S${(season?.seasonNumber ?: (selectedSeasonIndex + 1))} · E${ep}",
                                                color = if (isSelected) Color(0xFFE50914) else Color.White,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            episodesExpanded = false
                                            currentSeason = season?.seasonNumber ?: (selectedSeasonIndex + 1)
                                            currentEpisode = ep
                                            controlsVisible = true
                                            interactionTick++
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Right: Quality menu
                if (streams.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Button(
                            onClick = { settingsExpanded = true },
                            modifier = Modifier
                                .focusRequester(settingsButtonFocusRequester)
                                .focusProperties {
                                    left = if (subjectSeasons.isNotEmpty()) episodesButtonFocusRequester else backButtonFocusRequester
                                    down = playButtonFocusRequester
                                }
                                .onFocusChanged { controlsVisible = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Quality")
                            Spacer(Modifier.width(4.dp))
                            Text("Quality")
                        }
                        DropdownMenu(
                            expanded = settingsExpanded,
                            onDismissRequest = { settingsExpanded = false },
                            modifier = Modifier.background(Color.Transparent),
                            offset = androidx.compose.ui.unit.DpOffset(0.dp, 8.dp)
                        ) {
                            streams.forEachIndexed { idx, stream ->
                                val isSelected = idx == selectedStreamIndex
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${stream.resolutions}p",
                                            color = if (isSelected) Color(0xFFE50914) else Color.White,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        settingsExpanded = false
                                        selectedStreamIndex = idx
                                        val currentPos = exoPlayer.currentPosition
                                        val mediaItem = MediaItem.fromUri(stream.url ?: "")
                                        exoPlayer.setMediaItem(mediaItem)
                                        exoPlayer.prepare()
                                        exoPlayer.seekTo(currentPos)
                                        exoPlayer.play()
                                    },
                                    modifier = Modifier.background(Color.Transparent)
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.width(80.dp)) // Balance layout when no streams
                }
            }
        }

        // Bottom overlay: errors/buffering + progress only
        if (controlsVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Transparent)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (apiError != null) {
                    Text(apiError ?: "", color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                }
                if (playerError != null) {
                    Text(playerError ?: "", color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                }
                if (isBuffering) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = Color.Transparent
                    )
                    Spacer(Modifier.height(8.dp))
                }

                // Simple progress indicator (determinate if duration known)
                var position by remember { mutableStateOf(0L) }
                val duration = exoPlayer.duration.takeIf { it > 0 } ?: 0L
                LaunchedEffect(exoPlayer) {
                    while (true) {
                        position = exoPlayer.currentPosition
                        delay(500)
                    }
                }
                // Time row with progress in the middle
                val formatTime = { ms: Long ->
                    val totalSec = (ms / 1000).toInt()
                    val h = totalSec / 3600
                    val m = (totalSec % 3600) / 60
                    val s = totalSec % 60
                    if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTime(position),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
                        },
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFE50914),
                        trackColor = Color.Transparent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatTime(duration),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Center play/pause overlay button - TV Focused
        if (controlsVisible) {
            Button(
                onClick = {
                    val newPlay = !exoPlayer.isPlaying
                    if (newPlay) exoPlayer.play() else exoPlayer.pause()
                    // Listener will update isPlaying; still bump interaction for auto-hide timer
                    interactionTick++
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(80.dp)
                    .focusRequester(playButtonFocusRequester)
                    .onFocusChanged { focusState ->
                        playButtonFocused = focusState.isFocused
                        if (focusState.isFocused) {
                            controlsVisible = true
                            interactionTick++
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        val code = event.nativeKeyEvent.keyCode
                        when (code) {
                            AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                            AndroidKeyEvent.KEYCODE_ENTER,
                            AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                            AndroidKeyEvent.KEYCODE_SPACE -> false // let onClick handle
                            AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                                if (playButtonFocused) {
                                    val pos = exoPlayer.currentPosition
                                    exoPlayer.seekTo((pos - 10_000).coerceAtLeast(0))
                                    true
                                } else false
                            }
                            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                                if (playButtonFocused) {
                                    val pos = exoPlayer.currentPosition
                                    val dur = exoPlayer.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                                    exoPlayer.seekTo((pos + 10_000).coerceAtMost(dur))
                                    true
                                } else false
                            }
                            AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                                backButtonFocusRequester.requestFocus()
                                true
                            }
                            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                                // Focus stays on play button for now
                                true
                            }
                            else -> false
                        }
                    },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                shape = CircleShape
            ) {
                if (isPlaying) {
                    Icon(
                        Icons.Filled.Pause,
                        contentDescription = "Pause",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                } else {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            
            // Request focus on play button by default
            LaunchedEffect(Unit) {
                delay(100) // Small delay to ensure UI is ready
                playButtonFocusRequester.requestFocus()
            }
        }
        // Ensure the root overlay can capture keys when controls are hidden
        LaunchedEffect(controlsVisible) {
            if (!controlsVisible) {
                overlayFocusRequester.requestFocus()
            }
        }
    }
}
