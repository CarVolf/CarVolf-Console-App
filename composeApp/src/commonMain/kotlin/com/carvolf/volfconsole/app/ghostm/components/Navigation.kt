package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.sqrt
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmElevation
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmMotion
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType

/*
 * Navigation: the top bar, bottom navigation and the two Ghost-UI tab looks.
 *
 * - Primary tabs ([TabStyle.Underline]) split a screen into its main sections: labels in muted text, the
 *   active one blue with a 2dp bar that slides to it, on a hairline the width of the row.
 * - Secondary tabs ([TabStyle.Segmented], .cn-tabs-list) switch views of one list: a 40dp muted track with
 *   a 3dp inset, the active item on the surface.
 * Filters are chips, not tabs.
 */

/** One tab: [icon] (Lucide) before the label, in the label's colour. */
data class GmTab(val label: String, val count: Int? = null, val icon: ImageVector? = null)

enum class TabStyle { Underline, Segmented }

@Composable
fun GmTabs(
    tabs: List<GmTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: TabStyle = TabStyle.Underline,
) {
    when (style) {
        TabStyle.Underline -> UnderlineTabs(tabs, selectedIndex, onSelect, modifier)
        TabStyle.Segmented -> SegmentedTabs(tabs, selectedIndex, onSelect, modifier)
    }
}

@Composable
private fun UnderlineTabs(tabs: List<GmTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val colors = GmTheme.colors
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Pair<Dp, Dp>>() }
    val target = bounds[selectedIndex]
    val x by animateDpAsState(target?.first ?: 0.dp, tween(GmMotion.medium, easing = GmMotion.easeOut))
    val w by animateDpAsState(target?.second ?: 0.dp, tween(GmMotion.medium, easing = GmMotion.easeOut))
    Box(modifier.fillMaxWidth().background(colors.surface)) {
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().hairlineHeight().background(colors.border))
        // The bar scrolls with the tabs, so it stays under the active one when the row is scrolled.
        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Row(Modifier.selectableGroup()) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    Box(
                        Modifier
                            .heightIn(min = GmControlSize.lg)
                            .onGloballyPositioned { with(density) { bounds[index] = it.positionInParent().x.toDp() to it.size.width.toDp() } }
                            .selectable(selected, role = Role.Tab, onClick = { onSelect(index) })
                            .padding(horizontal = GmSpacing.lg),
                        contentAlignment = Alignment.Center,
                    ) {
                        TabLabel(tab, if (selected) colors.primary else colors.textMuted)
                    }
                }
            }
            if (target != null) Box(Modifier.align(Alignment.BottomStart).offset(x = x).width(w).height(GmStroke.focus).background(colors.primary))
        }
    }
}

@Composable
private fun SegmentedTabs(tabs: List<GmTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val colors = GmTheme.colors
    Row(
        modifier.height(GmControlSize.md).background(colors.muted, GmRadius.controlShape).padding(3.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.xxs),
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .then(if (selected) Modifier.background(colors.surface, GmRadius.xsShape).border(GmStroke.hairline, colors.border, GmRadius.xsShape) else Modifier)
                    .selectable(selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = GmSpacing.md),
                contentAlignment = Alignment.Center,
            ) {
                TabLabel(tab, if (selected) colors.textPrimary else colors.textMuted)
            }
        }
    }
}

@Composable
private fun TabLabel(tab: GmTab, color: androidx.compose.ui.graphics.Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.inline), verticalAlignment = Alignment.CenterVertically) {
        if (tab.icon != null) Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(GmIconSize.sm))
        Text(tab.label, style = GmType.label, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (tab.count != null) Text(tab.count.toString(), style = GmType.label.copy(fontFeatureSettings = "tnum"), color = GmTheme.colors.textMuted)
    }
}

/**
 * Screens show no heading: the bottom navigation and the screen's own content say where you are. Set to true to
 * bring back the title and subtitle text in every [GmTopBar].
 */
private const val SHOW_SCREEN_TITLES = false

/**
 * The screen's top bar: surface fill, a hairline under it (none when [GmTabs] follow and draw their own),
 * an optional Back button and up to two actions at the end (more go in a GmOverflowMenu). The title and
 * subtitle are not drawn (see [SHOW_SCREEN_TITLES]); [title] still names the screen for screen readers. With
 * no Back button and no actions the bar has no height.
 */
@Composable
fun GmTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    monoTitle: Boolean = false,
    divider: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = GmTheme.colors
    Column(modifier.fillMaxWidth().background(colors.surface).windowInsetsPadding(WindowInsets.statusBars).semantics { paneTitle = title }) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (onBack != null) 56.dp else 0.dp).padding(start = if (onBack != null) GmSpacing.xs else GmSpacing.page, end = GmSpacing.page),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) GmIconButton(GmIcons.ArrowLeft, "Back", onClick = onBack)
            if (SHOW_SCREEN_TITLES) Column(Modifier.weight(1f).padding(start = if (onBack != null) GmSpacing.xs else 0.dp)) {
                Text(
                    title,
                    style = if (monoTitle) GmType.codeLarge else GmType.h3,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) Text(subtitle, style = GmType.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        if (divider) Box(Modifier.fillMaxWidth().hairlineHeight().background(colors.border))
    }
}

data class GmNavItem(val label: String, val icon: ImageVector)

/*
 * Bottom navigation (design: Navigation Bar.svg): a full-width bar on the surface colour, attached to the phone's
 * navigation area, which it fills in its own colour (the system buttons sit on the bar). 16dp top corners
 * ([GmRadius.card]), square at the bottom, set off by a hairline rather than a shadow. The current tab's icon
 * rises into a circle above the bar, which a notch in the bar's top edge wraps with a small gap; the circle
 * slides to the tab you pick and alone casts a thin shadow. Labels stay in the bar, the current one blue, the
 * rest muted.
 */

private val NavBarHeight = 64.dp
private val NavBubble = 52.dp
private val NavBubbleGap = 4.dp
private val NavShoulder = 10.dp
/** How far the circle rises above the bar's top edge. */
private val NavRise = NavBubble / 2

/** Bottom navigation for the app's top-level sections (two to five). The current one is blue, raised in a circle. */
@Composable
fun GmBottomNav(items: List<GmNavItem>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = GmTheme.colors
    val position by animateFloatAsState(selectedIndex.toFloat(), tween(GmMotion.medium, easing = GmMotion.easeOut))
    // The phone's navigation area under the bar: the bar's surface runs down through it.
    val system = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    BoxWithConstraints(modifier.fillMaxWidth().height(NavBarHeight + NavRise + system)) {
        val slot = maxWidth / items.size.coerceAtLeast(1)
        val center = slot * (position + 0.5f)
        val shape = NotchedBarShape(center, NavBubble / 2 + NavBubbleGap, NavShoulder, GmRadius.card)
        Box(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().height(NavBarHeight + system)
                .background(colors.surface, shape)
                .border(GmStroke.hairline, colors.border, shape),
        )
        // The current tab's icon in its circle, centred on the notch.
        val current = items.getOrNull(selectedIndex)
        if (current != null) {
            Box(
                Modifier.offset(x = center - NavBubble / 2)
                    .size(NavBubble)
                    .shadow(GmElevation.nav, CircleShape)
                    .background(colors.surface, CircleShape)
                    .border(GmStroke.hairline, colors.border, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(current.icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(GmIconSize.lg)) }
        }
        Row(Modifier.align(Alignment.BottomStart).padding(bottom = system).fillMaxWidth().height(NavBarHeight).selectableGroup()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Column(
                    // The tab itself carries its name: its label sits low in the bar, below where Android may end a
                    // window's accessible area (above the system navigation), so the label alone could go unread.
                    Modifier.weight(1f).fillMaxHeight()
                        .clearAndSetSemantics { contentDescription = item.label; role = Role.Tab; this.selected = selected; onClick { onSelect(index); true } }
                        .selectable(
                            selected = selected, interactionSource = null,
                            indication = ripple(bounded = false, radius = GmControlSize.lg / 2),
                            role = Role.Tab, onClick = { onSelect(index) },
                        )
                        .padding(bottom = GmSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    // The current icon is up in the circle; keep its room so every label sits on one line.
                    Box(Modifier.size(GmIconSize.lg), contentAlignment = Alignment.Center) {
                        if (!selected) Icon(item.icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.lg))
                    }
                    Spacer(Modifier.height(GmSpacing.xs))
                    Text(item.label, style = GmType.labelSmall, color = if (selected) colors.primary else colors.textMuted, maxLines = 1)
                }
            }
        }
    }
}

/**
 * A bar with [corner] top corners and a square bottom, and a round notch in its top edge centred at [notchCenter]
 * from the left: the notch has radius [notchRadius] around a point on the top edge, joined to the edge by round
 * shoulders of radius [shoulder].
 */
private class NotchedBarShape(private val notchCenter: Dp, private val notchRadius: Dp, private val shoulder: Dp, private val corner: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val r = corner.toPx()
        val cx = notchCenter.toPx()
        val d = notchRadius.toPx()
        val f = shoulder.toPx()
        // Shoulder circles sit f below the top edge, touching the notch circle: d + f from its centre.
        val dx = sqrt((d + f) * (d + f) - f * f)
        val touch = f * d / (d + f) // depth where each shoulder meets the notch
        val bar = Path().apply {
            addRoundRect(RoundRect(0f, 0f, size.width, size.height, topLeftCornerRadius = CornerRadius(r), topRightCornerRadius = CornerRadius(r)))
        }
        // What the notch takes away: the space between the shoulders down to where they meet the notch, and the notch.
        // Cutting it out of the bar (not tracing one outline) keeps the corners round when the notch sits at an end.
        val between = Path().apply { addRect(Rect(cx - dx, -size.height, cx + dx, touch)) }
        val shoulders = Path().apply {
            addOval(Rect(cx - dx - f, 0f, cx - dx + f, 2 * f))
            addOval(Rect(cx + dx - f, 0f, cx + dx + f, 2 * f))
        }
        val notch = Path().apply { addOval(Rect(cx - d, -d, cx + d, d)) }
        val cut = Path.combine(PathOperation.Union, Path.combine(PathOperation.Difference, between, shoulders), notch)
        val path = Path.combine(PathOperation.Difference, bar, cut)
        Outline.Generic(path)
    }
}
