package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_ASPECT
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_DARK
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_LIGHT
import com.carvolf.volfconsole.app.ghostm.tokens.carVolfLogo
import com.carvolf.volfconsole.app.ghostm.tokens.consoleBadge
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize

/**
 * The only way to show the CarVolf Console wordmark (the same artwork as the splash), except while something loads
 * ([GmLogoLoader]). The lettering
 * follows light and dark like the web's dark and white logo files; never recolour, crop or redraw it.
 * Minimum width 112dp.
 *
 * [onDark] draws the white ink: on a dark theme by default, and always on the matte side menu.
 */
@Composable
fun BrandLogo(modifier: Modifier = Modifier, onDark: Boolean = GmTheme.colors.isDark) {
    val ink = if (onDark) LOGO_INK_LIGHT else LOGO_INK_DARK
    val logo = remember(ink) { carVolfLogo(ink) }
    Image(
        logo,
        contentDescription = null,
        modifier = modifier.aspectRatio(LOGO_ASPECT).clearAndSetSemantics { contentDescription = "CarVolf Console" },
    )
}

/**
 * The round CarVolf Console badge (the app icon: wolf, CarVolf wordmark and CONSOLE on its own dark circle). The only
 * way to show it; it keeps its colours in light and dark. Square: give it a size, at least [GmControlSize.md] (40dp)
 * so CONSOLE stays legible.
 */
@Composable
fun BrandBadge(modifier: Modifier = Modifier) {
    val badge = remember { consoleBadge() }
    Image(badge, contentDescription = "CarVolf Console", modifier = modifier.aspectRatio(1f))
}
