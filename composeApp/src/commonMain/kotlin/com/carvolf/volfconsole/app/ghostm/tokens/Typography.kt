package com.carvolf.volfconsole.app.ghostm.tokens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.carvolf.volfconsole.app.resources.Res
import com.carvolf.volfconsole.app.resources.sj_pro_bold
import com.carvolf.volfconsole.app.resources.sj_pro_light
import com.carvolf.volfconsole.app.resources.sj_pro_medium
import com.carvolf.volfconsole.app.resources.sj_pro_regular
import com.carvolf.volfconsole.app.resources.sj_pro_semibold
import org.jetbrains.compose.resources.Font

/*
 * Type scale. Sizes follow the web (docs/design/design-system.md → Typography: 24 page title, 18 section,
 * 16 card title, 14 body and labels, 12 meta), with 28 and 20 added for phone headings. Hierarchy comes
 * from size and weight; use at most three sizes on one screen.
 *
 * Font: SJ Pro, the web's typeface (BMS-CarVolf apps/garage/src/app/fonts), bundled from
 * composeResources/font as a Latin subset (Basic Latin, Latin-1, Latin Extended-A/B, punctuation, ₹).
 * Codes use the platform monospace; the web's Geist Mono is not bundled.
 */

/** SJ Pro in the five weights the web loads (300–700). Read once by GhostMTheme. */
@Composable
fun sjProFamily(): FontFamily = FontFamily(
    Font(Res.font.sj_pro_light, FontWeight.Light),
    Font(Res.font.sj_pro_regular, FontWeight.Normal),
    Font(Res.font.sj_pro_medium, FontWeight.Medium),
    Font(Res.font.sj_pro_semibold, FontWeight.SemiBold),
    Font(Res.font.sj_pro_bold, FontWeight.Bold),
)

/** Every text style, built for one sans and one mono family. Screens read them through [GmType]. */
@Immutable
class GmTypography(private val sans: FontFamily, private val mono: FontFamily = FontFamily.Monospace) {
    private fun style(size: Int, line: Int, weight: FontWeight, family: FontFamily = sans, tracking: Float = 0f) =
        TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.em)

    val display = style(28, 36, FontWeight.SemiBold)
    val h1 = style(24, 32, FontWeight.SemiBold)
    val h2 = style(20, 28, FontWeight.SemiBold)
    val h3 = style(18, 26, FontWeight.SemiBold)
    val h4 = style(16, 24, FontWeight.SemiBold)
    val bodyLarge = style(16, 24, FontWeight.Normal)
    val body = style(14, 20, FontWeight.Normal)
    val bodySmall = style(12, 16, FontWeight.Normal)
    val label = style(14, 20, FontWeight.Medium)
    val labelSmall = style(12, 16, FontWeight.Medium)
    val caption = style(12, 16, FontWeight.Normal)
    val overline = style(11, 16, FontWeight.Medium, tracking = 0.06f)
    val code = style(14, 20, FontWeight.Medium, mono)
    val codeLarge = style(18, 26, FontWeight.SemiBold, mono)
    val numeric = body.copy(fontFeatureSettings = "tnum")
}

/** Platform sans until the theme provides SJ Pro (previews and tests outside GhostMTheme). */
internal val LocalGmTypography = staticCompositionLocalOf { GmTypography(FontFamily.Default) }

/** The type scale: `style = GmType.body`. Read inside the theme, so every style carries SJ Pro. */
object GmType {
    /** One per screen at most: a figure or a sign-in heading. */
    val display: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.display
    /** Screen title. */
    val h1: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.h1
    /** Large section or sheet title. */
    val h2: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.h2
    /** Section and dialog title. */
    val h3: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.h3
    /** Card and panel title. */
    val h4: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.h4

    /** The main line of a list row. */
    val bodyLarge: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.bodyLarge
    /** Body, form values, list details. */
    val body: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.body
    /** Meta, timestamps. */
    val bodySmall: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.bodySmall

    /** Labels, buttons, tabs, nav. */
    val label: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.label
    /** Badges and compact labels. */
    val labelSmall: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.labelSmall
    /** Helper and error text under fields. */
    val caption: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.caption
    /** Small upper-case group labels over lists. Never for sentences. */
    val overline: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.overline

    /** Job IDs, part numbers, registration numbers. */
    val code: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.code
    val codeLarge: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.codeLarge

    /** Money, quantities, odometer and counters: tabular figures so columns line up. */
    val numeric: TextStyle @Composable @ReadOnlyComposable get() = LocalGmTypography.current.numeric
}
