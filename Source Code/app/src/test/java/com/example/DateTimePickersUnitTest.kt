package com.example

import com.example.ui.components.dateKeyToLocalDate
import com.example.ui.components.dateKeyToUtcMillis
import com.example.ui.components.formatTimeHHmm
import com.example.ui.components.parseTimeHHmmOrDefault
import com.example.ui.components.utcMillisToDateKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class DateTimePickersUnitTest {

    @Test
    fun dateKeyUtcRoundTrip_preservesExactDateAcrossTimezones() {
        val originalTz = TimeZone.getDefault()
        try {
            val testDates = listOf("2026-01-01", "2026-02-28", "2024-02-29", "2026-11-13", "2026-12-31")
            for (zoneId in listOf("Asia/Jakarta", "Asia/Makassar", "Asia/Jayapura", "America/Los_Angeles", "UTC")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zoneId))
                for (dateKey in testDates) {
                    val utcMillis = dateKeyToUtcMillis(dateKey)
                    assertEquals("Mismatch in timezone $zoneId for $dateKey", dateKey, utcMillisToDateKey(utcMillis))
                }
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun parseTimeAndFormat_handlesValidAndFallbackValues() {
        assertEquals(0 to 5, parseTimeHHmmOrDefault("00:05"))
        assertEquals(23 to 59, parseTimeHHmmOrDefault("23:59"))
        assertEquals(9 to 0, parseTimeHHmmOrDefault("invalid", defaultHour = 9, defaultMinute = 0))
        assertEquals(16 to 30, parseTimeHHmmOrDefault("25:99", defaultHour = 16, defaultMinute = 30))

        assertEquals("07:05", formatTimeHHmm(7, 5))
        assertEquals("22:00", formatTimeHHmm(22, 0))
    }

    @Test
    fun dateKeyToLocalDate_parsesValidDateAndRejectsInvalid() {
        assertNotNull(dateKeyToLocalDate("2026-11-13"))
        assertNull(dateKeyToLocalDate("bukan-tanggal"))
    }
}
