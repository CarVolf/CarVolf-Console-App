package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType

/*
 * Text inputs, as Ghost-UI's .cn-input / .cn-input-group: surface fill, 1px input stroke, 6dp corners,
 * 14sp text, blue stroke when focused, red stroke and one line of error text when invalid. The label sits
 * above the field (GmFormField); the placeholder is an example, never the only label.
 *
 * Height: 48dp by default on phones (the web's tablet "large" size); 40dp ([FieldSize.Medium]) for dense
 * filters and toolbars.
 */

enum class FieldSize(internal val height: Dp) { Medium(GmControlSize.md), Large(GmControlSize.lg) }

/** What the keyboard offers. Each sets the keyboard type, capitalisation and autocorrect for that kind of value. */
enum class FieldKind(internal val keyboard: KeyboardOptions) {
    Text(KeyboardOptions(capitalization = KeyboardCapitalization.Words)),
    Name(KeyboardOptions(capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false)),
    Email(KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false)),
    /** Indian mobile numbers: pair with prefix = "+91". */
    Phone(KeyboardOptions(keyboardType = KeyboardType.Phone)),
    Number(KeyboardOptions(keyboardType = KeyboardType.Number)),
    Decimal(KeyboardOptions(keyboardType = KeyboardType.Decimal)),
    /** Registration, part and Job ID codes: capitals, no autocorrect. */
    Code(KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false)),
    Search(KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search, autoCorrectEnabled = false)),
}

/**
 * A single- or multi-line text input with its label, help and error. For passwords use [GmPasswordField].
 * The text lives in a [TextFieldState] the screen or view model owns; restrict what can be typed with
 * [inputTransformation] (for example [DigitsOnly]) rather than filtering in a callback.
 *
 * @param lines 1 for a single-line input; more makes a textarea that starts at that many lines and grows.
 * @param prefix fixed text before the value, such as "+91" or "₹"; [suffix] after it, such as "km".
 */
@Composable
fun GmTextField(
    state: TextFieldState,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    description: String? = null,
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    optional: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    kind: FieldKind = FieldKind.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    inputTransformation: InputTransformation? = null,
    lines: Int = 1,
    prefix: String? = null,
    suffix: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    size: FieldSize = FieldSize.Large,
    fieldModifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = GmTheme.colors
    GmFormField(label, modifier, description, helper, error, required, optional, enabled) {
        BasicTextField(
            state = state,
            enabled = enabled,
            readOnly = readOnly,
            inputTransformation = inputTransformation,
            lineLimits = if (lines == 1) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(minHeightInLines = lines),
            textStyle = GmType.body.copy(color = if (enabled) colors.textPrimary else colors.disabledText),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = kind.keyboard.copy(imeAction = if (imeAction == ImeAction.Default) kind.keyboard.imeAction else imeAction),
            onKeyboardAction = onImeAction?.let { action -> KeyboardActionHandler { action() } },
            interactionSource = interaction,
            modifier = fieldModifier.fillMaxWidth().fieldSemantics(label, error),
            decorator = TextFieldDecorator { inner ->
                FieldBox(
                    focused = focused, error = error != null, enabled = enabled, readOnly = readOnly, size = size, multiline = lines > 1,
                    leadingIcon = leadingIcon, prefix = prefix, suffix = suffix, trailing = trailing,
                    placeholder = placeholder.takeIf { state.text.isEmpty() }, inner = inner,
                )
            },
        )
    }
}

/** Only digits can be typed; with [max], at most that many (10 for an Indian mobile number). */
@Suppress("FunctionName")
fun DigitsOnly(max: Int = Int.MAX_VALUE) = InputTransformation {
    if (!asCharSequence().all(Char::isDigit) || length > max) revertAllChanges()
}

/** Letters are typed in capitals: registration numbers, part numbers, GSTIN. */
val UpperCase = InputTransformation {
    val upper = asCharSequence().toString().uppercase()
    if (upper != asCharSequence().toString()) replace(0, length, upper)
}

/**
 * Password input with a Show/Hide button (every password field has one). Holds the text in a
 * [TextFieldState] so the secret is never copied into Strings the screen keeps.
 */
@Composable
fun GmPasswordField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    fieldModifier: Modifier = Modifier,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = GmTheme.colors
    GmFormField(label, modifier, null, helper, error, required, false, enabled) {
        BasicSecureTextField(
            state = state,
            enabled = enabled,
            textStyle = GmType.body.copy(color = if (enabled) colors.textPrimary else colors.disabledText),
            cursorBrush = SolidColor(colors.primary),
            textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
            onKeyboardAction = KeyboardActionHandler { onImeAction?.invoke() },
            interactionSource = interaction,
            modifier = fieldModifier.fillMaxWidth().fieldSemantics(label, error),
            decorator = TextFieldDecorator { inner ->
                FieldBox(
                    focused = focused, error = error != null, enabled = enabled, readOnly = false, size = FieldSize.Large, multiline = false,
                    leadingIcon = null, prefix = null, suffix = null,
                    trailing = {
                        GmIconButton(
                            if (visible) GmIcons.EyeOff else GmIcons.Eye,
                            contentDescription = if (visible) "Hide password" else "Show password",
                            onClick = { visible = !visible },
                            size = ButtonSize.Small,
                            enabled = enabled,
                        )
                    },
                    placeholder = placeholder.takeIf { state.text.isEmpty() }, inner = inner,
                )
            },
        )
    }
}

/** Search box: magnifier, clear button, Search key. Same height as the controls beside it. */
@Composable
fun GmSearchField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    size: FieldSize = FieldSize.Medium,
) {
    GmTextField(
        state = state, label = null, placeholder = placeholder, modifier = modifier,
        kind = FieldKind.Search, onImeAction = onSearch, leadingIcon = GmIcons.Search, size = size,
        trailing = if (state.text.isEmpty()) null else ({ GmIconButton(GmIcons.X, "Clear search", onClick = { state.clearText() }, size = ButtonSize.Small) }),
        fieldModifier = Modifier.semantics { contentDescription = placeholder },
    )
}

private fun Modifier.fieldSemantics(label: String?, error: String?) = semantics {
    if (label != null) contentDescription = label
    if (error != null) error(error)
}

/** The drawn box shared by every text-like control, the select and the date field. */
@Composable
internal fun FieldBox(
    focused: Boolean,
    error: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    size: FieldSize,
    multiline: Boolean,
    leadingIcon: ImageVector?,
    prefix: String?,
    suffix: String?,
    trailing: (@Composable () -> Unit)?,
    placeholder: String?,
    inner: @Composable () -> Unit,
) {
    val colors = GmTheme.colors
    val stroke = when {
        error -> colors.error
        focused -> colors.focusRing
        else -> colors.borderStrong
    }
    val width = if (focused) GmStroke.focus else GmStroke.default
    val fill = when {
        !enabled -> colors.disabledBackground
        readOnly -> colors.muted
        else -> colors.surface
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = size.height)
            .background(fill, GmRadius.controlShape)
            .border(width, stroke, GmRadius.controlShape)
            .padding(start = GmSpacing.fieldInset, end = if (trailing != null) GmSpacing.xs else GmSpacing.fieldInset)
            .padding(vertical = if (multiline) GmSpacing.fieldInset else GmSpacing.none),
        verticalAlignment = if (multiline) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm),
    ) {
        if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.sm))
        if (prefix != null) Text(prefix, style = GmType.body, color = colors.textMuted)
        Box(Modifier.weight(1f), contentAlignment = if (multiline) Alignment.TopStart else Alignment.CenterStart) {
            if (placeholder != null) Text(placeholder, style = GmType.body, color = colors.textPlaceholder, maxLines = if (multiline) Int.MAX_VALUE else 1)
            inner()
        }
        if (suffix != null) Text(suffix, style = GmType.body, color = colors.textMuted)
        trailing?.invoke()
    }
}

/**
 * The shared field frame: label (with required or optional marker), description, the control, then
 * error or helper text. Every form control goes through it so labels, gaps and errors look the same.
 */
@Composable
fun GmFormField(
    label: String?,
    modifier: Modifier = Modifier,
    description: String? = null,
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    optional: Boolean = false,
    enabled: Boolean = true,
    control: @Composable () -> Unit,
) {
    val colors = GmTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(GmSpacing.label)) {
        if (label != null || description != null) Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
            if (label != null) Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                Text(label, style = GmType.label, color = if (enabled) colors.textPrimary else colors.disabledText)
                if (required) Text("*", style = GmType.label, color = colors.errorText, modifier = Modifier.semantics { contentDescription = "required" })
                if (optional) Text("(optional)", style = GmType.label, color = colors.textMuted)
            }
            if (description != null) Text(description, style = GmType.body, color = colors.textMuted)
        }
        control()
        when {
            error != null -> Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Icon(GmIcons.CircleAlert, contentDescription = null, tint = colors.errorText, modifier = Modifier.size(GmIconSize.xs))
                Text(error, style = GmType.caption, color = colors.errorText)
            }
            helper != null -> Text(helper, style = GmType.caption, color = colors.textMuted)
        }
    }
}

/** Fields in a form: 20dp apart (Ghost-UI field-group), full width. */
@Composable
fun GmFieldGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GmSpacing.field)) { content() }
}
