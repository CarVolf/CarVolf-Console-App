package com.carvolf.volfconsole.app.plans

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.FieldKind
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmCheckbox
import com.carvolf.volfconsole.app.ghostm.components.GmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmOption
import com.carvolf.volfconsole.app.ghostm.components.GmSelectField
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.components.GmTextField
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.master.FormAlert
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.formatRupees
import com.carvolf.volfconsole.shared.api.AddonInput
import com.carvolf.volfconsole.shared.api.AddonItem
import com.carvolf.volfconsole.shared.api.BillingCycles
import com.carvolf.volfconsole.shared.api.PlanInput
import com.carvolf.volfconsole.shared.api.PlanItem
import com.carvolf.volfconsole.shared.api.forItsCycle
import com.carvolf.volfconsole.shared.api.paiseToRupeeInput

/*
 * Add and edit forms for plans and add-ons, as the web's Plans pages (plan-dialog.tsx, addons-table.tsx). Prices go to
 * the server as rupees in text and limits as text, "" for contact sales or unlimited: the server's schema (the web's
 * own) parses and checks them. These limits only stop typing past what it accepts.
 */

/** The add-on units, as the web's ADDON_UNITS. */
internal val ADDON_UNITS = listOf(
    "month" to "Per Month",
    "user" to "Per User",
    "branch" to "Per Branch",
    "booking" to "Per Booking",
    "credit_pack" to "Per Credit Pack",
    "gb" to "Per GB",
)

private val CYCLE_OPTIONS: List<GmOption<String?>> = BillingCycles.all.map { GmOption(it, BillingCycles.label(it)) }

/** Kept by plans made before 24 Dec 2026 until one cycle is chosen; a new plan can't have it. */
private val BOTH_CYCLES = GmOption<String?>(null, "Monthly and Yearly")

internal fun addonUnitLabel(unit: String) = ADDON_UNITS.firstOrNull { it.first == unit }?.second ?: unit.replace('_', ' ')

private const val CODE_MAX = 32
private const val PLAN_NAME_MAX = 60
private const val ADDON_NAME_MAX = 80
private const val DESCRIPTION_MAX = 300
private const val PRICE_MAX = 12
private const val COUNT_MAX = 8

/** Codes are stored lowercase; typing capitals would only be lowercased by the server. */
private val lowercase: InputTransformation = InputTransformation {
    val typed = asCharSequence().toString()
    val lower = typed.lowercase()
    if (lower != typed) replace(0, length, lower)
}

private fun TextFieldBuffer.digitsOnly(decimal: Boolean) {
    val typed = asCharSequence().toString()
    val kept = typed.filter { it.isDigit() || (decimal && it == '.') }
    if (kept != typed) replace(0, length, kept)
}

private val wholeNumber: InputTransformation = InputTransformation { digitsOnly(decimal = false) }
private val rupees: InputTransformation = InputTransformation { digitsOnly(decimal = true) }

private fun TextFieldState.value() = text.toString().trim()

/**
 * Add a plan ([plan] null) or edit one. [addons] are the add-ons a plan can offer: a new plan starts with every active
 * one ticked, as on the web. [nextSortOrder] is a new plan's display order.
 */
@Composable
internal fun PlanFormDialog(
    plan: PlanItem?,
    addons: List<AddonItem>,
    nextSortOrder: Int,
    busy: Boolean,
    error: ActionError?,
    onSave: (PlanInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val name = rememberTextFieldState(plan?.name.orEmpty())
    val code = rememberTextFieldState(plan?.code.orEmpty())
    val description = rememberTextFieldState(plan?.description.orEmpty())
    var billingCycle by remember { mutableStateOf(if (plan == null) BillingCycles.MONTHLY else plan.billingCycle) }
    val infinite = billingCycle == BillingCycles.INFINITE
    val priceMonthly = rememberTextFieldState(paiseToRupeeInput(plan?.priceMonthly))
    val priceYearly = rememberTextFieldState(paiseToRupeeInput(plan?.priceYearly))
    val maxBranches = rememberTextFieldState(plan?.maxBranches?.toString().orEmpty())
    val maxStaff = rememberTextFieldState(plan?.maxStaff?.toString().orEmpty())
    val maxVehicles = rememberTextFieldState(plan?.maxVehiclesPerMonth?.toString().orEmpty())
    val trialDays = rememberTextFieldState(plan?.trialDays?.toString() ?: "30")
    val sortOrder = rememberTextFieldState((plan?.sortOrder ?: nextSortOrder).toString())
    var popular by remember { mutableStateOf(plan?.isPopular ?: false) }
    var public by remember { mutableStateOf(plan?.isPublic ?: true) }
    var active by remember { mutableStateOf(plan?.isActive ?: true) }
    // An older server sends no add-on ids: the checkboxes are left out and an edit keeps the plan's add-ons.
    val knowsAddons = plan == null || plan.addonIds != null
    var ticked by remember { mutableStateOf(plan?.addonIds?.toSet() ?: addons.filter { it.isActive }.map { it.id }.toSet()) }
    val ready = name.value().isNotEmpty() && code.value().isNotEmpty() && (infinite || trialDays.value().isNotEmpty()) && sortOrder.value().isNotEmpty()
    val field = { key: String -> error?.fields?.get(key) }

    GmDialog(
        if (plan == null) "Add Plan" else "Edit Plan",
        onDismiss = { if (!busy) onDismiss() },
        description = "What garages pay, the limits that come with it, and the add-ons they can buy on top.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                if (plan == null) "Add Plan" else "Save",
                onClick = {
                    onSave(
                        PlanInput(
                            code = code.value(),
                            name = name.value(),
                            description = description.value(),
                            billingCycle = billingCycle,
                            priceMonthly = priceMonthly.value(),
                            priceYearly = priceYearly.value(),
                            maxBranches = maxBranches.value(),
                            maxStaff = maxStaff.value(),
                            maxVehiclesPerMonth = maxVehicles.value(),
                            trialDays = trialDays.value(),
                            sortOrder = sortOrder.value(),
                            isPopular = popular,
                            isPublic = public,
                            isActive = active,
                            addonIds = if (knowsAddons) addons.map { it.id }.filter { it in ticked } else null,
                        ).forItsCycle(),
                    )
                },
                enabled = ready,
                loading = busy,
            )
        },
    ) {
        FormAlert(
            error, "name", "code", "description", "billingCycle", "priceMonthly", "priceYearly", "maxBranches",
            "maxStaff", "maxVehiclesPerMonth", "trialDays", "sortOrder", "addonIds",
        )
        GmTextField(
            name, label = "Plan Name", required = true, kind = FieldKind.Name, error = field("name"), enabled = !busy,
            inputTransformation = InputTransformation.maxLengthTrim(PLAN_NAME_MAX),
        )
        GmTextField(
            code, label = "Code", required = true, kind = FieldKind.Email, error = field("code"),
            enabled = !busy && plan?.everUsed != true,
            helper = if (plan?.everUsed == true) "Locked: garages have used this plan." else "Lowercase letters, digits or _. Stored on subscriptions; can't change once garages use it.",
            inputTransformation = lowercase.then(InputTransformation.maxLengthTrim(CODE_MAX)),
        )
        GmTextField(
            description, label = "Description", optional = true, error = field("description"), enabled = !busy, lines = 3,
            inputTransformation = InputTransformation.maxLengthTrim(DESCRIPTION_MAX),
        )
        GmSelectField(
            if (plan != null && plan.billingCycle == null) CYCLE_OPTIONS + BOTH_CYCLES else CYCLE_OPTIONS, billingCycle,
            onSelect = { billingCycle = it }, label = "Billing Cycle", required = true, error = field("billingCycle"), enabled = !busy,
            helper = if (infinite) "Internal use: free, never expires, and garages can't see it." else null,
        )
        if (BillingCycles.offers(billingCycle, BillingCycles.MONTHLY)) {
            GmTextField(
                priceMonthly, label = "Monthly Price", prefix = "₹", kind = FieldKind.Decimal, error = field("priceMonthly"), enabled = !busy,
                helper = "GST included. Blank for contact sales.", inputTransformation = rupees.then(InputTransformation.maxLengthTrim(PRICE_MAX)),
            )
        }
        if (BillingCycles.offers(billingCycle, BillingCycles.YEARLY)) {
            GmTextField(
                priceYearly, label = "Yearly Price per Month", prefix = "₹", kind = FieldKind.Decimal, error = field("priceYearly"), enabled = !busy,
                helper = "GST included. The monthly rate; garages pay 12 months at once. Blank for contact sales.",
                inputTransformation = rupees.then(InputTransformation.maxLengthTrim(PRICE_MAX)),
            )
        }
        GmTextField(
            maxBranches, label = "Branches", kind = FieldKind.Number, error = field("maxBranches"), enabled = !busy,
            helper = "Blank for unlimited.", inputTransformation = wholeNumber.then(InputTransformation.maxLengthTrim(COUNT_MAX)),
        )
        GmTextField(
            maxStaff, label = "Staff Logins", kind = FieldKind.Number, error = field("maxStaff"), enabled = !busy,
            helper = "Blank for unlimited.", inputTransformation = wholeNumber.then(InputTransformation.maxLengthTrim(COUNT_MAX)),
        )
        GmTextField(
            maxVehicles, label = "Vehicles per Month", kind = FieldKind.Number, error = field("maxVehiclesPerMonth"), enabled = !busy,
            helper = "Blank for unlimited.", inputTransformation = wholeNumber.then(InputTransformation.maxLengthTrim(COUNT_MAX)),
        )
        if (!infinite) {
            GmTextField(
                trialDays, label = "Trial Days", required = true, kind = FieldKind.Number, error = field("trialDays"), enabled = !busy,
                helper = "0 to 90.", inputTransformation = wholeNumber.then(InputTransformation.maxLengthTrim(2)),
            )
        }
        GmTextField(
            sortOrder, label = "Display Order", required = true, kind = FieldKind.Number, error = field("sortOrder"), enabled = !busy,
            helper = "0 to 99, lowest first.", inputTransformation = wholeNumber.then(InputTransformation.maxLengthTrim(2)),
        )
        if (!infinite) GmSwitch(popular, { popular = it }, label = "Popular", description = "Marked as the plan most garages pick.", enabled = !busy)
        if (!infinite) GmSwitch(public, { public = it }, label = "Public", description = "Shown on the pricing page. Off keeps it for garages you put on it.", enabled = !busy)
        GmSwitch(active, { active = it }, label = "Active", description = "Off stops new garages choosing it. Garages on it keep it.", enabled = !busy)
        if (knowsAddons && addons.isNotEmpty()) {
            Text("Add-Ons", style = GmType.label, color = GmTheme.colors.textPrimary)
            addons.forEach { a ->
                GmCheckbox(
                    a.id in ticked,
                    { on -> ticked = if (on) ticked + a.id else ticked - a.id },
                    label = a.name,
                    description = listOfNotNull("${formatRupees(a.price)} ${addonUnitLabel(a.unit).lowercase()}", if (a.isActive) null else "Inactive").joinToString(" · "),
                    enabled = !busy,
                )
            }
            field("addonIds")?.let { Text(it, style = GmType.bodySmall, color = GmTheme.colors.errorText) }
        }
    }
}

/** Add an add-on ([addon] null) or edit one. */
@Composable
internal fun AddonFormDialog(addon: AddonItem?, busy: Boolean, error: ActionError?, onSave: (AddonInput) -> Unit, onDismiss: () -> Unit) {
    val name = rememberTextFieldState(addon?.name.orEmpty())
    val code = rememberTextFieldState(addon?.code.orEmpty())
    val price = rememberTextFieldState(paiseToRupeeInput(addon?.price))
    var unit by remember { mutableStateOf(addon?.unit ?: "month") }
    var active by remember { mutableStateOf(addon?.isActive ?: true) }
    val bought = (addon?.garages ?: 0) > 0
    val ready = name.value().isNotEmpty() && code.value().isNotEmpty() && price.value().isNotEmpty()
    val field = { key: String -> error?.fields?.get(key) }

    GmDialog(
        if (addon == null) "Add Add-On" else "Edit Add-On",
        onDismiss = { if (!busy) onDismiss() },
        description = "An extra garages can buy on top of their plan, such as another branch.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                if (addon == null) "Add Add-On" else "Save",
                onClick = { onSave(AddonInput(code.value(), name.value(), unit, price.value(), active)) },
                enabled = ready,
                loading = busy,
            )
        },
    ) {
        FormAlert(error, "name", "code", "unit", "price")
        GmTextField(
            name, label = "Name", required = true, kind = FieldKind.Name, error = field("name"), enabled = !busy,
            inputTransformation = InputTransformation.maxLengthTrim(ADDON_NAME_MAX),
        )
        GmTextField(
            code, label = "Code", required = true, kind = FieldKind.Email, error = field("code"), enabled = !busy && !bought,
            helper = if (bought) "Locked: garages have bought this add-on." else "Lowercase letters, digits or _.",
            inputTransformation = lowercase.then(InputTransformation.maxLengthTrim(CODE_MAX)),
        )
        GmSelectField(
            ADDON_UNITS.map { (value, label) -> GmOption(value, label) }, unit, onSelect = { unit = it }, label = "Unit",
            error = field("unit"), enabled = !busy,
        )
        GmTextField(
            price, label = "Price", required = true, prefix = "₹", kind = FieldKind.Decimal, error = field("price"), enabled = !busy,
            inputTransformation = rupees.then(InputTransformation.maxLengthTrim(PRICE_MAX)),
        )
        GmSwitch(active, { active = it }, label = "Active", description = "Off stops garages buying it. Those who have it keep it.", enabled = !busy)
    }
}
