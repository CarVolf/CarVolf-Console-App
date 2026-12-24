package com.carvolf.volfconsole.app.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmMotion
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_DARK
import com.carvolf.volfconsole.app.ghostm.tokens.LOGO_INK_LIGHT
import com.carvolf.volfconsole.app.ghostm.tokens.SplashArt
import com.carvolf.volfconsole.app.ghostm.tokens.SplashPart
import com.carvolf.volfconsole.app.resources.Res
import com.carvolf.volfconsole.app.resources.splash_car
import org.jetbrains.compose.resources.painterResource

/**
 * The opening scene, drawn over the app while it starts: the two blue strokes strike together as a large V, which
 * shrinks into the wordmark as the letters come out from behind it; then the CONSOLE bar, the welcome line and the car.
 *
 * It starts on an empty background, the same as the Android system splash (which shows no icon), so one runs into the
 * other. A tap skips it. [onLeaving] runs as it starts to fade out, [onFinished] when it is gone. With the phone's
 * animations turned off every step takes no time and it goes at once.
 */
@Composable
fun SplashScreen(onLeaving: () -> Unit, onFinished: () -> Unit) {
    val colors = GmTheme.colors
    val ink = if (colors.isDark) LOGO_INK_LIGHT else LOGO_INK_DARK
    val art = remember { SplashArt() }
    val car = painterResource(Res.drawable.splash_car)
    val clock = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    var leaving by remember { mutableStateOf(false) }
    val currentOnLeaving by rememberUpdatedState(onLeaving)
    val currentOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(leaving) {
        if (!leaving) {
            // The first frame also lays out the app underneath; start after it so the strokes aren't cut short.
            repeat(2) { withFrameNanos { } }
            clock.animateTo(TOTAL_MS.toFloat(), tween(TOTAL_MS, easing = LinearEasing))
            leaving = true
        } else {
            currentOnLeaving()
            fade.animateTo(0f, tween(GmMotion.slow, easing = LinearEasing))
            currentOnFinished()
        }
    }

    Canvas(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(colors.background)
            .pointerInput(Unit) { detectTapGestures { leaving = true } }
            .semantics { contentDescription = "Welcome to CarVolf Console" },
    ) {
        // Read here, in the draw phase, so a frame redraws without recomposing.
        drawScene(art, car, ink, clock.value)
    }
}

/** The scene at [t] ms, in the design's 432-wide frame. Heights follow the screen, so the three blocks keep their share of it. */
private fun DrawScope.drawScene(art: SplashArt, car: Painter, ink: Color, t: Float) {
    val scale = minOf(size.width / SplashArt.FRAME_WIDTH, size.height / MIN_FRAME_HEIGHT)
    val height = size.height / scale
    val left = (size.width / scale - SplashArt.FRAME_WIDTH) / 2
    fun blockTop(designCentre: Float) = height * designCentre / FRAME_HEIGHT - designCentre

    withTransform({
        scale(scale, scale, Offset.Zero)
        translate(left, 0f)
    }) {
        val carIn = step(t, 1050, 850)
        translate(
            SplashArt.carOffset.x,
            blockTop(SplashArt.carOffset.y + SplashArt.carSize.height / 2) + SplashArt.carOffset.y + lerp(46f, 0f, carIn),
        ) {
            with(car) {
                draw(SplashArt.carSize, SplashArt.CAR_ALPHA * step(t, 1050, 700, LinearEasing), ColorFilter.tint(SplashArt.carColor))
            }
        }
        translate(0f, blockTop(POWERED_CENTRE)) {
            val alpha = step(t, 1600, 400, LinearEasing)
            art.poweredBy.forEach { part(it, ink, alpha) }
        }
        val logoTop = blockTop(LOGO_CENTRE)
        translate(0f, logoTop) {
            translate(0f, lerp(18f, 0f, step(t, 1250, 450))) { part(art.welcome, ink, step(t, 1250, 350, LinearEasing)) }
            drawLogo(art, ink, t, screenCentre = height / 2 - logoTop)
        }
    }
}

/** The wordmark: large and centred on the screen while it is only the V, then shrinking into its place. */
private fun DrawScope.drawLogo(art: SplashArt, ink: Color, t: Float, screenCentre: Float) {
    val settle = step(t, 620, 560, SETTLE)
    val scale = lerp(V_SCALE, 1f, settle)
    withTransform({
        translate(
            lerp(SplashArt.FRAME_WIDTH / 2 - V_CENTRE.x * V_SCALE, 0f, settle),
            lerp(screenCentre - V_CENTRE.y * V_SCALE, 0f, settle),
        )
        scale(scale, scale, Offset.Zero)
    }) {
        // Outer letters first: each comes out from under its neighbour, and all of them from under the V.
        letter(art.letterC, ink, t, order = 2)
        letter(art.letterCAccent, ink, t, order = 2, pivot = art.letterC.bounds)
        letter(art.letterA, ink, t, order = 1)
        letter(art.letterR, ink, t, order = 0)
        letter(art.letterF, ink, t, order = 2)
        letter(art.letterL, ink, t, order = 1)
        letter(art.letterO, ink, t, order = 0)

        val strike = step(t, 0, 380, STRIKE)
        translate(lerp(-95f, 0f, strike), lerp(-162f, 0f, strike)) { part(art.vLeft, ink, step(t, 0, 120, LinearEasing)) }
        val answer = step(t, 190, 380, STRIKE)
        translate(lerp(115f, 0f, answer), lerp(-162f, 0f, answer)) { part(art.vRight, ink, step(t, 190, 120, LinearEasing)) }

        listOf(art.chipBlue, art.chipRed).forEachIndexed { i, chip ->
            val pop = step(t, 1150 + i * 80, 260)
            if (pop > 0f) withTransform({ scale(pop, pop, chip.bounds.center) }) { part(chip, ink) }
        }
        wipe(art.barLeft, ink, step(t, 1200, 420, SETTLE), fromRight = true)
        art.console.forEachIndexed { i, glyph ->
            translate(lerp(-10f, 0f, step(t, 1300 + i * 35, 260))) { part(glyph, ink, step(t, 1300 + i * 35, 160, LinearEasing)) }
        }
        wipe(art.barRight, ink, step(t, 1480, 320, SETTLE), fromRight = false)
    }
}

/** A letter growing out from behind the V to its place on the baseline. */
private fun DrawScope.letter(letter: SplashPart, ink: Color, t: Float, order: Int, pivot: Rect = letter.bounds) {
    val at = 720 + order * 70
    val p = step(t, at, 540)
    val foot = Offset(pivot.center.x, BASELINE)
    withTransform({
        translate(lerp(V_CENTRE.x - foot.x, 0f, p), lerp(-4f, 0f, p))
        scale(lerp(0.3f, 1f, p), lerp(0.3f, 1f, p), foot)
    }) { part(letter, ink, step(t, at, 60, LinearEasing)) }
}

/** Shows [part] behind an edge moving across it, slanted like the logo's stripes. */
private fun DrawScope.wipe(part: SplashPart, ink: Color, progress: Float, fromRight: Boolean) {
    if (progress <= 0f) return
    val b = part.bounds
    val slant = STRIPE_SLOPE * b.height
    val start = b.left - 1f
    val end = b.right + slant + 1f
    val edge = if (fromRight) lerp(end, start, progress) else lerp(start, end, progress)
    val far = if (fromRight) end + 1f else start - slant - 1f
    val shown = Path().apply {
        moveTo(edge, b.top)
        lineTo(edge - slant, b.bottom)
        lineTo(far, b.bottom)
        lineTo(far, b.top)
        close()
    }
    clipPath(shown) { part(part, ink) }
}

private fun DrawScope.part(part: SplashPart, ink: Color, alpha: Float = 1f) {
    if (alpha > 0f) drawPath(part.path, part.color ?: ink, alpha)
}

/** 0 before [at], 1 after [at] + [duration], eased between. All times are ms from the start of the scene. */
private fun step(t: Float, at: Int, duration: Int, easing: Easing = SPRING_OUT): Float =
    easing.transform(((t - at) / duration).coerceIn(0f, 1f))

/** The last part lands at 2000; the rest holds the finished picture. */
private const val TOTAL_MS = 2200

private const val FRAME_HEIGHT = 920f

/** On short or wide screens the scene shrinks instead of letting its blocks run into each other. */
private const val MIN_FRAME_HEIGHT = 760f

// Centres of the logo block and the credit in the design frame.
private const val LOGO_CENTRE = 295f
private const val POWERED_CENTRE = 788f
private const val BASELINE = 300.6f
private val V_CENTRE = Offset(234.9f, 280.3f)
private const val V_SCALE = 2.3f
private const val STRIPE_SLOPE = 0.63f

private val SPRING_OUT = CubicBezierEasing(0.16f, 0.84f, 0.3f, 1f)
private val STRIKE = CubicBezierEasing(0.5f, 0f, 0.2f, 1f)
private val SETTLE = CubicBezierEasing(0.6f, 0f, 0.2f, 1f)
