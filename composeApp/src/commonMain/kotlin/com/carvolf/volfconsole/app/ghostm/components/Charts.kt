package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmColors
import com.carvolf.volfconsole.app.ghostm.tokens.GmMotion
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ghostm.tokens.tone

/*
 * Charts in the web's chart colours: series in order blue, green, amber, brand red, grey (`chart1`…`chart5`),
 * earlier periods in `chartMuted` beside the highlighted current one. Bars grow in once (GmMotion.chart,
 * staggered). Corners stay small (never fully rounded) and legend swatches are squares. Every chart takes a
 * [contentDescription] that says what the chart shows in words, because TalkBack can't read a drawing.
 */

/** The colour of chart series [index] (0-based), cycling after five. */
fun GmColors.series(index: Int): Color = when (index % 5) {
    0 -> chart1
    1 -> chart2
    2 -> chart3
    3 -> chart4
    else -> chart5
}

/** One slice of a [GmDonutChart]: a label and its share (any unit; slices are drawn relative to the total). */
/** One slice: [color] overrides the series colour (a status chart), [legendValue] the legend's percentage (a count). */
data class GmChartSegment(val label: String, val value: Float, val color: Color? = null, val legendValue: String? = null)

private const val BAR_AREA_HEIGHT = 140

/**
 * Vertical bars with a label under each. [highlight] (default: the last, i.e. the current period) is drawn in
 * `chart1`, the rest in `chartMuted`; pass -1 to draw every bar in `chart1`.
 */
@Composable
fun GmBarChart(
    values: List<Float>,
    labels: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    highlight: Int = values.lastIndex,
    height: Dp = BAR_AREA_HEIGHT.dp,
) {
    val colors = GmTheme.colors
    val max = (values.maxOrNull() ?: 1f).coerceAtLeast(0.0001f)
    val shape = RoundedCornerShape(topStart = GmRadius.xs, topEnd = GmRadius.xs)
    Column(modifier.fillMaxWidth().clearAndSetSemantics { this.contentDescription = contentDescription }, verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
        Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm), verticalAlignment = Alignment.Bottom) {
            values.forEachIndexed { i, v ->
                val grow = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    grow.animateTo(1f, tween(GmMotion.chart, delayMillis = GmMotion.chartDelay + i * GmMotion.chartStagger, easing = GmMotion.easeEmphasized))
                }
                val fill = if (highlight < 0 || i == highlight) colors.chart1 else colors.chartMuted
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight(((v / max).coerceIn(0.02f, 1f)) * grow.value).background(fill, shape))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            labels.forEach {
                Text(it, style = GmType.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Clip, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** A single series over time, with a light fill under the line. Labels are spread under the chart. */
@Composable
fun GmLineChart(
    values: List<Float>,
    labels: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    series: Int = 0,
    height: Dp = BAR_AREA_HEIGHT.dp,
) {
    val colors = GmTheme.colors
    val line = colors.series(series)
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(GmMotion.chart, delayMillis = GmMotion.chartDelay, easing = GmMotion.easeEmphasized)) }
    Column(modifier.fillMaxWidth().clearAndSetSemantics { this.contentDescription = contentDescription }, verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            if (values.size < 2) return@Canvas
            val max = values.max()
            val min = values.min().coerceAtMost(max - 0.0001f)
            val stepX = size.width / (values.size - 1)
            fun y(v: Float) = size.height - (v - min) / (max - min) * size.height * 0.85f - size.height * 0.05f
            val path = Path()
            values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * stepX, y(v)) }
            val area = Path().apply { addPath(path); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            val shown = size.width * reveal.value
            drawContext.canvas.save()
            drawContext.canvas.clipRect(0f, 0f, shown, size.height)
            drawPath(area, line.copy(alpha = 0.10f))
            drawPath(path, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawContext.canvas.restore()
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, style = GmType.bodySmall, color = colors.textMuted, maxLines = 1) }
        }
    }
}

/**
 * Shares of a whole as a ring with a legend beside it ("Paid 62%"). [center] is an optional figure in the
 * ring, such as the total. Slices take the series colours in order unless a segment brings its own.
 */
@Composable
fun GmDonutChart(
    segments: List<GmChartSegment>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    center: String? = null,
    size: Dp = 120.dp,
) {
    val colors = GmTheme.colors
    val total = segments.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.0001f)
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) { sweep.animateTo(1f, tween(GmMotion.chart, delayMillis = GmMotion.chartDelay, easing = GmMotion.easeEmphasized)) }
    Row(
        modifier.clearAndSetSemantics { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.xl),
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = this.size.minDimension * 0.16f
                val arc = Size(this.size.width - w, this.size.height - w)
                drawArc(colors.muted, 0f, 360f, false, Offset(w / 2, w / 2), arc, style = Stroke(w))
                var start = -90f
                segments.forEachIndexed { i, s ->
                    val angle = 360f * s.value / total * sweep.value
                    drawArc(s.color ?: colors.series(i), start, (angle - 2f).coerceAtLeast(0f), false, Offset(w / 2, w / 2), arc, style = Stroke(w))
                    start += angle
                }
            }
            if (center != null) Text(center, style = GmType.h4, color = colors.textPrimary, maxLines = 1)
        }
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            segments.forEachIndexed { i, s -> GmLegend(s.label, s.color ?: colors.series(i), s.legendValue ?: "${(s.value / total * 100).toInt()}%") }
        }
    }
}

/** One value as a ring (0..1) with the percentage, or [label], in the middle. */
@Composable
fun GmProgressRing(
    progress: Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    tone: Tone? = null,
    size: Dp = 80.dp,
) {
    val colors = GmTheme.colors
    val p = progress.coerceIn(0f, 1f)
    val ink = tone?.let { colors.tone(it).color } ?: colors.primary
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(p) { sweep.animateTo(p, tween(GmMotion.chart, easing = GmMotion.easeEmphasized)) }
    Box(modifier.size(size).clearAndSetSemantics { this.contentDescription = contentDescription }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.minDimension * 0.12f
            val arc = Size(this.size.width - w, this.size.height - w)
            drawArc(colors.muted, 0f, 360f, false, Offset(w / 2, w / 2), arc, style = Stroke(w))
            drawArc(ink, -90f, 360f * sweep.value, false, Offset(w / 2, w / 2), arc, style = Stroke(w, cap = StrokeCap.Butt))
        }
        Text(label ?: "${(p * 100).toInt()}%", style = GmType.label, color = colors.textPrimary, maxLines = 1)
    }
}

/** A labelled share as a bar, for ranked lists ("Engine oil · 72%"). [progress] is 0..1. */
@Composable
fun GmMeter(label: String, value: String, progress: Float, modifier: Modifier = Modifier, tone: Tone? = null) {
    val colors = GmTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = GmType.body, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(value, style = GmType.numeric, color = colors.textPrimary, maxLines = 1)
        }
        GmProgressBar(progress, contentDescription = "$label, $value", tone = tone)
    }
}

/** A legend entry: square swatch, label, optional value. */
@Composable
fun GmLegend(label: String, color: Color, value: String? = null, modifier: Modifier = Modifier) {
    val colors = GmTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.inline)) {
        Box(Modifier.size(10.dp).background(color, GmRadius.xsShape))
        Text(label, style = GmType.bodySmall, color = colors.textSecondary, maxLines = 1)
        if (value != null) Text(value, style = GmType.bodySmall.copy(fontFeatureSettings = "tnum"), color = colors.textMuted, maxLines = 1)
    }
}
