package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SheetValue
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmElevation
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.ghostm.tokens.tone

/*
 * Feedback: inline alerts, empty/error/loading states, dialogs, sheets and toasts. Form errors are inline
 * (GmFormField); toasts are only for results of something that finished in the background.
 */

/** An inline message on a screen (.cn-alert): 1px stroke, 6dp corners, a tone icon, title and text. */
@Composable
fun GmAlert(
    message: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Info,
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = GmTheme.colors
    val c = colors.tone(tone)
    val icon = when (tone) {
        Tone.Success -> GmIcons.CircleCheck
        Tone.Warning, Tone.Pending -> GmIcons.TriangleAlert
        Tone.Error -> GmIcons.CircleAlert
        Tone.Info, Tone.Neutral -> GmIcons.Info
    }
    Row(
        modifier.fillMaxWidth()
            .background(if (tone == Tone.Neutral) colors.surface else c.subtle, GmRadius.controlShape)
            .border(GmStroke.hairline, if (tone == Tone.Neutral) colors.border else c.color.copy(alpha = 0.35f), GmRadius.controlShape)
            .padding(horizontal = GmSpacing.lg, vertical = GmSpacing.md)
            .semantics(mergeDescendants = true) { if (tone == Tone.Error || tone == Tone.Warning) liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = c.text, modifier = Modifier.padding(top = 2.dp).size(GmIconSize.sm))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
            if (title != null) Text(title, style = GmType.label, color = c.text)
            Text(message, style = GmType.body, color = if (title != null) colors.textSecondary else c.text)
            if (action != null) Box(Modifier.padding(top = GmSpacing.sm)) { action() }
        }
    }
}

/**
 * Empty state (.cn-empty): a 40dp icon, one sentence saying why it's empty, and the one next action.
 * Sits inside a scrollable column so pull to refresh still works on an empty list.
 */
@Composable
fun GmEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector = GmIcons.Inbox,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = GmTheme.colors
    LazyColumn(
        modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = LocalGmBottomBarClearance.current),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        item {
            Column(
                Modifier.widthIn(max = GmLayout.dialogMaxWidth).padding(GmSpacing.page),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GmSpacing.sm),
            ) {
                Icon(icon, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(GmIconSize.xl).padding(bottom = GmSpacing.xs))
                if (title != null) Text(title, style = GmType.label, color = colors.textPrimary, textAlign = TextAlign.Center)
                Text(message, style = GmType.body, color = colors.textMuted, textAlign = TextAlign.Center)
                if (action != null) Box(Modifier.padding(top = GmSpacing.sm)) { action() }
            }
        }
    }
}

/** A failed load: what happened and Try Again. */
@Composable
fun GmErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    GmEmptyState(message, modifier, icon = GmIcons.CircleAlert, action = { GmButton("Try Again", onClick = onRetry, variant = ButtonVariant.Outline) })
}

/** First load of a screen with nothing to show yet: the loading logo, centred. Lists use skeleton rows ([GmListSkeleton]) instead. */
@Composable
fun GmLoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { GmLogoLoader() }
}

/** Skeleton rows the shape of GmListRow, for the first load of a list. */
@Composable
fun GmListSkeleton(rows: Int = 6, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        repeat(rows) {
            Column(Modifier.fillMaxWidth().padding(horizontal = GmSpacing.rowHorizontal, vertical = GmSpacing.rowVertical), verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                Row { GmSkeleton(Modifier.height(18.dp).fillMaxWidth(0.4f)); Box(Modifier.weight(1f)); GmSkeleton(Modifier.height(18.dp).fillMaxWidth(0.25f)) }
                GmSkeleton(Modifier.height(14.dp).fillMaxWidth(0.7f))
                GmSkeleton(Modifier.height(12.dp).fillMaxWidth(0.55f))
            }
            GmDivider()
        }
    }
}

/**
 * A dialog (.cn-dialog-content): elevated surface, 16dp corners, 1px ring, title and description, and a
 * muted footer holding the buttons with the main one last. Max 480dp wide; full width less 32dp on phones.
 * A body taller than the screen scrolls; the footer stays in view.
 */
@Composable
fun GmDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    buttons: @Composable () -> Unit,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = GmTheme.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier.padding(GmSpacing.page).widthIn(max = GmLayout.dialogMaxWidth).fillMaxWidth().semantics { paneTitle = title },
            shape = GmRadius.cardShape,
            color = colors.surfaceElevated,
            border = BorderStroke(GmStroke.hairline, colors.border),
            shadowElevation = GmElevation.modal,
        ) {
            Column {
                // A long form scrolls between the title and the buttons, which stay in view.
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(GmSpacing.dialog),
                    verticalArrangement = Arrangement.spacedBy(GmSpacing.sm),
                ) {
                    Text(title, style = GmType.h4, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
                    if (description != null) Text(description, style = GmType.body, color = colors.textMuted)
                    if (content != null) Column(Modifier.padding(top = GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.field), content = content)
                }
                GmDivider()
                Box(Modifier.fillMaxWidth().background(colors.muted.copy(alpha = 0.5f)).padding(horizontal = GmSpacing.dialog, vertical = GmSpacing.lg)) {
                    GmButtonRow(Modifier.fillMaxWidth()) { buttons() }
                }
            }
        }
    }
}

/**
 * Confirm before an action that can't be undone. The title names the object ("Void invoice INV-2027-0142?"),
 * the description says what will happen, and the confirm button repeats the action.
 */
@Composable
fun GmConfirmDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    destructive: Boolean = false,
) {
    GmDialog(title, onDismiss, description = description, buttons = {
        GmButton(dismissLabel, onClick = onDismiss, variant = ButtonVariant.Outline)
        GmButton(confirmLabel, onClick = onConfirm, variant = if (destructive) ButtonVariant.Destructive else ButtonVariant.Primary)
    })
}

/**
 * A bottom sheet, the phone form of the web's Sheet (drawer): elevated surface, 16dp top corners, over the
 * scrim. Use for short forms and pickers that belong to the screen underneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GmBottomSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = GmTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = GmRadius.sheetShape,
        containerColor = colors.surfaceElevated,
        scrimColor = colors.scrim,
        tonalElevation = 0.dp,
        dragHandle = { Box(Modifier.padding(top = GmSpacing.sm).size(width = 32.dp, height = 4.dp).background(colors.borderStrong, GmRadius.xsShape)) },
    ) {
        CompositionLocalProvider(LocalGmBottomBarClearance provides 0.dp) { Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = GmSpacing.sheet).padding(bottom = GmSpacing.sheetBottom).semantics { paneTitle = title },
            verticalArrangement = Arrangement.spacedBy(GmSpacing.field),
        ) {
            Text(title, style = GmType.h3, color = colors.textPrimary, modifier = Modifier.padding(top = GmSpacing.sm).semantics { heading() })
            content()
        } }
    }
}

/**
 * A form sheet: how every create flow opens (New Job Card, New Estimate, New Counter Sale, Add Part and the like),
 * over the screen it was started from. Nearly full height, 16dp top corners, a header with the [title] (and
 * [subtitle]), a Back button when [onBack] is given (a step inside the form) and Close, the form in [content]
 * (scrolls itself: a [GmPageColumn] or a lazy list), and the form's buttons pinned in [actions], which rise with
 * the keyboard. It isn't dragged closed, so a long form isn't lost to a swipe.
 *
 * Close, the system Back and a tap on the scrim close it, then call [onDismiss]. While [unsaved] is set (what is
 * being made, "job card", once the form has entries) they ask "Discard this job card?" first. Short pickers and
 * one-field forms stay in a [GmBottomSheet].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GmFormSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    unsaved: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = GmTheme.colors
    val discardOf by rememberUpdatedState(unsaved)
    val dismiss by rememberUpdatedState(onDismiss)
    var asking by rememberSaveable { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    // Every way out (Close, Back, the scrim) asks to hide the sheet; refuse until it may go, asking first if needed.
    val requestClose = { if (discardOf != null) asking = true else leaving = true }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value -> if (value != SheetValue.Hidden || leaving) true else { requestClose(); false } },
    )
    LaunchedEffect(leaving) {
        if (leaving) {
            sheetState.hide()
            dismiss()
        }
    }
    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        shape = GmRadius.sheetShape,
        containerColor = colors.surface,
        scrimColor = colors.scrim,
        tonalElevation = 0.dp,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        CompositionLocalProvider(LocalGmBottomBarClearance provides 0.dp) { Column(Modifier.fillMaxWidth().fillMaxHeight(FormSheetHeight).imePadding().semantics { paneTitle = title }) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = GmControlSize.lg + GmSpacing.sm).padding(start = if (onBack != null) GmSpacing.xs else GmSpacing.sheet, end = GmSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) GmIconButton(GmIcons.ArrowLeft, "Back", onClick = onBack)
                Column(Modifier.weight(1f).padding(start = if (onBack != null) GmSpacing.xs else 0.dp, top = GmSpacing.sm, bottom = GmSpacing.sm)) {
                    Text(title, style = GmType.h3, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                    if (subtitle != null) Text(subtitle, style = GmType.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GmIconButton(GmIcons.X, "Close", onClick = requestClose)
            }
            GmDivider()
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            if (actions != null) {
                GmDivider()
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(start = GmSpacing.sheet, end = GmSpacing.sheet, top = GmSpacing.lg, bottom = GmSpacing.sheetBottom),
                    horizontalArrangement = Arrangement.spacedBy(GmSpacing.control),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            } else Spacer(Modifier.navigationBarsPadding().padding(bottom = GmSpacing.sheetBottom))
        } }
        if (asking) GmConfirmDialog(
            title = "Discard this ${unsaved ?: "form"}?",
            description = "What you've entered will be lost.",
            confirmLabel = "Discard",
            dismissLabel = "Keep Editing",
            destructive = true,
            onConfirm = { asking = false; leaving = true },
            onDismiss = { asking = false },
        )
    }
}

/** How much of the window a [GmFormSheet] fills: the screen it came from shows above it, under the scrim. */
private const val FormSheetHeight = 0.94f

/** Where toasts appear. Show one with `snackbar.showSnackbar("Work started.")`, in sentence case. */
@Composable
fun GmToastHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = GmTheme.colors
    SnackbarHost(state, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = GmRadius.cardShape,
            containerColor = if (colors.isDark) colors.surfaceElevated else colors.textPrimary,
            contentColor = if (colors.isDark) colors.textPrimary else colors.surface,
            actionColor = if (colors.isDark) colors.primary else colors.primarySubtle,
        )
    }
}
