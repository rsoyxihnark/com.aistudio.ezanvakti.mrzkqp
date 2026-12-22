package com.example.data.network

import com.squareup.moshi.JsonClass
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Url

@JsonClass(generateAdapter = true)
data class OverpassResponse(
    val elements: List<OverpassElementDto> = emptyList(),
    val remark: String? = null
)

@JsonClass(generateAdapter = true)
data class OverpassElementDto(
    val type: String,
    val id: Long,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenterDto? = null,
    val tags: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class OverpassCenterDto(
    val lat: Double,
    val lon: Double
)

interface OverpassApi {
    @FormUrlEncoded
    @POST
    suspend fun queryNearbyMosques(
        @Url url: String,
        @Field("data") query: String
    ): OverpassResponse
}
