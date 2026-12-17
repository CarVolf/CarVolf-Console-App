package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_ASPECT
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_DARK
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_LIGHT
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_LETTERING_BASELINE
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_LETTERING_CAP_HEIGHT
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_LETTERING_END
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_VIEWPORT_WIDTH
import com.carvolf.volfconsole.app.ghostm.tokens.carVolfLogo
import com.carvolf.volfconsole.app.ghostm.tokens.consoleBadge
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import kotlin.math.roundToInt

/**
 * The only way to show the CarVolf wordmark. The lettering follows light and dark like the web's
 * dark and white logo files; never recolour, crop or redraw it. Minimum width 112dp.
 *
 * Console only: the brand file's GARAGE lettering is replaced by [LETTERING], set in SJ Pro where GARAGE
 * sat (same ink, cap height, baseline and right edge). There is no Console logo file yet; when design
 * exports one, regenerate LogoVector.kt from it and drop the text here.
 *
 * [onDark] draws the white ink: on a dark theme by default, and always on the matte side menu.
 */
@Composable
fun BrandLogo(modifier: Modifier = Modifier, onDark: Boolean = GmTheme.colors.isDark) {
    val ink = if (onDark) LOGO_INK_LIGHT else LOGO_INK_DARK
    val logo = remember(ink) { carVolfLogo(ink = ink, withLettering = false) }
    BoxWithConstraints(modifier.aspectRatio(LOGO_ASPECT).clearAndSetSemantics { contentDescription = "CarVolf Console" }) {
        val unit = maxWidth / LOGO_VIEWPORT_WIDTH // one logo unit, in dp
        // SJ Pro caps are ~0.7 em tall; GARAGE's letters sit ~23.6 units apart, about 0.65 em of extra tracking.
        val fontSize: TextUnit = with(LocalDensity.current) {
            (unit * (LOGO_LETTERING_CAP_HEIGHT / CAP_HEIGHT_EM)).toSp()
        }
        Layout(
            content = {
                Image(logo, contentDescription = null)
                Text(
                    LETTERING,
                    style = GmType.overline.copy(
                        fontSize = fontSize, lineHeight = fontSize, letterSpacing = TRACKING_EM.em,
                        fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic, color = ink,
                        textAlign = TextAlign.Start,
                    ),
                    softWrap = false,
                    maxLines = 1,
                )
            },
        ) { measurables, constraints ->
            val image = measurables[0].measure(constraints)
            val text = measurables[1].measure(Constraints())
            val scale = image.width / LOGO_VIEWPORT_WIDTH
            // Compose adds tracking after the last letter too; leave it out so the E ends where GARAGE's did.
            val trailing = TRACKING_EM * fontSize.toPx()
            val x = (LOGO_LETTERING_END * scale - (text.width - trailing)).roundToInt()
            val y = (LOGO_LETTERING_BASELINE * scale).roundToInt() - text[FirstBaseline]
            layout(image.width, image.height) {
                image.place(0, 0)
                text.place(x, y)
            }
        }
    }
}

private const val LETTERING = "CONSOLE"
private const val CAP_HEIGHT_EM = 0.7f
private const val TRACKING_EM = 0.65f

/**
 * The round CarVolf Console badge (the app icon: wolf, CarVolf wordmark and CONSOLE on its own dark circle). The only
 * way to show it; it keeps its colours in light and dark. Square: give it a size, at least [GmControlSize.md] (40dp)
 * so CONSOLE stays legible. Used at the right of the console's top bar.
 */
@Composable
fun BrandBadge(modifier: Modifier = Modifier) {
    val badge = remember { consoleBadge() }
    Image(badge, contentDescription = "CarVolf Console", modifier = modifier.aspectRatio(1f))
}
