package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import kotlin.math.abs
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

data class GmTab(val label: String, val count: Int? = null)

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
 * Bottom navigation (design: Navigation Bar.svg): a full-width bar on the surface colour with 16dp top corners
 * ([GmRadius.card]), sitting flush on the phone's navigation area, which it fills in the same colour. Pages run
 * behind it ([GmPage]'s drawBehindBottomBar), so around its corners and notch you see the page. The current
 * tab's icon rises into a circle above the bar, which a notch in the bar's top edge wraps with a small gap;
 * the circle slides to the tab you pick. Only the current tab shows its label, in blue, under the circle; the
 * others show their muted icon alone, centred in the bar. The bar has no shadow: its hairline sets it off the page.
 * Only the circle casts one, thin ([GmElevation.nav], at [NavShadowAlpha]), to lift it above the bar.
 */

private val NavBarHeight = 64.dp
private val NavBubble = 52.dp
private val NavBubbleGap = 4.dp
private val NavShoulder = 10.dp
/** How far the circle rises above the bar's top edge. */
private val NavRise = NavBubble / 2
/** How dark the circle's shadow is at most (Android 9 and later; older ones ignore the colour). */
private const val NavShadowAlpha = 0.08f

/**
 * How the circle travels to the picked tab: a soft spring with no bounce, so a quick second tap carries on from
 * where it is instead of restarting.
 */
private val NavSlide = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

/** How much tab [index] is the current one while the circle is at [position]: 1 under the circle, 0 a tab away. */
private fun closeness(position: Float, index: Int): Float = (1f - abs(position - index)).coerceIn(0f, 1f)

/** Bottom navigation for the app's top-level sections (two to five). The current one is blue, raised in a circle. */
@Composable
fun GmBottomNav(items: List<GmNavItem>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = GmTheme.colors
    // Read only in layout and drawing (offset, graphicsLayer) and by the bar's own shape, so a frame of the slide
    // doesn't recompose the tabs.
    val position = animateFloatAsState(selectedIndex.toFloat(), NavSlide, label = "navPosition")
    // The phone's navigation area (gesture handle or buttons): the bar runs on under it, in its own colour.
    val systemNav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shadow = Color.Black.copy(alpha = NavShadowAlpha)
    BoxWithConstraints(modifier.fillMaxWidth().height(NavRise + NavBarHeight + systemNav)) {
        val slot = maxWidth / items.size.coerceAtLeast(1)
        NotchedBar(
            center = { slot * (position.value + 0.5f) },
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(NavBarHeight + systemNav),
        )
        // The circle, centred on the notch. Its icon cross-fades from one tab's to the next as it travels.
        val density = LocalDensity.current
        Box(
            Modifier.offset { IntOffset(with(density) { (slot * (position.value + 0.5f) - NavBubble / 2).roundToPx() }, 0) }
                .size(NavBubble)
                .shadow(GmElevation.nav, CircleShape, ambientColor = shadow, spotColor = shadow)
                .background(colors.surface, CircleShape)
                .border(GmStroke.hairline, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            items.forEachIndexed { index, item ->
                Icon(
                    item.icon, contentDescription = null, tint = colors.primary,
                    modifier = Modifier.size(GmIconSize.lg).graphicsLayer { alpha = closeness(position.value, index) },
                )
            }
        }
        Row(Modifier.align(Alignment.TopStart).padding(top = NavRise).fillMaxWidth().height(NavBarHeight).selectableGroup()) {
            items.forEachIndexed { index, item ->
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        // A round ripple around the icon, not a grey block over the whole slot.
                        .selectable(
                            selected = index == selectedIndex, interactionSource = null,
                            indication = ripple(bounded = false, radius = GmControlSize.lg / 2),
                            role = Role.Tab, onClick = { onSelect(index) },
                        )
                        .semantics { contentDescription = item.label },
                ) {
                    // Only the current tab is labelled, under the circle; the others show their icon alone, centred.
                    // Both follow the circle: the icon fades out as it arrives, the label fades and rises in.
                    Icon(
                        item.icon, contentDescription = null, tint = colors.textMuted,
                        modifier = Modifier.align(Alignment.Center).size(GmIconSize.lg).graphicsLayer {
                            val c = closeness(position.value, index)
                            alpha = 1f - c
                            scaleX = 1f - 0.2f * c
                            scaleY = 1f - 0.2f * c
                        },
                    )
                    Text(
                        item.label, style = GmType.labelSmall, color = colors.primary, maxLines = 1,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = GmSpacing.md).clearAndSetSemantics {}
                            .graphicsLayer {
                                val c = closeness(position.value, index)
                                alpha = c
                                translationY = (1f - c) * GmSpacing.xs.toPx()
                            },
                    )
                }
            }
        }
    }
}

/** The bar with its notch at [center]: on its own so the slide redraws only this, not the tabs. */
@Composable
private fun NotchedBar(center: () -> Dp, modifier: Modifier) {
    val colors = GmTheme.colors
    val shape = NotchedBarShape(center(), NavBubble / 2 + NavBubbleGap, NavShoulder, GmRadius.card)
    Box(
        modifier.background(colors.surface, shape)
            .border(GmStroke.hairline, colors.border, shape),
    )
}

/**
 * A rectangle with rounded top corners ([corner]; the bottom meets the screen's edge) and a round notch in its top edge, centred at [notchCenter] from the
 * left: the notch has radius [notchRadius] around a point on the top edge, joined to the edge by round shoulders
 * of radius [shoulder].
 */
private class NotchedBarShape(
    private val notchCenter: Dp,
    private val notchRadius: Dp,
    private val shoulder: Dp,
    private val corner: Dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val r = corner.toPx()
        val cx = notchCenter.toPx()
        val d = notchRadius.toPx()
        val f = shoulder.toPx()
        // Shoulder circles sit f below the top edge, touching the notch circle: d + f from its centre.
        val dx = sqrt((d + f) * (d + f) - f * f)
        val touch = f * d / (d + f) // depth where each shoulder meets the notch
        val top = CornerRadius(r)
        val bar = Path().apply {
            addRoundRect(RoundRect(0f, 0f, size.width, size.height, topLeftCornerRadius = top, topRightCornerRadius = top, bottomRightCornerRadius = CornerRadius.Zero, bottomLeftCornerRadius = CornerRadius.Zero))
        }
        // What the notch takes away: the space between the shoulders down to where they meet the notch, and the notch.
        // Cutting it out of the pill (not tracing one outline) keeps the corners clean when the notch sits at an end.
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
