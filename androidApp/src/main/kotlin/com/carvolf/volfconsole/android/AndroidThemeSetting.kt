package com.carvolf.volfconsole.android

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.carvolf.volfconsole.shared.settings.ThemeChoice
import com.carvolf.volfconsole.shared.settings.ThemeSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Light or Dark, saved in the app's own preferences (not a secret, so not in the Keystore session store). On Android 12+
 * it is also handed to the system as the app's own night mode, so the next launch's splash matches it; older Android
 * draws the splash before app code runs and keeps the light default.
 */
class AndroidThemeSetting(context: Context) : ThemeSetting {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val uiMode = context.getSystemService(UiModeManager::class.java)
    private val state = MutableStateFlow(ThemeChoice.fromStored(prefs.getString(KEY, null)))
    override val choice: StateFlow<ThemeChoice> = state

    init {
        tellSystem(state.value)
    }

    override fun set(choice: ThemeChoice) {
        prefs.edit().putString(KEY, choice.name).apply()
        state.value = choice
        tellSystem(choice)
    }

    private fun tellSystem(choice: ThemeChoice) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            uiMode?.setApplicationNightMode(if (choice.dark) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO)
        }
    }

    private companion object {
        const val PREFS = "carvolf_app_settings"
        const val KEY = "theme"
    }
}
