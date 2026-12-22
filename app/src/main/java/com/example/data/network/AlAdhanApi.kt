package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AlAdhanCalendarResponse(
    val code: Int,
    val status: String,
    val data: List<AlAdhanDayDto>
)

@JsonClass(generateAdapter = true)
data class AlAdhanDayDto(
    val timings: AlAdhanTimingsDto,
    val date: AlAdhanDateDto
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsDto(
    @Json(name = "Fajr") val fajr: String,
    @Json(name = "Sunrise") val sunrise: String,
    @Json(name = "Dhuhr") val dhuhr: String,
    @Json(name = "Asr") val asr: String,
    @Json(name = "Maghrib") val maghrib: String,
    @Json(name = "Isha") val isha: String
)

@JsonClass(generateAdapter = true)
data class AlAdhanDateDto(
    val gregorian: AlAdhanGregorianDto,
    val hijri: AlAdhanHijriDto
)

@JsonClass(generateAdapter = true)
data class AlAdhanGregorianDto(
    val day: String,
    val month: AlAdhanMonthNumDto,
    val year: String
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriDto(
    val day: String,
    val month: AlAdhanMonthNumDto,
    val year: String
)

@JsonClass(generateAdapter = true)
data class AlAdhanMonthNumDto(
    val number: Int
)

interface AlAdhanApi {
    @GET("v1/calendar/{year}/{month}")
    suspend fun getMonthlyCalendar(
        @Path("year") year: Int,
        @Path("month") month: Int,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 13
    ): AlAdhanCalendarResponse
}
