package com.carvolf.volfconsole.app.ui

import com.carvolf.volfconsole.shared.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * One write at a time for a screen (approve, suspend, ...). [busy] disables the dialog's button while it runs. On
 * success the server's message goes to [toasts] and [onDone] runs (close the dialog, reload). On a refusal the
 * dialog gets the error to show: the field's own message for a 422, otherwise the server's words. A 401 needs nothing
 * here: the client clears the session and the app goes back to sign-in.
 */
class ActionRunner(private val scope: CoroutineScope) {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _toasts = Channel<String>(Channel.BUFFERED)
    val toasts: Flow<String> = _toasts.receiveAsFlow()

    fun run(action: suspend () -> String, onError: (ActionError) -> Unit, onDone: () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        scope.launch {
            try {
                val message = action()
                onDone()
                _toasts.send(message)
            } catch (e: ApiException) {
                onError(ActionError(e.message, e.fieldErrors.mapValues { it.value.firstOrNull().orEmpty() }, e.fieldErrors))
            } finally {
                _busy.value = false
            }
        }
    }
}

/** Why a write was refused: [message] for the dialog, [fields] for the field it names ("reason", "note", "stale").
 * [all] has every message of a field, for one that lists things (the garages a plan edit would move). */
data class ActionError(val message: String, val fields: Map<String, String> = emptyMap(), val all: Map<String, List<String>> = emptyMap())
