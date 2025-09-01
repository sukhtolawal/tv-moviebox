package com.example.movie_box.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.movie_box.data.model.SubjectDetail
import com.example.movie_box.data.repository.MovieRepository
import com.example.movie_box.data.common.NetworkResult
import com.example.movie_box.ui.common.UiState
import com.example.movie_box.utils.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class MovieViewModel : ViewModel() {
    private val repository = MovieRepository()

    private val _uiState = MutableStateFlow<UiState<SubjectDetail>>(UiState.Idle)
    val uiState: StateFlow<UiState<SubjectDetail>> = _uiState.asStateFlow()
    
    private var loadJob: Job? = null

    fun loadSubject(subjectId: String) {
        if (subjectId.isBlank()) {
            Logger.ui("Subject ID is blank, ignoring")
            return
        }
        
        // Cancel previous load if running
        loadJob?.cancel()
        
        Logger.ui("Loading movie subject: $subjectId")
        loadJob = viewModelScope.launch {
            repository.getSubject(subjectId).collect { result ->
                _uiState.value = when (result) {
                    is NetworkResult.Loading -> UiState.Loading
                    is NetworkResult.Success -> {
                        Logger.ui("Movie subject loaded: ${result.data.subjectId}")
                        UiState.Success(result.data)
                    }
                    is NetworkResult.Error -> {
                        Logger.e("Failed to load movie subject: ${result.message}", result.exception)
                        UiState.Error(result.exception, result.message)
                    }
                }
            }
        }
    }
    
    fun retryLoad(subjectId: String) {
        Logger.ui("Retrying load for movie subject: $subjectId")
        loadSubject(subjectId)
    }
}
