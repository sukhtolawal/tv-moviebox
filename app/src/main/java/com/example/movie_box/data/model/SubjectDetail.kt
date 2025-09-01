package com.example.movie_box.data.model

import com.google.gson.annotations.SerializedName

// Subject detail response for /subject/{id}
// Fields are nullable to be resilient to API changes.
data class SubjectDetailResponse(
    @SerializedName("code") val code: Int? = null,
    @SerializedName("data") val data: SubjectDetail? = null,
    @SerializedName("message") val message: String? = null
)

data class SubjectDetail(
    @SerializedName("subjectId") val subjectId: String? = null,
    @SerializedName("subjectType") val subjectType: Int? = null, // 1=Movie, 2=TV/Series
    @SerializedName("seasons") val seasons: List<ApiSeason>? = emptyList()
)

data class ApiSeason(
    @SerializedName("se") val seasonNumber: Int? = null,
    @SerializedName("maxEp") val maxEp: Int? = null,
    @SerializedName("allEp") val allEp: String? = null,
    @SerializedName("resolutions") val resolutions: List<ResolutionInfo>? = emptyList()
)

data class ResolutionInfo(
    @SerializedName("epNum") val epNum: Int? = null,
    @SerializedName("resolution") val resolution: Int? = null
)
