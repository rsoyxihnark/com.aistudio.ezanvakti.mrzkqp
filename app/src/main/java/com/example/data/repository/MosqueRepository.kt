package com.example.data.repository

import com.example.data.network.OverpassApi
import com.example.data.network.OverpassResponse
import com.example.domain.AstronomicalPrayerCalculator
import com.example.domain.debugWarn
import com.example.localization.normalizeTurkishSearch
import com.example.model.NearbyMosque
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.util.Locale

class MosqueRepository(
    private val overpassApi: OverpassApi,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) {

    private data class CachedMosqueEntry(
        val timestampMillis: Long,
        val mosques: List<NearbyMosque>
    )

    private val endpoints = listOf(
        "https://overpass.openstreetmap.fr/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
        "https://overpass-api.de/api/interpreter",
        "https://overpass.private.coffee/api/interpreter"
    )

    private val cacheMutex = Mutex()
    private val memoryCache = mutableMapOf<String, CachedMosqueEntry>()

    private fun cacheKey(latitude: Double, longitude: Double, radiusMeters: Int, languageCode: String): String =
        String.format(Locale.US, "%.3f_%.3f_%d_%s", latitude, longitude, radiusMeters, languageCode)

    suspend fun getCachedMosques(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 3500,
        languageCode: String = "tr"
    ): List<NearbyMosque>? = cacheMutex.withLock {
        val key = cacheKey(latitude, longitude, radiusMeters, languageCode)
        val entry = memoryCache[key] ?: return@withLock null
        if (nowMillisProvider() - entry.timestampMillis <= CACHE_TTL_MILLIS) {
            entry.mosques
        } else {
            memoryCache.remove(key)
            null
        }
    }

    suspend fun fetchNearbyMosques(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 3500,
        forceRefresh: Boolean = false,
        languageCode: String = "tr"
    ): Result<List<NearbyMosque>> {
        val key = cacheKey(latitude, longitude, radiusMeters, languageCode)
        if (!forceRefresh) {
            getCachedMosques(latitude, longitude, radiusMeters, languageCode)?.let {
                return Result.success(it)
            }
        }

        return try {
            val query = String.format(
                Locale.US,
                """
                [out:json][timeout:12];
                (
                  node["amenity"="place_of_worship"]["religion"="muslim"](around:%d,%.6f,%.6f);
                  way["amenity"="place_of_worship"]["religion"="muslim"](around:%d,%.6f,%.6f);
                  relation["amenity"="place_of_worship"]["religion"="muslim"](around:%d,%.6f,%.6f);
                );
                out center 250;
                """.trimIndent(),
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude
            )

            var response: OverpassResponse? = null
            var lastError: Exception? = null
            for (url in endpoints) {
                try {
                    val candidate = withTimeout(PER_ENDPOINT_TIMEOUT_MILLIS) {
                        overpassApi.queryNearbyMosques(url, query)
                    }
                    val remark = candidate.remark?.trim()
                    val isRemarkError = !remark.isNullOrEmpty() && (
                        candidate.elements.isEmpty() ||
                            remark.contains("error", ignoreCase = true) ||
                            remark.contains("timed out", ignoreCase = true) ||
                            remark.contains("too busy", ignoreCase = true) ||
                            remark.contains("out of memory", ignoreCase = true)
                        )
                    if (isRemarkError) {
                        debugWarn("MosqueRepo", "Overpass endpoint returned remark error: $url ($remark)")
                        lastError = IllegalStateException(remark)
                        continue
                    }
                    response = candidate
                    break
                } catch (te: TimeoutCancellationException) {
                    debugWarn("MosqueRepo", "Overpass endpoint timed out: $url", te)
                    lastError = te
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    debugWarn("MosqueRepo", "Overpass endpoint failed: $url", e)
                    lastError = e
                }
            }
            val finalResponse = response ?: throw (lastError ?: IllegalStateException("Overpass failed"))

            val parsed = finalResponse.elements.mapNotNull { el ->
                val lat = el.lat ?: el.center?.lat ?: return@mapNotNull null
                val lon = el.lon ?: el.center?.lon ?: return@mapNotNull null
                val tags = el.tags.orEmpty()
                val name = if (languageCode == "en") {
                    tags["name:en"] ?: tags["name"] ?: tags["name:tr"] ?: tags["official_name"] ?: tags["alt_name"]
                } else {
                    tags["name:tr"] ?: tags["name"] ?: tags["official_name"] ?: tags["alt_name"] ?: tags["name:en"]
                } ?: return@mapNotNull null
                val street = tags["addr:street"]
                val district = tags["addr:district"] ?: tags["addr:suburb"]
                val address = listOfNotNull(street, district).joinToString(", ").ifBlank { null }

                NearbyMosque(
                    id = el.id,
                    name = name,
                    latitude = lat,
                    longitude = lon,
                    distanceMeters = AstronomicalPrayerCalculator.haversineDistanceMeters(
                        latitude, longitude, lat, lon
                    ),
                    bearingDegrees = AstronomicalPrayerCalculator.bearingDegrees(
                        latitude, longitude, lat, lon
                    ),
                    address = address
                )
            }.sortedBy { it.distanceMeters }

            val deduped = mutableListOf<NearbyMosque>()
            val seenByName = mutableMapOf<String, MutableList<NearbyMosque>>()
            for (mosque in parsed) {
                val normName = mosque.name.normalizeTurkishSearch()
                val sameNameList = seenByName.getOrPut(normName) { mutableListOf() }
                val isDuplicate = sameNameList.any { existing ->
                    AstronomicalPrayerCalculator.haversineDistanceMeters(
                        existing.latitude, existing.longitude,
                        mosque.latitude, mosque.longitude
                    ) < 60.0
                }
                if (!isDuplicate) {
                    sameNameList.add(mosque)
                    deduped.add(mosque)
                }
            }

            cacheMutex.withLock {
                if (memoryCache.size >= MAX_CACHE_ENTRIES && !memoryCache.containsKey(key)) {
                    val oldestKey = memoryCache.minByOrNull { it.value.timestampMillis }?.key
                    if (oldestKey != null) {
                        memoryCache.remove(oldestKey)
                    }
                }
                memoryCache[key] = CachedMosqueEntry(
                    timestampMillis = nowMillisProvider(),
                    mosques = deduped
                )
            }
            Result.success(deduped)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val CACHE_TTL_MILLIS = 10 * 60 * 1000L
        private const val MAX_CACHE_ENTRIES = 24
        private const val PER_ENDPOINT_TIMEOUT_MILLIS = 12_000L
    }
}
