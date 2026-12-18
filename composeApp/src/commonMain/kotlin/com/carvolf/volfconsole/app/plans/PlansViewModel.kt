package com.carvolf.volfconsole.app.plans

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.ActionRunner
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.shared.api.AddonInput
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.PlanInput
import com.carvolf.volfconsole.shared.api.SubscriptionRow
import com.carvolf.volfconsole.shared.api.SubscriptionSearch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class PlansView(val label: String) { Plans("Plans"), Subscriptions("Subscriptions"), Addons("Add-Ons") }

/**
 * The Plans tab, as the web's /admin/plans pages: plans and add-ons with usage, and every subscription. A Super Admin
 * can also add, edit and delete plans and add-ons; the server checks that on every write. Plan access (modules) stays
 * on the web for now.
 */
class PlansViewModel(private val api: ApiClient) : ViewModel() {
    private val _view = MutableStateFlow(PlansView.Plans)
    val view: StateFlow<PlansView> = _view

    private val _status = MutableStateFlow("all")
    val status: StateFlow<String> = _status

    /** Garage name or code. Sent in the request body, never in a URL. */
    val query = TextFieldState()

    val overview = Loadable(viewModelScope) { api.plans() }

    val actions = ActionRunner(viewModelScope)

    val subscriptions = PagedList<SubscriptionRow>(viewModelScope) { page ->
        val q = query.text.toString().trim().ifEmpty { null }
        api.searchSubscriptions(SubscriptionSearch(query = q, status = _status.value, page = page)).let { Page(it.items, it.total) }
    }
    private var subscriptionsLoaded = false

    init {
        overview.load()
    }

    fun show(view: PlansView) {
        _view.value = view
        if (view == PlansView.Subscriptions && !subscriptionsLoaded) {
            subscriptionsLoaded = true
            subscriptions.reload()
        }
    }

    fun setStatus(status: String) {
        if (_status.value == status) return
        _status.value = status
        subscriptions.reload()
    }

    fun savePlan(id: String?, input: PlanInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.savePlan(id, input) }, onError) { onDone(); overview.load() }

    fun deletePlan(id: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.deletePlan(id) }, onError) { onDone(); overview.load() }

    fun saveAddon(id: String?, input: AddonInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.saveAddon(id, input) }, onError) { onDone(); overview.load() }

    fun deleteAddon(id: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.deleteAddon(id) }, onError) { onDone(); overview.load() }
}
