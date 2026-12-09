package com.carvolf.volfconsole.app.master

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.MasterRow
import com.carvolf.volfconsole.shared.api.MasterSearch
import com.carvolf.volfconsole.shared.api.MasterStat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** One master list: search and pages, with the area's counts from the first page. Read only. */
class MasterListViewModel(private val api: ApiClient, val list: MasterList) : ViewModel() {
    /** Sent in the request body, never in a URL. */
    val query = TextFieldState()

    private val _stats = MutableStateFlow<List<MasterStat>?>(null)
    val stats: StateFlow<List<MasterStat>?> = _stats

    val rows = PagedList<MasterRow>(viewModelScope) { page ->
        val q = query.text.toString().trim().ifEmpty { null }
        val result = api.searchMaster(list.path, MasterSearch(kind = list.kind, query = q, page = page, withSummary = page == 1 && _stats.value == null))
        result.stats?.let { _stats.value = it }
        Page(result.items, result.total)
    }

    init {
        rows.reload()
    }
}

/** Service categories and branch facilities: two short lists, one read. */
class ServicesMasterViewModel(private val api: ApiClient) : ViewModel() {
    val data = Loadable(viewModelScope) { api.servicesMaster() }

    init {
        data.load()
    }
}
