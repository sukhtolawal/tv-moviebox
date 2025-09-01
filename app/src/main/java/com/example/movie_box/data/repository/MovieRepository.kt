package com.example.movie_box.data.repository

import com.example.movie_box.data.api.RetrofitClient
import com.example.movie_box.data.model.Content
import com.example.movie_box.data.model.SubjectDetail
import com.example.movie_box.data.common.NetworkResult
import com.example.movie_box.data.common.ApiException
import com.example.movie_box.data.common.isRetryable
import com.example.movie_box.utils.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.io.IOException

class MovieRepository {
    private val apiService = RetrofitClient.apiService
    
    companion object {
        private const val MAX_RETRY_ATTEMPTS = 3
        private const val RETRY_DELAY_MS = 1000L
        private const val MAX_PAGES = 20
    }
    
    fun searchContent(query: String): Flow<NetworkResult<List<Content>>> = flow {
        emit(NetworkResult.Loading)
        
        val result = executeWithRetry {
            searchContentInternal(query)
        }
        
        emit(result)
    }
    
    private suspend fun searchContentInternal(query: String): List<Content> {
        val all = mutableListOf<Content>()
        var page = "1"
        var pagesFetched = 0
        var hasMore: Boolean
        
        do {
            val response = apiService.searchContent(query = query, page = page)
            Logger.api("searchContent q='$query' page=$page -> HTTP ${response.code()}")
            
            if (!response.isSuccessful) {
                val errorBody = response.errorBody()?.string()
                Logger.w("API Error ${response.code()} body=$errorBody")
                throw ApiException.fromHttpCode(response.code(), errorBody)
            }

            val body = response.body() ?: throw ApiException.ParseException("Empty response body")
            val pageContents = body.data?.searchResults.orEmpty().flatMap { it.subjects.orEmpty() }
            all.addAll(pageContents)

            val pager = body.data?.pager
            hasMore = pager?.hasMore == true && !pager.nextPage.isNullOrBlank()
            Logger.api("page=$page items=${pageContents.size}, totalSoFar=${all.size}, hasMore=$hasMore next=${pager?.nextPage}")

            page = pager?.nextPage ?: ""
            pagesFetched++
        } while (hasMore && pagesFetched < MAX_PAGES)

        val filtered = all.filter { it.subjectType == 1 || it.subjectType == 2 }
        Logger.api("DONE q='$query' pages=$pagesFetched total=${all.size} filtered=${filtered.size}")
        return filtered
    }

    fun getSubject(subjectId: String): Flow<NetworkResult<SubjectDetail>> = flow {
        emit(NetworkResult.Loading)
        
        val result = executeWithRetry {
            getSubjectInternal(subjectId)
        }
        
        emit(result)
    }
    
    private suspend fun getSubjectInternal(subjectId: String): SubjectDetail {
        val response = apiService.getSubject(subjectId)
        Logger.api("getSubject id='$subjectId' -> HTTP ${response.code()}")
        
        if (!response.isSuccessful) {
            val errorBody = response.errorBody()?.string()
            Logger.w("Subject API Error ${response.code()} body=$errorBody")
            throw ApiException.fromHttpCode(response.code(), errorBody)
        }

        val detail = response.body()?.data ?: throw ApiException.ParseException("Empty subject detail")
        Logger.api("subjectType=${detail.subjectType} seasons=${detail.seasons?.size ?: 0}")
        return detail
    }
    
    private suspend fun <T> executeWithRetry(
        maxAttempts: Int = MAX_RETRY_ATTEMPTS,
        operation: suspend () -> T
    ): NetworkResult<T> {
        repeat(maxAttempts) { attempt ->
            try {
                val result = operation()
                return NetworkResult.Success(result)
            } catch (e: Exception) {
                val apiException = when (e) {
                    is ApiException -> e
                    is SocketTimeoutException -> ApiException.TimeoutException(cause = e)
                    is UnknownHostException -> ApiException.NetworkException("No internet connection", e)
                    is IOException -> ApiException.NetworkException("Network error", e)
                    else -> ApiException.UnknownException(e.message ?: "Unknown error", e)
                }
                
                Logger.w("Attempt ${attempt + 1}/$maxAttempts failed: ${apiException.message}", apiException)
                
                if (attempt == maxAttempts - 1 || !apiException.isRetryable()) {
                    return NetworkResult.Error(apiException)
                }
                
                delay(RETRY_DELAY_MS * (attempt + 1)) // Exponential backoff
            }
        }
        
        return NetworkResult.Error(ApiException.UnknownException("Max retry attempts exceeded"))
    }
}
