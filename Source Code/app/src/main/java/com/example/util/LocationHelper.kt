package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.TimeZone

data class DetectedUserLocation(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val utcOffsetHours: Double,
    val timezoneLabel: String,
    val isFromGps: Boolean
)

/**
 * Pure Android SDK location & region detector (zero Play Services dependency required).
 * Uses LocationManager + Geocoder when location permission is granted, with smart
 * device timezone estimation as an instant offline fallback.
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

    @SuppressLint("MissingPermission")
    fun resolveBestLocation(context: Context): DetectedUserLocation {
        val utcOffset = currentUtcOffsetHours()
        val tzLabel = currentTimezoneLabel(utcOffset)

        if (hasLocationPermission(context)) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm != null) {
                val providers = listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                )
                var bestLoc: Location? = null
                for (provider in providers) {
                    val candidate = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                    if (bestLoc == null || candidate.time > bestLoc.time) {
                        bestLoc = candidate
                    }
                }
                if (bestLoc != null) {
                    val cityName = reverseGeocodeCity(context, bestLoc.latitude, bestLoc.longitude)
                        ?: findNearestPresetCity(bestLoc.latitude, bestLoc.longitude)?.name
                        ?: tzCityNameFallback()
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

    private fun findNearestPresetCity(lat: Double, lon: Double): IndonesianCityCoord? {
        val nearest = PrayerTimesCalculator.PRESET_CITIES.minByOrNull { city ->
            val dLat = city.latitude - lat
            val dLon = city.longitude - lon
            dLat * dLat + dLon * dLon
        } ?: return null
        val dLat = nearest.latitude - lat
        val dLon = nearest.longitude - lon
        // Only snap to an Indonesian preset if within ~250 km (~2.3 deg)
        return if (dLat * dLat + dLon * dLon <= 5.5) nearest else null
    }

    private fun tzCityNameFallback(): String {
        val id = TimeZone.getDefault().id
        return id.substringAfterLast('/').replace('_', ' ').ifBlank { "Jakarta" }
    }

    fun estimateFromTimezone(
        utcOffset: Double = currentUtcOffsetHours(),
        tzLabel: String = currentTimezoneLabel(utcOffset)
    ): DetectedUserLocation {
        val tzId = TimeZone.getDefault().id
        val preset = when {
            tzId == "Asia/Makassar" || tzId == "Asia/Ujung_Pandang" ->
                PrayerTimesCalculator.PRESET_CITIES.first { it.name == "Makassar" }
            tzId == "Asia/Jayapura" ->
                PrayerTimesCalculator.PRESET_CITIES.first { it.name == "Jayapura" }
            tzId == "Asia/Jakarta" || tzId == "Asia/Pontianak" ->
                PrayerTimesCalculator.PRESET_CITIES.first { it.name == "Jakarta" }
            else -> null
        }
        if (preset != null) {
            return DetectedUserLocation(
                cityName = preset.name,
                latitude = preset.latitude,
                longitude = preset.longitude,
                utcOffsetHours = preset.utcOffsetHours,
                timezoneLabel = preset.timezoneLabel,
                isFromGps = false
            )
        }
        // International fallback using timezone longitude approximation
        val approxLon = (utcOffset * 15.0).coerceIn(-180.0, 180.0)
        val approxLat = when {
            tzId.startsWith("America/") -> 39.0
            tzId.startsWith("Europe/") -> 48.8
            tzId.startsWith("Australia/") -> -33.8
            tzId.startsWith("Asia/Tokyo") -> 35.68
            tzId.startsWith("Asia/Singapore") -> 1.35
            tzId.startsWith("Asia/Kuala_Lumpur") -> 3.14
            else -> 0.0
        }
        return DetectedUserLocation(
            cityName = tzCityNameFallback(),
            latitude = approxLat,
            longitude = approxLon,
            utcOffsetHours = utcOffset,
            timezoneLabel = tzLabel,
            isFromGps = false
        )
    }
}
