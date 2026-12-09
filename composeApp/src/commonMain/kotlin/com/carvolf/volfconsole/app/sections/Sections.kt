package com.carvolf.volfconsole.app.sections

import androidx.compose.ui.graphics.vector.ImageVector
import com.carvolf.volfconsole.app.ghostm.GmIcons

/**
 * One area of the console, mirroring the web console's `/admin/<path>` (apps/volfconsole in BMS-CarVolf).
 * [tab] areas sit in the bottom navigation; the rest open from Account → Console. [areas] are the console areas
 * (`platform_admin.areas` on the server) that open it: an Admin sees an area with any of them, a Super Admin sees all.
 * [connected] areas have real screens on the console app's API; the rest still say "Not Connected Yet".
 */
enum class ConsoleSection(
    val title: String,
    val description: String,
    val webPath: String,
    val icon: ImageVector,
    val tab: Boolean,
    val areas: List<String>,
    val connected: Boolean = false,
) {
    Garages("Garages", "Onboard garages, see their status, plan and branches.", "garages", GmIcons.Store, tab = true, areas = listOf("garages"), connected = true),
    Approvals("Approvals", "Review and approve requests from garages.", "approvals", GmIcons.ClipboardCheck, tab = true, areas = listOf("approvals"), connected = true),
    Plans("Plans", "Subscriptions, add-ons and module access.", "plans", GmIcons.Package, tab = true, areas = listOf("plans"), connected = true),
    Master(
        "Master Data", "Vehicles, parts, services and locations shared by every garage.", "master", GmIcons.Car, tab = true,
        areas = listOf("vehicle_master", "service_master", "locations", "parts_master"), connected = true,
    ),
    Features("Features", "Turn features on or off across the platform.", "features", GmIcons.Settings, tab = false, areas = listOf("features"), connected = true),
    Users("Console Users", "Who can sign in to the console, and their roles.", "users", GmIcons.Users, tab = false, areas = listOf("admins"), connected = true),
    Branding("Branding", "CarVolf's logo and colours on the platform.", "branding", GmIcons.Palette, tab = false, areas = listOf("branding"), connected = true),
    ;

    /** Whether an admin with [granted] areas may open this one. Null means no session (the debug demo): every area. */
    fun openTo(granted: List<String>?): Boolean = granted == null || areas.any { it in granted }

    companion object {
        val tabs = entries.filter { it.tab }
        val more = entries.filterNot { it.tab }
        fun byName(name: String) = entries.firstOrNull { it.name == name }
    }
}
