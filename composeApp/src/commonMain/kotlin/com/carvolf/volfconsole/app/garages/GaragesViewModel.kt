package com.carvolf.volfconsole.app.garages

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.api.GarageDetail
import com.carvolf.volfconsole.shared.api.GarageRow
import com.carvolf.volfconsole.shared.api.GarageSearch
import com.carvolf.volfconsole.shared.api.GarageStats
import kotlinx.coroutines.Job
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.ActionRunner
import com.carvolf.volfconsole.shared.api.GarageStatusChange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GaragesState(
    val items: List<GarageRow> = emptyList(),
    val total: Int = 0,
    val stats: GarageStats? = null,
    /** A garage status, "archived", or null for every live garage. */
    val status: String? = null,
    /** First load of this filter: nothing to show yet. */
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    /** A later page failed; the rows already shown stay. */
    val moreError: String? = null,
) {
    val endReached: Boolean get() = items.size >= total
}

/** The Garages list, as the web console's /admin/garages: search, status filter, newest first, 25 a page. */
class GaragesViewModel(private val api: ApiClient) : ViewModel() {
    private val _state = MutableStateFlow(GaragesState())
    val state: StateFlow<GaragesState> = _state

    /** Name, code, GSTIN or email. Sent in the request body, never in a URL. */
    val query = TextFieldState()

    private var page = 0
    private var job: Job? = null

    init {
        reload()
    }

    fun setStatus(status: String?) {
        if (_state.value.status == status) return
        _state.update { it.copy(status = status) }
        reload()
    }

    /** First page again, for a new search or filter: the rows clear while it loads. */
    fun reload() = load(reset = true, refreshing = false)

    /** Pull to refresh: the rows stay until the new ones arrive. */
    fun refresh() = load(reset = true, refreshing = true)

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.refreshing || s.endReached || s.error != null) return
        load(reset = false, refreshing = false)
    }

    private fun load(reset: Boolean, refreshing: Boolean) {
        job?.cancel()
        val next = if (reset) 1 else page + 1
        _state.update {
            when {
                refreshing -> it.copy(refreshing = true, error = null, moreError = null)
                reset -> it.copy(loading = true, items = emptyList(), total = 0, error = null, moreError = null)
                else -> it.copy(loadingMore = true, moreError = null)
            }
        }
        val search = GarageSearch(
            query = query.text.toString().trim().ifEmpty { null },
            status = _state.value.status,
            page = next,
            limit = PAGE_SIZE,
            withSummary = reset,
        )
        job = viewModelScope.launch {
            try {
                val result = api.searchGarages(search)
                page = result.page
                _state.update {
                    it.copy(
                        items = if (reset) result.items else it.items + result.items,
                        total = result.total,
                        stats = result.stats ?: it.stats,
                        loading = false, refreshing = false, loadingMore = false,
                    )
                }
            } catch (e: ApiException) {
                _state.update {
                    if (reset && !refreshing) it.copy(loading = false, error = e.message)
                    else it.copy(refreshing = false, loadingMore = false, moreError = e.message)
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 25
    }
}

sealed interface GarageDetailState {
    data object Loading : GarageDetailState
    data class Ready(val garage: GarageDetail, val refreshing: Boolean = false) : GarageDetailState
    data class Failed(val message: String) : GarageDetailState
}

/**
 * One garage: details, plan, owner, branches and recent history, and its status changes (approve, activate,
 * deactivate, suspend) through the web's own actions. After a change the garage reloads, so the history shows it.
 */
class GarageDetailViewModel(private val api: ApiClient, private val id: String) : ViewModel() {
    private val _state = MutableStateFlow<GarageDetailState>(GarageDetailState.Loading)
    val state: StateFlow<GarageDetailState> = _state

    val actions = ActionRunner(viewModelScope)

    fun approve(onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.approveGarage(id) }, onError) { onDone(); load() }

    /** [status]: "active", "inactive" or "suspended"; [reason] is required for the last two. */
    fun setStatus(status: String, reason: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.setGarageStatus(id, GarageStatusChange(status, reason.ifEmpty { null })) }, onError) { onDone(); load() }

    init {
        load()
    }

    fun load() {
        val current = _state.value
        _state.value = if (current is GarageDetailState.Ready) current.copy(refreshing = true) else GarageDetailState.Loading
        viewModelScope.launch {
            _state.value = try {
                GarageDetailState.Ready(api.garage(id))
            } catch (e: ApiException) {
                GarageDetailState.Failed(e.message)
            }
        }
    }
}
