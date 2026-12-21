package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.settings.InMemoryThemeSetting
import com.carvolf.volfconsole.shared.settings.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThemeSettingTest {
    @Test
    fun lightIsTheDefault() {
        assertEquals(ThemeChoice.Light, ThemeChoice.Default)
        assertFalse(ThemeChoice.Default.dark)
        assertEquals(ThemeChoice.Light, InMemoryThemeSetting().choice.value)
    }

    @Test
    fun aSavedChoiceComesBackAndAnythingElseIsLight() {
        assertEquals(ThemeChoice.Dark, ThemeChoice.fromStored("Dark"))
        assertEquals(ThemeChoice.Light, ThemeChoice.fromStored("Light"))
        assertEquals(ThemeChoice.Light, ThemeChoice.fromStored(null))
        assertEquals(ThemeChoice.Light, ThemeChoice.fromStored("System"))
        assertEquals(ThemeChoice.Light, ThemeChoice.fromStored("dark"))
    }

    @Test
    fun settingTheChoiceUpdatesIt() {
        val setting = InMemoryThemeSetting()
        setting.set(ThemeChoice.Dark)
        assertTrue(setting.choice.value.dark)
        setting.set(ThemeChoice.Light)
        assertEquals(ThemeChoice.Light, setting.choice.value)
    }
}
