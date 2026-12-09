package com.carvolf.volfconsole.app.master

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.shared.api.MasterRow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One master list, read only: search, the area's counts, then the rows. */
@OptIn(FlowPreview::class)
@Composable
fun MasterListScreen(
    list: MasterList,
    onBack: () -> Unit,
    viewModel: MasterListViewModel = koinViewModel(key = "master-${list.name}") { parametersOf(list) },
) {
    val state by viewModel.rows.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.rows.reload() }
    }
    GmPage(topBar = { GmTopBar(list.title, onBack = onBack, subtitle = list.group) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            GmSearchField(
                viewModel.query,
                placeholder = "Search ${list.title.lowercase()}",
                onSearch = viewModel.rows::reload,
                modifier = Modifier.padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
            )
            PagedListView(
                list = viewModel.rows,
                state = state,
                key = { it.id },
                empty = if (viewModel.query.text.isNotBlank()) "Nothing matches this search." else "This list is empty. Add entries in the console on the web.",
                emptyIcon = list.icon,
                header = {
                    stats?.let { s ->
                        item(key = "stats") {
                            GmStatGrid(Modifier.padding(vertical = GmSpacing.md), content = s.map { stat -> { m: Modifier -> GmStatCard(stat.label, formatNumber(stat.value), m) } })
                        }
                    }
                },
            ) { MasterListRow(it); GmDivider() }
        }
    }
}

@Composable
internal fun MasterListRow(row: MasterRow) {
    GmListRow(
        title = row.name,
        description = row.detail,
        meta = row.meta,
        titleTrailing = row.status?.let { s -> { GmStatusBadge(Statuses.masterStatus.label(s), Statuses.masterStatus.tone(s)) } },
    )
}

/** Service categories and branch facilities. */
@Composable
fun ServicesMasterScreen(onBack: () -> Unit, viewModel: ServicesMasterViewModel = koinViewModel()) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    GmPage(topBar = { GmTopBar(MasterList.Services.title, onBack = onBack, subtitle = MasterList.Services.group) }) { padding ->
        LoadedView(viewModel.data, state, Modifier.padding(padding)) { data ->
            if (data.categories.isEmpty() && data.facilities.isEmpty()) {
                GmEmptyState("No service categories or facilities yet. Add them in the console on the web.", icon = MasterList.Services.icon)
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page)) {
                    listOf("Service Categories" to data.categories, "Facilities" to data.facilities).filter { it.second.isNotEmpty() }.forEach { (title, rows) ->
                        item(key = title) {
                            GmCard(Modifier.fillMaxWidth().padding(top = GmSpacing.md), title = title, contentPadding = false) {
                                rows.forEachIndexed { i, row ->
                                    if (i > 0) GmDivider(inset = true)
                                    MasterListRow(row)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
