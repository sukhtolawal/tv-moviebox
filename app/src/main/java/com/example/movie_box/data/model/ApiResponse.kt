package com.example.movie_box.data.model

import com.google.gson.annotations.SerializedName

data class ApiResponse(
    @SerializedName("code") val code: Int? = null,
    @SerializedName("data") val data: SearchData? = null,
    @SerializedName("message") val message: String? = null
)

data class SearchData(
    @SerializedName(value = "results", alternate = ["searchResults"]) val searchResults: List<SearchResult>? = emptyList(),
    @SerializedName("tabId") val tabId: String? = null,
    @SerializedName("pager") val pager: Pager? = null,
)

data class SearchResult(
    @SerializedName("title") val title: String? = null,
    @SerializedName("topicType") val topicType: String? = null,
    @SerializedName("subjects") val subjects: List<Content>? = emptyList()
)

data class Content(
    @SerializedName("subjectId") val subjectId: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("cover") val cover: Cover? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("releaseDate") val releaseDate: String? = null,
    @SerializedName("genre") val genre: String? = null,
    @SerializedName("imdbRatingValue") val imdbRatingValue: String? = null,
    @SerializedName("duration") val duration: String? = null,
    @SerializedName("countryName") val countryName: String? = null,
    @SerializedName("language") val language: String? = null,
    @SerializedName("subjectType") val subjectType: Int? = null, // 1 = Movie, 2 = TV Series
    @SerializedName("viewers") val viewers: Int? = null,
    @SerializedName("hasResource") val hasResource: Boolean? = null
)

data class Cover(
    @SerializedName("url") val url: String? = null,
    @SerializedName("width") val width: Int? = null,
    @SerializedName("height") val height: Int? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null
)

data class Pager(
    @SerializedName("hasMore") val hasMore: Boolean? = null,
    @SerializedName("nextPage") val nextPage: String? = null,
    @SerializedName("page") val page: String? = null,
    @SerializedName("perPage") val perPage: Int? = null,
    @SerializedName("totalCount") val totalCount: Int? = null
)
