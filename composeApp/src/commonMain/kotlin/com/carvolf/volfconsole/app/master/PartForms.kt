package com.carvolf.volfconsole.app.master

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.FieldKind
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmOption
import com.carvolf.volfconsole.app.ghostm.components.GmSelectField
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.components.GmTextField
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.shared.api.MasterRow
import com.carvolf.volfconsole.shared.api.PartBrandInput
import com.carvolf.volfconsole.shared.api.PartCategoryInput
import kotlinx.serialization.json.booleanOrNull

/*
 * Add and edit forms for part categories and part brands, as the web's Parts Master pages. The server's schema is the
 * check (the web's own); these limits only stop typing past what it accepts.
 */

/**
 * The GST rates a category can default to, as the web's platform `GST_RATES`: basis points, sent as a string.
 * "" is no default rate.
 */
private val GST_RATES = listOf("" to "None") + listOf(0, 500, 1200, 1800, 2800, 4000).map { "$it" to "${it / 100}%" }

private const val HSN_MAX = 8

/** Add a part category ([row] null) or edit one from its [MasterRow.values]. */
@Composable
internal fun PartCategoryFormDialog(row: MasterRow?, busy: Boolean, error: ActionError?, onSave: (PartCategoryInput) -> Unit, onDismiss: () -> Unit) {
    val values = row?.values
    val name = rememberTextFieldState(values.text("name"))
    val hsnCode = rememberTextFieldState(values.text("hsnCode"))
    var rate by remember { mutableStateOf(values.text("defaultTaxRate")) }
    val hsn = hsnCode.text.trim()
    val ready = name.text.isNotBlank() && (hsn.isEmpty() || hsn.length >= 4)
    GmDialog(
        if (row == null) "Add Category" else "Edit Category",
        onDismiss = { if (!busy) onDismiss() },
        description = "A part category, with the HSN code and GST rate its parts start with.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                if (row == null) "Add Category" else "Save",
                onClick = { onSave(PartCategoryInput(name.text.toString().trim(), hsn.toString(), rate)) },
                enabled = ready,
                loading = busy,
            )
        },
    ) {
        FormAlert(error, "name", "hsnCode", "defaultTaxRate")
        GmTextField(
            name, label = "Name", required = true, kind = FieldKind.Name, error = error?.fields?.get("name"), enabled = !busy,
            inputTransformation = InputTransformation.maxLengthTrim(NAME_MAX),
        )
        GmTextField(
            hsnCode, label = "HSN Code", kind = FieldKind.Number, helper = "4 to 8 digits, e.g. 8708. Optional.",
            error = error?.fields?.get("hsnCode"), enabled = !busy, inputTransformation = InputTransformation.maxLengthTrim(HSN_MAX),
        )
        GmSelectField(
            GST_RATES.map { (value, label) -> GmOption(value, label) }, rate, onSelect = { rate = it }, label = "Default GST Rate",
            helper = "New parts in this category start with this rate.", error = error?.fields?.get("defaultTaxRate"), enabled = !busy,
        )
    }
}

/** Add a part brand ([row] null) or edit one. */
@Composable
internal fun PartBrandFormDialog(row: MasterRow?, busy: Boolean, error: ActionError?, onSave: (PartBrandInput) -> Unit, onDismiss: () -> Unit) {
    val values = row?.values
    val name = rememberTextFieldState(values.text("name"))
    var oem by remember { mutableStateOf(values?.get("isOem")?.booleanOrNull ?: false) }
    GmDialog(
        if (row == null) "Add Brand" else "Edit Brand",
        onDismiss = { if (!busy) onDismiss() },
        description = "A brand garages can file parts under.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                if (row == null) "Add Brand" else "Save",
                onClick = { onSave(PartBrandInput(name.text.toString().trim(), oem)) },
                enabled = name.text.isNotBlank(),
                loading = busy,
            )
        },
    ) {
        FormAlert(error, "name", "isOem")
        GmTextField(
            name, label = "Name", required = true, kind = FieldKind.Name, error = error?.fields?.get("name"), enabled = !busy,
            inputTransformation = InputTransformation.maxLengthTrim(NAME_MAX),
        )
        GmSwitch(oem, { oem = it }, label = "OEM", description = "Made by the vehicle maker. Off for aftermarket brands.", enabled = !busy)
    }
}
