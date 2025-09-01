package com.example.movie_box.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.navigation.NavController
import android.net.Uri
import com.example.movie_box.data.model.Content
import com.example.movie_box.ui.components.MovieCard
import com.example.movie_box.ui.components.SearchBar
import com.example.movie_box.ui.components.ErrorRetryCard
import com.example.movie_box.ui.common.UiState
import com.example.movie_box.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(
    navController: NavController? = null,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // SidhuBox Header (above Search Bar) - TV Compatible
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "SIDHUBOX",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 36.sp,
                            letterSpacing = 3.sp
                        ),
                        color = Color(0xFFE50914),
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
            }
            // Search Bar - TV Compatible
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSearch = { viewModel.searchContent(searchQuery) }
                    )
                }
            }
            
            when (uiState) {
                is UiState.Idle -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Search for movies and TV shows",
                                    color = Color.Gray,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Enter a search term above to get started",
                                    color = Color.Gray,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Searching...",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                
                is UiState.Error -> {
                    item {
                        val errorState = uiState as UiState.Error
                        ErrorRetryCard(
                            message = errorState.message,
                            isRetryable = errorState.isRetryable,
                            onRetry = { viewModel.retrySearch() }
                        )
                    }
                }
                
                is UiState.Success -> {
                    val successState = uiState as UiState.Success<List<Content>>
                    val contents = successState.data
                    if (contents.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No results found for \"$searchQuery\"",
                                    color = Color.Gray,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    } else {
                        // Group content by type
                        val movies = contents.filter { it.subjectType == 1 }
                        val tvShows = contents.filter { it.subjectType == 2 }
                        
                        if (movies.isNotEmpty()) {
                            item {
                                ContentSection(
                                    title = "Movies",
                                    contents = movies,
                                    navController = navController
                                )
                            }
                        }
                        
                        if (tvShows.isNotEmpty()) {
                            item {
                                ContentSection(
                                    title = "TV Shows",
                                    contents = tvShows,
                                    navController = navController
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContentSection(
    title: String,
    contents: List<Content>,
    navController: NavController? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Section Title
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        
        // Horizontal Scrolling Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(contents) { content ->
                MovieCard(
                    content = content,
                    onClick = {
                        // Navigate to Series screen only for TV/Series
                        if (content.subjectType == 2 && content.subjectId != null) {
                            val title = Uri.encode(content.title ?: "")
                            navController?.navigate("series/${content.subjectId}?title=${title}")
                        } else if (content.subjectType == 1 && content.subjectId != null) {
                            // Navigate movies directly to PlayerScreen with se=0 & ep=0
                            val title = Uri.encode(content.title ?: "")
                            navController?.navigate("player/${content.subjectId}?season=0&episode=0")
                        }
                    }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}
