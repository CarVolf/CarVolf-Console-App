package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_ASPECT
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_DARK
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_LIGHT
import com.carvolf.volfconsole.app.ghostm.tokens.carVolfLogo

/**
 * The only way to show the CarVolf wordmark. The lettering follows light and dark like the web's
 * dark and white logo files; never recolour, crop or redraw it. Minimum width 112dp.
 */
@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    val dark = GmTheme.colors.isDark
    val logo = remember(dark) { carVolfLogo(ink = if (dark) LOGO_INK_LIGHT else LOGO_INK_DARK) }
    Image(logo, contentDescription = "CarVolf Console", modifier = modifier.aspectRatio(LOGO_ASPECT))
}
