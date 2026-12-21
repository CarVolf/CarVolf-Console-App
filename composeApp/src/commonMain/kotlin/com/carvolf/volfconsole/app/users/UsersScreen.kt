package com.carvolf.volfconsole.app.users

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmFact
import com.carvolf.volfconsole.app.ghostm.components.GmRecordCard
import com.carvolf.volfconsole.app.ghostm.components.GmMenuItem
import com.carvolf.volfconsole.app.ghostm.components.GmOverflowMenu
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.ActionConfirm
import com.carvolf.volfconsole.app.ui.ActionDialog
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.ActionRunner
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.Loaded
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.StatusBadge
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.shared.api.AdminAccessInput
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

/**
 * Who can sign in to the console. No contact or sign-in details: the API leaves them out. A Super Admin can also change
 * someone's access, disable or re-enable it, and reset their two-step sign-in; the server checks the role on every
 * write. Invites stay on the web: they produce a set-password link.
 */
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

    val actions = ActionRunner(viewModelScope)

    /** The console roles, loaded when the access form first opens. */
    val options = Loadable(viewModelScope) { api.adminOptions() }

    init {
        list.reload()
    }

    fun updateAccess(id: String, input: AdminAccessInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.updateAdminAccess(id, input) }, onError) { onDone(); refresh() }

    fun setStatus(id: String, status: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.setAdminStatus(id, status) }, onError) { onDone(); refresh() }

    fun resetTwoFactor(id: String, reason: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.resetAdminTwoFactor(id, reason) }, onError) { onDone(); refresh() }

    /** The counts change with the rows, so both are read again. */
    private fun refresh() {
        _stats.value = null
        list.reload()
    }
}

/** What is open for one admin. */
private sealed interface UserAction {
    val admin: AdminRow
    class Access(override val admin: AdminRow) : UserAction
    class Disable(override val admin: AdminRow) : UserAction
    class Enable(override val admin: AdminRow) : UserAction
    class ResetTwoFactor(override val admin: AdminRow) : UserAction
}

@OptIn(FlowPreview::class)
@Composable
fun UsersScreen(onBack: () -> Unit, superAdmin: Boolean = false, viewModel: UsersViewModel = koinViewModel()) {
    val state by viewModel.list.state.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val options by viewModel.options.state.collectAsStateWithLifecycle()
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.list.reload() }
    }
    var open by remember { mutableStateOf<UserAction?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val start = { a: UserAction ->
        error = null
        open = a
        if (a is UserAction.Access && options !is Loaded.Ready) viewModel.options.load()
    }
    val close = { open = null; error = null }
    val failed = { e: ActionError -> error = e }

    GmPage(toasts = toasts, topBar = { GmTopBar("Console Users", onBack = onBack) }) { padding ->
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
                                { m -> GmStatCard("Console Users", formatNumber(s.total), m, icon = GmIcons.Users) },
                                { m -> GmStatCard("Super Admins", formatNumber(s.superAdmins), m, icon = GmIcons.ShieldUser) },
                                { m -> GmStatCard("Admins", formatNumber(s.admins), m, icon = GmIcons.Shield) },
                                { m -> GmStatCard("Invited", formatNumber(s.invited), m, icon = GmIcons.UserPlus) },
                            ))
                        }
                    }
                },
            ) { a ->
                // A Super Admin manages everyone but themself (the server refuses that too).
                AdminCard(a, manage = if (superAdmin && !a.isSelf) start else null)
            }
        }
    }

    when (val a = open) {
        is UserAction.Access -> AccessFormDialog(
            a.admin, options, busy, error,
            onSave = { viewModel.updateAccess(a.admin.id, it, failed, close) },
            onDismiss = close,
        )
        is UserAction.Disable -> ActionConfirm(
            title = "Disable ${a.admin.name}?",
            description = "They're signed out of the console at once and can't sign in again until access is enabled. " +
                "Any garage they have open in support mode closes. Their garage login, if any, keeps working.",
            confirmLabel = "Disable Access",
            busy = busy,
            error = error,
            onConfirm = { viewModel.setStatus(a.admin.id, "disabled", failed, close) },
            onDismiss = close,
            destructive = true,
        )
        is UserAction.Enable -> ActionConfirm(
            title = "Enable ${a.admin.name}?",
            description = "They can sign in to the console again with the access they had. Someone who never set a password goes back to Invited; send them a new link from the web.",
            confirmLabel = "Enable Access",
            busy = busy,
            error = error,
            onConfirm = { viewModel.setStatus(a.admin.id, "active", failed, close) },
            onDismiss = close,
        )
        is UserAction.ResetTwoFactor -> ActionDialog(
            title = "Reset two-step sign-in for ${a.admin.name}?",
            description = "Their authenticator and backup codes stop working, and they're signed out of the console. " +
                "At their next sign-in they set it up again. Do this only after confirming it's them, e.g. on a call.",
            confirmLabel = "Reset Two-Step Sign-In",
            fieldLabel = "Reason",
            helper = "Saved in the activity log. 5 to 500 characters.",
            required = true,
            busy = busy,
            error = error,
            onConfirm = { viewModel.resetTwoFactor(a.admin.id, it, failed, close) },
            onDismiss = close,
            destructive = true,
        )
        null -> Unit
    }
}

/** One console user. [manage] opens an action for them; null when the caller can't change this row. */
@Composable
private fun AdminCard(a: AdminRow, manage: ((UserAction) -> Unit)?) {
    val access = if (a.role == "super_admin") "Every area" else a.areas.map { AREA_LABELS[it] ?: it }.joinToString(", ").ifEmpty { "No areas" }
    GmRecordCard(
        a.name,
        Modifier.padding(bottom = GmSpacing.stack),
        badges = { StatusBadge(Statuses.recordStatus, a.status) },
        subtitle = listOfNotNull(if (a.role == "super_admin") "Super Admin" else "Admin", a.department, if (a.isSelf) "You" else null).joinToString(" · "),
        facts = listOf(GmFact("Access", access, GmIcons.Shield)),
        footer = formatDate(a.createdAt)?.let { "Added $it" + (a.invitedByName?.let { by -> " by $by" } ?: "") },
        onClick = manage?.let { m -> { m(UserAction.Access(a)) } },
        menu = manage?.let { m ->
            {
                GmOverflowMenu("More for ${a.name}") { close ->
                    GmMenuItem("Edit Access", leadingIcon = GmIcons.Pencil, onClick = { close(); m(UserAction.Access(a)) })
                    if (a.status == "disabled") {
                        GmMenuItem("Enable Access", onClick = { close(); m(UserAction.Enable(a)) })
                    } else {
                        GmMenuItem("Disable Access", destructive = true, leadingIcon = GmIcons.Lock, onClick = { close(); m(UserAction.Disable(a)) })
                    }
                    // The search doesn't say who has two-step set up; the server refuses a reset for someone who hasn't.
                    GmMenuItem("Reset Two-Step Sign-In", destructive = true, leadingIcon = GmIcons.Shield, onClick = { close(); m(UserAction.ResetTwoFactor(a)) })
                }
            }
        },
    )
}
