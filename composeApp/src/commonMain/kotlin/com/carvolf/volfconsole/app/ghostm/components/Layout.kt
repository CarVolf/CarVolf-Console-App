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
 * @param systemBarInsets keeps content clear of the system navigation bar when there is no bottom bar.
 *   Pass false only for a shell whose child screens handle the insets themselves (the tabbed root).
 */
@Composable
fun GmPage(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    toasts: SnackbarHostState? = null,
    systemBarInsets: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = { if (toasts != null) GmToastHost(toasts) },
        containerColor = GmTheme.colors.background,
        contentColor = GmTheme.colors.textPrimary,
        contentWindowInsets = if (systemBarInsets) WindowInsets.navigationBars.only(WindowInsetsSides.Bottom) else WindowInsets(0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = GmLayout.contentMaxWidth).fillMaxSize()) {
                content(PaddingValues(GmSpacing.page))
            }
        }
    }
}

/** Scrolling page body: sections 16dp apart inside the page margin. For long lists use a LazyColumn. */
@Composable
fun GmPageColumn(modifier: Modifier = Modifier, maxWidth: Dp = GmLayout.contentMaxWidth, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = maxWidth).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(GmSpacing.page),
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
            horizontalArrangement = Arrangement.spacedBy(GmSpacing.md),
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
                            modifier = Modifier.weight(col.weight).padding(horizontal = GmSpacing.xl),
                        )
                    }
                }
                GmDivider()
                items.forEach { item ->
                    key(key(item)) {
                        Row(
                            Modifier.fillMaxWidth().then(if (onRowClick != null) Modifier.clickable { onRowClick(item) } else Modifier)
                                .padding(vertical = GmSpacing.md),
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
                                    modifier = Modifier.weight(col.weight).padding(horizontal = GmSpacing.xl),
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
