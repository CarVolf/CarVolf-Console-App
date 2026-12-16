package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType

/*
 * Page layout. Every screen is a GmPage: top bar, optional bottom bar (navigation or a sticky action bar),
 * toasts, and content on the page background, capped at 840dp and centred on tablets so lines never run
 * too wide. Sections inside are 16dp apart with a 16dp page margin.
 */

/**
 * @param floatingActionButton a [GmFab] that starts a new record; sits bottom end above any bottom bar.
 * @param systemBarInsets keeps content clear of the system navigation bar when there is no bottom bar.
 *   Pass false only for a shell whose child screens handle the insets themselves (the tabbed root).
 * @param drawBehindBottomBar the content runs on to the bottom of the screen, under the [bottomBar] (the
 *   [GmBottomNav], see-through around it). Screens inside keep its height clear at their end through
 *   [LocalGmBottomBarClearance]: [GmPageColumn], the FAB and toasts do it themselves.
 */
@Composable
fun GmPage(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    toasts: SnackbarHostState? = null,
    systemBarInsets: Boolean = true,
    drawBehindBottomBar: Boolean = false,
    content: @Composable (PaddingValues) -> Unit,
) {
    val clearance = LocalGmBottomBarClearance.current
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        floatingActionButton = { Box(Modifier.padding(bottom = clearance)) { floatingActionButton() } },
        snackbarHost = { if (toasts != null) GmToastHost(toasts, Modifier.padding(bottom = clearance)) },
        containerColor = GmTheme.colors.background,
        contentColor = GmTheme.colors.textPrimary,
        contentWindowInsets = if (systemBarInsets) WindowInsets.navigationBars.only(WindowInsetsSides.Bottom) else WindowInsets(0),
    ) { padding ->
        val direction = LocalLayoutDirection.current
        val behind = drawBehindBottomBar && padding.calculateBottomPadding() > 0.dp
        val inner = if (behind) PaddingValues(
            start = padding.calculateStartPadding(direction), top = padding.calculateTopPadding(), end = padding.calculateEndPadding(direction),
        ) else padding
        CompositionLocalProvider(LocalGmBottomBarClearance provides if (behind) padding.calculateBottomPadding() else clearance) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = GmLayout.contentMaxWidth).fillMaxSize()) {
                    content(PaddingValues(GmSpacing.page))
                }
            }
        }
    }
}

/**
 * How much of the bottom of the screen a see-through bottom bar covers ([GmPage]'s drawBehindBottomBar): a
 * scrolling screen pads its end by this so its last item can scroll clear of the bar. 0 everywhere else, and
 * inside sheets and dialogs.
 */
val LocalGmBottomBarClearance = compositionLocalOf { 0.dp }

/**
 * Scrolling page body: sections 16dp apart inside the page margin. For long lists use a LazyColumn.
 * @param fabClearance true on a screen with a [GmFab], so the last section can scroll clear of the button.
 */
@Composable
fun GmPageColumn(
    modifier: Modifier = Modifier,
    maxWidth: Dp = GmLayout.contentMaxWidth,
    fabClearance: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = maxWidth).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = GmSpacing.page, top = GmSpacing.page, end = GmSpacing.page,
                    bottom = (if (fabClearance) GmFabClearance else GmSpacing.page) + LocalGmBottomBarClearance.current,
                ),
            verticalArrangement = Arrangement.spacedBy(GmSpacing.section),
            content = content,
        )
    }
}

/**
 * The sticky bar at the bottom of a task screen (job card steps, QC, a form's Save). Buttons fill the bar
 * equally on phones; the primary action is last.
 */
@Composable
fun GmActionBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = GmTheme.colors
    Column(modifier.fillMaxWidth().background(colors.surface)) {
        GmDivider()
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(GmSpacing.page),
            horizontalArrangement = Arrangement.spacedBy(GmSpacing.control),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/* Tables. Ghost-UI's .cn-table on tablets (44dp header in muted medium text, 20dp cell padding, hairline
 * rows); on phones the same data stacks into rows, one card-width row per item, so nothing scrolls sideways. */

enum class CellAlign { Start, End }

/**
 * @param weight share of the row on tablets.
 * @param align End for numbers and money; text stays at the start.
 */
data class GmColumn<T>(
    val header: String,
    val weight: Float = 1f,
    val align: CellAlign = CellAlign.Start,
    val text: (T) -> String,
    val mono: Boolean = false,
    val numeric: Boolean = false,
)

/**
 * A responsive table. From 600dp wide: a real table. Below: each item as a stacked row, the first column as
 * its title and the rest as label–value lines, or your own [compactRow].
 */
@Composable
fun <T> GmTable(
    items: List<T>,
    columns: List<GmColumn<T>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    onRowClick: ((T) -> Unit)? = null,
    compactRow: (@Composable (T) -> Unit)? = null,
) {
    val colors = GmTheme.colors
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= GmLayout.compact) {
            Column {
                Row(Modifier.fillMaxWidth().heightIn(min = TableHeaderHeight), verticalAlignment = Alignment.CenterVertically) {
                    columns.forEach { col ->
                        Text(
                            col.header, style = GmType.label, color = colors.textMuted, maxLines = 1,
                            textAlign = if (col.align == CellAlign.End) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.weight(col.weight).padding(horizontal = GmSpacing.rowHorizontal),
                        )
                    }
                }
                GmDivider()
                items.forEach { item ->
                    key(key(item)) {
                        Row(
                            Modifier.fillMaxWidth().then(if (onRowClick != null) Modifier.clickable { onRowClick(item) } else Modifier)
                                .padding(vertical = GmSpacing.rowVertical),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            columns.forEach { col ->
                                Text(
                                    col.text(item),
                                    style = when {
                                        col.mono -> GmType.code.copy(fontWeight = GmType.body.fontWeight)
                                        col.numeric -> GmType.numeric
                                        else -> GmType.body
                                    },
                                    color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    textAlign = if (col.align == CellAlign.End) TextAlign.End else TextAlign.Start,
                                    modifier = Modifier.weight(col.weight).padding(horizontal = GmSpacing.rowHorizontal),
                                )
                            }
                        }
                        GmDivider()
                    }
                }
            }
        } else {
            Column {
                items.forEach { item ->
                    key(key(item)) {
                        if (compactRow != null) compactRow(item) else Column(
                            Modifier.fillMaxWidth().then(if (onRowClick != null) Modifier.clickable { onRowClick(item) } else Modifier)
                                .padding(horizontal = GmSpacing.rowHorizontal, vertical = GmSpacing.rowVertical),
                            verticalArrangement = Arrangement.spacedBy(GmSpacing.xs),
                        ) {
                            val first = columns.first()
                            Text(first.text(item), style = if (first.mono) GmType.code else GmType.label, color = colors.textPrimary)
                            columns.drop(1).forEach { col -> GmKeyValue(col.header, col.text(item), mono = col.mono, numeric = col.numeric) }
                        }
                        GmDivider()
                    }
                }
            }
        }
    }
}

private val TableHeaderHeight = 44.dp
