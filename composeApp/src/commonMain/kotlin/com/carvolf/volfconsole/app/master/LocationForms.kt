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
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmOption
import com.carvolf.volfconsole.app.ghostm.components.GmSelectField
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.components.GmTextField
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ui.ActionError
import com.carvolf.volfconsole.app.ui.Loaded
import com.carvolf.volfconsole.shared.api.CityInput
import com.carvolf.volfconsole.shared.api.MasterRow
import com.carvolf.volfconsole.shared.api.StateInput
import com.carvolf.volfconsole.shared.api.StateOption
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/*
 * Add and edit forms for states and cities, as the web's Locations pages. The server's schema is the check
 * (the web's own); these limits only stop typing past what it accepts. Its field errors show under their field,
 * anything else (a duplicate, a state that no longer exists) above the fields.
 */

internal const val NAME_MAX = 60

internal fun Map<String, JsonPrimitive>?.text(key: String) = this?.get(key)?.contentOrNull.orEmpty()

/** The refusal above the fields, unless it names one of [fields]. */
@Composable
internal fun FormAlert(error: ActionError?, vararg fields: String) {
    if (error != null && fields.none { error.fields[it] != null }) GmAlert(error.message, tone = Tone.Error)
}

/** Add a state ([row] null) or edit one from its [MasterRow.values]. */
@Composable
internal fun StateFormDialog(row: MasterRow?, busy: Boolean, error: ActionError?, onSave: (StateInput) -> Unit, onDismiss: () -> Unit) {
    val values = row?.values
    val name = rememberTextFieldState(values.text("name"))
    val code = rememberTextFieldState(values.text("code"))
    val gstCode = rememberTextFieldState(values.text("gstCode"))
    var unionTerritory by remember { mutableStateOf(values?.get("isUnionTerritory")?.booleanOrNull ?: false) }
    val ready = name.text.isNotBlank() && code.text.trim().length == 2 && gstCode.text.trim().length == 2
    GmDialog(
        if (row == null) "Add State" else "Edit State",
        onDismiss = { if (!busy) onDismiss() },
        description = "A state or union territory, with the GST state code invoices use.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                if (row == null) "Add State" else "Save",
                onClick = {
                    onSave(StateInput(name.text.toString().trim(), code.text.toString().trim().uppercase(), gstCode.text.toString().trim(), unionTerritory))
                },
                enabled = ready,
                loading = busy,
            )
        },
    ) {
        FormAlert(error, "name", "code", "gstCode", "isUnionTerritory")
        GmTextField(
            name, label = "Name", required = true, kind = FieldKind.Name, error = error?.fields?.get("name"), enabled = !busy,
            inputTransformation = InputTransformation.maxLengthTrim(NAME_MAX),
        )
        GmTextField(
            code, label = "Code", required = true, kind = FieldKind.Code, helper = "Two letters, as on vehicle registrations.",
            error = error?.fields?.get("code"), enabled = !busy, inputTransformation = InputTransformation.maxLengthTrim(2),
        )
        GmTextField(
            gstCode, label = "GST State Code", required = true, kind = FieldKind.Number, helper = "Two digits, the first two of a GSTIN.",
            error = error?.fields?.get("gstCode"), enabled = !busy, inputTransformation = InputTransformation.maxLengthTrim(2),
        )
        GmSwitch(unionTerritory, { unionTerritory = it }, label = "Union Territory", enabled = !busy)
    }
}

/** Add a city ([row] null) or edit one. [states] is the picker, loaded when the form opens. */
@Composable
internal fun CityFormDialog(
    row: MasterRow?,
    states: Loaded<List<StateOption>>,
    busy: Boolean,
    error: ActionError?,
    onSave: (CityInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val name = rememberTextFieldState(row?.values.text("name"))
    var stateId by remember { mutableStateOf(row?.values.text("stateId").ifEmpty { null }) }
    val options = (states as? Loaded.Ready)?.data.orEmpty().map { GmOption(it.id, it.name) }
    GmDialog(
        if (row == null) "Add City" else "Edit City",
        onDismiss = { if (!busy) onDismiss() },
        description = "A city under its state.",
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                if (row == null) "Add City" else "Save",
                onClick = { stateId?.let { onSave(CityInput(it, name.text.toString().trim())) } },
                enabled = stateId != null && name.text.isNotBlank(),
                loading = busy,
            )
        },
    ) {
        FormAlert(error, "stateId", "name")
        if (states is Loaded.Failed) GmAlert(states.message, tone = Tone.Error)
        GmSelectField(
            options, stateId, onSelect = { stateId = it }, label = "State", required = true,
            placeholder = if (states is Loaded.Loading) "Loading states" else "Select a state",
            error = error?.fields?.get("stateId"), enabled = !busy && options.isNotEmpty(),
        )
        GmTextField(
            name, label = "Name", required = true, kind = FieldKind.Name, error = error?.fields?.get("name"), enabled = !busy,
            inputTransformation = InputTransformation.maxLengthTrim(NAME_MAX),
        )
    }
}
