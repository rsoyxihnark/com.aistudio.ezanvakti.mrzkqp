package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.domain.inferTimeZoneId
import com.example.model.CityOption
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentCity(
        languageCode: String = "tr",
        forceFresh: Boolean = false
    ): Result<CityOption> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }

        val location = withTimeoutOrNull(if (forceFresh) 12_000L else 10_000L) {
            getCurrentOrLastLocation(forceFresh)
        } ?: return Result.failure(IllegalStateException("Unable to acquire GPS fix"))

        val resolved = reverseGeocode(location.latitude, location.longitude, languageCode)
        return Result.success(resolved)
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentOrLastLocation(forceFresh: Boolean): android.location.Location? {
        if (forceFresh) {
            val highAccuracy = requestSingleLocation(
                priority = Priority.PRIORITY_HIGH_ACCURACY,
                maxUpdateAgeMillis = 0L,
                durationMillis = 7_000L
            )
            if (highAccuracy != null) return highAccuracy

            val balancedFresh = requestSingleLocation(
                priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                maxUpdateAgeMillis = 30_000L,
                durationMillis = 4_000L
            )
            if (balancedFresh != null) return balancedFresh

            return null
        }

        val balanced = requestSingleLocation(
            priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            maxUpdateAgeMillis = 60_000L,
            durationMillis = 8_000L
        )
        return balanced ?: getLastKnownLocation()
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(
        priority: Int,
        maxUpdateAgeMillis: Long,
        durationMillis: Long
    ): android.location.Location? = suspendCancellableCoroutine { cont ->
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        val request = CurrentLocationRequest.Builder()
            .setPriority(priority)
            .setMaxUpdateAgeMillis(maxUpdateAgeMillis)
            .setDurationMillis(durationMillis)
            .build()
        fusedClient.getCurrentLocation(request, cts.token)
            .addOnSuccessListener { current ->
                if (cont.isActive) cont.resume(current)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownLocation(): android.location.Location? =
        suspendCancellableCoroutine { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { last ->
                    if (cont.isActive) cont.resume(last)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    private suspend fun reverseGeocode(lat: Double, lon: Double, languageCode: String): CityOption =
        withContext(Dispatchers.IO) {
            val fallback = CityOption(
                name = String.format(Locale.US, "%.2f°, %.2f°", lat, lon),
                region = "GPS",
                country = "",
                latitude = lat,
                longitude = lon,
                isTurkishProvince = false,
                timeZoneId = inferTimeZoneId(lat, lon, null)
            )
            if (!Geocoder.isPresent()) return@withContext fallback

            val geocodeLocale = if (languageCode == "en") {
                Locale.US
            } else {
                Locale.forLanguageTag("tr-TR")
            }

            withTimeoutOrNull(4_000L) {
                try {
                    val geocoder = Geocoder(context, geocodeLocale)
                    val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(
                                lat,
                                lon,
                                1,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<Address>) {
                                        if (cont.isActive) cont.resume(addresses.firstOrNull())
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (cont.isActive) cont.resume(null)
                                    }
                                }
                            )
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                    }
                    if (address == null) {
                        fallback
                    } else {
                        val isTr = address.countryCode == "TR"
                        val city = if (isTr) {
                            address.adminArea ?: address.locality ?: address.subAdminArea
                        } else {
                            address.locality ?: address.subAdminArea ?: address.adminArea
                        }
                        val district = if (isTr) {
                            address.subAdminArea ?: address.locality ?: ""
                        } else {
                            address.adminArea ?: address.subAdminArea ?: ""
                        }
                        val country = address.countryName ?: ""
                        CityOption(
                            name = city ?: fallback.name,
                            region = if (district != city) district else "",
                            country = country,
                            latitude = lat,
                            longitude = lon,
                            isTurkishProvince = isTr,
                            timeZoneId = inferTimeZoneId(lat, lon, address.countryCode)
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    fallback
                }
            } ?: fallback
        }
}
