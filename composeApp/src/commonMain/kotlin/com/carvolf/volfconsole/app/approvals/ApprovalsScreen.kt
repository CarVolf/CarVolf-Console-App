package com.carvolf.volfconsole.app.approvals

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.GmRecordCard
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmButtonRow
import com.carvolf.volfconsole.app.ghostm.components.GmCheckbox
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmFilterChip
import com.carvolf.volfconsole.app.ghostm.components.GmKeyValue
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmToastHost
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ui.ActionDialog
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.PagedListView
import com.carvolf.volfconsole.app.ui.StatusBadge
import com.carvolf.volfconsole.app.ui.Statuses
import com.carvolf.volfconsole.app.ui.formatDate
import com.carvolf.volfconsole.shared.api.ApprovalItem
import org.koin.compose.viewmodel.koinViewModel

private val STATUSES = listOf("pending", "approved", "rejected")

private val EMPTY = mapOf(
    "pending" to "No changes waiting. Garage name, GSTIN, registered address and plan upgrade requests appear here when a garage files them.",
    "approved" to "No approved changes yet.",
    "rejected" to "No rejected changes.",
)

/** Which dialog is open, for which request. */
private sealed interface Decision {
    val item: ApprovalItem
    data class Approve(override val item: ApprovalItem) : Decision
    data class Reject(override val item: ApprovalItem) : Decision
}

/** The Approvals tab: what garages asked CarVolf to change. Approve or reject each pending request. */
@Composable
fun ApprovalsScreen(viewModel: ApprovalsViewModel = koinViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val state by viewModel.list.state.collectAsStateWithLifecycle()
    val busy by viewModel.actions.busy.collectAsStateWithLifecycle()
    val toasts = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.actions.toasts.collect { toasts.showSnackbar(it) } }
    var open by remember { mutableStateOf<Decision?>(null) }
    var error by remember { mutableStateOf<ActionError?>(null) }
    val close = { open = null; error = null }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = GmSpacing.page).padding(top = GmSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm),
            ) {
                STATUSES.forEach { key ->
                    val count = counts?.let { c -> when (key) { "pending" -> c.pending; "approved" -> c.approved; else -> c.rejected } }
                    GmFilterChip(Statuses.approvalStatus.label(key), selected = status == key, onClick = { viewModel.setStatus(key) }, count = count, icon = when (key) { "pending" -> GmIcons.Clock; "approved" -> GmIcons.CircleCheck; else -> GmIcons.CircleAlert })
                }
            }
            PagedListView(
                list = viewModel.list,
                state = state,
                key = { it.id },
                empty = EMPTY.getValue(status),
                emptyIcon = GmIcons.ClipboardCheck,
            ) { item ->
                ApprovalCard(item, onApprove = { open = Decision.Approve(item) }, onReject = { open = Decision.Reject(item) })
            }
        }
        GmToastHost(toasts, Modifier.align(Alignment.BottomCenter).padding(GmSpacing.page))
    }

    when (val d = open) {
        is Decision.Approve -> ApproveDialog(d.item, busy, error, onDismiss = close) { note, acknowledge ->
            viewModel.approve(d.item, note, acknowledge, onError = { error = it }, onDone = close)
        }
        is Decision.Reject -> ActionDialog(
            title = "Reject ${d.item.label} change?",
            description = "The current value stays. The note is kept with the request and in the garage's activity log.",
            confirmLabel = "Reject Change",
            fieldLabel = "Reason",
            required = true,
            fieldKey = "note",
            busy = busy,
            error = error,
            onConfirm = { note -> viewModel.reject(d.item, note, onError = { error = it }, onDone = close) },
            onDismiss = close,
        )
        null -> Unit
    }
}

/**
 * Approve, with an optional note. A request whose current value changed after it was filed needs the replacement
 * acknowledged first, as on the web; if the server finds it stale only now, the box appears then.
 */
@Composable
private fun ApproveDialog(item: ApprovalItem, busy: Boolean, error: ActionError?, onDismiss: () -> Unit, onConfirm: (String, Boolean) -> Unit) {
    val stale = item.stale || error?.fields?.containsKey("stale") == true
    var acknowledged by remember { mutableStateOf(false) }
    val where = listOfNotNull(item.garage.name, item.branchName).joinToString(" · ")
    ActionDialog(
        title = "Approve ${item.label} change?",
        description = "$where gets ${item.requested.text} straight away.",
        confirmLabel = "Approve Change",
        fieldLabel = "Note",
        helper = "Optional. Kept with the request.",
        fieldKey = "note",
        busy = busy,
        error = error?.takeUnless { it.fields.containsKey("stale") && acknowledged },
        confirmEnabled = !stale || acknowledged,
        onConfirm = { note -> onConfirm(note, stale && acknowledged) },
        onDismiss = onDismiss,
        extra = if (stale) {
            { GmCheckbox(acknowledged, { acknowledged = it }, label = "Replace the current value ${item.current.text}, which changed after the request was filed.") }
        } else null,
    )
}

@Composable
private fun ApprovalCard(item: ApprovalItem, onApprove: () -> Unit, onReject: () -> Unit) {
    val where = listOfNotNull(item.garage.code, item.branchName).joinToString(" · ")
    GmRecordCard(
        item.garage.name,
        Modifier.fillMaxWidth().padding(top = GmSpacing.stack),
        code = where,
        badges = { StatusBadge(Statuses.approvalStatus, item.status) },
        subtitle = item.type,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
            if (item.status == "pending") {
                GmKeyValue("Current ${item.label}", item.current.text, mono = item.current.mono)
                if (item.stale) GmKeyValue("When Filed", item.filed.text, mono = item.filed.mono)
            } else {
                GmKeyValue("Previous ${item.label}", item.filed.text, mono = item.filed.mono)
            }
            GmKeyValue("Requested", item.requested.text, mono = item.requested.mono)
            GmDivider()
            GmKeyValue("Requested By", listOfNotNull(item.requestedBy, formatDate(item.createdAt)).joinToString(", "))
            if (item.reviewedAt != null) {
                GmKeyValue(if (item.status == "approved") "Approved By" else "Rejected By", listOfNotNull(item.reviewedBy, formatDate(item.reviewedAt)).joinToString(", "))
            }
            item.reviewNote?.let { GmKeyValue("Note", it) }
            item.fileName?.let { GmKeyValue("File", it) }
            if (item.targetMissing) GmAlert("The garage or branch this request is for no longer exists. Reject the request.", tone = Tone.Warning)
            if (item.stale) GmAlert("The value changed after this request was filed.", tone = Tone.Warning)
            item.invalid?.let { GmAlert(it, tone = Tone.Error, title = "Can't be approved as filed") }
            item.warnings.forEach { GmAlert(it, tone = Tone.Warning) }
            if (item.status == "pending") {
                // Both Outline: a list of cards has no single main action. A request that can't be applied as filed
                // can only be rejected, as on the web.
                val blocked = item.targetMissing || item.invalid != null
                GmButtonRow(Modifier.fillMaxWidth().padding(top = GmSpacing.xs)) {
                    GmButton("Reject", onClick = onReject, variant = ButtonVariant.Outline)
                    GmButton("Approve", onClick = onApprove, variant = ButtonVariant.Outline, enabled = !blocked)
                }
            }
        }
    }
}
