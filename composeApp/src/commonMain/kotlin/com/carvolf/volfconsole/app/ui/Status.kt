package com.carvolf.volfconsole.app.ui

import com.carvolf.volfconsole.app.ghostm.GmIcons

import androidx.compose.ui.graphics.vector.ImageVector

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.tokens.Tone

/*
 * Domain status → label and tone, copied from the web's apps/garage/src/config/status.ts so a status reads
 * and looks the same in both apps. Add new statuses here (web first), never inline in a screen.
 * Web colours map to tones one to one: neutral, info, pending, warning, success, error.
 */

/** One status group from status.ts: stored key → label and tone. Unknown keys read as humanised, neutral. */
class StatusGroup internal constructor(private val entries: Map<String, Pair<String, Tone>>) {
    fun label(key: String): String = entries[key]?.first ?: key.humanised()
    fun tone(key: String): Tone = entries[key]?.second ?: Tone.Neutral
    /** Every key in the web's order, for filters and selects. */
    val keys: List<String> get() = entries.keys.toList()
}

private fun group(vararg entries: Pair<String, Pair<String, Tone>>) = StatusGroup(linkedMapOf(*entries))
infix fun String.tone(tone: Tone) = this to tone

/**
 * A status group that status.ts doesn't have yet (sample module screens: leads, appointments…). Declare it
 * at the top of the module file, never inside a composable, so it's easy to find; once the web adds the
 * group, move it into [Statuses] with the web's labels and colours and delete this one.
 */
fun localStatusGroup(vararg entries: Pair<String, Pair<String, Tone>>) = StatusGroup(linkedMapOf(*entries))

/** The status groups of status.ts, same names. */
object Statuses {
    /** The visit (job.stage): one Job ID from arrival to exit. */
    val jobStage = group(
        "checked_in" to ("Checked In" tone Tone.Info), "inspection" to ("Inspection" tone Tone.Info),
        "estimate" to ("Estimate" tone Tone.Warning), "in_service" to ("In Service" tone Tone.Info),
        "quality_check" to ("Quality Check" tone Tone.Pending), "ready_for_delivery" to ("Ready for Delivery" tone Tone.Success),
        "delivered" to ("Delivered" tone Tone.Neutral), "rwr" to ("RWR" tone Tone.Error), "cancelled" to ("Cancelled" tone Tone.Neutral),
    )

    /** Job card lifecycle (work_order.status). */
    val workOrderStatus = group(
        "received" to ("Received" tone Tone.Neutral), "in_progress" to ("In Progress" tone Tone.Info),
        "awaiting_parts" to ("Awaiting Parts" tone Tone.Warning), "paused" to ("Paused" tone Tone.Neutral),
        "awaiting_qc" to ("Awaiting QC" tone Tone.Pending), "completed" to ("Completed" tone Tone.Success),
        "delivered" to ("Delivered" tone Tone.Neutral), "rwr" to ("RWR" tone Tone.Error), "cancelled" to ("Cancelled" tone Tone.Neutral),
    )

    val inspectionStatus = group("draft" to ("In Progress" tone Tone.Info), "completed" to ("Completed" tone Tone.Success))

    val inspectionResult = group("ok" to ("OK" tone Tone.Success), "attention" to ("Attention" tone Tone.Warning), "issue" to ("Issue" tone Tone.Error))

    val partAvailability = group(
        "available" to ("Available" tone Tone.Success), "reserved" to ("Reserved" tone Tone.Info),
        "issued" to ("Issued" tone Tone.Success), "pending" to ("Pending" tone Tone.Warning),
    )

    /** A job card part line: held or fitted from stock, or some still to arrive. */
    val lineStock = group("in_stock" to ("In Stock" tone Tone.Success), "out_of_stock" to ("Out of Stock" tone Tone.Error))

    val qcResult = group("pass" to ("Passed" tone Tone.Success), "fail" to ("Failed" tone Tone.Error))

    val priorityTag = group("low" to ("Low" tone Tone.Neutral), "medium" to ("Medium" tone Tone.Warning), "high" to ("High" tone Tone.Error))

    val estimateStatus = group(
        "draft" to ("Draft" tone Tone.Neutral), "sent" to ("Awaiting Approval" tone Tone.Info),
        "approved" to ("Approved" tone Tone.Success), "rejected" to ("Rejected" tone Tone.Error),
        "expired" to ("Expired" tone Tone.Warning),
    )

    val invoiceStatus = group(
        "paid" to ("Paid" tone Tone.Success), "partial" to ("Partial" tone Tone.Warning),
        "unpaid" to ("Unpaid" tone Tone.Neutral), "overdue" to ("Overdue" tone Tone.Error),
    )

    val stockStatus = group("in_stock" to ("In Stock" tone Tone.Success), "low_stock" to ("Low Stock" tone Tone.Warning), "out_of_stock" to ("Out of Stock" tone Tone.Error))

    val purchaseOrderStatus = group(
        "draft" to ("Draft" tone Tone.Neutral), "pending" to ("Pending" tone Tone.Info),
        "partially_received" to ("Partially Received" tone Tone.Warning), "received" to ("Received" tone Tone.Success),
        "cancelled" to ("Cancelled" tone Tone.Neutral),
    )

    /** Markers (Primary, Default, OEM, You, System) name a fact, not a state. */
    val markerTone: Tone = Tone.Neutral

    /** Any on/off record: suppliers, bays, add-ons, branch rows, vehicles on a customer. */
    val activeState = group("active" to ("Active" tone Tone.Success), "inactive" to ("Inactive" tone Tone.Neutral))

    val visibilityState = group("public" to ("Public" tone Tone.Success), "hidden" to ("Hidden" tone Tone.Neutral))

    /** A feature switch as it applies to one garage. */
    val switchState = group("on" to ("On" tone Tone.Success), "off" to ("Off" tone Tone.Neutral))

    /** Invoice tags: payment states plus Draft, Void and Pay Later. */
    val invoiceTag = group(
        "paid" to ("Paid" tone Tone.Success), "partial" to ("Partial" tone Tone.Warning),
        "unpaid" to ("Unpaid" tone Tone.Neutral), "overdue" to ("Overdue" tone Tone.Error),
        "draft" to ("Draft" tone Tone.Neutral), "void" to ("Void" tone Tone.Neutral), "pay_later" to ("Pay Later" tone Tone.Info),
    )

    /** The bill on a vehicle waiting for delivery. */
    val billState = group(
        "paid" to ("Paid" tone Tone.Success), "partial" to ("Partial" tone Tone.Warning), "unpaid" to ("Unpaid" tone Tone.Neutral),
        "pay_later" to ("Pay Later" tone Tone.Info), "not_issued" to ("Not Issued" tone Tone.Neutral),
    )

    val deliveryStatus = group(
        "ready" to ("Ready for Delivery" tone Tone.Success), "gate_pass_issued" to ("Gate Pass Issued" tone Tone.Info),
        "delivered" to ("Delivered" tone Tone.Neutral),
    )

    val rwrCaseStatus = group("awaiting" to ("Awaiting Handover" tone Tone.Warning), "handed_back" to ("Handed Back" tone Tone.Success))

    val vehicleStatus = group("in_workshop" to ("In Workshop" tone Tone.Info), "active" to ("Active" tone Tone.Success), "inactive" to ("Inactive" tone Tone.Neutral))

    /** Document reminders (insurance, PUC, warranty, next service). */
    val reminderStatus = group(
        "not_set" to ("Not Set" tone Tone.Neutral), "expired" to ("Expired" tone Tone.Error),
        "due" to ("Due" tone Tone.Warning), "ok" to ("OK" tone Tone.Success),
    )

    /** Staff members, branches and console admins. */
    val recordStatus = group("active" to ("Active" tone Tone.Success), "invited" to ("Invited" tone Tone.Warning), "disabled" to ("Disabled" tone Tone.Neutral))

    val loginState = group("active" to ("Can Sign In" tone Tone.Success), "pending" to ("Invite Pending" tone Tone.Warning), "none" to ("No Login" tone Tone.Neutral))

    val roleType = group("system" to ("System" tone Tone.Neutral), "custom" to ("Custom" tone Tone.Neutral))

    val garageStatus = group(
        "pending" to ("Pending Approval" tone Tone.Warning), "trial" to ("Trial" tone Tone.Info),
        "active" to ("Active" tone Tone.Success), "inactive" to ("Inactive" tone Tone.Neutral), "suspended" to ("Suspended" tone Tone.Error),
    )

    val subscriptionStatus = group(
        "trialing" to ("Trial" tone Tone.Info), "active" to ("Active" tone Tone.Success),
        "past_due" to ("Past Due" tone Tone.Error), "cancelled" to ("Cancelled" tone Tone.Neutral), "expired" to ("Expired" tone Tone.Neutral),
    )

    val planBadge = group("popular" to ("Popular" tone Tone.Neutral), "current" to ("Current" tone Tone.Info), "infinite" to ("Infinite" tone Tone.Neutral))

    val approvalStatus = group("pending" to ("Pending" tone Tone.Warning), "approved" to ("Approved" tone Tone.Success), "rejected" to ("Rejected" tone Tone.Error))

    /** Shared master data rows (vehicles, services, parts, locations). */
    val masterStatus = group("active" to ("Active" tone Tone.Success), "inactive" to ("Inactive" tone Tone.Neutral), "upcoming" to ("Upcoming" tone Tone.Neutral))

    val priceSync = group("matches" to ("Matches" tone Tone.Success), "changed" to ("Changed" tone Tone.Warning))

    val severityTag = group("info" to ("Info" tone Tone.Info), "warning" to ("Warning" tone Tone.Warning), "critical" to ("Critical" tone Tone.Error))

    val attendanceDay = group(
        "present" to ("Present" tone Tone.Success), "late" to ("Late" tone Tone.Warning), "overtime" to ("Overtime" tone Tone.Success),
        "half_day" to ("Half Day" tone Tone.Pending), "absent" to ("Absent" tone Tone.Error), "leave" to ("On Leave" tone Tone.Info),
        "week_off" to ("Week Off" tone Tone.Neutral), "holiday" to ("Holiday" tone Tone.Neutral),
    )

    val leaveStatus = group(
        "pending" to ("Pending" tone Tone.Warning), "approved" to ("Approved" tone Tone.Success),
        "rejected" to ("Rejected" tone Tone.Error), "cancelled" to ("Cancelled" tone Tone.Neutral),
    )
}

/**
 * A status from [group] as a badge, with its tone's icon: the label always shows, so neither colour nor icon is the
 * only signal.
 */
@Composable
fun StatusBadge(group: StatusGroup, key: String, modifier: Modifier = Modifier) {
    val tone = group.tone(key)
    GmStatusBadge(group.label(key), tone, modifier, icon = statusIcon(tone))
}

/** The Lucide icon a status badge of [tone] carries; neutral statuses (Inactive, Hidden, Cancelled) have none. */
fun statusIcon(tone: Tone): ImageVector? = when (tone) {
    Tone.Success -> GmIcons.CircleCheck
    Tone.Info -> GmIcons.Info
    Tone.Pending -> GmIcons.Clock
    Tone.Warning -> GmIcons.TriangleAlert
    Tone.Error -> GmIcons.CircleAlert
    Tone.Neutral -> null
}

private fun String.humanised() = replace('_', ' ').split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

fun workOrderLabel(status: String) = Statuses.workOrderStatus.label(status)

@Composable
fun WorkOrderBadge(status: String, modifier: Modifier = Modifier) = StatusBadge(Statuses.workOrderStatus, status, modifier)

@Composable
fun PartBadge(availability: String, modifier: Modifier = Modifier) = StatusBadge(Statuses.partAvailability, availability, modifier)
