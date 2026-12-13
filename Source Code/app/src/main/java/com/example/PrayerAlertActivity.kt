package com.example

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.example.alarm.ReminderScheduler
import com.example.data.CMRRepository
import com.example.ui.components.PrayerTimeAlertOverlay
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.CMRTheme

/**
 * Dedicated full-screen activity launched by Android's Full-Screen Alarm Intent when prayer time arrives,
 * displaying the animated 5-time Prayer Alert even when the user is outside Capydence or on the lock screen.
 */
class PrayerAlertActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        enableEdgeToEdge()

        val prayerName = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_NAME) ?: "Dzuhur"
        val prayerTime = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_TIME) ?: "12:00"
        val prayerCity = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_CITY) ?: ""
        val savedState = CMRRepository(this).loadState()

        setContent {
            CMRTheme(darkTheme = savedState.darkTheme) {
                CompositionLocalProvider(LocalAppLanguage provides savedState.language) {
                    PrayerTimeAlertOverlay(
                        prayerName = prayerName,
                        timeHHmm = prayerTime,
                        cityName = prayerCity,
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }
}
