package com.carvolf.volfconsole.app.master

import com.carvolf.volfconsole.app.ghostm.components.GmRecordCard
import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmFab
import com.carvolf.volfconsole.app.ghostm.components.GmFabClearance
import com.carvolf.volfconsole.app.ghostm.components.GmToastHost
import com.carvolf.volfconsole.app.ghostm.components.GmMenuItem
import com.carvolf.volfconsole.app.ghostm.components.GmOverflowMenu
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.ActionConfirm
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.StatusBadge
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.shared.api.MasterRow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * One master list, as a tab of [MasterScreen]: search, the area's counts, then the rows. In [MasterList.editable] lists,
 * the FAB opens the form and a row opens it to edit; a Super Admin ([superAdmin]) also gets Delete, behind a confirm.
 * The server checks both again.
 */
@OptIn(FlowPreview::class)
@Composable
fun MasterListContent(
    list: MasterList,
    modifier: Modifier = Modifier,
    superAdmin: Boolean = false,
    viewModel: MasterListViewModel = koinViewModel(key = "master-${list.name}") { parametersOf(list) },
) {
    val state by viewModel.rows.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val stateOptions by viewModel.stateOptions.state.collectAsStateWithLifecycle()
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.rows.reload() }
    }
    // The form: null closed, Edit(null) adds. The row to delete, once asked. The server's refusal, shown in either.
    var form by remember { mutableStateOf<Edit?>(null) }
    var deleting by remember { mutableStateOf<MasterRow?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val open = { edit: Edit -> error = null; form = edit; if (list == MasterList.Cities) viewModel.stateOptions.load() }
    val noun = list.noun
    val clearance = LocalGmBottomBarClearance.current
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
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
                empty = when {
                    viewModel.query.text.isNotBlank() -> "Nothing matches this search."
                    list.editable -> "This list is empty. Add the first one."
                    else -> "This list is empty. Add entries in the console on the web."
                },
                emptyIcon = list.icon,
                fabClearance = list.editable,
                header = {
                    stats?.let { s ->
                        item(key = "stats") {
                            GmStatGrid(Modifier.padding(vertical = GmSpacing.md), content = s.map { stat -> { m: Modifier -> GmStatCard(stat.label, formatNumber(stat.value), m, icon = masterStatIcon(stat.label)) } })
                        }
                    }
                },
            ) { row ->
                // A row without values (an older server) can't fill the form, so it isn't offered.
                val editable = list.editable && row.values != null
                MasterListRow(
                    row,
                    onClick = if (editable) ({ open(Edit(row)) }) else null,
                    menu = if (list.editable && superAdmin) ({
                        GmOverflowMenu("More for ${row.name}") { close ->
                            GmMenuItem("Delete $noun", destructive = true, leadingIcon = GmIcons.Trash, onClick = { close(); error = null; deleting = row })
                        }
                    }) else null,
                )
            }
        }
        if (list.editable) {
            GmFab("Add $noun", onClick = { open(Edit(null)) }, modifier = Modifier.align(Alignment.BottomEnd).padding(GmSpacing.page).padding(bottom = clearance))
        }
        // Toasts sit above the FAB, as GmPage places them.
        GmToastHost(
            toasts,
            Modifier.align(Alignment.BottomCenter).padding(GmSpacing.page)
                .padding(bottom = clearance + if (list.editable) GmFabClearance - GmSpacing.page else GmSpacing.none),
        )
    }
    form?.let { edit ->
        val close = { form = null }
        val failed = { e: ActionError -> error = e }
        when (list) {
            MasterList.States -> StateFormDialog(edit.row, busy, error, onSave = { viewModel.saveState(edit.row?.id, it, failed, close) }, onDismiss = close)
            MasterList.Cities -> CityFormDialog(edit.row, stateOptions, busy, error, onSave = { viewModel.saveCity(edit.row?.id, it, failed, close) }, onDismiss = close)
            MasterList.PartCategories -> PartCategoryFormDialog(edit.row, busy, error, onSave = { viewModel.savePartCategory(edit.row?.id, it, failed, close) }, onDismiss = close)
            MasterList.PartBrands -> PartBrandFormDialog(edit.row, busy, error, onSave = { viewModel.savePartBrand(edit.row?.id, it, failed, close) }, onDismiss = close)
            else -> Unit
        }
    }
    deleting?.let { row ->
        ActionConfirm(
            title = "Delete ${row.name}?",
            description = when (list) {
                MasterList.States -> "Its cities go with it. A state that garage branches, customers or invoices use can't be deleted."
                MasterList.PartCategories -> "A category garages file parts under can't be deleted."
                MasterList.PartBrands -> "A brand garages stock parts of can't be deleted."
                else -> "A city that garage branches or customers use can't be deleted."
            },
            confirmLabel = "Delete $noun",
            busy = busy,
            error = error,
            onConfirm = { viewModel.delete(row, onError = { error = it }, onDone = { deleting = null }) },
            onDismiss = { deleting = null },
            destructive = true,
        )
    }
}

/** The form's target: [row] to edit, or null to add. A class, so adding twice in a row opens a fresh form. */
private class Edit(val row: MasterRow?)

/** The icon for a master list count, by the label the server sends; an unknown label gets none. */
private fun masterStatIcon(label: String) = when (label) {
    "Makes", "Models", "Vehicles" -> GmIcons.Car
    "Variants" -> GmIcons.SlidersHorizontal
    "Categories" -> GmIcons.LayoutGrid
    "Brands" -> GmIcons.Star
    "Inventory Items" -> GmIcons.Package
    "Garages Using It" -> GmIcons.Store
    "Services" -> GmIcons.Wrench
    "Active" -> GmIcons.CircleCheck
    "States" -> GmIcons.Map
    "Union Territories" -> GmIcons.MapPin
    "Cities" -> GmIcons.Building
    else -> null
}

/** One master row as a record card: name, status, the detail line and its counts. */
@Composable
internal fun MasterListRow(row: MasterRow, onClick: (() -> Unit)? = null, menu: (@Composable () -> Unit)? = null) {
    GmRecordCard(
        row.name,
        Modifier.padding(bottom = GmSpacing.stack),
        badges = row.status?.let { s -> { StatusBadge(Statuses.masterStatus, s) } },
        menu = menu,
        subtitle = row.detail,
        footer = row.meta,
        onClick = onClick,
    )
}

/**
 * Service categories or branch facilities ([list]), as a tab of [MasterScreen]. Both come from one read-only call,
 * shared by the two tabs; they are added on the web.
 */
@Composable
fun ServicesMasterContent(list: MasterList, modifier: Modifier = Modifier, viewModel: ServicesMasterViewModel = koinViewModel()) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    Box(modifier.fillMaxSize()) {
        LoadedView(viewModel.data, state) { data ->
            val rows = if (list == MasterList.Facilities) data.facilities else data.categories
            if (rows.isEmpty()) {
                GmEmptyState("No ${list.title.lowercase()} yet. Add them in the console on the web.", icon = list.icon)
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(top = GmSpacing.md, bottom = LocalGmBottomBarClearance.current)) {
                    items(rows, key = { it.id }) { row ->
                        MasterListRow(row)
                    }
                }
            }
        }
    }
}
