package com.carvolf.volfconsole.app.features

import com.carvolf.volfconsole.app.ghostm.components.LocalGmBottomBarClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmMenuItem
import com.carvolf.volfconsole.app.ghostm.components.GmOverflowMenu
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.ActionConfirm
import com.carvolf.volfconsole.app.ui.ActionDialog
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.ActionRunner
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.Loaded
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.FeatureChange
import com.carvolf.volfconsole.shared.api.FeatureModule
import com.carvolf.volfconsole.shared.api.GarageFeatureModule
import com.carvolf.volfconsole.shared.api.GarageFeatures
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Longest reason the server accepts for a feature change (the web's 300). */
private const val FEATURE_REASON_MAX = 300

class FeaturesViewModel(private val api: ApiClient) : ViewModel() {
    val data = Loadable(viewModelScope) { api.features() }
    val actions = ActionRunner(viewModelScope)

    /** Changes [ask]'s modules for every garage; [reason] is ignored for "plan". */
    fun apply(ask: FeatureAsk, reason: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.changeEveryGaragesFeatures(ask.change(reason)) }, onError) { onDone(); data.load() }

    init {
        data.load()
    }
}

class GarageFeaturesViewModel(private val api: ApiClient, private val id: String) : ViewModel() {
    val data = Loadable(viewModelScope) { api.garageFeatures(id) }
    val actions = ActionRunner(viewModelScope)

    /** Changes [ask]'s modules for this garage; [reason] is ignored for "plan". */
    fun apply(ask: FeatureAsk, reason: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.changeGarageFeatures(id, ask.change(reason)) }, onError) { onDone(); data.load() }

    init {
        data.load()
    }
}

/** A feature change waiting for confirmation, worded as the web's Features page words it. */
data class FeatureAsk(val key: String, val target: String, val title: String, val description: String) {
    val reset get() = target == "plan"
    fun change(reason: String) = FeatureChange(listOf(key), target, if (reset) null else reason)
}

private fun garages(n: Int) = "${formatNumber(n)} ${if (n == 1) "garage" else "garages"}"

/** Every switchable module and how many garages have it on, as the web's Features page; changes apply to every garage. */
@Composable
fun FeaturesScreen(onBack: () -> Unit, viewModel: FeaturesViewModel = koinViewModel()) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    var open by remember { mutableStateOf<FeatureAsk?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val close = { open = null; error = null }
    GmPage(toasts = toasts, topBar = { GmTopBar("Features", onBack = onBack) }) { padding ->
        LoadedView(viewModel.data, state, Modifier.padding(padding)) { data ->
            if (data.modules.isEmpty()) return@LoadedView GmEmptyState("No switchable features.", icon = GmIcons.Settings)
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current)) {
                item(key = "note") {
                    GmAlert("Each garage gets its plan's features. A change here applies to every garage; to change one garage, open it from Garages.", Modifier.padding(vertical = GmSpacing.md))
                }
                items(data.modules, key = { it.key }) { m ->
                    GmListRow(
                        title = m.label,
                        description = "On for ${formatNumber(m.on)} of ${garages(data.garages)}",
                        meta = if (m.overridden > 0) "${formatNumber(m.overridden)} ${if (m.overridden == 1) "override" else "overrides"}" else null,
                        trailing = { EveryGarageMenu(m, data.garages, enabled = !busy && data.garages > 0) { open = it } },
                    )
                    GmDivider()
                }
            }
        }
    }
    open?.let { ask -> FeatureChangeDialog(ask, busy, error, onConfirm = { reason -> viewModel.apply(ask, reason, { error = it }, close) }, onDismiss = close) }
}

@Composable
private fun EveryGarageMenu(m: FeatureModule, n: Int, enabled: Boolean, onAsk: (FeatureAsk) -> Unit) {
    if (!enabled) return
    val where = if (n == 1) "the 1 garage" else "all ${garages(n)}"
    GmOverflowMenu("Change ${m.label} for every garage") { close ->
        if (m.on < n) {
            GmMenuItem("Turn On for Every Garage", onClick = {
                close()
                onAsk(FeatureAsk(m.key, "on", "Turn ${m.label} on for $where?", "${garages(n - m.on)} that have it off get it."))
            })
        }
        if (m.on > 0) {
            GmMenuItem("Turn Off for Every Garage", destructive = true, onClick = {
                close()
                onAsk(FeatureAsk(m.key, "off", "Turn ${m.label} off for $where?", "${garages(m.on)} that have it on lose it. Their data is kept."))
            })
        }
        if (m.overridden > 0) {
            GmMenuItem("Reset to Plan for Every Garage", onClick = {
                close()
                onAsk(FeatureAsk(m.key, "plan", "Reset ${m.label} to the plan for every garage?", "${garages(m.overridden)} with an override go back to what their plan includes."))
            })
        }
    }
}

/** One garage's modules: what its plan gives, what CarVolf changed, and the switch. */
@Composable
fun GarageFeaturesScreen(id: String, onBack: () -> Unit, viewModel: GarageFeaturesViewModel = koinViewModel(key = "features-$id") { parametersOf(id) }) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val ready = (state as? Loaded.Ready)?.data
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    var open by remember { mutableStateOf<FeatureAsk?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val close = { open = null; error = null }
    GmPage(toasts = toasts, topBar = { GmTopBar("Features", onBack = onBack, subtitle = ready?.garage?.name) }) { padding ->
        LoadedView(viewModel.data, state, Modifier.padding(padding)) { data ->
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page), contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current)) {
                item(key = "plan") {
                    GmAlert(data.plan?.let { "On the ${it.name} plan. A switch here changes this garage only." } ?: "No plan: only the features CarVolf switched on apply.", Modifier.padding(vertical = GmSpacing.md))
                }
                items(data.modules, key = { it.key }) { GarageFeatureRow(it, data, enabled = !busy) { ask -> open = ask }; GmDivider() }
            }
        }
    }
    open?.let { ask -> FeatureChangeDialog(ask, busy, error, onConfirm = { reason -> viewModel.apply(ask, reason, { error = it }, close) }, onDismiss = close) }
}

@Composable
private fun GarageFeatureRow(m: GarageFeatureModule, data: GarageFeatures, enabled: Boolean, onAsk: (FeatureAsk) -> Unit) {
    val name = data.garage.name
    val override = m.override
    val why = when {
        m.alwaysOn -> "Always on"
        override != null -> "Switched ${if (override.enabled) "on" else "off"} by CarVolf on ${formatDate(override.updatedAt)}" + (override.reason?.let { "\nReason: $it" } ?: "")
        data.plan != null -> if (m.planDefault) "From the ${data.plan!!.name} plan" else "Not in the ${data.plan!!.name} plan"
        else -> "From the plan"
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = GmSpacing.rowHorizontal, vertical = GmSpacing.rowVertical), verticalAlignment = Alignment.CenterVertically) {
        GmSwitch(
            checked = m.effective,
            onCheckedChange = { next ->
                onAsk(
                    FeatureAsk(
                        m.key, if (next) "on" else "off", "Turn ${m.label} ${if (next) "on" else "off"} for $name?",
                        if (next) "Staff at $name see it within a minute, if their role allows it." else "It disappears for everyone at $name within a minute. Their data is kept.",
                    ),
                )
            },
            label = m.label,
            description = why,
            enabled = enabled && !m.alwaysOn,
            modifier = Modifier.weight(1f),
        )
        if (override != null && enabled) {
            GmOverflowMenu("More for ${m.label}") { close ->
                GmMenuItem("Reset to Plan", onClick = {
                    close()
                    val plan = data.plan?.let { "the ${it.name} plan" } ?: "the garage's plan"
                    onAsk(FeatureAsk(m.key, "plan", "Reset ${m.label} to the plan?", "${m.label} will be ${if (m.planDefault) "on" else "off"}, as $plan sets it."))
                })
            }
        }
    }
}

/** On and off take a reason for the garages' activity logs; turning off is destructive. Reset to plan asks only. */
@Composable
private fun FeatureChangeDialog(ask: FeatureAsk, busy: Boolean, error: ActionError?, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    if (ask.reset) {
        ActionConfirm(ask.title, ask.description, "Reset to Plan", busy, error, onConfirm = { onConfirm("") }, onDismiss = onDismiss)
    } else {
        ActionDialog(
            title = ask.title,
            description = ask.description,
            confirmLabel = if (ask.target == "on") "Turn On" else "Turn Off",
            fieldLabel = "Reason",
            busy = busy,
            error = error,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            required = true,
            helper = "Saved in each garage's activity log.",
            destructive = ask.target == "off",
            maxLength = FEATURE_REASON_MAX,
        )
    }
}
