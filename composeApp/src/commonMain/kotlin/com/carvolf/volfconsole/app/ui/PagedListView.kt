package com.carvolf.volfconsole.app.ui

import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmErrorState
import com.carvolf.volfconsole.app.ghostm.components.GmFabClearance
import com.carvolf.volfconsole.app.ghostm.components.GmListSkeleton
import com.carvolf.volfconsole.app.ghostm.components.GmSpinner
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.Tone

/**
 * A [PagedList] on screen: skeleton on first load, error with Try Again, [empty] when there are no rows, otherwise
 * [header] then one [row] per item, loading the next page near the end. Pull to refresh throughout.
 * [fabClearance]: true on a screen with a [GmFab], so the last row can scroll clear of the button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PagedListView(
    list: PagedList<T>,
    state: PagedState<T>,
    key: (T) -> Any,
    empty: String,
    emptyIcon: ImageVector,
    modifier: Modifier = Modifier,
    header: LazyListScope.() -> Unit = {},
    fabClearance: Boolean = false,
    row: @Composable (T) -> Unit,
) {
    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = list::refresh, modifier = modifier.fillMaxSize()) {
        when {
            state.loading -> GmListSkeleton()
            state.error != null -> GmErrorState(state.error, onRetry = list::reload)
            state.items.isEmpty() -> GmEmptyState(empty, icon = emptyIcon)
            else -> {
                val lazy = rememberLazyListState()
                val nearEnd by remember {
                    derivedStateOf { lazy.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= lazy.layoutInfo.totalItemsCount - 4 } ?: false }
                }
                LaunchedEffect(nearEnd) { if (nearEnd) list.loadMore() }
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), state = lazy, contentPadding = PaddingValues(bottom = (if (fabClearance) GmFabClearance else GmSpacing.none) + LocalGmBottomBarClearance.current)) {
                    header()
                    items(state.items, key = key) { row(it) }
                    item(key = "footer") {
                        Box(Modifier.fillMaxWidth().padding(vertical = GmSpacing.lg), contentAlignment = Alignment.Center) {
                            when {
                                state.moreError != null -> GmAlert(state.moreError, tone = Tone.Error, action = {
                                    GmButton("Try Again", onClick = list::loadMore, variant = ButtonVariant.Outline, size = ButtonSize.Small)
                                })
                                state.loadingMore -> GmSpinner()
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
