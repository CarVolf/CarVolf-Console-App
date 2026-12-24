package com.carvolf.volfconsole.android

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import com.carvolf.volfconsole.app.AppEnvironment
import com.carvolf.volfconsole.app.appModule
import com.carvolf.volfconsole.shared.api.ApiConfig
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class CarVolfApplication : Application() {
    private val activities = ActivityTracker()
    private var startedActivities = 0
    private var backgroundSince = 0L

    override fun onCreate() {
        super.onCreate()
        val config = ApiConfig(
            baseUrl = BuildConfig.API_BASE_URL,
            vercelBypass = BuildConfig.VERCEL_BYPASS,
            userAgent = "CarVolfMobile/${BuildConfig.VERSION_NAME} Android",
        )
        val session = KeystoreSessionStore(this)
        val prompter = BiometricPrompter(this, activities::get)
        val lock = AndroidBiometricLock(session, prompter)
        val trustedDevice = AndroidTrustedDevice(this, prompter)
        val theme = AndroidThemeSetting(this)
        registerActivityLifecycleCallbacks(LockOnReturn(session))
        startKoin {
            androidContext(this@CarVolfApplication)
            val environment = AppEnvironment(developerTools = BuildConfig.DEBUG, version = BuildConfig.VERSION_NAME)
            modules(appModule(config, session, environment, lock, trustedDevice, theme, AndroidFingerprintKey(this@CarVolfApplication, prompter)))
        }
    }

    /**
     * Tracks the activity in front for the fingerprint prompt, and locks a fingerprint-locked session again when the
     * app comes back after [RELOCK_AFTER_MS] in the background. A phone PIN screen during the prompt is a short trip
     * to the background, well under that.
     */
    private inner class LockOnReturn(private val session: KeystoreSessionStore) : ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = activities.set(activity)
        override fun onActivityResumed(activity: Activity) = activities.set(activity)
        override fun onActivityDestroyed(activity: Activity) = activities.clear(activity)

        override fun onActivityStarted(activity: Activity) {
            if (startedActivities++ == 0 && backgroundSince > 0 &&
                SystemClock.elapsedRealtime() - backgroundSince > RELOCK_AFTER_MS
            ) {
                session.lock()
            }
        }

        override fun onActivityStopped(activity: Activity) {
            if (--startedActivities == 0) backgroundSince = SystemClock.elapsedRealtime()
        }

        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    }

    private companion object {
        const val RELOCK_AFTER_MS = 5 * 60 * 1000L
    }
}
