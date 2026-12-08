package com.carvolf.volfconsole.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityOptionsCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Launcher entry: holds the branded system splash (Theme.CarVolf.Starting) for SPLASH_DURATION_MS on a
 * fresh launch, then hands off to [MainActivity] with a cross-fade and finishes, so Back never returns here.
 */
class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            var isReady = false
            splashScreen.setKeepOnScreenCondition { !isReady }
            lifecycleScope.launch {
                delay(SPLASH_DURATION_MS.milliseconds)
                isReady = true
                openMain()
            }
        } else {
            // Recreated (e.g. rotated) mid-splash: the delay was cancelled with the old instance, so go on now.
            openMain()
        }
    }

    private fun openMain() {
        val fade = ActivityOptionsCompat.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
        val main = Intent(this, MainActivity::class.java)
        // Debug only: pass on the demo screen to open (see MainActivity).
        if (BuildConfig.DEBUG) intent.getStringExtra(MainActivity.EXTRA_SCREEN)?.let { main.putExtra(MainActivity.EXTRA_SCREEN, it) }
        startActivity(main, fade.toBundle())
        finish()
    }

    private companion object {
        const val SPLASH_DURATION_MS = 1_200L
    }
}
