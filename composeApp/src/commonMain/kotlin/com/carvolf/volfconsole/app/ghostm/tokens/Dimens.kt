package com.carvolf.volfconsole.app.ghostm.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* Size, shape, depth and motion tokens. Values follow docs/design/design-system.md in BMS-CarVolf. */

/** 8dp grid with 4dp micro steps. Prefer the semantic names below the scale. */
object GmSpacing {
    val none = 0.dp
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 48.dp

    /**
     * Left and right page margin, and the gap between page sections (bars, cards, tabs, lists): 8dp, the console app's
     * choice (10 Dec 2026). Inner padding (cards, rows, fields) stays on its own tokens.
     */
    val page = sm
    val section = sm
    /** Inside a card (Ghost-UI --card-spacing 20); `cardCompact` for small and stat cards. */
    val card = xl
    val cardCompact = lg
    /** List row padding. */
    val rowHorizontal = lg
    val rowVertical = md
    /** Between form fields (Ghost-UI field-group gap-5), and between a label and its control (field gap-2). */
    val field = xl
    val label = sm
    /** Between buttons and other controls in a row. */
    val control = sm
    /** Between an icon and its text inside a control. */
    val inline = 6.dp
}

/** Concentric corners. Never fully rounded: radio buttons are the only circles. */
object GmRadius {
    /** Checkboxes, badge dots, the switch thumb, segmented tab items. */
    val xs = 4.dp
    /** Every control: buttons, fields, selects, menus, badges, tabs, avatars, skeletons. */
    val control = 6.dp
    /** Cards, sheets, dialogs. */
    val card = 16.dp
    /** The page surface (tablet two-pane layouts). */
    val surface = 20.dp

    val controlShape = RoundedCornerShape(control)
    val cardShape = RoundedCornerShape(card)
    val xsShape = RoundedCornerShape(xs)
    val sheetShape = RoundedCornerShape(topStart = card, topEnd = card)
}

/** Strokes. Hairline is one physical pixel, matching the web's 0.6px on 2x screens. */
object GmStroke {
    val hairline = Dp.Hairline
    val default = 1.dp
    /** Focus and the selected-tab underline. */
    val focus = 2.dp
    /** The soft focus halo outside a focused control (Ghost-UI ring-3 at 50%). */
    val focusHalo = 3.dp
}

/** Control heights, as Ghost-UI's button and input sizes (xs 28, sm 32, default 40, lg 48). Touch targets are always at least 48dp whatever the drawn size. */
object GmControlSize {
    val xs = 28.dp
    val sm = 32.dp
    val md = 40.dp
    /** Workshop actions (job card steps, QC, gate) and the sign-in button. */
    val lg = 48.dp
    val minTouchTarget = 48.dp
}

object GmIconSize {
    val xs = 14.dp // in 32dp buttons
    val sm = 16.dp // inline, in buttons and badges
    val md = 20.dp // toolbars, fields
    val lg = 24.dp // standalone, bottom navigation
    val xl = 40.dp // empty states
}

/** Borders first: shadows only on things that float over the page. */
object GmElevation {
    val none = 0.dp
    /** Menus and popovers. */
    val overlay = 6.dp
    /** Dialogs and sheets (over the scrim). */
    val modal = 12.dp
}

/** Motion is feedback only. Durations in milliseconds; all of it short enough to never block work. */
object GmMotion {
    const val fast = 120 // press and colour changes
    const val medium = 180 // tab content, switch thumb
    const val slow = 200 // overlays in and out, the sliding tab highlight
    /** Charts growing in on first show; stagger bars by [chartStagger] each after [chartDelay]. */
    const val chart = 900
    const val chartDelay = 80
    const val chartStagger = 60

    /** Standard: controls and anything entering (web --ease-standard). */
    val easeOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /** Things leaving the screen (web --ease-exit). */
    val easeExit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    /** Sliding highlights, page and chart entrances (web --ease-emphasized). */
    val easeEmphasized = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
}

/**
 * Responsive layout. Widths follow Material window size classes; the app is designed and checked at
 * 360 (phone), 600 (small tablet, the gate and QC) and 840+ (tablet).
 */
object GmLayout {
    /** Below this: one column, full-width controls, bottom navigation. */
    val compact = 600.dp
    /** From this: two-column grids and side-by-side form fields. */
    val expanded = 840.dp

    /** Content never runs wider than this; it centres on tablets. */
    val contentMaxWidth = 840.dp
    /** Forms and sign-in. */
    val formMaxWidth = 560.dp
    /** Dialogs. */
    val dialogMaxWidth = 480.dp
}
