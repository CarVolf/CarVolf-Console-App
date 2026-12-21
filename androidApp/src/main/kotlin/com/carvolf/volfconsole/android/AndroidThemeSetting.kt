package com.carvolf.volfconsole.android

import android.content.Context
import com.carvolf.volfconsole.shared.settings.ThemeChoice
import com.carvolf.volfconsole.shared.settings.ThemeSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Light or Dark, saved in the app's own preferences. Not a secret, so not in the Keystore session store. */
class AndroidThemeSetting(context: Context) : ThemeSetting {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(ThemeChoice.fromStored(prefs.getString(KEY, null)))
    override val choice: StateFlow<ThemeChoice> = state

    override fun set(choice: ThemeChoice) {
        prefs.edit().putString(KEY, choice.name).apply()
        state.value = choice
    }

    private companion object {
        const val PREFS = "carvolf_app_settings"
        const val KEY = "theme"
    }
}
