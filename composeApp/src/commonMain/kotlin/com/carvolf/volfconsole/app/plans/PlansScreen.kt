package com.carvolf.volfconsole.app.plans

import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.carvolf.volfconsole.app.ghostm.components.GmFab
import com.carvolf.volfconsole.app.ghostm.components.GmFabClearance
import com.carvolf.volfconsole.app.ghostm.components.GmMenuItem
import com.carvolf.volfconsole.app.ghostm.components.GmOverflowMenu
import com.carvolf.volfconsole.app.ghostm.components.GmToastHost
import com.carvolf.volfconsole.app.ui.ActionConfirm
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.Loaded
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

/**
 * The Plans tab: plans, subscriptions and add-ons. A Super Admin ([superAdmin]) can also add, edit and delete plans and
 * add-ons; deletes ask first. The server checks the role on every write.
 */
@OptIn(FlowPreview::class)
@Composable
fun PlansScreen(superAdmin: Boolean = false, viewModel: PlansViewModel = koinViewModel()) {
    val view by viewModel.view.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.query.text.toString().trim() }.distinctUntilChanged().drop(1).debounce(400).collect { viewModel.subscriptions.reload() }
    }
    // The open form or confirm, and the server's refusal shown in it.
    var editing by remember { mutableStateOf<Editing?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val open = { e: Editing -> error = null; editing = e }
    val close = { editing = null; error = null }
    val failed = { e: ActionError -> error = e }

    Box(Modifier.fillMaxSize()) {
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
                    LoadedView(viewModel.overview, state) { data ->
                        if (view == PlansView.Plans) {
                            PlanList(data, superAdmin, onEdit = { open(Editing.PlanForm(it)) }, onDelete = { open(Editing.PlanDelete(it)) })
                        } else {
                            AddonList(data.addons, superAdmin, onEdit = { open(Editing.AddonForm(it)) }, onDelete = { open(Editing.AddonDelete(it)) })
                        }
                    }
                }
                PlansView.Subscriptions -> Subscriptions(viewModel)
            }
        }
        // Plans and add-ons start from the FAB; subscriptions come from garages, so that view has none.
        val fab = superAdmin && view != PlansView.Subscriptions
        if (fab) {
            val plan = view == PlansView.Plans
            GmFab(
                if (plan) "Add Plan" else "Add Add-On",
                onClick = { open(if (plan) Editing.PlanForm(null) else Editing.AddonForm(null)) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(GmSpacing.page).padding(bottom = LocalGmBottomBarClearance.current),
            )
        }
        // Toasts sit above the FAB, as GmPage places them.
        GmToastHost(
            toasts,
            Modifier.align(Alignment.BottomCenter).padding(GmSpacing.page)
                .padding(bottom = LocalGmBottomBarClearance.current + if (fab) GmFabClearance - GmSpacing.page else GmSpacing.none),
        )
    }

    val data = (viewModel.overview.state.collectAsStateWithLifecycle().value as? Loaded.Ready)?.data
    when (val e = editing) {
        is Editing.PlanForm -> PlanFormDialog(
            e.plan,
            addons = data?.addons.orEmpty(),
            nextSortOrder = (data?.plans?.maxOfOrNull { it.sortOrder } ?: 0) + 1,
            busy = busy,
            error = error,
            onSave = { viewModel.savePlan(e.plan?.id, it, failed, close) },
            onDismiss = close,
        )
        is Editing.AddonForm -> AddonFormDialog(e.addon, busy, error, onSave = { viewModel.saveAddon(e.addon?.id, it, failed, close) }, onDismiss = close)
        is Editing.PlanDelete -> ActionConfirm(
            title = "Delete ${e.plan.name}?",
            description = if (e.plan.liveGarages > 0) {
                "${formatNumber(e.plan.liveGarages)} ${if (e.plan.liveGarages == 1) "garage is" else "garages are"} on it, so it can't be deleted. Move them to another plan first, or set it Inactive."
            } else {
                "New garages can no longer choose it. If garages used it before, it is kept for their past subscriptions."
            },
            confirmLabel = "Delete Plan",
            busy = busy,
            error = error,
            onConfirm = { viewModel.deletePlan(e.plan.id, failed, close) },
            onDismiss = close,
            destructive = true,
        )
        is Editing.AddonDelete -> ActionConfirm(
            title = "Delete ${e.addon.name}?",
            description = "Plans stop offering it. An add-on garages have bought can't be deleted: mark it inactive instead.",
            confirmLabel = "Delete Add-On",
            busy = busy,
            error = error,
            onConfirm = { viewModel.deleteAddon(e.addon.id, failed, close) },
            onDismiss = close,
            destructive = true,
        )
        null -> Unit
    }
}

/** What is open: a form (null to add) or a delete confirm. */
private sealed interface Editing {
    class PlanForm(val plan: PlanItem?) : Editing
    class AddonForm(val addon: AddonItem?) : Editing
    class PlanDelete(val plan: PlanItem) : Editing
    class AddonDelete(val addon: AddonItem) : Editing
}

@Composable
private fun PlanList(data: PlansOverview, superAdmin: Boolean, onEdit: (PlanItem) -> Unit, onDelete: (PlanItem) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (data.plans.isEmpty()) {
            GmEmptyState(if (superAdmin) "No plans yet. Add the first one." else "No plans yet.", icon = GmIcons.Package)
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = (if (superAdmin) GmFabClearance else GmSpacing.none) + LocalGmBottomBarClearance.current)) {
            item(key = "totals") {
                val t = data.totals
                GmStatGrid(Modifier.padding(vertical = GmSpacing.md), content = listOf(
                    { m -> GmStatCard("Live Subscriptions", formatNumber(t.live), m) },
                    { m -> GmStatCard("In Trial", formatNumber(t.trialing), m) },
                    { m -> GmStatCard("Past Due", formatNumber(t.pastDue), m) },
                    { m -> GmStatCard("MRR", formatRupees(t.mrr), m, hint = if (t.unpriced > 0) "${formatNumber(t.unpriced)} without a price" else null) },
                ))
            }
            items(data.plans, key = { it.id }) { plan ->
                PlanCard(plan, onEdit = if (superAdmin) ({ onEdit(plan) }) else null, onDelete = if (superAdmin) ({ onDelete(plan) }) else null)
            }
        }
    }
}

@Composable
private fun PlanCard(plan: PlanItem, onEdit: (() -> Unit)?, onDelete: (() -> Unit)?) {
    GmCard(
        Modifier.fillMaxWidth().padding(bottom = GmSpacing.md),
        title = plan.name,
        description = plan.description,
        onClick = onEdit,
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                if (plan.isPopular) GmStatusBadge(Statuses.planBadge.label("popular"), Statuses.planBadge.tone("popular"))
                GmStatusBadge(Statuses.activeState.label(if (plan.isActive) "active" else "inactive"), Statuses.activeState.tone(if (plan.isActive) "active" else "inactive"))
                if (onEdit != null && onDelete != null) GmOverflowMenu("More for ${plan.name}") { close ->
                    GmMenuItem("Edit Plan", leadingIcon = GmIcons.Pencil, onClick = { close(); onEdit() })
                    GmMenuItem("Delete Plan", destructive = true, leadingIcon = GmIcons.Trash, onClick = { close(); onDelete() })
                }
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
private fun AddonList(addons: List<AddonItem>, superAdmin: Boolean, onEdit: (AddonItem) -> Unit, onDelete: (AddonItem) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (addons.isEmpty()) {
            GmEmptyState(if (superAdmin) "No add-ons yet. Add the first one." else "No add-ons yet.", icon = GmIcons.Package)
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = (if (superAdmin) GmFabClearance else GmSpacing.none) + LocalGmBottomBarClearance.current)) {
            items(addons, key = { it.id }) { a ->
                GmListRow(
                    title = a.name,
                    description = "${formatRupees(a.price)} ${addonUnitLabel(a.unit).lowercase()}",
                    meta = "${formatNumber(a.garages)} ${if (a.garages == 1) "garage" else "garages"}",
                    titleTrailing = { GmStatusBadge(Statuses.activeState.label(if (a.isActive) "active" else "inactive"), Statuses.activeState.tone(if (a.isActive) "active" else "inactive")) },
                    onClick = if (superAdmin) ({ onEdit(a) }) else null,
                    trailing = if (superAdmin) ({
                        GmOverflowMenu("More for ${a.name}") { close ->
                            // As on the web: one garages have bought can't be deleted.
                            GmMenuItem("Delete Add-On", destructive = true, leadingIcon = GmIcons.Trash, enabled = a.garages == 0, onClick = { close(); onDelete(a) })
                        }
                    }) else null,
                )
                GmDivider()
            }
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
