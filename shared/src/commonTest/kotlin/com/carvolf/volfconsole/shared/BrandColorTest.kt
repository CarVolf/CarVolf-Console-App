package com.carvolf.volfconsole.shared

import com.carvolf.volfconsole.shared.brand.BrandColor
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BrandColorTest {
    private val rgb = { argb: Int -> argb and 0xFFFFFF }

    /** Each channel within [tolerance] of [expected]. */
    private fun assertNear(expected: Int, actual: Int, tolerance: Int = 16) {
        val ok = listOf(16, 8, 0).all { s -> abs(((expected shr s) and 0xFF) - ((actual shr s) and 0xFF)) <= tolerance }
        assertTrue(ok, "expected about #${expected.toString(16)}, got #${rgb(actual).toString(16)}")
    }

    @Test fun parsesOnlySixDigitHex() {
        assertEquals(0xE11D48, BrandColor.parse("#E11D48"))
        assertEquals(0xE11D48, BrandColor.parse("#e11d48"))
        for (bad in listOf(null, "", "E11D48", "#E11D4", "#E11D488", "#FFF", "#GGGGGG", "red")) assertNull(BrandColor.parse(bad), "$bad")
        assertNull(BrandColor.shades(null, dark = false))
        assertNull(BrandColor.shades("nope", dark = true))
    }

    @Test fun carVolfBlueGivesRoughlyTheDefaultTokens() {
        val light = BrandColor.light(0x1C70D4)
        assertEquals(0x1C70D4, rgb(light.primary))
        assertNear(0x1862BC, light.primaryHover)
        assertNear(0x14529E, light.primaryActive)
        assertNear(0xE8F1FC, light.primarySubtle)
        assertEquals(0xFFFFFF, rgb(light.onPrimary))
        val dark = BrandColor.dark(0x1C70D4)
        assertNear(0x4C93EA, dark.primary)
        assertNear(0x6AA6EF, dark.primaryHover)
        assertNear(0x8BBAF3, dark.primaryActive)
        assertNear(0x14284A, dark.primarySubtle)
    }

    @Test fun keepsAMidToneBrandAsChosen() {
        assertEquals(0xE11D48, rgb(BrandColor.light(0xE11D48).primary))
        assertEquals(0xFFFFFF, rgb(BrandColor.light(0xE11D48).onPrimary))
    }

    @Test fun staysReadableForPaleAndDeepColours() {
        for (brand in listOf(0xFACC15, 0xFFFFFF, 0x22C55E, 0x0B1F3A, 0x000000, 0xE11D48, 0x1C70D4)) {
            val light = BrandColor.light(brand)
            assertTrue(BrandColor.contrast(rgb(light.primary), 0xFFFFFF) >= 3.0, "light primary for #${brand.toString(16)}")
            assertTrue(BrandColor.contrast(rgb(light.textLink), 0xFFFFFF) >= 4.5, "light link for #${brand.toString(16)}")
            assertTrue(BrandColor.contrast(rgb(light.primary), rgb(light.onPrimary)) >= 3.0, "light button text for #${brand.toString(16)}")
            val dark = BrandColor.dark(brand)
            assertTrue(BrandColor.contrast(rgb(dark.primary), 0x1E1F23) >= 3.0, "dark primary for #${brand.toString(16)}")
            assertTrue(BrandColor.contrast(rgb(dark.textLink), 0x1E1F23) >= 4.5, "dark link for #${brand.toString(16)}")
            assertTrue(BrandColor.contrast(rgb(dark.primary), rgb(dark.onPrimary)) >= 3.0, "dark button text for #${brand.toString(16)}")
        }
        // A pale yellow button gets dark text, not white.
        assertEquals(0x09090B, rgb(BrandColor.light(0xFACC15).onPrimary))
    }
}
