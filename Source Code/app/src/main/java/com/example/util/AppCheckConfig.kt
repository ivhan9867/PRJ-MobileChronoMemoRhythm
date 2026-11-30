package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

enum class AppCheckStatus {
    NOT_CONFIGURED,
    DEBUG_WITH_TOKEN,
    DEBUG_GENERATED_TOKEN,
    RECAPTCHA,
    FAILED
}

object AppCheckDiagnostics {
    @Volatile
    var lastStatus: AppCheckStatus = AppCheckStatus.NOT_CONFIGURED
        internal set

    private val installed = AtomicBoolean(false)

    internal fun markInstalledIfNeeded(): Boolean = installed.compareAndSet(false, true)

    internal fun resetForTesting() {
        installed.set(false)
        lastStatus = AppCheckStatus.NOT_CONFIGURED
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Use commit() synchronously as required before provider initialization
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured from Intent extra.")
            }

            // Guard so Activity recreations (rotation / dark theme toggle) do not re-install provider factory
            if (AppCheckDiagnostics.markInstalledIfNeeded()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckDiagnostics.lastStatus = if (!debugToken.isNullOrEmpty()) {
                    AppCheckStatus.DEBUG_WITH_TOKEN
                } else {
                    AppCheckStatus.DEBUG_GENERATED_TOKEN
                }
                Log.d(TAG, "DebugAppCheckProviderFactory installed (${AppCheckDiagnostics.lastStatus}).")
            }
        } else {
            if (AppCheckDiagnostics.markInstalledIfNeeded()) {
                val resId = appContext.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", appContext.packageName)
                if (resId != 0) {
                    val siteKey = appContext.getString(resId)
                    if (siteKey.isNotBlank()) {
                        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        AppCheckDiagnostics.lastStatus = AppCheckStatus.RECAPTCHA
                        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                    } else {
                        AppCheckDiagnostics.lastStatus = AppCheckStatus.FAILED
                        Log.e(TAG, "recaptcha_site_key resource string is blank.")
                    }
                } else {
                    AppCheckDiagnostics.lastStatus = AppCheckStatus.FAILED
                    Log.e(TAG, "recaptcha_site_key string resource not found in package.")
                }
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.lastStatus = AppCheckStatus.FAILED
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
