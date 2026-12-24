package com.carvolf.volfconsole.app.ghostm.showcase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GhostMTheme
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.withBrand
import com.carvolf.volfconsole.app.ghostm.components.AvatarSize
import com.carvolf.volfconsole.app.ghostm.components.BrandLogo
import com.carvolf.volfconsole.app.ghostm.components.BrandBadge
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.CellAlign
import com.carvolf.volfconsole.app.ghostm.components.DigitsOnly
import com.carvolf.volfconsole.app.ghostm.components.FieldKind
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmAvatar
import com.carvolf.volfconsole.app.ghostm.components.GmAvatarGroup
import com.carvolf.volfconsole.app.ghostm.components.GmBarChart
import com.carvolf.volfconsole.app.ghostm.components.GmBottomSheet
import com.carvolf.volfconsole.app.ghostm.components.GmFormSheet
import com.carvolf.volfconsole.app.ghostm.components.GmMenuDivider
import com.carvolf.volfconsole.app.ghostm.components.GmMenuHeader
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmButtonRow
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmFact
import com.carvolf.volfconsole.app.ghostm.components.GmRecordCard
import com.carvolf.volfconsole.app.ghostm.components.GmServiceCard
import com.carvolf.volfconsole.app.ghostm.components.GmCustomerCard
import com.carvolf.volfconsole.app.ghostm.components.GmVehicleCard
import com.carvolf.volfconsole.app.ghostm.components.GmChartSegment
import com.carvolf.volfconsole.app.ghostm.components.GmCheckbox
import com.carvolf.volfconsole.app.ghostm.components.GmColumn
import com.carvolf.volfconsole.app.ghostm.components.GmConfirmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmDateField
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.components.GmDonutChart
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmFab
import com.carvolf.volfconsole.app.ghostm.components.GmFieldGroup
import com.carvolf.volfconsole.app.ghostm.components.GmFilterChip
import com.carvolf.volfconsole.app.ghostm.components.GmIconButton
import com.carvolf.volfconsole.app.ghostm.components.GmIconTile
import com.carvolf.volfconsole.app.ghostm.components.GmInset
import com.carvolf.volfconsole.app.ghostm.components.GmKeyValue
import com.carvolf.volfconsole.app.ghostm.components.GmLineChart
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmListSkeleton
import com.carvolf.volfconsole.app.ghostm.components.GmLogoLoader
import com.carvolf.volfconsole.app.ghostm.components.GmMenuItem
import com.carvolf.volfconsole.app.ghostm.components.GmMeter
import com.carvolf.volfconsole.app.ghostm.components.GmOption
import com.carvolf.volfconsole.app.ghostm.components.GmOverflowMenu
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmPageColumn
import com.carvolf.volfconsole.app.ghostm.components.GmPasswordField
import com.carvolf.volfconsole.app.ghostm.components.GmPlate
import com.carvolf.volfconsole.app.ghostm.components.GmProgressBar
import com.carvolf.volfconsole.app.ghostm.components.GmProgressRing
import com.carvolf.volfconsole.app.ghostm.components.GmRadioGroup
import com.carvolf.volfconsole.app.ghostm.components.GmSearchField
import com.carvolf.volfconsole.app.ghostm.components.GmSection
import com.carvolf.volfconsole.app.ghostm.components.GmSelectField
import com.carvolf.volfconsole.app.ghostm.components.GmSkeleton
import com.carvolf.volfconsole.app.ghostm.components.GmSpinner
import com.carvolf.volfconsole.app.ghostm.components.GmStatCard
import com.carvolf.volfconsole.app.ghostm.components.GmStatGrid
import com.carvolf.volfconsole.app.ghostm.components.GmStatusBadge
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.components.GmTab
import com.carvolf.volfconsole.app.ghostm.components.GmTable
import com.carvolf.volfconsole.app.ghostm.components.GmTabs
import com.carvolf.volfconsole.app.ghostm.components.GmTextField
import com.carvolf.volfconsole.app.ghostm.components.GmTimeline
import com.carvolf.volfconsole.app.ghostm.components.GmTimelineEntry
import com.carvolf.volfconsole.app.ghostm.components.GmTopBar
import com.carvolf.volfconsole.app.ghostm.components.GmAppBar
import com.carvolf.volfconsole.app.ghostm.components.GmAppBarButton
import com.carvolf.volfconsole.app.ghostm.components.GmMenuRow
import com.carvolf.volfconsole.app.ghostm.components.TabStyle
import com.carvolf.volfconsole.app.ghostm.components.UpperCase
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmElevation
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmPalette
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * The design system on one screen: tokens and every component in its variants and states, with a
 * light/dark switch. Debug builds only (Account → Developer). Check new components here before using them.
 */
@Composable
fun GhostMScreen(onBack: () -> Unit) {
    val system = isSystemInDarkTheme()
    var dark by rememberSaveable { mutableStateOf(system) }
    GhostMTheme(dark = dark) {
        val toasts = remember { SnackbarHostState() }
        GmPage(
            topBar = {
                GmTopBar("GhostM", onBack = onBack, subtitle = "Ghost UI for mobile") {
                    GmIconButton(if (dark) GmIcons.Eye else GmIcons.EyeOff, if (dark) "Use light theme" else "Use dark theme", onClick = { dark = !dark })
                }
            },
            toasts = toasts,
        ) {
            GmPageColumn {
                Foundations()
                Buttons()
                Forms()
                Navigation()
                DataDisplay()
                Feedback(toasts)
            }
        }
    }
}

// MARK: Foundations

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Foundations() {
    val c = GmTheme.colors
    GmSection("Brand") {
        BrandLogo(Modifier.width(176.dp))
        BrandBadge(Modifier.size(GmControlSize.lg))
    }

    GmSection("Colour", description = "From packages/design-tokens/colors.css. Blue marks one thing per screen.") {
        Swatches("Brand", c.primary to "primary", c.primaryHover to "primaryHover", c.primaryActive to "primaryActive", c.primarySubtle to "primarySubtle")
        Swatches("Brand Red", c.brandSecondary to "brandSecondary", c.brandSecondaryHover to "brandSecondaryHover", c.brandSecondaryActive to "brandSecondaryActive", c.brandSecondarySubtle to "brandSecondarySubtle")
        Swatches("Surfaces", c.background to "background", c.muted to "muted", c.surface to "surface", c.surfaceElevated to "surfaceElevated")
        Swatches("Lines", c.border to "border", c.borderStrong to "borderStrong", c.divider to "divider", c.focusRing to "focusRing")
        Swatches("Text", c.textPrimary to "textPrimary", c.textSecondary to "textSecondary", c.textMuted to "textMuted", c.textPlaceholder to "textPlaceholder", c.textLink to "textLink")
        Swatches("Status", c.success to "success", c.warning to "warning", c.error to "error", c.info to "info", c.pending to "pending", c.neutral to "neutral")
        Swatches("Disabled", c.disabledBackground to "disabledBackground", c.disabledText to "disabledText")
        // A paid garage's own colour replaces the primary family; this shows a sample brand's shades for this theme.
        val brand = c.withBrand("#E11D48")
        Swatches("Brand Colour (#E11D48)", brand.primary to "primary", brand.primaryHover to "primaryHover", brand.primaryActive to "primaryActive", brand.primarySubtle to "primarySubtle", brand.textLink to "textLink")
        Swatches("Side Menu", c.sidebar to "sidebar", c.sidebarHover to "sidebarHover", c.sidebarText to "sidebarText", c.sidebarTextStrong to "sidebarTextStrong", c.sidebarLabel to "sidebarLabel", c.sidebarIcon to "sidebarIcon", c.sidebarActive to "sidebarActive")
        Swatches("Charts", c.chart1 to "chart1", c.chart2 to "chart2", c.chart3 to "chart3", c.chart4 to "chart4", c.chart5 to "chart5", c.chartMuted to "chartMuted")
        Swatches("Blue Scale", *GmPalette.blues.mapIndexed { i, color -> color to "blue" + listOf(50, 100, 200, 300, 400, 500, 600, 700, 800, 900)[i] }.toTypedArray())
        Swatches("Gray Scale", *GmPalette.grays.mapIndexed { i, color -> color to "gray" + listOf(0, 50, 100, 200, 300, 400, 500, 600, 700, 800, 850, 900)[i] }.toTypedArray())
    }

    GmSection("Typography", description = "SJ Pro, as on the web; codes in the platform mono. At most three sizes per screen.") {
        GmCard {
            listOf(
                "display 28" to GmType.display, "h1 24" to GmType.h1, "h2 20" to GmType.h2, "h3 18" to GmType.h3, "h4 16" to GmType.h4,
                "bodyLarge 16" to GmType.bodyLarge, "body 14" to GmType.body, "bodySmall 12" to GmType.bodySmall,
                "label 14" to GmType.label, "labelSmall 12" to GmType.labelSmall, "caption 12" to GmType.caption, "OVERLINE 11" to GmType.overline,
                "code JC-0019" to GmType.code, "numeric 1,23,456" to GmType.numeric,
            ).forEach { (name, style) -> TypeSample(name, style) }
        }
    }

    GmSection("Spacing", description = "4dp grid. Roles carry Android's Material 3 values for phones; screens use the roles.") {
        GmCard(title = "Scale") {
            listOf("xs" to GmSpacing.xs, "sm" to GmSpacing.sm, "md" to GmSpacing.md, "lg" to GmSpacing.lg, "xl" to GmSpacing.xl, "xxl" to GmSpacing.xxl, "xxxl" to GmSpacing.xxxl, "huge" to GmSpacing.huge)
                .forEach { (name, size) -> SpaceBar(name, size) }
        }
        GmCard(title = "Roles") {
            listOf(
                "page" to GmSpacing.page, "section" to GmSpacing.section, "stack" to GmSpacing.stack, "card" to GmSpacing.card,
                "cardCompact" to GmSpacing.cardCompact, "rowHorizontal" to GmSpacing.rowHorizontal, "rowVertical" to GmSpacing.rowVertical,
                "field" to GmSpacing.field, "label" to GmSpacing.label, "fieldInset" to GmSpacing.fieldInset, "sheet" to GmSpacing.sheet,
                "sheetBottom" to GmSpacing.sheetBottom, "dialog" to GmSpacing.dialog, "control" to GmSpacing.control,
            ).forEach { (name, size) -> SpaceBar(name, size) }
        }
    }

    GmSection("Radius, Stroke and Elevation", description = "6dp controls, 16dp cards, 20dp surface. Never fully rounded.") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(GmSpacing.md), verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
            listOf("xs 4" to GmRadius.xs, "control 6" to GmRadius.control, "card 16" to GmRadius.card, "surface 20" to GmRadius.surface).forEach { (name, r) ->
                Shape(name, androidx.compose.foundation.shape.RoundedCornerShape(r))
            }
            ElevationSample("nav", GmElevation.nav)
            ElevationSample("overlay", GmElevation.overlay)
            ElevationSample("modal", GmElevation.modal)
        }
    }

    GmSection("Icons", description = "Lucide at 1.5 stroke. 16 inline, 20 toolbars, 24 standalone, 40 empty states.") {
        GmCard {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(GmSpacing.lg), verticalArrangement = Arrangement.spacedBy(GmSpacing.lg)) {
                listOf(
                    GmIcons.ArrowLeft, GmIcons.Calendar, GmIcons.Check, GmIcons.ChevronDown, GmIcons.ChevronRight, GmIcons.CircleAlert,
                    GmIcons.CircleCheck, GmIcons.Eye, GmIcons.EyeOff, GmIcons.Inbox, GmIcons.Info, GmIcons.Menu, GmIcons.MoreVertical, GmIcons.Palette,
                    GmIcons.Phone, GmIcons.Plus, GmIcons.Search, GmIcons.TriangleAlert, GmIcons.User, GmIcons.Wrench, GmIcons.X,
                ).forEach { Icon(it, contentDescription = it.name, tint = c.textPrimary, modifier = Modifier.size(GmIconSize.lg)) }
            }
        }
    }
}

@Composable
private fun Swatches(group: String, vararg colors: Pair<Color, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
        Text(group.uppercase(), style = GmType.overline, color = GmTheme.colors.textMuted)
        colors.forEach { (color, name) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                Box(Modifier.size(32.dp).background(color, GmRadius.controlShape).border(GmStroke.hairline, GmTheme.colors.borderStrong, GmRadius.controlShape))
                Text(name, style = GmType.code.copy(fontSize = GmType.bodySmall.fontSize), color = GmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
                Text(color.hex(), style = GmType.code.copy(fontSize = GmType.bodySmall.fontSize), color = GmTheme.colors.textMuted)
            }
        }
    }
}

private fun Color.hex(): String {
    val argb = (alpha * 255).toInt() shl 24 or ((red * 255).toInt() shl 16) or ((green * 255).toInt() shl 8) or (blue * 255).toInt()
    return "#" + (argb.toLong() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
}

@Composable
private fun TypeSample(name: String, style: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = style, color = GmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Text("${style.fontSize.value.toInt()}/${style.lineHeight.value.toInt()}", style = GmType.caption, color = GmTheme.colors.textMuted)
    }
}

@Composable
private fun SpaceBar(name: String, size: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
        Text(name, style = GmType.code.copy(fontSize = GmType.bodySmall.fontSize), color = GmTheme.colors.textMuted, modifier = Modifier.width(48.dp))
        Box(Modifier.height(12.dp).width(size).background(GmTheme.colors.primary, GmRadius.xsShape))
        Text("${size.value.toInt()}dp", style = GmType.caption, color = GmTheme.colors.textMuted)
    }
}

@Composable
private fun Shape(name: String, shape: androidx.compose.ui.graphics.Shape) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
        Box(Modifier.size(64.dp).background(GmTheme.colors.surface, shape).border(GmStroke.default, GmTheme.colors.borderStrong, shape))
        Text(name, style = GmType.caption, color = GmTheme.colors.textMuted)
    }
}

@Composable
private fun ElevationSample(name: String, elevation: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
        Surface(Modifier.size(64.dp), shape = GmRadius.controlShape, color = GmTheme.colors.surfaceElevated, shadowElevation = elevation, border = BorderStroke(GmStroke.hairline, GmTheme.colors.border)) {}
        Text(name, style = GmType.caption, color = GmTheme.colors.textMuted)
    }
}

// MARK: Buttons

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Buttons() {
    GmSection("Buttons", description = "One Primary per screen; Outline for the rest; Destructive behind a confirmation.") {
        GmCard {
            ButtonVariant.entries.forEach { variant ->
                FlowRow(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.sm), itemVerticalAlignment = Alignment.CenterVertically) {
                    GmButton(variant.name, onClick = {}, variant = variant)
                    GmButton("Disabled", onClick = {}, variant = variant, enabled = false)
                }
            }
            GmDivider()
            Text("Sizes", style = GmType.label, color = GmTheme.colors.textPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.sm), itemVerticalAlignment = Alignment.CenterVertically) {
                GmButton("Small", onClick = {}, size = ButtonSize.Small, variant = ButtonVariant.Outline)
                GmButton("Medium", onClick = {}, size = ButtonSize.Medium, variant = ButtonVariant.Outline)
                GmButton("Large", onClick = {}, size = ButtonSize.Large, variant = ButtonVariant.Outline)
            }
            Text("Icons and loading", style = GmType.label, color = GmTheme.colors.textPrimary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.sm), itemVerticalAlignment = Alignment.CenterVertically) {
                GmButton("Add Part", onClick = {}, leadingIcon = GmIcons.Plus, variant = ButtonVariant.Outline)
                GmButton("Next", onClick = {}, trailingIcon = GmIcons.ChevronRight, variant = ButtonVariant.Outline)
                GmButton("Saving", onClick = {}, loading = true)
                GmIconButton(GmIcons.Search, "Search", onClick = {})
                GmIconButton(GmIcons.Plus, "Add", onClick = {}, variant = ButtonVariant.Outline)
                GmIconButton(GmIcons.Check, "Done", onClick = {}, variant = ButtonVariant.Primary)
            }
            Text("Floating action button (starts a new record; one per list screen, bottom end)", style = GmType.label, color = GmTheme.colors.textPrimary)
            GmFab("New job card", onClick = {})
            GmButton("Full Width (Large)", onClick = {}, size = ButtonSize.Large, fullWidth = true)
            GmButtonRow(Modifier.fillMaxWidth()) {
                GmButton("Cancel", onClick = {}, variant = ButtonVariant.Ghost)
                GmButton("Save Draft", onClick = {}, variant = ButtonVariant.Outline)
                GmButton("Create Job Card", onClick = {})
            }
        }
    }
}

// MARK: Forms

@Composable
private fun Forms() {
    val name = rememberTextFieldState("Arvind Gupta")
    val phone = rememberTextFieldState()
    val registration = rememberTextFieldState("MH 12 AB 3456")
    val odometer = rememberTextFieldState("45210")
    val notes = rememberTextFieldState()
    val search = rememberTextFieldState()
    val jobId = rememberTextFieldState("JC-0019")
    val company = rememberTextFieldState("Pink City Tours & Travels")
    val gstin = rememberTextFieldState("27AAACM")
    var fuel by rememberSaveable { mutableStateOf<String?>(null) }
    var delivery by remember { mutableStateOf<LocalDate?>(LocalDate(2027, 1, 12)) }
    var washing by rememberSaveable { mutableStateOf(true) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    var priority by rememberSaveable { mutableStateOf("normal") }
    var whatsapp by rememberSaveable { mutableStateOf(true) }
    val password = rememberTextFieldState()

    GmSection("Form Fields", description = "Label above, error under the field, 20dp between fields.") {
        GmCard(title = "New Check-In", description = "Every control uses GmFormField.") {
            GmFieldGroup {
                GmTextField(name, label = "Customer Name", kind = FieldKind.Name, required = true)
                GmTextField(phone, label = "Mobile Number", kind = FieldKind.Phone, prefix = "+91", inputTransformation = DigitsOnly(max = 10),
                    placeholder = "98765 43210", required = true, error = if (phone.text.isNotEmpty() && phone.text.length < 10) "Enter all 10 digits." else null)
                GmTextField(registration, label = "Registration Number", kind = FieldKind.Code, inputTransformation = UpperCase, helper = "As on the number plate.")
                GmTextField(odometer, label = "Odometer In", kind = FieldKind.Number, inputTransformation = DigitsOnly(), suffix = "km")
                GmSelectField(
                    options = listOf(GmOption("petrol", "Petrol"), GmOption("diesel", "Diesel"), GmOption("cng", "CNG"), GmOption("ev", "Electric")),
                    selected = fuel, onSelect = { fuel = it }, label = "Fuel Type", placeholder = "Select fuel", required = true,
                )
                GmDateField(delivery, { delivery = it }, label = "Expected Delivery")
                GmTextField(notes, label = "Customer Complaint", optional = true, lines = 3, placeholder = "Noise from the front left wheel while braking.")
                GmPasswordField(password, label = "Password", helper = "At least 8 characters.")
                GmTextField(jobId, label = "Job ID (read-only)", readOnly = true, kind = FieldKind.Code)
                GmTextField(company, label = "Company (disabled)", enabled = false)
                GmTextField(gstin, label = "GSTIN", error = "GSTIN has 15 characters.", kind = FieldKind.Code, inputTransformation = UpperCase)
                GmSearchField(search, placeholder = "Search by registration or Job ID")
            }
        }
        GmCard(title = "Choices") {
            GmCheckbox(washing, { washing = it }, label = "Free Car Wash", description = "Added to the job card at no charge.")
            GmCheckbox(invalid, { invalid = it }, label = "I have checked the vehicle for existing damage", error = if (!invalid) "Tick this to continue." else null)
            GmCheckbox(false, {}, label = "Disabled", enabled = false)
            GmDivider()
            GmRadioGroup(
                options = listOf(GmOption("normal", "Normal"), GmOption("urgent", "Urgent", "Moves the job to the top of the bay queue."), GmOption("vip", "VIP", enabled = false)),
                selected = priority, onSelect = { priority = it }, label = "Priority",
            )
            GmDivider()
            GmSwitch(whatsapp, { whatsapp = it }, label = "WhatsApp Updates", description = "Send status updates to the customer.")
            GmSwitch(false, {}, label = "Disabled", enabled = false)
        }
    }
}

// MARK: Navigation

@Composable
private fun Navigation() {
    GmSection("App Bar and Side Menu", description = "Matte in both themes, as the web's phone header and sidebar. The current section is blue.") {
        GmCard(contentPadding = false) {
            GmAppBar(onMenu = {}, actions = { GmAppBarButton(GmIcons.Bell, "Notifications", onClick = {}) })
            Column(Modifier.background(GmTheme.colors.sidebar).padding(GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
                GmMenuRow("Dashboard", GmIcons.LayoutDashboard, onClick = {}, selected = true)
                GmMenuRow("Job Cards", GmIcons.Wrench, onClick = {})
                GmMenuRow("Payments", GmIcons.IndianRupee, onClick = {})
            }
        }
    }
    var primary by rememberSaveable { mutableIntStateOf(0) }
    var secondary by rememberSaveable { mutableIntStateOf(0) }
    var chip by rememberSaveable { mutableIntStateOf(0) }
    GmSection("Tabs, Chips and Menus", description = "Underline tabs for sections; segmented tabs for views of one list; chips filter.") {
        GmCard(contentPadding = false) {
            GmTabs(listOf(GmTab("My Jobs"), GmTab("All Open"), GmTab("Completed", 12)), primary, { primary = it })
            Column(Modifier.padding(GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                GmTabs(listOf(GmTab("In Progress"), GmTab("Ready"), GmTab("Delivered")), secondary, { secondary = it }, style = TabStyle.Segmented)
                Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                    listOf("All" to null, "Approved" to 4, "Pending" to 2).forEachIndexed { i, (label, count) ->
                        GmFilterChip(label, selected = chip == i, onClick = { chip = i }, count = count)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Row actions", style = GmType.body, color = GmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
                    GmOverflowMenu("More actions for JC-0019") { close ->
                        GmMenuHeader("JC-0019", "Hyundai Creta · XX00-XX-0001")
                        GmMenuDivider()
                        GmMenuItem("Print Job Card", onClick = close, leadingIcon = GmIcons.ChevronRight)
                        GmMenuItem("Assign Engineer", onClick = close, leadingIcon = GmIcons.User)
                        GmMenuDivider()
                        GmMenuItem("Cancel Job Card", onClick = close, leadingIcon = GmIcons.X, destructive = true)
                    }
                }
            }
        }
    }
}

// MARK: Data display

private data class PartRow(val number: String, val name: String, val qty: String, val amount: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataDisplay() {
    GmSection("Status, Plates and Avatars") {
        GmCard {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm), verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                GmStatusBadge("Received", Tone.Neutral)
                GmStatusBadge("In Progress", Tone.Info)
                GmStatusBadge("Awaiting QC", Tone.Pending)
                GmStatusBadge("Awaiting Parts", Tone.Warning)
                GmStatusBadge("Completed", Tone.Success, icon = GmIcons.Check)
                GmStatusBadge("RWR", Tone.Error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                GmPlate("RJ 14 TA 9091")
                GmPlate("MH 12 AB 3456", large = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                GmAvatar("Deepak Yadav", size = AvatarSize.Small)
                GmAvatar("Deepak Yadav")
                GmAvatar("Deepak Yadav", size = AvatarSize.Large)
                GmAvatarGroup(listOf("Arvind Gupta", "Deepak Yadav", "Test Technician", "Ravi Kumar", "Meena Joshi"))
            }
        }
    }
    GmSection("Record Cards", description = "One card per record; the screen passes the status badge. GmRecordCard fits any console record.") {
        GmRecordCard(
            "Sample Garage", code = "XXX001",
            badges = { GmStatusBadge("Trial", Tone.Info) },
            facts = listOf(
                GmFact("Location", "Sample City", GmIcons.MapPin), GmFact("Plan", "Sample Plan", GmIcons.Package),
                GmFact("Cycle", "Yearly", GmIcons.CalendarDays), GmFact("Vehicles", "12", GmIcons.Car),
            ),
            footer = "Joined 1 Dec 2026",
            onClick = {},
        )
        GmRecordCard(
            "Sample Plan", code = "sample_plan",
            badges = { GmStatusBadge("Popular", Tone.Info); GmStatusBadge("Active", Tone.Success) },
            menu = { GmOverflowMenu("More for Sample Plan") { close -> GmMenuItem("Edit Plan", leadingIcon = GmIcons.Pencil, onClick = close) } },
            subtitle = "A sample description.",
            facts = listOf(
                GmFact("Monthly", "₹0", GmIcons.IndianRupee), GmFact("Yearly", "₹0", GmIcons.IndianRupee),
                GmFact("Branches", "Unlimited", GmIcons.Building), GmFact("Staff", "Unlimited", GmIcons.Users),
            ),
            footer = "Public · 0 live garages",
        )
        GmVehicleCard(
            "Volkswagen Polo GT", "XX00-XX-0001", makeYear = "2020",
            facts = listOf("Last Service" to "16 Jul 2025", "Fuel Type" to "Diesel", "Mileage" to "67,897 km"),
            status = { GmStatusBadge("Active", Tone.Success) },
        )
        GmCustomerCard(
            "Sample Customer", tier = { GmStatusBadge("Premium Pro", Tone.Neutral) }, vehicles = 2, lastVisit = "15 Jul 2026",
            phone = "00000 00000", email = "customer@example.com", address = "Sample Address, City 000000",
        )
        GmServiceCard(
            "CVG-JS-816", "Periodic Service (Major)", registration = "XX00-XX-0002",
            status = { GmStatusBadge("In Progress", Tone.Info) },
            facts = listOf("Owner" to "Sample Owner", "Vehicle" to "Hyundai Creta", "Advisor" to "Sample Advisor", "Technician" to "Sample Technician"),
            timeValue = "2h 36m", progress = 0.8f,
        )
        GmServiceCard(
            "CVG-JS-790", "Brake Pad Replacement", registration = "XX00-XX-0003",
            status = { GmStatusBadge("Awaiting Parts", Tone.Warning) },
            facts = listOf("Owner" to "Sample Owner", "Technician" to "Sample Technician"),
            timeValue = "Overdue by 1h 10m", progress = 1f, overdue = true,
        )
    }
    GmSection("Stat Cards", description = "Two per row on phones, four from 600dp.") {
        GmStatGrid(content = listOf(
            { m -> GmStatCard("Open Job Cards", "14", m, hint = "3 overdue", hintIsError = true) },
            { m -> GmStatCard("Awaiting QC", "4", m, hint = "Oldest 2h") },
            { m -> GmStatCard("Delivered Today", "9", m) },
            { m -> GmStatCard("Billed Today", "₹2,82,510", m, hint = "+12% vs yesterday", hintTone = Tone.Success, icon = GmIcons.IndianRupee) },
        ))
    }
    GmSection("Charts", description = "Series blue, green, amber, brand red, grey. Earlier periods muted beside the current one.") {
        GmCard(title = "Revenue, Last 6 Months") {
            GmBarChart(listOf(4.2f, 5.1f, 4.8f, 6.0f, 5.6f, 7.1f), listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
                contentDescription = "Revenue rose from 4.2 lakh in July to 7.1 lakh in December.")
        }
        GmCard(title = "Jobs Completed, This Week") {
            GmLineChart(listOf(12f, 18f, 15f, 22f, 19f, 26f, 24f), listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
                contentDescription = "Jobs completed per day, from 12 on Monday to 24 on Sunday.")
        }
        GmCard(title = "Payment Methods") {
            GmDonutChart(
                listOf(GmChartSegment("UPI", 54f), GmChartSegment("Card", 26f), GmChartSegment("Cash", 14f), GmChartSegment("Other", 6f)),
                contentDescription = "UPI 54%, card 26%, cash 14%, other 6%.", center = "₹8.4L",
            )
        }
        GmCard(title = "Targets") {
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xl), verticalAlignment = Alignment.CenterVertically) {
                GmProgressRing(0.72f, contentDescription = "72% of the monthly target")
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                    GmMeter("Engine oil", "72%", 0.72f)
                    GmMeter("Brake pads", "41%", 0.41f, tone = Tone.Warning)
                }
            }
        }
    }
    GmSection("Icon Tiles and Timeline", description = "Tiles take a tone only when it means something. Timeline markers are squares.") {
        GmCard {
            Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                GmIconTile(GmIcons.Car)
                GmIconTile(GmIcons.Receipt, tone = Tone.Info)
                GmIconTile(GmIcons.CircleCheck, tone = Tone.Success)
                GmIconTile(GmIcons.TriangleAlert, tone = Tone.Warning)
                GmIconTile(GmIcons.CircleAlert, tone = Tone.Error, size = GmControlSize.sm)
            }
            GmTimeline(listOf(
                GmTimelineEntry("Vehicle received", "4 Dec 2026, 9:10 am · Gate", Tone.Neutral),
                GmTimelineEntry("Work started", "4 Dec 2026, 10:05 am · Deepak Yadav", Tone.Info),
                GmTimelineEntry("QC passed", "4 Dec 2026, 4:40 pm · Meena Joshi", Tone.Success),
            ))
        }
    }
    GmSection("Cards and Lists") {
        GmCard(title = "Job", description = "Key–value rows inside a card.", headerAction = { GmButton("Edit", onClick = {}, variant = ButtonVariant.Ghost, size = ButtonSize.Small) },
            footer = { GmButton("Print", onClick = {}, variant = ButtonVariant.Outline, size = ButtonSize.Small); GmButton("Start Work", onClick = {}, size = ButtonSize.Small) }) {
            GmKeyValue("Job ID", "JC-0019", mono = true)
            GmKeyValue("Vehicle", "Maruti Suzuki Brezza")
            GmKeyValue("Odometer In", "45,210 km", numeric = true)
            GmInset { Text("Brake pads — front, noise while braking.", style = GmType.body, color = GmTheme.colors.textPrimary) }
            GmProgressBar(0.6f, "3 of 5 tasks done")
            Text("3 of 5 tasks done", style = GmType.bodySmall, color = GmTheme.colors.textMuted)
        }
        GmCard(contentPadding = false) {
            GmListRow("RJ-14-CR-7756", description = "Hyundai Venue · Arvind Gupta", meta = "JC-0022 · Bay 1 · Due 5 Dec 2026, 1:35 pm",
                titleStyle = GmType.code, titleTrailing = { GmStatusBadge("Awaiting QC", Tone.Pending) }, onClick = {})
            GmDivider()
            GmListRow("Deepak Yadav", description = "Technician · Lift 1", leading = { GmAvatar("Deepak Yadav") }, showChevron = true, onClick = {})
            GmDivider()
            GmListRow("RJ-45-CC-1029", description = "Maruti Suzuki Swift · Deepak Yadav", meta = "Overdue · due 5 Dec 2026, 12:35 pm", metaIsError = true,
                titleStyle = GmType.code, titleTrailing = { GmStatusBadge("Awaiting Parts", Tone.Warning) }, onClick = {})
        }
    }
    GmSection("Table", description = "A table from 600dp; stacked rows on phones. Numbers right-aligned.") {
        GmCard(contentPadding = false) {
            GmTable(
                items = listOf(
                    PartRow("BP-1042", "Brake pads — front", "1 set", "₹2,450.00"),
                    PartRow("OF-0210", "Oil filter", "1", "₹380.00"),
                    PartRow("EO-5W30", "Engine oil 5W-30", "3.5 L", "₹2,170.00"),
                ),
                columns = listOf(
                    GmColumn("Part", 1.6f, text = { it.name }),
                    GmColumn("Part Number", 1.2f, text = { it.number }, mono = true),
                    GmColumn("Qty", 0.8f, CellAlign.End, text = { it.qty }, numeric = true),
                    GmColumn("Amount", 1.1f, CellAlign.End, text = { it.amount }, numeric = true),
                ),
                key = { it.number },
            )
        }
    }
    GmSection("Loading") {
        GmLogoLoader()
        GmCard(contentPadding = false) { GmListSkeleton(rows = 2) }
        Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
            GmSpinner()
            GmSkeleton(Modifier.height(16.dp).weight(1f))
        }
    }
}

// MARK: Feedback

@Composable
private fun Feedback(toasts: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var dialog by rememberSaveable { mutableStateOf(false) }
    var destructive by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var formSheet by rememberSaveable { mutableStateOf(false) }
    GmSection("Alerts", description = "Inline messages. Form errors stay under their field.") {
        GmAlert("Odometer reading is lower than at the last visit.", tone = Tone.Warning, title = "Check the Odometer")
        GmAlert("Estimate approved by the customer.", tone = Tone.Success)
        GmAlert("Couldn't reach the server. Check the connection and try again.", tone = Tone.Error, action = {
            GmButton("Try Again", onClick = {}, variant = ButtonVariant.Outline, size = ButtonSize.Small)
        })
        GmAlert("Parts arrive tomorrow before 11 am.", tone = Tone.Info)
    }
    GmSection("Empty State") {
        GmCard { Box(Modifier.height(220.dp)) {
            GmEmptyState(
                "No open job cards at this branch.", action = { GmButton("Create Job Card", onClick = {}, leadingIcon = GmIcons.Plus, variant = ButtonVariant.Outline) },
            )
        } }
    }
    GmSection("Overlays") {
        GmCard {
            GmButton("Open Confirmation", onClick = { dialog = true }, variant = ButtonVariant.Outline, fullWidth = true)
            GmButton("Open Destructive Confirmation", onClick = { destructive = true }, variant = ButtonVariant.Outline, fullWidth = true)
            GmButton("Open Bottom Sheet", onClick = { sheet = true }, variant = ButtonVariant.Outline, fullWidth = true)
            GmButton("Open Form Sheet", onClick = { formSheet = true }, variant = ButtonVariant.Outline, fullWidth = true)
            GmButton("Show Toast", onClick = { scope.launch { toasts.showSnackbar("Work started on JC-0019.") } }, variant = ButtonVariant.Outline, fullWidth = true)
        }
    }
    if (dialog) GmConfirmDialog(
        "Complete JC-0019?", "Reserved parts are issued from stock and the job card is locked.", "Work Complete",
        onConfirm = { dialog = false }, onDismiss = { dialog = false }, dismissLabel = "Not Yet",
    )
    if (destructive) GmConfirmDialog(
        "Void invoice INV-2027-0142?", "The invoice stays on record as void and its payments must be refunded.", "Void Invoice",
        onConfirm = { destructive = false }, onDismiss = { destructive = false }, destructive = true,
    )
    if (sheet) GmBottomSheet("Assign Engineer", onDismiss = { sheet = false }) {
        var who by remember { mutableStateOf<String?>("deepak") }
        GmRadioGroup(listOf(GmOption("deepak", "Deepak Yadav"), GmOption("ravi", "Ravi Kumar"), GmOption("test", "Test Technician")), who, { who = it }, label = null)
        GmButton("Assign", onClick = { sheet = false }, size = ButtonSize.Large, fullWidth = true)
    }
    if (formSheet) {
        var name by rememberSaveable { mutableStateOf("") }
        GmFormSheet(
            "New Lead",
            onDismiss = { formSheet = false },
            unsaved = if (name.isNotBlank()) "lead" else null,
            actions = { GmButton("Save Lead", onClick = { formSheet = false }, size = ButtonSize.Large, modifier = Modifier.weight(1f)) },
        ) {
            GmPageColumn {
                val field = rememberTextFieldState()
                LaunchedEffect(field) { snapshotFlow { field.text.toString() }.collect { name = it } }
                GmTextField(field, label = "Customer name", required = true)
            }
        }
    }
}
