package com.carvolf.volfconsole.app.garages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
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
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatDateTime
import com.carvolf.volfconsole.shared.api.GarageDetail
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * One garage, read only: status and plan, details, owner, branches and the last changes to the garage and its
 * subscription. Changes (approve, suspend, change plan) stay on the web until their endpoints exist.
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
    val ready = state as? GarageDetailState.Ready
    GmPage(topBar = { GmTopBar(ready?.garage?.name ?: "Garage", onBack = onBack, subtitle = ready?.garage?.code, monoTitle = false) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                GarageDetailState.Loading -> GmLoadingState()
                is GarageDetailState.Failed -> GmErrorState(s.message, onRetry = viewModel::load)
                is GarageDetailState.Ready -> PullToRefreshBox(isRefreshing = s.refreshing, onRefresh = viewModel::load, modifier = Modifier.fillMaxSize()) {
                    GarageDetailContent(s.garage, onOpenFeatures)
                }
            }
        }
    }
}

@Composable
private fun GarageDetailContent(g: GarageDetail, onOpenFeatures: (() -> Unit)?) {
    GmPageColumn {
        GmCard(title = "Status", headerAction = { GmStatusBadge(Statuses.garageStatus.label(g.status), Statuses.garageStatus.tone(g.status)) }) {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                val plan = g.plan
                if (plan == null) {
                    GmKeyValue("Plan", "No live subscription")
                } else {
                    GmKeyValue(
                        "Plan",
                        listOfNotNull(plan.name, plan.cycle?.replaceFirstChar(Char::uppercase)).joinToString(", "),
                        trailing = plan.status?.let { { GmStatusBadge(Statuses.subscriptionStatus.label(it), Statuses.subscriptionStatus.tone(it)) } },
                    )
                }
                GmKeyValue("Joined", formatDate(g.createdAt) ?: "")
                formatDate(g.approvedAt)?.let { GmKeyValue("Approved", it) }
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
                        titleTrailing = b.status?.let { { GmStatusBadge(Statuses.activeState.label(it), Statuses.activeState.tone(it)) } },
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
