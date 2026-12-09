package com.carvolf.volfconsole.app.approvals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.ActionRunner
import com.carvolf.volfconsole.app.ui.Page
import com.carvolf.volfconsole.app.ui.PagedList
import com.carvolf.volfconsole.shared.api.ApiClient
import com.carvolf.volfconsole.shared.api.ApprovalCounts
import com.carvolf.volfconsole.shared.api.ApprovalItem
import com.carvolf.volfconsole.shared.api.ApprovalSearch
import com.carvolf.volfconsole.shared.api.ApproveChange
import com.carvolf.volfconsole.shared.api.RejectChange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The Pending Approvals queue, as the web's /admin/approvals: one status at a time. Approve and reject run the web's
 * own actions on the server; after either the queue and its counts reload.
 */
class ApprovalsViewModel(private val api: ApiClient) : ViewModel() {
    private val _status = MutableStateFlow("pending")
    val status: StateFlow<String> = _status

    private val _counts = MutableStateFlow<ApprovalCounts?>(null)
    val counts: StateFlow<ApprovalCounts?> = _counts

    val list = PagedList<ApprovalItem>(viewModelScope) { page ->
        val result = api.searchApprovals(ApprovalSearch(status = _status.value, page = page, limit = PAGE_SIZE))
        _counts.value = result.counts
        Page(result.items, result.total)
    }

    init {
        list.reload()
    }

    val actions = ActionRunner(viewModelScope)

    fun approve(item: ApprovalItem, note: String, acknowledgeStale: Boolean, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.approveChange(item.id, ApproveChange(note.ifEmpty { null }, acknowledgeStale)) }, onError) { onDone(); list.refresh() }

    fun reject(item: ApprovalItem, note: String, onError: (ActionError) -> Unit, onDone: () -> Unit) =
        actions.run({ api.rejectChange(item.id, RejectChange(note)) }, onError) { onDone(); list.refresh() }

    fun setStatus(status: String) {
        if (_status.value == status) return
        _status.value = status
        list.reload()
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
