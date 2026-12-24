package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmMotion
import com.carvolf.volfconsole.app.ghostm.tokens.LOADER_LEAN
import com.carvolf.volfconsole.app.ghostm.tokens.LOADER_STRIPE_TOP
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_ASPECT
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_DARK
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_LIGHT
import com.carvolf.volfconsole.app.ghostm.tokens.loaderFillEdge
import com.carvolf.volfconsole.app.ghostm.tokens.loaderLettering
import com.carvolf.volfconsole.app.ghostm.tokens.loaderStripes

/**
 * The loading bar: the CarVolf Console logo, with the stripes under the lettering filling from the left in their own
 * colours, over and over. It says "still working", not how much is left. For a whole screen or sheet, usually
 * through [GmLoadingState]; inside a field, card or button use [GmSpinner]. Not narrower than 112dp.
 */
@Composable
fun GmLogoLoader(modifier: Modifier = Modifier, width: Dp = 176.dp) {
    val dark = GmTheme.colors.isDark
    val lettering = rememberVectorPainter(remember(dark) { loaderLettering(if (dark) LOGO_INK_LIGHT else LOGO_INK_DARK) })
    val stripes = rememberVectorPainter(remember { loaderStripes() })
    // Each pass ends on the whole logo, which is what stays on screen when the phone has animations switched off.
    val pass = rememberInfiniteTransition(label = "logoLoader").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(GmMotion.loader, easing = LinearEasing)), label = "pass",
    )
    Spacer(
        modifier.width(width).aspectRatio(LOGO_ASPECT)
            .semantics {
                contentDescription = "Loading"
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
            .drawWithCache {
                val filled = Path()
                onDrawBehind {
                    with(lettering) { draw(size) }
                    with(stripes) { draw(size, alpha = TRACK_ALPHA) }
                    // Read here, in the draw phase, so a frame redraws without recomposing.
                    val t = pass.value
                    if (t < CLEAR_UNTIL) {
                        with(stripes) { draw(size, alpha = 1f - t / CLEAR_UNTIL) }
                    } else if (t >= FULL_FROM) {
                        with(stripes) { draw(size) }
                    } else {
                        val sweep = (t - CLEAR_UNTIL) / (FULL_FROM - CLEAR_UNTIL)
                        // The leading edge leans like the ends of the stripes.
                        val edge = loaderFillEdge(SweepEasing.transform(sweep)) * size.width
                        val lean = LOADER_LEAN * size.width
                        filled.rewind()
                        filled.moveTo(0f, 0f)
                        filled.lineTo(edge + lean * LOADER_STRIPE_TOP, 0f)
                        filled.lineTo(edge - lean * (1f - LOADER_STRIPE_TOP), size.height)
                        filled.lineTo(0f, size.height)
                        filled.close()
                        clipPath(filled) { with(stripes) { draw(size) } }
                    }
                }
            },
    )
}

/** The stripes still to fill. */
private const val TRACK_ALPHA = 0.18f
/** Share of a pass spent fading the last fill out, and the point where the stripes are full again. */
private const val CLEAR_UNTIL = 0.15f
private const val FULL_FROM = 0.88f
private val SweepEasing = FastOutSlowInEasing
