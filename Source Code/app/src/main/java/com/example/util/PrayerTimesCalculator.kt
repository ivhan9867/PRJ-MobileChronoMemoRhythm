package com.example.util

import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.*

@Immutable
data class IndonesianCityCoord(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val utcOffsetHours: Double,
    val timezoneLabel: String
)

@Immutable
data class PrayerSlot(
    val name: String,
    val timeHHmm: String,
    val minutesOfDay: Int
)

@Immutable
data class DailyPrayerSchedule(
    val cityName: String,
    val timezoneLabel: String,
    val subuh: PrayerSlot,
    val dzuhur: PrayerSlot,
    val ashar: PrayerSlot,
    val maghrib: PrayerSlot,
    val isya: PrayerSlot
) {
    val allSlots: List<PrayerSlot>
        get() = listOf(subuh, dzuhur, ashar, maghrib, isya)

    fun toPromptSummary(): String {
        return "Jadwal Sholat $cityName ($timezoneLabel): " +
            "Subuh ${subuh.timeHHmm}, Dzuhur ${dzuhur.timeHHmm}, " +
            "Ashar ${ashar.timeHHmm}, Maghrib ${maghrib.timeHHmm}, Isya ${isya.timeHHmm}"
    }
}

@Immutable
data class NextPrayerInfo(
    val name: String,
    val timeHHmm: String,
    val minutesRemaining: Int,
    val isTomorrow: Boolean = false
) {
    val countdownLabel: String
        get() {
            val h = minutesRemaining / 60
            val m = minutesRemaining % 60
            return when {
                minutesRemaining <= 1 -> "Sebentar lagi"
                h > 0 && m > 0 -> "${h}j ${m}m lagi"
                h > 0 -> "${h} jam lagi"
                else -> "${m} mnt lagi"
            }
        }
}

/**
 * Pure-Kotlin offline Indonesian prayer times calculator following Kemenag RI parameters
 * (Subuh 20°, Isya 18°, Ashar Syafi'i factor 1, +2 min ihtiyat).
 */
object PrayerTimesCalculator {

    val PRESET_CITIES: List<IndonesianCityCoord> = listOf(
        IndonesianCityCoord("Jakarta", -6.2088, 106.8456, 7.0, "WIB"),
        IndonesianCityCoord("Bandung", -6.9175, 107.6191, 7.0, "WIB"),
        IndonesianCityCoord("Yogyakarta", -7.7956, 110.3695, 7.0, "WIB"),
        IndonesianCityCoord("Surabaya", -7.2575, 112.7521, 7.0, "WIB"),
        IndonesianCityCoord("Semarang", -6.9667, 110.4167, 7.0, "WIB"),
        IndonesianCityCoord("Malang", -7.9666, 112.6326, 7.0, "WIB"),
        IndonesianCityCoord("Medan", 3.5952, 98.6722, 7.0, "WIB"),
        IndonesianCityCoord("Palembang", -2.9761, 104.7754, 7.0, "WIB"),
        IndonesianCityCoord("Makassar", -5.1477, 119.4327, 8.0, "WITA"),
        IndonesianCityCoord("Denpasar", -8.6705, 115.2126, 8.0, "WITA"),
        IndonesianCityCoord("Balikpapan", -1.2379, 116.8529, 8.0, "WITA"),
        IndonesianCityCoord("Jayapura", -2.5916, 140.6690, 9.0, "WIT")
    )

    fun resolveCity(cityName: String, fallbackTimezone: String = "WIB"): IndonesianCityCoord {
        PRESET_CITIES.find { it.name.equals(cityName.trim(), ignoreCase = true) }?.let { return it }
        return when (fallbackTimezone.uppercase(Locale.US)) {
            "WITA" -> PRESET_CITIES.first { it.name == "Makassar" }
            "WIT" -> PRESET_CITIES.first { it.name == "Jayapura" }
            else -> PRESET_CITIES.first()
        }
    }

    fun calculate(
        cityName: String,
        date: Date = Date(),
        fallbackTimezone: String = "WIB"
    ): DailyPrayerSchedule {
        val city = resolveCity(cityName, fallbackTimezone)
        return calculateForCoordinates(
            cityName = city.name,
            latitude = city.latitude,
            longitude = city.longitude,
            utcOffsetHours = city.utcOffsetHours,
            timezoneLabel = city.timezoneLabel,
            date = date
        )
    }

    fun calculateForState(
        state: com.example.model.CMRState,
        date: Date = Date()
    ): DailyPrayerSchedule {
        val lat = state.prayerLatitude
        val lon = state.prayerLongitude
        if (lat != null && lon != null) {
            val utc = state.prayerUtcOffset ?: LocationHelper.currentUtcOffsetHours()
            val tzLabel = LocationHelper.currentTimezoneLabel(utc)
            return calculateForCoordinates(
                cityName = state.prayerCity.ifBlank { tzLabel },
                latitude = lat,
                longitude = lon,
                utcOffsetHours = utc,
                timezoneLabel = tzLabel,
                date = date
            )
        }
        val est = LocationHelper.estimateFromTimezone()
        return calculateForCoordinates(
            cityName = state.prayerCity.ifBlank { est.cityName },
            latitude = est.latitude,
            longitude = est.longitude,
            utcOffsetHours = est.utcOffsetHours,
            timezoneLabel = est.timezoneLabel,
            date = date
        )
    }

    fun calculateForCoordinates(
        cityName: String,
        latitude: Double,
        longitude: Double,
        utcOffsetHours: Double,
        timezoneLabel: String,
        date: Date = Date()
    ): DailyPrayerSchedule {
        val cal = Calendar.getInstance().apply { time = date }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinD(g) + 0.020 * sinD(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = atan2D(cosD(e) * sinD(l), cosD(l)) / 15.0
        val decl = asinD(sinD(e) * sinD(l))
        val eqT = q / 15.0 - fixHour(ra)

        val midDay = fixHour(12.0 - eqT) + utcOffsetHours - longitude / 15.0

        val subuhHours = midDay - hourAngleForDepression(20.0, latitude, decl)
        val dzuhurHours = midDay
        val asrAltitude = atanD(1.0 / (1.0 + tanD(abs(latitude - decl))))
        val asharHours = midDay + hourAngleForAltitude(asrAltitude, latitude, decl)
        val maghribHours = midDay + hourAngleForDepression(0.833, latitude, decl)
        val isyaHours = midDay + hourAngleForDepression(18.0, latitude, decl)

        // Apply Kemenag RI ihtiyat safety margins (+2m, Dzuhur +3m)
        return DailyPrayerSchedule(
            cityName = cityName,
            timezoneLabel = timezoneLabel,
            subuh = toSlot("Subuh", subuhHours, ihtiyatMinutes = 2),
            dzuhur = toSlot("Dzuhur", dzuhurHours, ihtiyatMinutes = 3),
            ashar = toSlot("Ashar", asharHours, ihtiyatMinutes = 2),
            maghrib = toSlot("Maghrib", maghribHours, ihtiyatMinutes = 2),
            isya = toSlot("Isya", isyaHours, ihtiyatMinutes = 2)
        )
    }

    fun getNextPrayer(schedule: DailyPrayerSchedule, now: Date = Date()): NextPrayerInfo {
        val cal = Calendar.getInstance().apply { time = now }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val upcomingToday = schedule.allSlots.firstOrNull { it.minutesOfDay > nowMinutes }
        return if (upcomingToday != null) {
            NextPrayerInfo(
                name = upcomingToday.name,
                timeHHmm = upcomingToday.timeHHmm,
                minutesRemaining = (upcomingToday.minutesOfDay - nowMinutes).coerceAtLeast(1),
                isTomorrow = false
            )
        } else {
            val minsUntilTomorrowSubuh = (24 * 60 - nowMinutes) + schedule.subuh.minutesOfDay
            NextPrayerInfo(
                name = schedule.subuh.name,
                timeHHmm = schedule.subuh.timeHHmm,
                minutesRemaining = minsUntilTomorrowSubuh.coerceAtLeast(1),
                isTomorrow = true
            )
        }
    }

    private fun toSlot(name: String, rawHours: Double, ihtiyatMinutes: Int): PrayerSlot {
        val normalizedHours = fixHour(rawHours)
        val totalMinutes = (round(normalizedHours * 60.0).toInt() + ihtiyatMinutes).mod(24 * 60)
        val hh = totalMinutes / 60
        val mm = totalMinutes % 60
        return PrayerSlot(
            name = name,
            timeHHmm = String.format(Locale.US, "%02d:%02d", hh, mm),
            minutesOfDay = totalMinutes
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hourAngleForDepression(depressionDeg: Double, latDeg: Double, declDeg: Double): Double {
        val cosVal = (-sinD(depressionDeg) - sinD(latDeg) * sinD(declDeg)) /
            (cosD(latDeg) * cosD(declDeg))
        return acosD(cosVal.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun hourAngleForAltitude(altitudeDeg: Double, latDeg: Double, declDeg: Double): Double {
        val cosVal = (sinD(altitudeDeg) - sinD(latDeg) * sinD(declDeg)) /
            (cosD(latDeg) * cosD(declDeg))
        return acosD(cosVal.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun sinD(d: Double): Double = sin(Math.toRadians(d))
    private fun cosD(d: Double): Double = cos(Math.toRadians(d))
    private fun tanD(d: Double): Double = tan(Math.toRadians(d))
    private fun asinD(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun acosD(x: Double): Double = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun atanD(x: Double): Double = Math.toDegrees(atan(x))
    private fun atan2D(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))

    private fun fixAngle(a: Double): Double {
        val r = a - 360.0 * floor(a / 360.0)
        return if (r < 0.0) r + 360.0 else r
    }

    private fun fixHour(h: Double): Double {
        val r = h - 24.0 * floor(h / 24.0)
        return if (r < 0.0) r + 24.0 else r
    }
}
