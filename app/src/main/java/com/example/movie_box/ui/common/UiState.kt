package com.example.movie_box.ui.common

import com.example.movie_box.data.common.ApiException
import com.example.movie_box.data.common.isRetryable

/**
 * Common UI state representation with loading, success, and error states
 */
sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val exception: Throwable, val message: String = exception.message ?: "Unknown error") : UiState<Nothing>()
    
    val isLoading: Boolean get() = this is Loading
    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error
    val isIdle: Boolean get() = this is Idle
    
    fun getOrNull(): T? = if (this is Success) data else null
    
    /**
     * Determines if the error is retryable based on the exception type
     */
    val isRetryable: Boolean get() = when (this) {
        is Error -> when (exception) {
            is ApiException -> exception.isRetryable()
            else -> true // Default to retryable for unknown exceptions
        }
        else -> false
    }
}

/**
 * Extension function to map UiState data
 */
inline fun <T, R> UiState<T>.map(transform: (T) -> R): UiState<R> = when (this) {
    is UiState.Success -> UiState.Success(transform(data))
    is UiState.Error -> this
    is UiState.Loading -> this
    is UiState.Idle -> this
}
