package com.carvolf.volfconsole.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.carvolf.volfconsole.app.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Debug only: `adb shell am start -n com.carvolf.volfconsole.debug/com.carvolf.volfconsole.android.SplashActivity --es section Garages`
        // opens that console area in the demo, without signing in.
        val startSection = if (BuildConfig.DEBUG) intent.getStringExtra(EXTRA_SCREEN) else null
        setContent { App(startSection = startSection) }
    }

    companion object {
        const val EXTRA_SCREEN = "section"
    }
}
