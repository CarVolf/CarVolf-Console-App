package com.carvolf.volfconsole.app.master

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.ActionRunner
import com.carvolf.volfconsole.app.ui.Loadable
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.CityInput
import com.carvolf.volfconsole.shared.api.MasterRow
import com.carvolf.volfconsole.shared.api.MasterSearch
import com.carvolf.volfconsole.shared.api.MasterStat
import com.carvolf.volfconsole.shared.api.PartBrandInput
import com.carvolf.volfconsole.shared.api.PartCategoryInput
import com.carvolf.volfconsole.shared.api.StateInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * One master list: search and pages, with the area's counts from the first page. In [MasterList.editable] lists, rows
 * can also be added, edited and (Super Admin) deleted; the other lists are read only for now.
 */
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

    val actions = ActionRunner(viewModelScope)

    /** The city form's state picker, loaded when the form opens. */
    val stateOptions = Loadable(viewModelScope) { api.stateOptions() }

    init {
        rows.reload()
    }

    fun saveState(id: String?, input: StateInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.saveState(id, input) }, onError) { onDone(); refresh() }

    fun saveCity(id: String?, input: CityInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.saveCity(id, input) }, onError) { onDone(); refresh() }

    fun savePartCategory(id: String?, input: PartCategoryInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.savePartCategory(id, input) }, onError) { onDone(); refresh() }

    fun savePartBrand(id: String?, input: PartBrandInput, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.savePartBrand(id, input) }, onError) { onDone(); refresh() }

    fun delete(row: MasterRow, onError: (ActionError) -> Unit, onDone: () -> Unit) {
        val call: suspend () -> String = when (list) {
            MasterList.States -> { { api.deleteState(row.id) } }
            MasterList.Cities -> { { api.deleteCity(row.id) } }
            MasterList.PartCategories -> { { api.deletePartCategory(row.id) } }
            MasterList.PartBrands -> { { api.deletePartBrand(row.id) } }
            else -> error("${list.title} can't be deleted in the app.")
        }
        actions.run(call, onError) { onDone(); refresh() }
    }

    /** The counts change with the rows, so both are read again. */
    private fun refresh() {
        _stats.value = null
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
