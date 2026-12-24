package com.carvolf.volfconsole.app.plans

import com.carvolf.volfconsole.app.ghostm.components.GmFact
import com.carvolf.volfconsole.app.ghostm.components.GmRecordCard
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
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmFilterChip
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.spokenAs
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.StatusBadge
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.app.ui.formatRupees
import com.carvolf.volfconsole.app.ui.localStatusGroup
import com.carvolf.volfconsole.app.ui.tone
import com.carvolf.volfconsole.shared.api.AddonItem
import com.carvolf.volfconsole.shared.api.BillingCycles
import com.carvolf.volfconsole.shared.api.MOVE_GARAGES
import com.carvolf.volfconsole.shared.api.PlanInput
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

private fun subscriptionFilterIcon(key: String) = when (key) {
    "all" -> GmIcons.LayoutGrid
    "live" -> GmIcons.TrendingUp
    "trialing" -> GmIcons.Sparkles
    "active" -> GmIcons.CircleCheck
    "past_due" -> GmIcons.TriangleAlert
    "cancelled" -> GmIcons.CircleAlert
    else -> GmIcons.History
}

private fun viewIcon(view: PlansView) = when (view) {
    PlansView.Plans -> GmIcons.Package
    PlansView.Subscriptions -> GmIcons.Receipt
    PlansView.Addons -> GmIcons.CirclePlus
}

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
    // A plan edit waiting for a yes, because its new billing cycle moves garages. The form stays open under it.
    var moving by remember { mutableStateOf<PlanMove?>(null) }
    val close = { editing = null; error = null; moving = null }
    val failed = { e: ActionError -> error = e }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm),
            ) {
                PlansView.entries.forEach { GmFilterChip(it.label, selected = view == it, onClick = { viewModel.show(it) }, icon = viewIcon(it)) }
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
            onSave = { input ->
                error = null
                viewModel.savePlan(
                    e.plan?.id, input,
                    onError = { refused ->
                        val garages = refused.all[MOVE_GARAGES].orEmpty()
                        if (e.plan != null && garages.isNotEmpty()) moving = PlanMove(e.plan, input, garages) else error = refused
                    },
                    onDone = close,
                )
            },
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
    moving?.let { m ->
        ActionConfirm(
            title = BillingCycles.moveTitle(m.garages.size, m.input.billingCycle),
            description = BillingCycles.moveDescription(m.garages, from = m.plan.billingCycle, to = m.input.billingCycle),
            confirmLabel = "Move and Save",
            busy = busy,
            error = null,
            // A refusal now (a garage's waiting request, say) belongs to the form: go back to it.
            onConfirm = { viewModel.savePlan(m.plan.id, m.input.copy(moveGarages = true), onError = { moving = null; error = it }, onDone = close) },
            onDismiss = { moving = null },
        )
    }
}

/** The plan edit [input] and the [garages] its new billing cycle would move. */
private class PlanMove(val plan: PlanItem, val input: PlanInput, val garages: List<String>)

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
                    { m -> GmStatCard("Live Subscriptions", formatNumber(t.live), m, icon = GmIcons.Receipt) },
                    { m -> GmStatCard("In Trial", formatNumber(t.trialing), m, icon = GmIcons.Sparkles) },
                    { m -> GmStatCard("Past Due", formatNumber(t.pastDue), m, icon = GmIcons.TriangleAlert) },
                    { m -> GmStatCard("MRR", formatRupees(t.mrr), m, hint = if (t.unpriced > 0) "${formatNumber(t.unpriced)} without a price" else null, icon = GmIcons.IndianRupee) },
                ))
            }
            items(data.plans, key = { it.id }) { plan ->
                PlanCard(plan, onEdit = if (superAdmin) ({ onEdit(plan) }) else null, onDelete = if (superAdmin) ({ onDelete(plan) }) else null)
            }
        }
    }
}

/** One plan as a record card: code, badges and its menu, then prices and limits; tap edits it (Super Admins). */
@Composable
private fun PlanCard(plan: PlanItem, onEdit: (() -> Unit)?, onDelete: (() -> Unit)?) {
    val live = "${formatNumber(plan.liveGarages)} live ${if (plan.liveGarages == 1) "garage" else "garages"}"
    GmRecordCard(
        plan.name,
        Modifier.fillMaxWidth().padding(bottom = GmSpacing.stack),
        code = plan.code,
        badges = {
            if (plan.billingCycle == BillingCycles.INFINITE) StatusBadge(Statuses.planBadge, "infinite", Modifier.spokenAs(BillingCycles.spoken(plan.billingCycle)))
            if (plan.isPopular) StatusBadge(Statuses.planBadge, "popular")
            StatusBadge(Statuses.activeState, if (plan.isActive) "active" else "inactive")
        },
        menu = if (onEdit != null && onDelete != null) ({
            GmOverflowMenu("More for ${plan.name}") { close ->
                GmMenuItem("Edit Plan", leadingIcon = GmIcons.Pencil, onClick = { close(); onEdit() })
                GmMenuItem("Delete Plan", destructive = true, leadingIcon = GmIcons.Trash, onClick = { close(); onDelete() })
            }
        }) else null,
        subtitle = plan.description,
        facts = listOf(
            GmFact("Monthly", price(plan, BillingCycles.MONTHLY, plan.priceMonthly), GmIcons.IndianRupee),
            GmFact("Yearly", price(plan, BillingCycles.YEARLY, plan.priceYearly), GmIcons.IndianRupee),
            GmFact("Branches", limit(plan.maxBranches), GmIcons.Building),
            GmFact("Staff", limit(plan.maxStaff), GmIcons.Users),
            GmFact("Vehicles a Month", limit(plan.maxVehiclesPerMonth), GmIcons.Car),
            GmFact("Trial", "${plan.trialDays} days", GmIcons.Clock),
        ),
        footer = "${Statuses.visibilityState.label(if (plan.isPublic) "public" else "hidden")} · $live",
        onClick = onEdit,
    )
}

private fun price(plan: PlanItem, cycle: String, paise: Long?) =
    if (BillingCycles.offers(plan.billingCycle, cycle)) paise?.let(::formatRupees) ?: "Contact sales" else "Not offered"

private fun limit(value: Int?) = value?.let(::formatNumber) ?: "Unlimited"

@Composable
private fun AddonList(addons: List<AddonItem>, superAdmin: Boolean, onEdit: (AddonItem) -> Unit, onDelete: (AddonItem) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (addons.isEmpty()) {
            GmEmptyState(if (superAdmin) "No add-ons yet. Add the first one." else "No add-ons yet.", icon = GmIcons.Package)
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(top = GmSpacing.md, bottom = (if (superAdmin) GmFabClearance else GmSpacing.none) + LocalGmBottomBarClearance.current)) {
            items(addons, key = { it.id }) { a ->
                GmRecordCard(
                    a.name,
                    Modifier.padding(bottom = GmSpacing.stack),
                    code = a.code,
                    badges = { StatusBadge(Statuses.activeState, if (a.isActive) "active" else "inactive") },
                    facts = listOf(
                        GmFact("Price", "${formatRupees(a.price)} ${addonUnitLabel(a.unit).lowercase()}", GmIcons.IndianRupee),
                        GmFact("Garages", formatNumber(a.garages), GmIcons.Store),
                    ),
                    onClick = if (superAdmin) ({ onEdit(a) }) else null,
                    menu = if (superAdmin) ({
                        GmOverflowMenu("More for ${a.name}") { close ->
                            // As on the web: one garages have bought can't be deleted.
                            GmMenuItem("Delete Add-On", destructive = true, leadingIcon = GmIcons.Trash, enabled = a.garages == 0, onClick = { close(); onDelete(a) })
                        }
                    }) else null,
                )
            }
        }
    }
}

@Composable
private fun Subscriptions(viewModel: PlansViewModel) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val state by viewModel.subscriptions.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        // The bottom gap keeps the first card off the filters.
        Column(Modifier.padding(horizontal = GmSpacing.page).padding(top = GmSpacing.sm, bottom = GmSpacing.md), verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
            GmSearchField(viewModel.query, placeholder = "Search garage name or code", onSearch = viewModel.subscriptions::reload)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                SUB_FILTERS.forEach { key ->
                    val label = when (key) { "all" -> "All"; "live" -> "Live"; else -> Statuses.subscriptionStatus.label(key) }
                    GmFilterChip(label, selected = status == key, onClick = { viewModel.setStatus(key) }, icon = subscriptionFilterIcon(key))
                }
            }
        }
        PagedListView(
            list = viewModel.subscriptions,
            state = state,
            key = { it.id },
            empty = if (viewModel.query.text.isNotBlank() || status != "all") "No subscriptions match this search or filter." else "No subscriptions yet.",
            emptyIcon = GmIcons.Package,
        ) { SubscriptionCard(it) }
    }
}

private val LIVE_STATUSES = setOf("trialing", "active", "past_due")

/** One garage's subscription as a record card: plan, cycle, MRR, seats and the next date. */
@Composable
private fun SubscriptionCard(s: SubscriptionRow) {
    val trial = s.status == "trialing"
    GmRecordCard(
        s.garage.name,
        Modifier.padding(bottom = GmSpacing.stack),
        code = s.garage.code,
        badges = {
            if (s.lapsed) StatusBadge(lapsedGroup, "lapsed")
            StatusBadge(Statuses.subscriptionStatus, s.status)
        },
        facts = listOf(
            GmFact("Plan", s.planName, GmIcons.Package),
            GmFact("Cycle", BillingCycles.label(s.cycle), GmIcons.CalendarDays, spoken = BillingCycles.spoken(s.cycle)),
            GmFact("MRR", s.mrr?.let(::formatRupees), GmIcons.TrendingUp),
            GmFact("Seats", "${formatNumber(s.seatsUsed)}${s.maxStaff?.let { " of ${formatNumber(it)}" } ?: ""}", GmIcons.Users),
            if (BillingCycles.neverEnds(s.periodEnd)) {
                // An ended one keeps its far-off date, which says nothing: leave the fact out.
                GmFact("Ends", if (s.status in LIVE_STATUSES) "No expiry" else null, GmIcons.CalendarDays)
            } else {
                GmFact(if (trial) "Trial Ends" else "Renews", formatDate(if (trial) s.trialEndsAt ?: s.periodEnd else s.periodEnd), GmIcons.CalendarDays)
            },
        ),
    )
}
