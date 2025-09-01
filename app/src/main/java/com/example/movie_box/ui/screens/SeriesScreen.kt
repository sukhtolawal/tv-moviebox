package com.example.movie_box.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movie_box.data.model.ApiSeason
import com.example.movie_box.ui.viewmodel.SeriesViewModel
import com.example.movie_box.ui.common.UiState
import com.example.movie_box.ui.components.ErrorRetryCard
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    subjectId: String,
    title: String? = null,
    onBack: () -> Unit,
    onPlayEpisode: (seasonIndex: Int, episodeNumber: Int) -> Unit = { _, _ -> },
    viewModel: SeriesViewModel = viewModel()
) {
    LaunchedEffect(subjectId) {
        viewModel.loadSubject(subjectId)
    }

    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Handle success state separately to fix composable context
    val currentUiState = uiState
    val seasons = if (currentUiState is UiState.Success) {
        currentUiState.data.seasons.orEmpty()
    } else {
        emptyList()
    }
    val totalEpisodes = seasons.sumOf { it.maxEp ?: 0 }
    var selectedIndex by remember(seasons) { mutableStateOf(0) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (uiState) {
            is UiState.Idle -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ready to load series details...",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            
            is UiState.Error -> {
                item {
                    val errorState = uiState as UiState.Error
                    ErrorRetryCard(
                        message = errorState.message,
                        isRetryable = errorState.isRetryable,
                        onRetry = { viewModel.retryLoad(subjectId) }
                    )
                }
            }
            
            is UiState.Success -> {
                // Hero Header
                item(key = "header") {
                    HeroHeaderSection(
                        title = title ?: "",
                        totalEpisodes = totalEpisodes,
                        onBrowse = {
                            scope.launch { listState.animateScrollToItem(index = 1) }
                        },
                        onRefresh = { viewModel.loadSubject(subjectId) }
                    )
                }

                // Episodes title row with season dropdown
                item(key = "episodes_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Episodes",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        if (seasons.isNotEmpty()) {
                            SeasonDropdown(
                                seasons = seasons,
                                selectedIndex = selectedIndex,
                                onSelected = { selectedIndex = it }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (seasons.isNotEmpty()) {
                    item(key = "episodes_row_$selectedIndex") {
                        SeasonSection(
                            season = seasons[selectedIndex],
                            seasonIndex = selectedIndex,
                            onPlayEpisode = onPlayEpisode
                        )
                    }
                } else {
                    item {
                        Box(
                            modifier = Modifier
                                .fillParentMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No episodes available",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }

}

@Composable
private fun SeasonSection(
    season: ApiSeason,
    seasonIndex: Int,
    onPlayEpisode: (seasonIndex: Int, episodeNumber: Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Season S%02d".format(season.seasonNumber ?: 1),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        EpisodeRowFromSeason(season, seasonIndex, onPlayEpisode)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun EpisodeRowFromSeason(
    season: ApiSeason,
    seasonIndex: Int,
    onPlayEpisode: (seasonIndex: Int, episodeNumber: Int) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val count = season.maxEp ?: 0
        items(count) { index ->
            val epNumber = index + 1
            EpisodeChip(
                epNumber = epNumber,
                onClick = { onPlayEpisode(seasonIndex, epNumber) }
            )
        }
    }
}

@Composable
private fun EpisodeChip(epNumber: Int, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    AssistChip(
        onClick = onClick,
        label = { Text(text = "E%02d".format(epNumber)) },
        leadingIcon = { Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null) },
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = MaterialTheme.shapes.small
            )
    )
}

@Composable
private fun HeroHeaderSection(
    title: String,
    totalEpisodes: Int,
    onBrowse: () -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF101010), Color(0xFF000000))
                )
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("Series") })
                AssistChip(onClick = {}, label = { Text("${totalEpisodes} episodes") })
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onBrowse, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Browse Episodes")
                }
                OutlinedButton(onClick = onRefresh) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Refresh")
                }
            }
        }
    }
}

@Composable
private fun SeasonDropdown(
    seasons: List<ApiSeason>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = if (seasons.isNotEmpty())
        "Season S%02d".format(seasons.getOrNull(selectedIndex)?.seasonNumber ?: (selectedIndex + 1))
    else "Season"
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(label)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            seasons.forEachIndexed { idx, s ->
                DropdownMenuItem(
                    text = { Text(text = "Season S%02d".format(s.seasonNumber ?: (idx + 1))) },
                    onClick = {
                        onSelected(idx)
                        expanded = false
                    }
                )
            }
        }
    }
}
