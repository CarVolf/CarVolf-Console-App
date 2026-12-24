package com.carvolf.volfconsole.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import com.carvolf.volfconsole.shared.settings.ThemeSetting
import org.koin.android.ext.android.inject
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.carvolf.volfconsole.app.App

/**
 * The only activity, and the launcher entry. It starts in Theme.CarVolf.Starting so the system splash
 * (AndroidX SplashScreen, an empty background) hands straight to the animated one in Compose (app/splash/SplashScreen.kt).
 *
 * Don't add a separate splash activity: two launch activities show the splash twice (once for each window).
 */
class MainActivity : ComponentActivity() {
    private val theme: ThemeSetting by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        // No exit animation: the app's first frame is the same empty background, where its own splash scene begins.
        installSplashScreen().setOnExitAnimationListener { it.remove() }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Debug only: `adb shell am start -n com.carvolf.volfconsole.debug/com.carvolf.volfconsole.android.MainActivity --es section Garages`
        // opens that console area in the demo, without signing in.
        val startSection = if (BuildConfig.DEBUG) intent.getStringExtra(EXTRA_SCREEN) else null
        setContent {
            // The status and navigation bar icons follow the app's Light or Dark, not the phone's own setting.
            val dark = theme.choice.collectAsState().value.dark
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            App(startSection = startSection)
        }
    }

    companion object {
        const val EXTRA_SCREEN = "section"
    }
}
