package com.carvolf.volfconsole.app.garages

import com.carvolf.volfconsole.app.ghostm.components.GmFact
import com.carvolf.volfconsole.app.ghostm.components.GmRecordCard
import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmErrorState
import com.carvolf.volfconsole.app.ghostm.components.GmFilterChip
import com.carvolf.volfconsole.app.ghostm.components.GmListSkeleton
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmSpinner
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ui.StatusBadge
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.app.ui.localStatusGroup
import com.carvolf.volfconsole.app.ui.tone
import com.carvolf.volfconsole.shared.api.BillingCycles
import com.carvolf.volfconsole.shared.api.GarageRow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.koin.compose.viewmodel.koinViewModel

/** Archived garages: the web lists them under their own filter with no badge, so this group is the app's own. */
private val garageArchive = localStatusGroup("archived" to ("Archived" tone Tone.Neutral))

/** Status filters in the web's order; "archived" lists archived garages instead of live ones. */
private val FILTERS: List<String?> = listOf(null, "active", "trial", "pending", "inactive", "suspended", "archived")

private fun filterIcon(key: String?) = when (key) {
    null -> GmIcons.LayoutGrid
    "active" -> GmIcons.CircleCheck
    "trial" -> GmIcons.Sparkles
    "pending" -> GmIcons.Clock
    "inactive" -> GmIcons.EyeOff
    "suspended" -> GmIcons.Lock
    else -> GmIcons.Inbox
}

/** The Garages tab: every garage on CarVolf. [onOpen] opens one garage, where its status can be changed. */
@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun GaragesScreen(onOpen: (String) -> Unit, viewModel: GaragesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.reload() }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
            verticalArrangement = Arrangement.spacedBy(GmSpacing.xs),
        ) {
            GmSearchField(viewModel.query, placeholder = "Search name, code, GSTIN or email", onSearch = viewModel::reload)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                FILTERS.forEach { key ->
                    GmFilterChip(filterLabel(key), selected = state.status == key, onClick = { viewModel.setStatus(key) }, icon = filterIcon(key))
                }
            }
        }

        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
            when {
                state.loading -> GmListSkeleton()
                state.error != null -> GmErrorState(state.error ?: "", onRetry = viewModel::reload)
                state.items.isEmpty() -> GmEmptyState(
                    if (viewModel.query.text.isNotBlank() || state.status != null) "No garages match this search or filter." else "No garages on CarVolf yet. Create one in the console on the web.",
                    icon = GmIcons.Store,
                )
                else -> GarageList(state, onOpen, viewModel::loadMore)
            }
        }
    }
}

@Composable
private fun GarageList(state: GaragesState, onOpen: (String) -> Unit, onLoadMore: () -> Unit) {
    val list = rememberLazyListState()
    val nearEnd by remember { derivedStateOf { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= list.layoutInfo.totalItemsCount - 4 } ?: false } }
    LaunchedEffect(nearEnd) { if (nearEnd) onLoadMore() }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), state = list, contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current)) {
            state.stats?.let { stats ->
                item(key = "stats") {
                    GmStatGrid(Modifier.padding(vertical = GmSpacing.md), content = listOf(
                        { m -> GmStatCard("Garages", formatNumber(stats.total), m, icon = GmIcons.Store) },
                        { m -> GmStatCard("Active", formatNumber(stats.active), m, hint = "Including trials", icon = GmIcons.CircleCheck) },
                        { m -> GmStatCard("Pending Approval", formatNumber(stats.pending), m, icon = GmIcons.Clock) },
                        { m -> GmStatCard("Inactive", formatNumber(stats.inactive), m, hint = "Including suspended", icon = GmIcons.Lock) },
                    ))
                }
            }
            items(state.items, key = { it.id }) { garage ->
                GarageCard(garage, onClick = { onOpen(garage.id) })
            }
            item(key = "footer") {
                Box(Modifier.fillMaxWidth().padding(vertical = GmSpacing.lg), contentAlignment = Alignment.Center) {
                    when {
                        state.moreError != null -> GmAlert(state.moreError, tone = Tone.Error, action = {
                            GmButton("Try Again", onClick = onLoadMore, variant = ButtonVariant.Outline, size = ButtonSize.Small)
                        })
                        state.loadingMore -> GmSpinner()
                        state.endReached -> Unit
                    }
                }
            }
        }
    }
}

/** One garage as a record card: code, status, owner, place, plan and vehicles; tap opens it. */
@Composable
private fun GarageCard(garage: GarageRow, onClick: () -> Unit) {
    GmRecordCard(
        garage.name,
        Modifier.padding(bottom = GmSpacing.stack),
        code = garage.code,
        badges = {
            if (garage.archivedAt != null) StatusBadge(garageArchive, "archived")
            else StatusBadge(Statuses.garageStatus, garage.status)
        },
        facts = listOf(
            GmFact("Owner", garage.ownerName, GmIcons.User),
            GmFact("Location", listOfNotNull(garage.city, garage.state).joinToString(", ").ifEmpty { null }, GmIcons.MapPin),
            GmFact("Plan", (garage.planName ?: "No plan"), GmIcons.Package),
            GmFact("Cycle", garage.cycle?.let(BillingCycles::label), GmIcons.CalendarDays, spoken = BillingCycles.spoken(garage.cycle)),
            GmFact("Vehicles", formatNumber(garage.vehicles), GmIcons.Car),
        ),
        footer = formatDate(garage.createdAt)?.let { "Joined $it" },
        onClick = onClick,
    )
}

private fun filterLabel(key: String?): String = when (key) {
    null -> "All"
    "archived" -> "Archived"
    else -> Statuses.garageStatus.label(key)
}
