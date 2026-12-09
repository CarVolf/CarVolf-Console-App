package com.carvolf.volfconsole.app.ui

import com.carvolf.volfconsole.shared.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One page from the server: its rows and the total across every page. */
data class Page<T>(val items: List<T>, val total: Int)

data class PagedState<T>(
    val items: List<T> = emptyList(),
    val total: Int = 0,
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

/**
 * A server-paged list, for a view model to own: [reload] starts again from page 1 (rows clear), [refresh] does the
 * same while keeping the rows on screen (pull to refresh), [loadMore] appends the next page. A new load cancels the
 * one in flight, so a quick change of filter never shows the older answer.
 */
class PagedList<T>(private val scope: CoroutineScope, private val fetch: suspend (page: Int) -> Page<T>) {
    private val _state = MutableStateFlow(PagedState<T>())
    val state: StateFlow<PagedState<T>> = _state

    private var page = 0
    private var job: Job? = null

    fun reload() = load(reset = true, refreshing = false)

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
                reset -> PagedState()
                else -> it.copy(loadingMore = true, moreError = null)
            }
        }
        job = scope.launch {
            try {
                val result = fetch(next)
                page = next
                _state.update {
                    it.copy(
                        items = if (reset) result.items else it.items + result.items,
                        total = result.total,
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
}
