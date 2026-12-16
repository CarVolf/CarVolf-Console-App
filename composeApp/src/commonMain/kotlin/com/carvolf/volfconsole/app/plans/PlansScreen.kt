package com.carvolf.volfconsole.app.plans

import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmFilterChip
import com.carvolf.volfconsole.app.ghostm.components.GmKeyValue
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.app.ui.formatRupees
import com.carvolf.volfconsole.app.ui.localStatusGroup
import com.carvolf.volfconsole.app.ui.tone
import com.carvolf.volfconsole.shared.api.AddonItem
import com.carvolf.volfconsole.shared.api.PlanItem
import com.carvolf.volfconsole.shared.api.PlansOverview
import com.carvolf.volfconsole.shared.api.SubscriptionRow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.koin.compose.viewmodel.koinViewModel

/** The web's subscription filter: "live" is trial, active or past due together. */
private val SUB_FILTERS = listOf("all", "live", "trialing", "active", "past_due", "cancelled", "expired")

/** A lapsed live subscription: the web marks it beside the status. */
private val lapsedGroup = localStatusGroup("lapsed" to ("Lapsed" tone Tone.Warning))

/** The Plans tab: plans, subscriptions and add-ons. Read only; edits stay on the web. */
@OptIn(FlowPreview::class)
@Composable
fun PlansScreen(viewModel: PlansViewModel = koinViewModel()) {
    val view by viewModel.view.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.subscriptions.reload() }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm),
        ) {
            PlansView.entries.forEach { GmFilterChip(it.label, selected = view == it, onClick = { viewModel.show(it) }) }
        }
        when (view) {
            PlansView.Plans, PlansView.Addons -> {
                val state by viewModel.overview.state.collectAsStateWithLifecycle()
                LoadedView(viewModel.overview, state) { data -> if (view == PlansView.Plans) PlanList(data) else AddonList(data.addons) }
            }
            PlansView.Subscriptions -> Subscriptions(viewModel)
        }
    }
}

@Composable
private fun PlanList(data: PlansOverview) {
    if (data.plans.isEmpty()) return GmEmptyState("No plans yet. Create them in the console on the web.", icon = GmIcons.Package)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current)) {
        item(key = "totals") {
            val t = data.totals
            GmStatGrid(Modifier.padding(vertical = GmSpacing.md), content = listOf(
                { m -> GmStatCard("Live Subscriptions", formatNumber(t.live), m) },
                { m -> GmStatCard("In Trial", formatNumber(t.trialing), m) },
                { m -> GmStatCard("Past Due", formatNumber(t.pastDue), m) },
                { m -> GmStatCard("MRR", formatRupees(t.mrr), m, hint = if (t.unpriced > 0) "${formatNumber(t.unpriced)} without a price" else null) },
            ))
        }
        items(data.plans, key = { it.id }) { PlanCard(it) }
    }
}

@Composable
private fun PlanCard(plan: PlanItem) {
    GmCard(
        Modifier.fillMaxWidth().padding(bottom = GmSpacing.md),
        title = plan.name,
        description = plan.description,
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                if (plan.isPopular) GmStatusBadge(Statuses.planBadge.label("popular"), Statuses.planBadge.tone("popular"))
                GmStatusBadge(Statuses.activeState.label(if (plan.isActive) "active" else "inactive"), Statuses.activeState.tone(if (plan.isActive) "active" else "inactive"))
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            GmKeyValue("Monthly", plan.priceMonthly?.let(::formatRupees) ?: "Contact sales", numeric = true)
            GmKeyValue("Yearly", plan.priceYearly?.let(::formatRupees) ?: "Contact sales", numeric = true)
            GmDivider()
            GmKeyValue("Branches", limit(plan.maxBranches))
            GmKeyValue("Staff", limit(plan.maxStaff))
            GmKeyValue("Vehicles a Month", limit(plan.maxVehiclesPerMonth))
            GmKeyValue("Trial", "${plan.trialDays} days")
            GmKeyValue("Visibility", Statuses.visibilityState.label(if (plan.isPublic) "public" else "hidden"))
            GmKeyValue("Live Garages", formatNumber(plan.liveGarages), numeric = true)
        }
    }
}

private fun limit(value: Int?) = value?.let(::formatNumber) ?: "Unlimited"

@Composable
private fun AddonList(addons: List<AddonItem>) {
    if (addons.isEmpty()) return GmEmptyState("No add-ons yet. Create them in the console on the web.", icon = GmIcons.Package)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current)) {
        items(addons, key = { it.id }) { a ->
            GmListRow(
                title = a.name,
                description = "${formatRupees(a.price)} per ${a.unit.replace('_', ' ')}",
                meta = "${formatNumber(a.garages)} ${if (a.garages == 1) "garage" else "garages"}",
                titleTrailing = { GmStatusBadge(Statuses.activeState.label(if (a.isActive) "active" else "inactive"), Statuses.activeState.tone(if (a.isActive) "active" else "inactive")) },
            )
            GmDivider()
        }
    }
}

@Composable
private fun Subscriptions(viewModel: PlansViewModel) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val state by viewModel.subscriptions.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = GmSpacing.page).padding(top = GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
            GmSearchField(viewModel.query, placeholder = "Search garage name or code", onSearch = viewModel.subscriptions::reload)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                SUB_FILTERS.forEach { key ->
                    val label = when (key) { "all" -> "All"; "live" -> "Live"; else -> Statuses.subscriptionStatus.label(key) }
                    GmFilterChip(label, selected = status == key, onClick = { viewModel.setStatus(key) })
                }
            }
        }
        PagedListView(
            list = viewModel.subscriptions,
            state = state,
            key = { it.id },
            empty = if (viewModel.query.text.isNotBlank() || status != "all") "No subscriptions match this search or filter." else "No subscriptions yet.",
            emptyIcon = GmIcons.Package,
        ) { SubscriptionListRow(it); GmDivider() }
    }
}

@Composable
private fun SubscriptionListRow(s: SubscriptionRow) {
    val ends = if (s.status == "trialing") s.trialEndsAt?.let { "Trial ends ${formatDate(it)}" } else "Renews ${formatDate(s.periodEnd)}"
    GmListRow(
        title = s.garage.name,
        description = listOf(s.garage.code, "${s.planName}, ${s.cycle.replaceFirstChar(Char::uppercase)}").joinToString(" · "),
        meta = listOfNotNull(
            s.mrr?.let { "${formatRupees(it)} a month" },
            "Seats ${formatNumber(s.seatsUsed)}${s.maxStaff?.let { " of ${formatNumber(it)}" } ?: ""}",
            ends,
        ).joinToString(" · "),
        titleTrailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                if (s.lapsed) GmStatusBadge(lapsedGroup.label("lapsed"), lapsedGroup.tone("lapsed"))
                GmStatusBadge(Statuses.subscriptionStatus.label(s.status), Statuses.subscriptionStatus.tone(s.status))
            }
        },
    )
}
