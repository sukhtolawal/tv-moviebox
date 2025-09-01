package com.example.movie_box.data.api

import com.example.movie_box.data.model.ApiResponse
import com.example.movie_box.data.model.SubjectDetailResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET("search")
    suspend fun searchContent(
        @Query("q") query: String,
        @Query("tag") tag: String = "MovieTv",
        @Query("per") per: Int = 20,
        @Query("page") page: String = "1"
    ): Response<ApiResponse>

    @GET("subject/{id}")
    suspend fun getSubject(
        @Path("id") id: String
    ): Response<SubjectDetailResponse>
}
