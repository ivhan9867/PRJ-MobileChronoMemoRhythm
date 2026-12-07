package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class DetectedUserLocation(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val utcOffsetHours: Double,
    val timezoneLabel: String,
    val isFromGps: Boolean
)

/**
 * Pure Android SDK live GPS & region detector (zero Play Services dependency).
 * Prioritizes fresh GPS/Network location via LocationManager + reverse Geocoder,
 * with clean timezone coordinate estimation when GPS permission is unavailable.
 */
object LocationHelper {

    private val INDONESIA_TZ_IDS = setOf(
        "Asia/Jakarta",
        "Asia/Pontianak",
        "Asia/Makassar",
        "Asia/Ujung_Pandang",
        "Asia/Jayapura"
    )

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    /**
     * Returns "id" when user appears to be in Indonesia (by locale country or timezone),
     * otherwise "en" for international users.
     */
    fun detectDefaultLanguageFromRegion(): String {
        val country = Locale.getDefault().country.uppercase(Locale.US)
        val lang = Locale.getDefault().language.lowercase(Locale.US)
        val tzId = TimeZone.getDefault().id
        return if (country == "ID" || lang == "in" || lang == "id" || tzId in INDONESIA_TZ_IDS) {
            "id"
        } else {
            "en"
        }
    }

    fun currentUtcOffsetHours(): Double {
        return TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
    }

    fun currentTimezoneLabel(utcOffset: Double): String = when {
        utcOffset == 7.0 -> "WIB"
        utcOffset == 8.0 -> "WITA"
        utcOffset == 9.0 -> "WIT"
        utcOffset >= 0.0 -> "UTC+${utcOffset.toInt()}"
        else -> "UTC${utcOffset.toInt()}"
    }

    /**
     * Suspends safely on IO thread to acquire a fresh GPS/Network fix (API 30+ getCurrentLocation)
     * or best recent last-known fix, then reverse-geocodes the actual user city.
     */
    @SuppressLint("MissingPermission")
    suspend fun resolveBestLocationAsync(context: Context): DetectedUserLocation {
        val utcOffset = currentUtcOffsetHours()
        val tzLabel = currentTimezoneLabel(utcOffset)

        if (hasLocationPermission(context)) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm != null) {
                var bestLoc: Location? = getBestLastKnownLocation(lm)
                val isStale = bestLoc == null || (System.currentTimeMillis() - bestLoc.time) > 15 * 60_000L

                if (isStale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val fresh = requestFreshLocationApi30(context, lm)
                    if (fresh != null) {
                        bestLoc = fresh
                    }
                }

                if (bestLoc != null) {
                    val cityName = reverseGeocodeCity(context, bestLoc.latitude, bestLoc.longitude)
                        ?: formatCoordLabel(bestLoc.latitude, bestLoc.longitude)
                    return DetectedUserLocation(
                        cityName = cityName,
                        latitude = bestLoc.latitude,
                        longitude = bestLoc.longitude,
                        utcOffsetHours = utcOffset,
                        timezoneLabel = tzLabel,
                        isFromGps = true
                    )
                }
            }
        }

        return estimateFromTimezone(utcOffset, tzLabel)
    }

    @SuppressLint("MissingPermission")
    fun resolveBestLocation(context: Context): DetectedUserLocation {
        val utcOffset = currentUtcOffsetHours()
        val tzLabel = currentTimezoneLabel(utcOffset)

        if (hasLocationPermission(context)) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val bestLoc = lm?.let { getBestLastKnownLocation(it) }
            if (bestLoc != null) {
                val cityName = reverseGeocodeCity(context, bestLoc.latitude, bestLoc.longitude)
                    ?: formatCoordLabel(bestLoc.latitude, bestLoc.longitude)
                return DetectedUserLocation(
                    cityName = cityName,
                    latitude = bestLoc.latitude,
                    longitude = bestLoc.longitude,
                    utcOffsetHours = utcOffset,
                    timezoneLabel = tzLabel,
                    isFromGps = true
                )
            }
        }

        return estimateFromTimezone(utcOffset, tzLabel)
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || candidate.time > best.time) {
                best = candidate
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocationApi30(context: Context, lm: LocationManager): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = when {
            runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false) &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> LocationManager.FUSED_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            else -> return null
        }

        return withTimeoutOrNull(4_500L) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    lm.getCurrentLocation(provider, signal, context.mainExecutor) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeCity(context: Context, lat: Double, lon: Double): String? {
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull() ?: return@runCatching null
            addr.subAdminArea?.takeIf { it.isNotBlank() }
                ?.replace("Kota ", "", ignoreCase = true)
                ?.replace("Kabupaten ", "", ignoreCase = true)
                ?: addr.locality?.takeIf { it.isNotBlank() }
                ?: addr.adminArea?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun formatCoordLabel(lat: Double, lon: Double): String {
        return String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
    }

    fun estimateFromTimezone(
        utcOffset: Double = currentUtcOffsetHours(),
        tzLabel: String = currentTimezoneLabel(utcOffset)
    ): DetectedUserLocation {
        val tzId = TimeZone.getDefault().id
        val approxLon = (utcOffset * 15.0).coerceIn(-180.0, 180.0)
        val approxLat = when {
            tzId in INDONESIA_TZ_IDS -> -6.5
            tzId.startsWith("America/") -> 39.0
            tzId.startsWith("Europe/") -> 48.8
            tzId.startsWith("Australia/") -> -33.8
            tzId.startsWith("Asia/Tokyo") -> 35.68
            tzId.startsWith("Asia/Singapore") -> 1.35
            tzId.startsWith("Asia/Kuala_Lumpur") -> 3.14
            else -> 0.0
        }
        val label = if (detectDefaultLanguageFromRegion() == "id") {
            "Lokasi ($tzLabel)"
        } else {
            "Region ($tzLabel)"
        }
        return DetectedUserLocation(
            cityName = label,
            latitude = approxLat,
            longitude = approxLon,
            utcOffsetHours = utcOffset,
            timezoneLabel = tzLabel,
            isFromGps = false
        )
    }
}
