package com.carvolf.volfconsole.app.sections

import androidx.compose.ui.graphics.vector.ImageVector
import com.carvolf.volfconsole.app.ghostm.GmIcons

/**
 * One area of the console, mirroring the web console's `/admin/<path>` (apps/volfconsole in BMS-CarVolf).
 * [tab] areas sit in the bottom navigation; the rest open from Account → Console.
 */
enum class ConsoleSection(
    val title: String,
    val description: String,
    val webPath: String,
    val icon: ImageVector,
    val tab: Boolean,
) {
    Garages("Garages", "Onboard garages, see their status, plan and branches.", "garages", GmIcons.Store, tab = true),
    Approvals("Approvals", "Review and approve requests from garages.", "approvals", GmIcons.ClipboardCheck, tab = true),
    Plans("Plans", "Subscriptions, add-ons and module access.", "plans", GmIcons.Package, tab = true),
    Master("Master Data", "Vehicles, parts, services and locations shared by every garage.", "master", GmIcons.Car, tab = true),
    Features("Features", "Turn features on or off across the platform.", "features", GmIcons.Settings, tab = false),
    Users("Console Users", "Who can sign in to the console, and their roles.", "users", GmIcons.Users, tab = false),
    Branding("Branding", "CarVolf's logo and colours on the platform.", "branding", GmIcons.Palette, tab = false),
    ;

    companion object {
        val tabs = entries.filter { it.tab }
        val more = entries.filterNot { it.tab }
        fun byName(name: String) = entries.firstOrNull { it.name == name }
    }
}
