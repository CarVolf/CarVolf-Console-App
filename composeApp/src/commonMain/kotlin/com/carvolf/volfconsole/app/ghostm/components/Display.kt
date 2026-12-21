package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmMotion
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ghostm.tokens.tone

/*
 * Small display pieces: status badge, number plate, avatar, filter chip, progress bar, spinner, skeleton.
 */

/**
 * Status badge, as the web's StatusBadge (.cn-badge): 20dp tall, 6dp corners, subtle fill, tone text.
 * Colour is never the only signal: the label always says the status. Take label and tone from one
 * mapping per domain (app/ui/Status.kt), never inline.
 */
@Composable
fun GmStatusBadge(label: String, tone: Tone, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = GmTheme.colors.tone(tone)
    Row(
        modifier.heightIn(min = 20.dp).background(c.subtle, GmRadius.controlShape).padding(horizontal = GmSpacing.sm, vertical = GmSpacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = c.text, modifier = Modifier.size(12.dp))
        Text(label, style = GmType.labelSmall, color = c.text, maxLines = 1)
    }
}

/** An Indian registration number as a small white plate with a black edge, in both themes. */
@Composable
fun GmPlate(registration: String, modifier: Modifier = Modifier, large: Boolean = false) {
    val colors = GmTheme.colors
    Box(
        modifier.background(colors.plateBackground, GmRadius.xsShape).border(GmStroke.default, colors.plateBorder, GmRadius.xsShape)
            .padding(horizontal = GmSpacing.sm, vertical = GmSpacing.sm),
    ) {
        Text(
            registration,
            style = if (large) GmType.codeLarge.copy(fontSize = 16.sp, lineHeight = 22.sp) else GmType.code,
            color = colors.plateText,
            maxLines = 1,
            modifier = Modifier.semantics { contentDescription = "Registration $registration" },
        )
    }
}

enum class AvatarSize(internal val size: Dp, internal val text: androidx.compose.ui.unit.TextUnit) {
    Small(24.dp, 10.sp), Medium(32.dp, 12.sp), Large(40.dp, 14.sp)
}

/** Initials on a muted 6dp-cornered square (Ghost-UI .cn-avatar); never a circle. */
@Composable
fun GmAvatar(name: String, modifier: Modifier = Modifier, size: AvatarSize = AvatarSize.Medium) {
    val colors = GmTheme.colors
    val initials = name.split(' ', '.', '-').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(
        modifier.size(size.size).background(colors.muted, GmRadius.controlShape).semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(initials, style = GmType.labelSmall.copy(fontSize = size.text), color = colors.textMuted)
    }
}

/** Overlapping avatars with a "+N" tile when there are more than [max]. */
@Composable
fun GmAvatarGroup(names: List<String>, modifier: Modifier = Modifier, max: Int = 3, size: AvatarSize = AvatarSize.Medium) {
    val colors = GmTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(-(size.size / 4))) {
        names.take(max).forEach { GmAvatar(it, Modifier.border(2.dp, colors.surface, GmRadius.controlShape), size) }
        if (names.size > max) {
            Box(
                Modifier.size(size.size).background(colors.muted, GmRadius.controlShape).border(2.dp, colors.surface, GmRadius.controlShape),
                contentAlignment = Alignment.Center,
            ) { Text("+${names.size - max}", style = GmType.labelSmall.copy(fontSize = size.text), color = colors.textMuted) }
        }
    }
}

/**
 * Filter chip (the web's FilterChips): 32dp, 1px stroke; selected has a blue stroke on the info tint.
 * Chips filter a list; they are not tabs and not badges. [icon] (Lucide, muted) goes before the label.
 */
@Composable
fun GmFilterChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, count: Int? = null, icon: ImageVector? = null) {
    val colors = GmTheme.colors
    Box(
        modifier
            .heightIn(min = GmControlSize.minTouchTarget)
            .selectable(selected, role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.height(GmControlSize.sm)
                .background(if (selected) colors.infoSubtle else colors.surface, GmRadius.controlShape)
                .border(GmStroke.default, if (selected) colors.primary else colors.borderStrong, GmRadius.controlShape)
                .padding(horizontal = GmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GmSpacing.inline),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = if (selected) colors.infoText else colors.textMuted, modifier = Modifier.size(GmIconSize.sm))
            Text(label, style = GmType.label.copy(fontSize = 13.sp), color = if (selected) colors.infoText else colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (count != null) Text(count.toString(), style = GmType.label.copy(fontSize = 13.sp, fontFeatureSettings = "tnum"), color = colors.textMuted)
        }
    }
}

/** Determinate progress (.cn-progress): a 6dp muted track with 2dp corners. [progress] is 0..1. */
@Composable
fun GmProgressBar(progress: Float, contentDescription: String, modifier: Modifier = Modifier, tone: Tone? = null) {
    val colors = GmTheme.colors
    val value by animateFloatAsState(progress.coerceIn(0f, 1f), tween(GmMotion.slow))
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier.fillMaxWidth().height(6.dp).background(colors.muted, shape).semantics {
            this.contentDescription = contentDescription
            progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
        },
    ) {
        Box(Modifier.fillMaxWidth(value).fillMaxHeight().background(tone?.let { colors.tone(it).color } ?: colors.primary, shape))
    }
}

/** Indeterminate wait. Prefer [GmSkeleton] rows where the shape of the content is known. */
@Composable
fun GmSpinner(modifier: Modifier = Modifier, size: Dp = GmIconSize.lg) {
    CircularProgressIndicator(modifier.size(size).semantics { contentDescription = "Loading" }, color = GmTheme.colors.primary, strokeWidth = 2.dp, trackColor = GmTheme.colors.muted)
}

/** A placeholder block in the muted colour (.cn-skeleton) that gently pulses while content loads. */
@Composable
fun GmSkeleton(modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 1f, targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha",
    )
    Box(modifier.alpha(pulse).background(GmTheme.colors.muted, GmRadius.controlShape))
}

/**
 * An icon on a tinted 6dp square, for list leads and tiles. [tone] picks the tint; without one it's the
 * muted fill with the secondary text colour, so blue stays for the one primary thing on the screen.
 */
@Composable
fun GmIconTile(icon: ImageVector, modifier: Modifier = Modifier, tone: Tone? = null, size: Dp = GmControlSize.md) {
    val colors = GmTheme.colors
    val fill = tone?.let { colors.tone(it).subtle } ?: colors.muted
    val ink = tone?.let { colors.tone(it).text } ?: colors.textSecondary
    Box(modifier.size(size).background(fill, GmRadius.controlShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(if (size >= GmControlSize.md) GmIconSize.md else GmIconSize.sm))
    }
}

/** One event in a [GmTimeline]. [tone] colours its marker; the label carries the meaning. */
data class GmTimelineEntry(val title: String, val description: String? = null, val tone: Tone = Tone.Neutral)

/** Events in order (history, status changes), joined by a hairline. Markers are small squares, never dots. */
@Composable
fun GmTimeline(entries: List<GmTimelineEntry>, modifier: Modifier = Modifier) {
    val colors = GmTheme.colors
    androidx.compose.foundation.layout.Column(modifier.fillMaxWidth()) {
        entries.forEachIndexed { i, entry ->
            val last = i == entries.lastIndex
            Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.padding(top = 6.dp).size(8.dp).background(colors.tone(entry.tone).color, GmRadius.xsShape))
                    if (!last) Box(Modifier.padding(top = GmSpacing.sm).width(GmStroke.default).weight(1f).background(colors.border))
                }
                androidx.compose.foundation.layout.Column(
                    Modifier.weight(1f).padding(bottom = if (last) 0.dp else GmSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(entry.title, style = GmType.label, color = colors.textPrimary)
                    if (entry.description != null) Text(entry.description, style = GmType.bodySmall, color = colors.textMuted)
                }
            }
        }
    }
}
