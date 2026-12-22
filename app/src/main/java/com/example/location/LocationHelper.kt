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
    suspend fun fetchCurrentCity(languageCode: String = "tr"): Result<CityOption> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }

        val location = withTimeoutOrNull(10_000L) {
            getCurrentOrLastLocation()
        } ?: return Result.failure(IllegalStateException("Unable to acquire GPS fix"))

        val resolved = reverseGeocode(location.latitude, location.longitude, languageCode)
        return Result.success(resolved)
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentOrLastLocation(): android.location.Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            fun resumeWithLastLocation() {
                fusedClient.lastLocation
                    .addOnSuccessListener { last ->
                        if (cont.isActive) cont.resume(last)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }

            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { current ->
                    if (current != null) {
                        if (cont.isActive) cont.resume(current)
                    } else if (cont.isActive) {
                        resumeWithLastLocation()
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) resumeWithLastLocation()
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
