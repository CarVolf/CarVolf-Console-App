package com.carvolf.volfconsole.app.ghostm.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * Semantic colours, copied from the web's single source of truth:
 * BMS-CarVolf packages/design-tokens/colors.css (Ghost-UI palette, light and [data-theme="dark"]).
 * Change a value there first, then here, so the web and the app never drift.
 *
 * Screens and components read these through GmTheme.colors; nothing outside this file writes a hex value
 * (the logo vector and the Android splash resources are the only other places colours appear).
 */
@Immutable
data class GmColors(
    // Brand: blue marks one thing per screen, the primary action, the current selection and links.
    val primary: Color,
    val primaryHover: Color,
    val primaryActive: Color,
    val primarySubtle: Color,
    val onPrimary: Color,

    // Brand red, from the logo's flag. Chart series 4 and brand moments only: never errors (use `error`).
    val brandSecondary: Color,
    val brandSecondaryHover: Color,
    val brandSecondaryActive: Color,
    val brandSecondarySubtle: Color,

    // Surfaces
    val background: Color, // the page behind cards
    val muted: Color, // tab tracks, secondary buttons, skeletons, inner blocks
    val surface: Color, // cards, fields, bars
    val surfaceElevated: Color, // menus, dialogs, sheets
    val scrim: Color,

    // Lines
    val border: Color, // card and list hairlines
    val borderStrong: Color, // field and outline-button strokes
    val divider: Color,
    val focusRing: Color,

    // Text
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textPlaceholder: Color,
    val textLink: Color,

    // Status: tone (dots, borders), subtle (badge fills, banners), text (readable on subtle and surface)
    val success: Color, val successSubtle: Color, val successText: Color,
    val warning: Color, val warningSubtle: Color, val warningText: Color,
    val error: Color, val errorSubtle: Color, val errorText: Color, val onError: Color,
    val info: Color, val infoSubtle: Color, val infoText: Color,
    val pending: Color, val pendingSubtle: Color, val pendingText: Color,
    val neutral: Color, val neutralSubtle: Color, val neutralText: Color,

    // Disabled
    val disabledBackground: Color,
    val disabledText: Color,

    // Indian number plates stay white with black text in both themes.
    val plateBackground: Color,
    val plateText: Color,
    val plateBorder: Color,

    // Charts, in series order: blue, green, amber, brand red, grey. `chartMuted` = earlier periods beside the current one.
    val chart1: Color,
    val chart2: Color,
    val chart3: Color,
    val chart4: Color,
    val chart5: Color,
    val chartMuted: Color,

    // Side menu (GmAppBar, GmNavDrawer): matte black in both themes, carrying the white wordmark, as the web's
    // sidebar (globals.css `--sidebar-*`). The current item is the brand blue in both themes.
    val sidebar: Color,
    val sidebarHover: Color,
    val sidebarText: Color, // item labels
    val sidebarTextStrong: Color, // garage name, hovered/pressed labels
    val sidebarLabel: Color, // group headings
    val sidebarIcon: Color,
    val sidebarDivider: Color,
    val sidebarActive: Color,
    val onSidebarActive: Color,

    val isDark: Boolean,
)

val LightColors = GmColors(
    primary = Color(0xFF1C70D4), primaryHover = Color(0xFF1862BC), primaryActive = Color(0xFF14529E),
    primarySubtle = Color(0xFFE8F1FC), onPrimary = Color(0xFFFFFFFF),
    brandSecondary = Color(0xFFFF1619), brandSecondaryHover = Color(0xFFE00F12), brandSecondaryActive = Color(0xFFBF0C0F),
    brandSecondarySubtle = Color(0xFFFFE9E9),
    background = Color(0xFFF6F8F9), muted = Color(0xFFEEF1F4), surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF), scrim = Color(0x1A000000),
    border = Color(0xFFECEDF0), borderStrong = Color(0xFFE0E2E7), divider = Color(0xFFF0F1F4), focusRing = Color(0xFF1C70D4),
    textPrimary = Color(0xFF09090B), textSecondary = Color(0xFF363636), textMuted = Color(0xFF71717A),
    textPlaceholder = Color(0xFF8D9EB2), textLink = Color(0xFF1862BC),
    success = Color(0xFF00A965), successSubtle = Color(0xFFE3F6EE), successText = Color(0xFF007A49),
    warning = Color(0xFFFFCC00), warningSubtle = Color(0xFFFFF8E8), warningText = Color(0xFF8C5C1B),
    error = Color(0xFFD34440), errorSubtle = Color(0xFFFBEAE9), errorText = Color(0xFFB02E2A), onError = Color(0xFFFFFFFF),
    info = Color(0xFF1C70D4), infoSubtle = Color(0xFFE8F1FC), infoText = Color(0xFF1862BC),
    pending = Color(0xFFD1A04A), pendingSubtle = Color(0xFFFFF8E8), pendingText = Color(0xFF8C5C1B),
    neutral = Color(0xFF808089), neutralSubtle = Color(0xFFF4F4F6), neutralText = Color(0xFF52525B),
    disabledBackground = Color(0xFFEBEBF0), disabledText = Color(0xFFA1A1AA),
    plateBackground = Color(0xFFFFFFFF), plateText = Color(0xFF09090B), plateBorder = Color(0xFF09090B),
    chart1 = Color(0xFF1C70D4), chart2 = Color(0xFF00A965), chart3 = Color(0xFFD1A04A), chart4 = Color(0xFFFF1619),
    chart5 = Color(0xFF808089), chartMuted = GmPalette.blue200,
    sidebar = Color(0xFF363636), sidebarHover = Color(0xFF424242),
    sidebarText = Color(0xFFC3CBD6), sidebarTextStrong = Color(0xFFF6F8F9), sidebarLabel = Color(0xFFA6B3C2),
    sidebarIcon = Color(0xFF8D9EB2), sidebarDivider = Color(0x408D9EB2), sidebarActive = GmPalette.blue500, onSidebarActive = Color(0xFFFFFFFF),
    isDark = false,
)

val DarkColors = GmColors(
    primary = Color(0xFF4C93EA), primaryHover = Color(0xFF6AA6EF), primaryActive = Color(0xFF8BBAF3),
    primarySubtle = Color(0xFF14284A), onPrimary = Color(0xFF0A1526),
    // No dark value for the pressed state on the web: it keeps the light one.
    brandSecondary = Color(0xFFFF4A4D), brandSecondaryHover = Color(0xFFFF6366), brandSecondaryActive = Color(0xFFBF0C0F),
    brandSecondarySubtle = Color(0xFF3A1517),
    background = Color(0xFF131416), muted = Color(0xFF1A1B1E), surface = Color(0xFF1E1F23),
    surfaceElevated = Color(0xFF26272C), scrim = Color(0x66000000),
    border = Color(0xFF28292F), borderStrong = Color(0xFF34353C), divider = Color(0xFF222328), focusRing = Color(0xFF6AA6EF),
    textPrimary = Color(0xFFF4F4F5), textSecondary = Color(0xFFD4D4D8), textMuted = Color(0xFFA1A1AA),
    textPlaceholder = Color(0xFF71717A), textLink = Color(0xFF8BBAF3),
    success = Color(0xFF2CC98A), successSubtle = Color(0xFF0F2F23), successText = Color(0xFF5ADBA6),
    warning = Color(0xFFFFD633), warningSubtle = Color(0xFF33290D), warningText = Color(0xFFF5CB73),
    error = Color(0xFFF0706C), errorSubtle = Color(0xFF3A1816), errorText = Color(0xFFFF9E9A), onError = Color(0xFF1F0908),
    info = Color(0xFF4C93EA), infoSubtle = Color(0xFF14284A), infoText = Color(0xFF8BBAF3),
    pending = Color(0xFFE0B466), pendingSubtle = Color(0xFF33290D), pendingText = Color(0xFFF5CB73),
    neutral = Color(0xFFA1A1AA), neutralSubtle = Color(0xFF27272A), neutralText = Color(0xFFD4D4D8),
    disabledBackground = Color(0xFF26272C), disabledText = Color(0xFF5B5C63),
    plateBackground = Color(0xFFFFFFFF), plateText = Color(0xFF09090B), plateBorder = Color(0xFF09090B),
    chart1 = Color(0xFF4C93EA), chart2 = Color(0xFF2CC98A), chart3 = Color(0xFFE0B466), chart4 = Color(0xFFFF4A4D),
    chart5 = Color(0xFFA1A1AA), chartMuted = GmPalette.blue800,
    sidebar = Color(0xFF1A1A1A), sidebarHover = Color(0xFF2A2A2A),
    sidebarText = Color(0xFFC3CBD6), sidebarTextStrong = Color(0xFFF6F8F9), sidebarLabel = Color(0xFFA6B3C2),
    sidebarIcon = Color(0xFF8D9EB2), sidebarDivider = Color(0x408D9EB2), sidebarActive = GmPalette.blue500, onSidebarActive = Color(0xFFFFFFFF),
    isDark = true,
)

/**
 * The raw blue and gray scales (the same in both themes). Screens use the semantic [GmColors] above;
 * reach for a scale step only where no semantic colour fits, such as a chart or an illustration.
 */
object GmPalette {
    val blue50 = Color(0xFFF2F7FF)
    val blue100 = Color(0xFFE8F1FC)
    val blue200 = Color(0xFFCBDEFF)
    val blue300 = Color(0xFF9EC2F2)
    val blue400 = Color(0xFF5C9AE4)
    val blue500 = Color(0xFF1C70D4)
    val blue600 = Color(0xFF1862BC)
    val blue700 = Color(0xFF14529E)
    val blue800 = Color(0xFF2C5391)
    val blue900 = Color(0xFF0F2F5C)

    val gray0 = Color(0xFFFFFFFF)
    val gray50 = Color(0xFFF6F8F9)
    val gray100 = Color(0xFFEBEBF0)
    val gray200 = Color(0xFFE4E4E7)
    val gray300 = Color(0xFFE6E6E6)
    val gray400 = Color(0xFF8D9EB2)
    val gray500 = Color(0xFF808089)
    val gray600 = Color(0xFF71717A)
    val gray700 = Color(0xFF363636)
    val gray800 = Color(0xFF27272A)
    val gray850 = Color(0xFF202020)
    val gray900 = Color(0xFF09090B)

    val blues = listOf(blue50, blue100, blue200, blue300, blue400, blue500, blue600, blue700, blue800, blue900)
    val grays = listOf(gray0, gray50, gray100, gray200, gray300, gray400, gray500, gray600, gray700, gray800, gray850, gray900)
}

internal val LocalGmColors = staticCompositionLocalOf { LightColors }

/** Status tones, the same six the web uses (src/components/carvolf/status-badge.tsx). */
enum class Tone { Neutral, Info, Pending, Warning, Success, Error }

data class ToneColors(val color: Color, val subtle: Color, val text: Color)

fun GmColors.tone(tone: Tone): ToneColors = when (tone) {
    Tone.Neutral -> ToneColors(neutral, neutralSubtle, neutralText)
    Tone.Info -> ToneColors(info, infoSubtle, infoText)
    Tone.Pending -> ToneColors(pending, pendingSubtle, pendingText)
    Tone.Warning -> ToneColors(warning, warningSubtle, warningText)
    Tone.Success -> ToneColors(success, successSubtle, successText)
    Tone.Error -> ToneColors(error, errorSubtle, errorText)
}
