package com.carvolf.volfconsole.app.garages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmButtonRow
import com.carvolf.volfconsole.app.ui.ActionConfirm
import com.carvolf.volfconsole.app.ui.ActionDialog
import com.carvolf.volfconsole.app.ui.ActionError
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmErrorState
import com.carvolf.volfconsole.app.ghostm.components.GmKeyValue
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmLoadingState
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmPageColumn
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmTimeline
import com.carvolf.volfconsole.app.ghostm.components.GmTimelineEntry
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.StatusBadge
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatDateTime
import com.carvolf.volfconsole.shared.api.BillingCycles
import com.carvolf.volfconsole.shared.api.GarageDetail
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * One garage: status and plan, details, owner, branches and the last changes to the garage and its subscription.
 * The Status card holds the status changes the web's garage menu has: approve a pending garage, activate an inactive
 * or suspended one, deactivate or suspend a working one (with a reason). Plan changes stay on the web for now.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageDetailScreen(
    id: String,
    onBack: () -> Unit,
    /** Opens the garage's features; null when the admin can't see Features. */
    onOpenFeatures: (() -> Unit)? = null,
    viewModel: GarageDetailViewModel = koinViewModel(key = "garage-$id") { parametersOf(id) }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val ready = state as? GarageDetailState.Ready
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    var open by remember { mutableStateOf<StatusChange?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val close = { open = null; error = null }
    GmPage(toasts = toasts, topBar = { GmTopBar(ready?.garage?.name ?: "Garage", onBack = onBack, subtitle = ready?.garage?.code, monoTitle = false) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                GarageDetailState.Loading -> GmLoadingState()
                is GarageDetailState.Failed -> GmErrorState(s.message, onRetry = viewModel::load)
                is GarageDetailState.Ready -> PullToRefreshBox(isRefreshing = s.refreshing, onRefresh = viewModel::load, modifier = Modifier.fillMaxSize()) {
                    GarageDetailContent(s.garage, onOpenFeatures, onChange = { open = it })
                }
            }
        }
    }

    val name = ready?.garage?.name ?: "this garage"
    when (val change = open) {
        null -> Unit
        StatusChange.Approve, StatusChange.Activate -> ActionConfirm(
            title = "${change.label} $name?",
            description = change.description,
            confirmLabel = "${change.label} Garage",
            busy = busy,
            error = error,
            onConfirm = {
                if (change == StatusChange.Approve) viewModel.approve(onError = { error = it }, onDone = close)
                else viewModel.setStatus(change.status, "", onError = { error = it }, onDone = close)
            },
            onDismiss = close,
        )
        StatusChange.Deactivate, StatusChange.Suspend -> ActionDialog(
            title = "${change.label} $name?",
            description = change.description,
            confirmLabel = "${change.label} Garage",
            fieldLabel = "Reason",
            helper = "Saved in the garage's activity log.",
            required = true,
            destructive = true,
            busy = busy,
            error = error,
            onConfirm = { reason -> viewModel.setStatus(change.status, reason, onError = { error = it }, onDone = close) },
            onDismiss = close,
        )
    }
}

/** The status changes the web's garage menu offers, in its words. */
private enum class StatusChange(val label: String, val status: String, val description: String) {
    Approve("Approve", "", "The garage team can sign in and start work. The plan's trial or billing period carries on as set."),
    Activate("Activate", "active", "The garage team can sign in and work again."),
    Deactivate("Deactivate", "inactive", "Nobody at the garage can open it until it's activated again. Data is kept."),
    Suspend("Suspend", "suspended", "Blocks the garage, for example over unpaid dues or misuse. Data is kept."),
}

/** As the web's menu: approve when pending, activate when blocked, deactivate when working or suspended, suspend when working. */
private fun changesFor(status: String): List<StatusChange> = when (status) {
    "pending" -> listOf(StatusChange.Approve)
    "inactive" -> listOf(StatusChange.Activate)
    "suspended" -> listOf(StatusChange.Activate, StatusChange.Deactivate)
    "trial", "active" -> listOf(StatusChange.Deactivate, StatusChange.Suspend)
    else -> emptyList()
}

@Composable
private fun GarageDetailContent(g: GarageDetail, onOpenFeatures: (() -> Unit)?, onChange: (StatusChange) -> Unit) {
    GmPageColumn {
        GmCard(title = "Status", headerAction = { StatusBadge(Statuses.garageStatus, g.status) }) {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                val plan = g.plan
                if (plan == null) {
                    GmKeyValue("Plan", "No live subscription")
                } else {
                    GmKeyValue(
                        "Plan",
                        listOfNotNull(plan.name, plan.cycle?.let(BillingCycles::label)).joinToString(", "),
                        spoken = BillingCycles.spoken(plan.cycle)?.let { listOfNotNull(plan.name, it).joinToString(", ") },
                        trailing = plan.status?.let { { StatusBadge(Statuses.subscriptionStatus, it) } },
                    )
                }
                GmKeyValue("Joined", formatDate(g.createdAt) ?: "")
                formatDate(g.approvedAt)?.let { GmKeyValue("Approved", it) }
                val changes = changesFor(g.status)
                if (changes.isNotEmpty()) {
                    // The screen's one Primary is the way forward (approve, activate); blocking a garage is Outline.
                    GmButtonRow(Modifier.fillMaxWidth().padding(top = GmSpacing.xs)) {
                        changes.forEach { c ->
                            val forward = c == StatusChange.Approve || c == StatusChange.Activate
                            GmButton(c.label, onClick = { onChange(c) }, variant = if (forward) ButtonVariant.Primary else ButtonVariant.Outline)
                        }
                    }
                }
            }
        }

        if (onOpenFeatures != null) {
            GmCard(contentPadding = false) {
                GmListRow(title = "Features", description = "What this garage's plan gives, and what CarVolf changed.", showChevron = true, onClick = onOpenFeatures)
            }
        }

        GmCard(title = "Details") {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                GmKeyValue("Code", g.code, mono = true)
                g.legalName?.let { GmKeyValue("Legal Name", it) }
                g.type?.let { GmKeyValue("Type", it.replace('_', ' ').replaceFirstChar(Char::uppercase)) }
                g.gstin?.let { GmKeyValue("GSTIN", it, mono = true) }
                g.phone?.let { GmKeyValue("Phone", it) }
                g.email?.let { GmKeyValue("Email", it) }
                g.website?.let { GmKeyValue("Website", it) }
            }
        }

        g.owner?.let { owner ->
            GmCard(title = "Owner") {
                Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                    owner.name?.let { GmKeyValue("Name", it) }
                    owner.email?.let { GmKeyValue("Email", it) }
                    owner.phone?.let { GmKeyValue("Phone", it) }
                }
            }
        }

        if (g.branches.isNotEmpty()) {
            GmCard(title = "Branches", description = "${g.branches.size} in all", contentPadding = false) {
                g.branches.forEachIndexed { i, b ->
                    if (i > 0) GmDivider()
                    GmListRow(
                        title = b.name,
                        description = listOfNotNull(b.code, if (b.isPrimary) "Primary" else null).joinToString(" · "),
                        meta = listOfNotNull(b.addressLine1, b.addressLine2, b.city, b.state, b.pincode).joinToString(", ").ifEmpty { null },
                        titleTrailing = b.status?.let { { StatusBadge(Statuses.activeState, it) } },
                    )
                }
            }
        }

        if (g.history.isNotEmpty()) {
            GmCard(title = "Recent Changes") {
                GmTimeline(g.history.map { e ->
                    GmTimelineEntry(
                        title = e.summary ?: e.action.replace('_', ' ').replaceFirstChar(Char::uppercase),
                        description = listOfNotNull(e.actor, formatDateTime(e.at)).joinToString(" · "),
                    )
                })
            }
        }
    }
}
