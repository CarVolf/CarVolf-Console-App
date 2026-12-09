package com.carvolf.volfconsole.app.ui

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmTextField
import com.carvolf.volfconsole.app.ghostm.tokens.Tone

/** Longest reason or note the server accepts (the web's 500). */
const val NOTE_MAX = 500

/**
 * A confirm dialog with a text field, for a write that takes a reason or a note: suspend, deactivate, reject,
 * approve with a note. [required] keeps the button off until something is typed (the server checks again).
 * [error] is the refusal from [ActionRunner]: its field message under the field, anything else above it.
 */
@Composable
fun ActionDialog(
    title: String,
    description: String,
    confirmLabel: String,
    fieldLabel: String,
    busy: Boolean,
    error: ActionError?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    required: Boolean = false,
    helper: String? = null,
    destructive: Boolean = false,
    fieldKey: String = "reason",
    confirmEnabled: Boolean = true,
    maxLength: Int = NOTE_MAX,
    extra: (@Composable () -> Unit)? = null,
) {
    val text = rememberTextFieldState()
    val typed = text.text.toString().trim()
    GmDialog(
        title,
        onDismiss = { if (!busy) onDismiss() },
        description = description,
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(
                confirmLabel,
                onClick = { onConfirm(typed) },
                variant = if (destructive) ButtonVariant.Destructive else ButtonVariant.Primary,
                enabled = confirmEnabled && (!required || typed.isNotEmpty()),
                loading = busy,
            )
        },
    ) {
        val fieldError = error?.fields?.get(fieldKey)
        if (error != null && fieldError == null) GmAlert(error.message, tone = Tone.Error)
        extra?.invoke()
        GmTextField(
            text,
            label = fieldLabel,
            required = required,
            optional = !required,
            helper = helper,
            error = fieldError,
            lines = 3,
            inputTransformation = InputTransformation.maxLengthTrim(maxLength),
            enabled = !busy,
        )
    }
}

/** A confirm dialog for a write without a field (approve a garage, activate, delete): busy state and the refusal shown inside. */
@Composable
fun ActionConfirm(
    title: String,
    description: String,
    confirmLabel: String,
    busy: Boolean,
    error: ActionError?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    GmDialog(
        title,
        onDismiss = { if (!busy) onDismiss() },
        description = description,
        buttons = {
            GmButton("Cancel", onClick = onDismiss, variant = ButtonVariant.Outline, enabled = !busy)
            GmButton(confirmLabel, onClick = onConfirm, variant = if (destructive) ButtonVariant.Destructive else ButtonVariant.Primary, loading = busy)
        },
        content = error?.let { e -> { GmAlert(e.message, tone = Tone.Error) } },
    )
}
