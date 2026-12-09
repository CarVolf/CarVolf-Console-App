package com.carvolf.volfconsole.app.plans

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.SubscriptionRow
import com.carvolf.volfconsole.shared.api.SubscriptionSearch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class PlansView(val label: String) { Plans("Plans"), Subscriptions("Subscriptions"), Addons("Add-Ons") }

/** The Plans tab, as the web's /admin/plans pages: plans and add-ons with usage, and every subscription. Read only. */
class PlansViewModel(private val api: ApiClient) : ViewModel() {
    private val _view = MutableStateFlow(PlansView.Plans)
    val view: StateFlow<PlansView> = _view

    private val _status = MutableStateFlow("all")
    val status: StateFlow<String> = _status

    /** Garage name or code. Sent in the request body, never in a URL. */
    val query = TextFieldState()

    val overview = Loadable(viewModelScope) { api.plans() }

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
}
