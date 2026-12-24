package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ghostm.tokens.tone

/*
 * Cards and the things inside them, as Ghost-UI's .cn-card: surface, 16dp corners, a 1px ring, no shadow,
 * 20dp padding (16dp compact). A card is one object (a job, a customer, a payment); don't nest cards, use
 * GmDivider or a muted inner block instead.
 */

@Composable
fun GmCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    contentPadding: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GmTheme.colors
    val pad = if (compact) GmSpacing.cardCompact else GmSpacing.card
    val body: @Composable () -> Unit = {
        Column {
            if (title != null) {
                Row(
                    Modifier.fillMaxWidth().padding(start = pad, end = if (headerAction != null) GmSpacing.sm else pad, top = pad),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                        Text(title, style = if (compact) GmType.label else GmType.h4, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
                        if (description != null) Text(description, style = GmType.body, color = colors.textMuted)
                    }
                    headerAction?.invoke(this)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(
                    start = if (contentPadding) pad else 0.dp,
                    end = if (contentPadding) pad else 0.dp,
                    top = if (title != null) (if (contentPadding) GmSpacing.md else GmSpacing.sm) else if (contentPadding) pad else 0.dp,
                    bottom = if (contentPadding) pad else 0.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(if (compact) GmSpacing.sm else GmSpacing.md),
                content = content,
            )
            if (footer != null) {
                GmDivider()
                Row(
                    Modifier.fillMaxWidth().background(colors.muted.copy(alpha = 0.5f)).padding(horizontal = pad, vertical = GmSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(GmSpacing.control, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer,
                )
            }
        }
    }
    val border = BorderStroke(GmStroke.hairline, colors.border)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = GmRadius.cardShape, color = colors.surface, border = border) { body() }
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = GmRadius.cardShape, color = colors.surface, border = border) { body() }
    }
}

/** A hairline between rows and sections. [inset] indents it to line up with row text. */
/**
 * Exactly one physical pixel tall, for lines. [GmStroke.hairline] (Dp.Hairline) means one pixel only as a border
 * width; used as a height it is 0dp and the line disappears.
 */
internal fun Modifier.hairlineHeight(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 1, maxHeight = 1))
    layout(placeable.width, 1) { placeable.place(0, 0) }
}

@Composable
fun GmDivider(modifier: Modifier = Modifier, inset: Boolean = false) {
    Box(
        modifier.fillMaxWidth().padding(start = if (inset) GmSpacing.rowHorizontal else 0.dp)
            .hairlineHeight().background(GmTheme.colors.border),
    )
}

/**
 * A list row, as Ghost-UI's .cn-item: title, description, optional meta line, something at the start
 * (icon or avatar) and at the end (badge, value, chevron). Rows in a list are separated by GmDivider.
 */
@Composable
fun GmListRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    meta: String? = null,
    metaIsError: Boolean = false,
    titleStyle: TextStyle = GmType.bodyLarge,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    titleTrailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    Row(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = GmControlSize.minTouchTarget)
            .padding(horizontal = GmSpacing.rowHorizontal, vertical = GmSpacing.rowVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.md),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                // With a badge, the title takes all the free width and pushes the badge to the end. (A spacer
                // with its own weight would split the free width in half and truncate short titles.)
                Text(title, style = titleStyle, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = titleTrailing != null))
                titleTrailing?.invoke()
            }
            if (description != null) Text(description, style = GmType.body, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (meta != null) Text(meta, style = GmType.bodySmall, color = if (metaIsError) colors.errorText else colors.textMuted, maxLines = 2)
        }
        trailing?.invoke()
        if (showChevron) Icon(GmIcons.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.sm))
    }
}

/** A label and its value. Values that are codes (Job ID, phone, part number) pass [mono]. */
@Composable
fun GmKeyValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
    numeric: Boolean = false,
    spoken: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = GmTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GmSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = GmType.body, color = colors.textMuted, modifier = Modifier.weight(0.4f))
        Text(
            value,
            style = when {
                mono -> GmType.code.copy(fontWeight = GmType.body.fontWeight)
                numeric -> GmType.numeric
                else -> GmType.body
            },
            color = colors.textPrimary,
            modifier = Modifier.weight(0.6f).spokenAs(spoken),
        )
        trailing?.invoke()
    }
}

/**
 * A figure with its label and one hint line, as the web's StatCard. Figures shrink from 24 to 18sp in a
 * narrow card so they're never clipped. Put several in [GmStatGrid]. [hintTone] colours a trend ("+12%"),
 * [icon] goes in a small tile before the label, the figure below both; [onClick] makes the card open its detail.
 */
@Composable
fun GmStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    hintIsError: Boolean = false,
    hintTone: Tone? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    GmCard(modifier, compact = true, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                if (icon != null) GmIconTile(icon, size = GmControlSize.xs)
                // Two lines beside an icon, so a long label in a narrow card isn't cut off.
                Text(label, style = GmType.body, color = colors.textMuted, maxLines = if (icon != null) 2 else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Text(value, style = GmType.h1.copy(fontSize = LocalStatFigure.current, fontFeatureSettings = "tnum"), color = colors.textPrimary, maxLines = 1)
            val hintColor = when {
                hintIsError -> colors.errorText
                hintTone != null -> colors.tone(hintTone).text
                else -> colors.textMuted
            }
            if (hint != null) Text(hint, style = GmType.bodySmall, color = hintColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The figure size for every stat card in a grid. [GmStatGrid] sets it once, so all its cards match. */
private val LocalStatFigure = staticCompositionLocalOf { 24.sp }

/**
 * Stat cards two per row on phones, four per row from the compact breakpoint (600dp). [columns] fixes the count
 * instead, for a short set that reads as one row (three counts): figures shrink to fit the narrower cards.
 */
@Composable
fun GmStatGrid(modifier: Modifier = Modifier, columns: Int? = null, content: List<@Composable (Modifier) -> Unit>) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val perRow = columns ?: if (maxWidth >= GmLayout.compact) 4 else 2
        // One figure size for the whole grid, from the card's inner width, so every card matches.
        val inner = (maxWidth - GmSpacing.stack * (perRow - 1)) / perRow - GmSpacing.cardCompact * 2
        val figure = if (inner < 140.dp) 18.sp else 24.sp
        CompositionLocalProvider(LocalStatFigure provides figure) {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.stack)) {
                content.chunked(perRow).forEach { row ->
                    // Cards in a row share the tallest card's height, with or without a hint line.
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(GmSpacing.stack)) {
                        row.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
                        repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** A titled group on a page without a card around it (settings lists, form sections). */
@Composable
fun GmSection(title: String, modifier: Modifier = Modifier, description: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = GmTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
            Text(title, style = GmType.h4, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
            if (description != null) Text(description, style = GmType.body, color = colors.textMuted)
        }
        content()
    }
}

/** A muted block inside a card, for quoted text such as a customer complaint. */
@Composable
fun GmInset(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(GmTheme.colors.muted, GmRadius.controlShape).padding(GmSpacing.cardCompact),
        verticalArrangement = Arrangement.spacedBy(GmSpacing.xs),
        content = content,
    )
}

/** Small icon + label line, for meta such as "Due 5 Dec, 5:45 pm". */
@Composable
fun GmIconText(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val colors = GmTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.xs))
        Text(text, style = GmType.bodySmall, color = colors.textMuted)
    }
}
