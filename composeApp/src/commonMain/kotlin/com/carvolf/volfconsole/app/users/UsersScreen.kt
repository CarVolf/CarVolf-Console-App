package com.carvolf.volfconsole.app.users

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.shared.api.AdminRow
import com.carvolf.volfconsole.shared.api.AdminSearch
import com.carvolf.volfconsole.shared.api.AdminStats
import com.carvolf.volfconsole.shared.api.ApiClient
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.koin.compose.viewmodel.koinViewModel

/** The web's labels for console areas (packages/config PLATFORM_AREAS). */
private val AREA_LABELS = mapOf(
    "garages" to "Garages", "approvals" to "Pending Approvals", "plans" to "Plans", "features" to "Garage Features",
    "vehicle_master" to "Vehicle Master", "service_master" to "Service Master", "locations" to "Locations",
    "parts_master" to "Parts Master", "admins" to "Admin Users", "branding" to "Branding",
)

/** Who can sign in to the console. No contact or sign-in details: the API leaves them out. Read only. */
class UsersViewModel(private val api: ApiClient) : ViewModel() {
    /** Name or email. Sent in the request body, never in a URL. */
    val query = TextFieldState()

    private val _stats = MutableStateFlow<AdminStats?>(null)
    val stats: StateFlow<AdminStats?> = _stats

    val list = PagedList<AdminRow>(viewModelScope) { page ->
        val q = query.text.toString().trim().ifEmpty { null }
        val result = api.searchAdmins(AdminSearch(query = q, page = page, withSummary = _stats.value == null))
        result.stats?.let { _stats.value = it }
        Page(result.items, result.total)
    }

    init {
        list.reload()
    }
}

@OptIn(FlowPreview::class)
@Composable
fun UsersScreen(onBack: () -> Unit, viewModel: UsersViewModel = koinViewModel()) {
    val state by viewModel.list.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.list.reload() }
    }
    GmPage(topBar = { GmTopBar("Console Users", onBack = onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            GmSearchField(
                viewModel.query,
                placeholder = "Search name or email",
                onSearch = viewModel.list::reload,
                modifier = Modifier.padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
            )
            PagedListView(
                list = viewModel.list,
                state = state,
                key = { it.id },
                empty = if (viewModel.query.text.isNotBlank()) "No console users match this search." else "No console users yet.",
                emptyIcon = GmIcons.Users,
                header = {
                    stats?.let { s ->
                        item(key = "stats") {
                            GmStatGrid(Modifier.padding(vertical = GmSpacing.md), content = listOf(
                                { m -> GmStatCard("Console Users", formatNumber(s.total), m) },
                                { m -> GmStatCard("Super Admins", formatNumber(s.superAdmins), m) },
                                { m -> GmStatCard("Admins", formatNumber(s.admins), m) },
                                { m -> GmStatCard("Invited", formatNumber(s.invited), m) },
                            ))
                        }
                    }
                },
            ) { AdminListRow(it); GmDivider() }
        }
    }
}

@Composable
private fun AdminListRow(a: AdminRow) {
    val access = if (a.role == "super_admin") "Every area" else a.areas.map { AREA_LABELS[it] ?: it }.joinToString(", ").ifEmpty { "No areas" }
    GmListRow(
        title = a.name,
        description = listOfNotNull(if (a.role == "super_admin") "Super Admin" else "Admin", a.department).joinToString(" · "),
        meta = listOfNotNull(access, formatDate(a.createdAt)?.let { "Added $it" }).joinToString(" · "),
        titleTrailing = { GmStatusBadge(Statuses.recordStatus.label(a.status), Statuses.recordStatus.tone(a.status)) },
    )
}
