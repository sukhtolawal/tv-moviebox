package com.example.movie_box.data.common

/**
 * Custom exceptions for API-related errors with better error categorization
 */
sealed class ApiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    
    class NetworkException(message: String = "Network connection failed", cause: Throwable? = null) : ApiException(message, cause)
    
    class ServerException(val code: Int, message: String = "Server error", cause: Throwable? = null) : ApiException("HTTP $code: $message", cause)
    
    class TimeoutException(message: String = "Request timed out", cause: Throwable? = null) : ApiException(message, cause)
    
    class ParseException(message: String = "Failed to parse response", cause: Throwable? = null) : ApiException(message, cause)
    
    class UnknownException(message: String = "Unknown error occurred", cause: Throwable? = null) : ApiException(message, cause)
    
    companion object {
        fun fromHttpCode(code: Int, message: String? = null): ApiException = when (code) {
            in 400..499 -> ServerException(code, message ?: "Client error")
            in 500..599 -> ServerException(code, message ?: "Server error")
            else -> ServerException(code, message ?: "HTTP error")
        }
    }
}

/**
 * Extension to determine if an exception is retryable
 */
fun ApiException.isRetryable(): Boolean = when (this) {
    is ApiException.NetworkException -> true
    is ApiException.TimeoutException -> true
    is ApiException.ServerException -> code >= 500
    else -> false
}
