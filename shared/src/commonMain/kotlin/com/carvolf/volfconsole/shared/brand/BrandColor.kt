package com.carvolf.volfconsole.shared.brand

import kotlin.math.pow

/**
 * The primary-colour family the app draws with a garage's brand colour (GET /api/v1/me → garage.brandColor), in
 * place of CarVolf blue. Only these replace the defaults: status, chart and surface colours stay the same.
 * Values are ARGB ints (0xFFRRGGBB), so this stays free of Compose and can be tested in `shared`.
 */
data class PrimaryShades(
    val primary: Int,
    val primaryHover: Int,
    val primaryActive: Int,
    val primarySubtle: Int,
    val onPrimary: Int,
    val focusRing: Int,
    val textLink: Int,
)

/**
 * Builds light and dark [PrimaryShades] from one "#RRGGBB" the same way the CarVolf blue's shades relate to it
 * (#1C70D4 gives roughly the default tokens), then nudges them until they stay readable:
 * - the primary (selected tab, icons, outlines) keeps 3:1 against the card surface, a link keeps 4.5:1;
 * - text on a filled primary button is white or near-black, whichever reads better.
 * So a pale yellow is darkened a little in light mode and a deep navy lightened in dark mode; mid tones are kept.
 */
object BrandColor {
    private val PATTERN = Regex("^#[0-9A-Fa-f]{6}$")

    private const val WHITE = 0xFFFFFF
    private const val BLACK = 0x000000
    private const val INK = 0x09090B // textPrimary (light)
    private const val LIGHT_SURFACE = 0xFFFFFF // surface (light)
    private const val DARK_SURFACE = 0x1E1F23 // surface (dark)
    private const val DARK_BACKGROUND = 0x131416 // background (dark)

    /** The colour as 0xRRGGBB, or null when [hex] is missing or not "#RRGGBB". */
    fun parse(hex: String?): Int? = hex?.trim()?.takeIf { PATTERN.matches(it) }?.substring(1)?.toInt(16)

    /** Shades for [hex] in light or dark mode, or null to keep the default blue. */
    fun shades(hex: String?, dark: Boolean): PrimaryShades? = parse(hex)?.let { if (dark) dark(it) else light(it) }

    fun light(rgb: Int): PrimaryShades {
        val primary = readable(rgb, LIGHT_SURFACE, 3.0, toward = BLACK)
        val hover = mix(primary, BLACK, 0.12)
        return PrimaryShades(
            primary = argb(primary),
            primaryHover = argb(hover),
            primaryActive = argb(mix(primary, BLACK, 0.25)),
            primarySubtle = argb(mix(rgb, WHITE, 0.9)),
            onPrimary = argb(onColor(primary, dark = INK)),
            focusRing = argb(primary),
            textLink = argb(readable(hover, LIGHT_SURFACE, 4.5, toward = BLACK)),
        )
    }

    fun dark(rgb: Int): PrimaryShades {
        val primary = readable(mix(rgb, WHITE, 0.2), DARK_SURFACE, 3.0, toward = WHITE)
        val hover = mix(primary, WHITE, 0.17)
        val active = mix(primary, WHITE, 0.35)
        return PrimaryShades(
            primary = argb(primary),
            primaryHover = argb(hover),
            primaryActive = argb(active),
            primarySubtle = argb(mix(rgb, DARK_BACKGROUND, 0.75)),
            onPrimary = argb(onColor(primary, dark = mix(rgb, BLACK, 0.85))),
            focusRing = argb(hover),
            textLink = argb(readable(active, DARK_SURFACE, 4.5, toward = WHITE)),
        )
    }

    /** WCAG contrast ratio between two 0xRRGGBB colours, 1 to 21. */
    fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = luminance(a).let { la -> luminance(b).let { lb -> if (la > lb) la to lb else lb to la } }
        return (hi + 0.05) / (lo + 0.05)
    }

    /** [rgb] moved toward [toward] in small steps until it has [min] contrast against [against]. */
    private fun readable(rgb: Int, against: Int, min: Double, toward: Int): Int {
        var step = 0
        var c = rgb
        while (contrast(c, against) < min && step < 20) c = mix(rgb, toward, ++step * 0.05)
        return c
    }

    /** White on [fill] unless [dark] reads better. */
    private fun onColor(fill: Int, dark: Int): Int = if (contrast(fill, WHITE) >= contrast(fill, dark)) WHITE else dark

    /** [a] blended toward [b] by [t] (0 = a, 1 = b), per sRGB channel. */
    internal fun mix(a: Int, b: Int, t: Double): Int {
        fun ch(c: Int, shift: Int) = (c shr shift) and 0xFF
        fun blend(shift: Int) = (ch(a, shift) + (ch(b, shift) - ch(a, shift)) * t).let { kotlin.math.round(it).toInt().coerceIn(0, 255) }
        return (blend(16) shl 16) or (blend(8) shl 8) or blend(0)
    }

    private fun luminance(rgb: Int): Double {
        fun lin(shift: Int): Double {
            val c = ((rgb shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(16) + 0.7152 * lin(8) + 0.0722 * lin(0)
    }

    private fun argb(rgb: Int): Int = rgb or (0xFF shl 24)
}
