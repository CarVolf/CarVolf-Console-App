package com.carvolf.volfconsole.app.ui

import com.carvolf.volfconsole.shared.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** One read that isn't paged: loading, then the data or a message. A reload keeps the data on screen. */
sealed interface Loaded<out T> {
    data object Loading : Loaded<Nothing>
    data class Ready<T>(val data: T, val refreshing: Boolean = false) : Loaded<T>
    data class Failed(val message: String) : Loaded<Nothing>
}

class Loadable<T>(private val scope: CoroutineScope, private val fetch: suspend () -> T) {
    private val _state = MutableStateFlow<Loaded<T>>(Loaded.Loading)
    val state: StateFlow<Loaded<T>> = _state
    private var job: Job? = null

    fun load() {
        job?.cancel()
        val current = _state.value
        _state.value = if (current is Loaded.Ready) current.copy(refreshing = true) else Loaded.Loading
        job = scope.launch {
            _state.value = try {
                Loaded.Ready(fetch())
            } catch (e: ApiException) {
                Loaded.Failed(e.message)
            }
        }
    }
}
