package com.example.movie_box.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movie_box.ui.viewmodel.MovieViewModel
import com.example.movie_box.data.model.ApiSeason
import com.example.movie_box.ui.common.UiState
import com.example.movie_box.ui.components.ErrorRetryCard
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieScreen(
    subjectId: String,
    title: String? = null,
    onBack: () -> Unit,
    viewModel: MovieViewModel = viewModel()
) {
    LaunchedEffect(subjectId) {
        viewModel.loadSubject(subjectId)
    }

    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TopAppBar(
            title = { Text(text = "Details", color = Color.White) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF101010))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 64.dp)
        ) {
            when (uiState) {
                is UiState.Idle -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Loading movie details...",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Loading movie details...",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                
                is UiState.Error -> {
                    val errorState = uiState as UiState.Error
                    ErrorRetryCard(
                        message = errorState.message,
                        isRetryable = errorState.isRetryable,
                        onRetry = { viewModel.retryLoad(subjectId) }
                    )
                }
                
                is UiState.Success -> {
                    val successState = uiState as UiState.Success<com.example.movie_box.data.model.SubjectDetail>
                    val subject = successState.data
                    // Movie JSON: seasons[0] with se=0, maxEp=0, resolutions for epNum=1
                    val season: ApiSeason? = subject.seasons?.firstOrNull()
                    val qualities = season?.resolutions.orEmpty()

                    // Header section
                    MovieHeaderSection(
                        title = title ?: "",
                        onPlay = { /* TODO: start playback */ },
                        onRefresh = { viewModel.loadSubject(subjectId) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (qualities.isNotEmpty()) {
                        Text(
                            text = "Available Qualities",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            qualities.forEach { r ->
                                AssistChip(
                                    onClick = { /* TODO: choose quality r.resolution for playback */ },
                                    label = { Text(text = "${r.resolution}p") }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No quality options available",
                                color = Color.Gray,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieHeaderSection(
    title: String,
    onPlay: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AssistChip(onClick = {}, label = { Text("Movie") })
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onPlay, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Play")
            }
            OutlinedButton(onClick = onRefresh) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Refresh")
            }
        }
    }
}
