package com.carvolf.volfconsole.app.users

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmCheckbox
import com.carvolf.volfconsole.app.ghostm.components.GmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmOption
import com.carvolf.volfconsole.app.ghostm.components.GmRadioGroup
import com.carvolf.volfconsole.app.ghostm.components.GmSelectField
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.master.FormAlert
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.Loaded
import com.carvolf.volfconsole.shared.api.AdminAccessInput
import com.carvolf.volfconsole.shared.api.AdminRow
import com.carvolf.volfconsole.shared.api.AdminOptions

/** The web's console areas, in its order (packages/config PLATFORM_AREAS). */
internal val AREA_LABELS = linkedMapOf(
    "garages" to "Garages", "approvals" to "Pending Approvals", "plans" to "Plans", "features" to "Garage Features",
    "vehicle_master" to "Vehicle Master", "service_master" to "Service Master", "locations" to "Locations",
    "parts_master" to "Parts Master", "admins" to "Admin Users", "branding" to "Branding",
)

/** "" in the console-role picker: the areas are ticked one by one. */
private const val OWN_AREAS = ""

/**
 * Change one admin's console access, as the web's Admin Users form: Super Admin (every area), or Admin following a
 * console role or with areas ticked. Name and personal details aren't here: they stay on the web. [options] are the
 * console roles, loaded when the form opens.
 */
@Composable
internal fun AccessFormDialog(
    admin: AdminRow,
    options: Loaded<AdminOptions>,
    busy: Boolean,
    error: ActionError?,
    onSave: (AdminAccessInput) -> Unit,
    onDismiss: () -> Unit,
) {
    var role by remember { mutableStateOf(admin.role) }
    var consoleRole by remember { mutableStateOf(admin.platformRoleId ?: OWN_AREAS) }
    var areas by remember { mutableStateOf(admin.areas.toSet()) }
    val roles = (options as? Loaded.Ready)?.data?.roles.orEmpty()
    val chosenRole = roles.firstOrNull { it.id == consoleRole }
    val isAdmin = role == "admin"
    val ready = !isAdmin || consoleRole != OWN_AREAS || areas.isNotEmpty()

    GmDialog(
        "Edit Access",
        onDismiss = { if (!busy) onDismiss() },
        description = "What ${admin.name} can open in the console. Name and contact details are changed on the web.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                "Save",
                onClick = {
                    onSave(
                        AdminAccessInput(
                            role = role,
                            areas = if (isAdmin && consoleRole == OWN_AREAS) AREA_LABELS.keys.filter { it in areas } else emptyList(),
                            platformRoleId = if (isAdmin) consoleRole else OWN_AREAS,
                        ),
                    )
                },
                enabled = ready,
                loading = busy,
            )
        },
    ) {
        FormAlert(error, "role", "areas", "platformRoleId")
        GmRadioGroup(
            listOf(
                GmOption("super_admin", "Super Admin", "Every area, and manages console users, plans and settings."),
                GmOption("admin", "Admin", "Only the areas below."),
            ),
            selected = role,
            onSelect = { role = it },
            label = "Role",
            error = error?.fields?.get("role"),
            enabled = !busy,
        )
        if (isAdmin) {
            GmSelectField(
                listOf(GmOption(OWN_AREAS, "None: choose areas")) + roles.map { GmOption(it.id, it.name) },
                consoleRole,
                onSelect = { consoleRole = it },
                label = "Console Role",
                helper = when {
                    options is Loaded.Loading -> "Loading console roles…"
                    chosenRole != null -> "Opens ${chosenRole.areas.joinToString(", ") { AREA_LABELS[it] ?: it }.ifEmpty { "no areas" }}. Change a role's areas on the web."
                    else -> "Console roles are set up in Console Settings on the web."
                },
                error = error?.fields?.get("platformRoleId"),
                enabled = !busy,
            )
            if (consoleRole == OWN_AREAS) {
                Text("Areas", style = GmType.label, color = GmTheme.colors.textPrimary)
                AREA_LABELS.forEach { (key, label) ->
                    GmCheckbox(key in areas, { on -> areas = if (on) areas + key else areas - key }, label = label, enabled = !busy)
                }
                error?.fields?.get("areas")?.let { Text(it, style = GmType.bodySmall, color = GmTheme.colors.errorText) }
            }
        }
    }
}
