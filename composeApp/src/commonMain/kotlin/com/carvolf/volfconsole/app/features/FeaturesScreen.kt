package com.carvolf.volfconsole.app.features

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.LoadedView
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.app.ui.formatNumber
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.GarageFeatureModule
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

class FeaturesViewModel(api: ApiClient) : ViewModel() {
    val data = Loadable(viewModelScope) { api.features() }

    init {
        data.load()
    }
}

class GarageFeaturesViewModel(api: ApiClient, id: String) : ViewModel() {
    val data = Loadable(viewModelScope) { api.garageFeatures(id) }

    init {
        data.load()
    }
}

/** Every switchable module and how many garages have it on, as the web's Features page. Read only. */
@Composable
fun FeaturesScreen(onBack: () -> Unit, viewModel: FeaturesViewModel = koinViewModel()) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    GmPage(topBar = { GmTopBar("Features", onBack = onBack) }) { padding ->
        LoadedView(viewModel.data, state, Modifier.padding(padding)) { data ->
            if (data.modules.isEmpty()) return@LoadedView GmEmptyState("No switchable features.", icon = GmIcons.Settings)
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page)) {
                item(key = "note") {
                    GmAlert("Each garage gets its plan's features. Switch one on or off for a garage in the console on the web, or open a garage here to see its features.", Modifier.padding(vertical = GmSpacing.md))
                }
                items(data.modules, key = { it.key }) { m ->
                    GmListRow(
                        title = m.label,
                        description = "On for ${formatNumber(m.on)} of ${formatNumber(data.garages)} ${if (data.garages == 1) "garage" else "garages"}",
                        meta = if (m.overridden > 0) "${formatNumber(m.overridden)} ${if (m.overridden == 1) "override" else "overrides"}" else null,
                    )
                    GmDivider()
                }
            }
        }
    }
}

/** One garage's modules: what its plan gives, what CarVolf changed, and the result. */
@Composable
fun GarageFeaturesScreen(id: String, onBack: () -> Unit, viewModel: GarageFeaturesViewModel = koinViewModel(key = "features-$id") { parametersOf(id) }) {
    val state by viewModel.data.state.collectAsStateWithLifecycle()
    val ready = (state as? com.carvolf.volfconsole.app.ui.Loaded.Ready)?.data
    GmPage(topBar = { GmTopBar("Features", onBack = onBack, subtitle = ready?.garage?.name) }) { padding ->
        LoadedView(viewModel.data, state, Modifier.padding(padding)) { data ->
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = GmSpacing.page)) {
                item(key = "plan") {
                    GmAlert(data.plan?.let { "On the ${it.name} plan." } ?: "No plan: only the features CarVolf switched on apply.", Modifier.padding(vertical = GmSpacing.md))
                }
                items(data.modules, key = { it.key }) { GarageFeatureRow(it); GmDivider() }
            }
        }
    }
}

@Composable
private fun GarageFeatureRow(m: GarageFeatureModule) {
    val state = if (m.effective) "on" else "off"
    val override = m.override
    val why = when {
        m.alwaysOn -> "Always on"
        override != null -> "Switched ${if (override.enabled) "on" else "off"} by CarVolf on ${formatDate(override.updatedAt)}"
        else -> "From the plan"
    }
    GmListRow(
        title = m.label,
        description = why,
        meta = override?.reason,
        titleTrailing = { GmStatusBadge(Statuses.switchState.label(state), Statuses.switchState.tone(state)) },
    )
}
