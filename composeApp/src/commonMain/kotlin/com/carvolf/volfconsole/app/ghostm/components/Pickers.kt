package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.DpOffset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmElevation
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/*
 * Select and date fields: the same box as GmTextField, opening Ghost-UI's popup list (.cn-select-content:
 * surface, 1px ring, 6dp corners, 8dp list padding, a check on the current value) or the date picker.
 * Never the platform's own spinner pickers.
 */

/** One value from a short fixed list (up to about twelve). */
@Composable
fun <T> GmSelectField(
    options: List<GmOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String = "Select",
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    enabled: Boolean = true,
    size: FieldSize = FieldSize.Large,
) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val current = options.firstOrNull { it.value == selected }
    GmFormField(label, modifier, helper = helper, error = error, required = required, enabled = enabled) {
        Box(Modifier.onSizeChanged { width = with(density) { it.width.toDp() } }) {
            PickerTrigger(
                text = current?.label, placeholder = placeholder, icon = GmIcons.ChevronDown, focused = open,
                error = error, enabled = enabled, size = size, label = label, spoken = current?.spoken, onClick = { open = true },
            )
            GmMenu(expanded = open, onDismiss = { open = false }, modifier = Modifier.width(width)) {
                options.forEach { option ->
                    GmMenuItem(
                        text = option.label,
                        onClick = { open = false; onSelect(option.value) },
                        enabled = option.enabled,
                        trailingIcon = if (option.value == selected) GmIcons.Check else null,
                        spoken = option.spoken,
                    )
                }
            }
        }
    }
}

/** A calendar date. Shown as "12 Jan 2027", as the web formats dates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GmDateField(
    value: LocalDate?,
    onValueChange: (LocalDate) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String = "Select date",
    helper: String? = null,
    error: String? = null,
    required: Boolean = false,
    enabled: Boolean = true,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    GmFormField(label, modifier, helper = helper, error = error, required = required, enabled = enabled) {
        PickerTrigger(
            text = value?.let(::formatPickerDate), placeholder = placeholder, icon = GmIcons.Calendar, focused = open,
            error = error, enabled = enabled, size = FieldSize.Large, label = label, onClick = { open = true },
        )
    }
    if (open) {
        val colors = GmTheme.colors
        val state = rememberDatePickerState(initialSelectedDateMillis = value?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds())
        DatePickerDialog(
            onDismissRequest = { open = false },
            shape = GmRadius.cardShape,
            colors = DatePickerDefaults.colors(containerColor = colors.surfaceElevated),
            confirmButton = {
                GmButtonRow(Modifier.padding(end = GmSpacing.sm, bottom = GmSpacing.sm)) {
                    GmButton("Cancel", onClick = { open = false }, variant = ButtonVariant.Ghost)
                    GmButton("Choose Date", enabled = state.selectedDateMillis != null, onClick = {
                        state.selectedDateMillis?.let { onValueChange(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date) }
                        open = false
                    })
                }
            },
        ) {
            DatePicker(state, showModeToggle = false)
        }
    }
}

@Composable
private fun PickerTrigger(
    text: String?,
    placeholder: String,
    icon: ImageVector,
    focused: Boolean,
    error: String?,
    enabled: Boolean,
    size: FieldSize,
    label: String?,
    onClick: () -> Unit,
    spoken: String? = null,
) {
    Box(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.DropdownList, onClick = onClick).semantics(mergeDescendants = true) {
            role = Role.DropdownList
            if (label != null) contentDescription = label
            stateDescription = spoken ?: text ?: "Not set"
            if (error != null) error(error)
        },
    ) {
        FieldBox(
            focused = focused, error = error != null, enabled = enabled, readOnly = false, size = size, multiline = false,
            leadingIcon = null, prefix = null, suffix = null,
            trailing = { Icon(icon, contentDescription = null, tint = GmTheme.colors.textMuted, modifier = Modifier.padding(end = GmSpacing.sm).size(GmIconSize.sm)) },
            placeholder = if (text == null) placeholder else null,
            inner = { if (text != null) Text(text, style = GmType.body, color = if (enabled) GmTheme.colors.textPrimary else GmTheme.colors.disabledText, maxLines = 1, modifier = Modifier.spokenAs(spoken)) },
        )
    }
}

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun formatPickerDate(date: LocalDate) = "${date.day} ${MONTHS[date.month.ordinal]} ${date.year}"

/*
 * Menus, as Ghost-UI's .cn-dropdown-menu-content with Material 3's measures: elevated surface, 1px ring, 6dp
 * corners, a soft shadow, 200–280dp wide, 4dp below what opened it; 48dp items with 12dp at the sides and an
 * optional icon; destructive items in red. Group items with [GmMenuDivider]; a menu about one thing (the
 * account) can start with a [GmMenuHeader].
 */

@Composable
fun GmMenu(expanded: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = GmTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier.widthIn(min = GmLayout.menuMinWidth, max = GmLayout.menuMaxWidth),
        offset = DpOffset(0.dp, GmSpacing.xs),
        shape = GmRadius.controlShape,
        containerColor = colors.surfaceElevated,
        shadowElevation = GmElevation.overlay,
        tonalElevation = 0.dp,
        border = BorderStroke(GmStroke.hairline, colors.border),
    ) { content() }
}

@Composable
fun GmMenuItem(
    text: String,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    spoken: String? = null,
) {
    val colors = GmTheme.colors
    val tint = if (destructive) colors.errorText else colors.textPrimary
    DropdownMenuItem(
        text = { Text(text, style = GmType.body, modifier = Modifier.spokenAs(spoken)) },
        onClick = onClick,
        enabled = enabled,
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(GmIconSize.sm)) } },
        trailingIcon = trailingIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(GmIconSize.sm)) } },
        colors = MenuDefaults.itemColors(
            textColor = tint, leadingIconColor = if (destructive) tint else colors.textMuted, trailingIconColor = colors.primary,
            disabledTextColor = colors.disabledText, disabledLeadingIconColor = colors.disabledText, disabledTrailingIconColor = colors.disabledText,
        ),
        contentPadding = PaddingValues(horizontal = GmSpacing.md),
        modifier = Modifier.clip(GmRadius.controlShape),
    )
}

/** A line between groups of menu items, with 8dp above and below. */
@Composable
fun GmMenuDivider() {
    GmDivider(Modifier.padding(vertical = GmSpacing.sm))
}

/** What a menu is about (the signed-in person: name, role), above its items. Not an item: it can't be tapped. */
@Composable
fun GmMenuHeader(title: String, subtitle: String? = null) {
    val colors = GmTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(start = GmSpacing.md, end = GmSpacing.md, top = GmSpacing.sm, bottom = GmSpacing.xs)
            .semantics(mergeDescendants = true) { heading() },
        verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs),
    ) {
        Text(title, style = GmType.label, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) Text(subtitle, style = GmType.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Overflow menu: a ⋮ button that opens [GmMenu]. Use for row and toolbar actions beyond the first one. */
@Composable
fun GmOverflowMenu(contentDescription: String, modifier: Modifier = Modifier, content: @Composable (close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        GmIconButton(GmIcons.MoreVertical, contentDescription, onClick = { open = true })
        GmMenu(expanded = open, onDismiss = { open = false }) { content { open = false } }
    }
}
