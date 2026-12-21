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
import androidx.core.splashscreen.SplashScreenViewProvider
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import androidx.core.animation.doOnEnd
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.carvolf.volfconsole.app.App

/**
 * The only activity, and the launcher entry. It starts in Theme.CarVolf.Starting so the system splash
 * (AndroidX SplashScreen) shows once and hands straight to the first Compose frame.
 *
 * Don't add a separate splash activity: two launch activities show the splash twice (once for each window).
 */
class MainActivity : ComponentActivity() {
    private val theme: ThemeSetting by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setOnExitAnimationListener(::animateSplashOut)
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

    /**
     * The splash's exit: the logo grows a little and fades while the splash fades into the app. Works on every
     * Android version this app runs on (Android 12's animated splash icons don't exist below it). The system's
     * "Remove animations" setting scales the animator to zero, so the splash then just goes.
     */
    private fun animateSplashOut(splash: SplashScreenViewProvider) {
        val icon = splash.iconView
        val logo = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(icon, View.SCALE_X, 1f, SPLASH_LOGO_SCALE),
                ObjectAnimator.ofFloat(icon, View.SCALE_Y, 1f, SPLASH_LOGO_SCALE),
                ObjectAnimator.ofFloat(icon, View.ALPHA, 1f, 0f),
            )
        }
        AnimatorSet().apply {
            playTogether(logo, ObjectAnimator.ofFloat(splash.view, View.ALPHA, 1f, 0f))
            duration = SPLASH_EXIT_MS
            interpolator = FastOutSlowInInterpolator()
            doOnEnd { splash.remove() }
            start()
        }
    }

    companion object {
        const val EXTRA_SCREEN = "section"
        private const val SPLASH_EXIT_MS = 400L
        private const val SPLASH_LOGO_SCALE = 1.15f
    }
}
