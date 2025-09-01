package com.example.movie_box.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movie_box.data.model.Content
import com.example.movie_box.data.repository.MovieRepository
import com.example.movie_box.data.common.NetworkResult
import com.example.movie_box.ui.common.UiState
import com.example.movie_box.utils.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class HomeViewModel : ViewModel() {
    private val repository = MovieRepository()
    
    private val _uiState = MutableStateFlow<UiState<List<Content>>>(UiState.Idle)
    val uiState: StateFlow<UiState<List<Content>>> = _uiState.asStateFlow()
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    private var searchJob: Job? = null
    
    init {
        Logger.ui("HomeViewModel initialized")
        // Start with idle state, no auto-search
    }
    
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }
    
    fun searchContent(query: String) {
        if (query.isBlank()) {
            Logger.ui("Search query is blank, ignoring")
            return
        }
        
        // Cancel previous search if running
        searchJob?.cancel()
        
        Logger.ui("Starting search for: $query")
        searchJob = viewModelScope.launch {
            repository.searchContent(query).collect { result ->
                _uiState.value = when (result) {
                    is NetworkResult.Loading -> UiState.Loading
                    is NetworkResult.Success -> {
                        Logger.ui("Search completed: ${result.data.size} items found")
                        UiState.Success(result.data)
                    }
                    is NetworkResult.Error -> {
                        Logger.e("Search failed: ${result.message}", result.exception)
                        UiState.Error(result.exception, result.message)
                    }
                }
            }
        }
    }
    
    fun retrySearch() {
        val currentQuery = _searchQuery.value
        if (currentQuery.isNotBlank()) {
            Logger.ui("Retrying search for: $currentQuery")
            searchContent(currentQuery)
        }
    }
    
    fun clearSearch() {
        Logger.ui("Clearing search")
        searchJob?.cancel()
        _searchQuery.value = ""
        _uiState.value = UiState.Idle
    }
}
