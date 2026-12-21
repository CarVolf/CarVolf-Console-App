package com.carvolf.volfconsole.shared.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The app's look, chosen in Account → Appearance. Light unless the person picks Dark; the phone's own setting is not followed. */
enum class ThemeChoice(val label: String, val dark: Boolean) {
    Light("Light", dark = false),
    Dark("Dark", dark = true),
    ;

    companion object {
        val Default = Light

        /** The saved value ([name]) back as a choice; nothing saved, or a value this build doesn't know, is [Default]. */
        fun fromStored(value: String?): ThemeChoice = entries.firstOrNull { it.name == value } ?: Default
    }
}

/** Where the choice is kept: on the phone, across sign-outs (it isn't tied to an account). Platform code saves it. */
interface ThemeSetting {
    val choice: StateFlow<ThemeChoice>
    fun set(choice: ThemeChoice)
}

/** Kept in memory only: iOS until it saves one, previews and tests. */
class InMemoryThemeSetting(initial: ThemeChoice = ThemeChoice.Default) : ThemeSetting {
    private val state = MutableStateFlow(initial)
    override val choice: StateFlow<ThemeChoice> = state
    override fun set(choice: ThemeChoice) {
        state.value = choice
    }
}
