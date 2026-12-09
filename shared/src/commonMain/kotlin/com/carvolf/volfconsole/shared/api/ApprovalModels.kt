package com.carvolf.volfconsole.shared.api

import kotlinx.serialization.Serializable

/** POST /approvals/search: one page of the Pending Approvals queue. [status] is pending, approved or rejected. */
@Serializable
data class ApprovalSearch(val status: String = "pending", val page: Int = 1, val limit: Int = 20)

/** A value as the web's Current / Requested table shows it, already formatted by the server. */
@Serializable
data class ShownValue(val text: String, val mono: Boolean = false, val empty: Boolean = false)

@Serializable
data class ApprovalGarage(val id: String, val name: String, val code: String)

/** One change a garage asked CarVolf to make. */
@Serializable
data class ApprovalItem(
    val id: String,
    val status: String,
    val garage: ApprovalGarage,
    val branchName: String? = null,
    /** "Name Change", "GSTIN Change", "Address Change" or "Plan Upgrade". */
    val type: String,
    /** The field, as "Garage Name" or "Registered Address". */
    val label: String,
    val requestedBy: String? = null,
    val createdAt: String,
    val reviewedBy: String? = null,
    val reviewedAt: String? = null,
    val reviewNote: String? = null,
    val fileName: String? = null,
    val current: ShownValue,
    val requested: ShownValue,
    /** The value when the request was filed; shown when it differs from [current] ([stale]). */
    val filed: ShownValue,
    val stale: Boolean = false,
    val targetMissing: Boolean = false,
    /** Why the requested value would be refused today, if it would. */
    val invalid: String? = null,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class ApprovalCounts(val pending: Int = 0, val approved: Int = 0, val rejected: Int = 0)

@Serializable
data class ApprovalPage(
    val items: List<ApprovalItem> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val counts: ApprovalCounts = ApprovalCounts(),
)
