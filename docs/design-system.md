# GhostM: the CarVolf mobile app's design system

**GhostM** is Ghost UI for mobile: the app uses the same design language as the web app's **Ghost UI** tokens and component specs with the CarVolf choices on top (the `#1C70D4` blue for one thing per screen, 16dp cards, 6dp controls, hairlines instead of shadows, no pill shapes). The web's spec is the source of truth:

| Web (BMS-CarVolf) | What it decides |
| --- | --- |
| `packages/design-tokens/colors.css` | Every colour, light and dark |
| `packages/design-tokens/ghost-ui-style.css` | Component sizes, radii, variants (`.cn-button`, `.cn-input`, `.cn-card`…) |
| `apps/garage/docs/design/design-system.md` | Principles, layout, tabs, tables, content rules |
| `apps/garage/src/config/status.ts` | Status labels and tones |

Change a value on the web first, then here, in the same week, so the two apps never drift.

Everything lives in `composeApp/src/commonMain/.../app/ghostm` and is shared by Android and iOS:

| Path | Holds |
| --- | --- |
| `tokens/Colors.kt` | `GmColors` (light and dark), status `Tone`s |
| `tokens/Typography.kt` | `GmType` scale |
| `tokens/Dimens.kt` | `GmSpacing`, `GmRadius`, `GmStroke`, `GmControlSize`, `GmIconSize`, `GmElevation`, `GmMotion`, `GmLayout` |
| `tokens/BadgeVector.kt` | The round Console badge (generated from the app icon SVG; regenerate, never hand-edit) |
| `tokens/LogoVector.kt` | The CarVolf Console wordmark (generated from design's `Splash Console.svg`; the opening scene draws the same shapes; regenerate, never hand-edit) |
| `tokens/SplashArt.kt` | The rest of the opening scene's artwork, and the wordmark's shapes ready to animate (generated from design's `Splash Console.svg`; regenerate, never hand-edit). Only `splash/SplashScreen.kt` draws it |
| `Theme.kt` | `GhostMTheme`, `GmTheme.colors`; derives the Material 3 theme from the tokens |
| `Icons.kt` | `GmIcons` (Lucide paths) |
| `components/` | The `Gm*` components |
| `showcase/GhostMScreen.kt` | Every token and component, light and dark (debug builds: Account → Developer → GhostM) |

Domain mappings that use the system stay outside it: `app/ui/Status.kt` (job and part status → badge) and `app/ui/Format.kt` (dates, numbers).

## Rules

1. **Screens use `Gm*` components only.** No `Button`, `OutlinedTextField`, `Card`, `TabRow`, `AlertDialog` or `NavigationBar` from Material in a screen. Material is the engine inside the components; the theme is derived from our tokens so pieces we use directly (pull to refresh, the date picker, bottom sheets) still match.
2. **No raw values in screens.** Colours come from `GmTheme.colors`, text styles from `GmType`, sizes from `GmSpacing` / `GmRadius` / `GmControlSize` / `GmIconSize`. Margins and padding come from `GmSpacing`'s role tokens (`page`, `section`, `stack`, `card`, `rowHorizontal`, `field`, `sheet`…), which carry Android's Material 3 values for phones (see Spacing below). Use the raw scale (`xs`…`huge`) only for small gaps inside a block. No hex or raw dp padding in a feature file.
3. **Blue for one thing.** One `Primary` button per screen or section; everything else `Outline` or `Ghost`.
4. **Borders first.** Cards and bars use hairlines. Menus, dialogs, sheets, floating action buttons and floating navigation also use shadows.
5. **Never fully rounded.** Radio buttons and the bottom navigation's raised current-tab circle are the only circles. The floating navigation bar has fully rounded ends. Avatars, badges, switches and chips are 6dp rectangles.
6. **Colour is never the only signal.** Every status badge has a label; every alert has an icon and words.
7. **Status labels and tones come from `Status.kt`**, which mirrors the web's `status.ts`. Never pick a tone inline.
8. **Logo only through `BrandLogo`**, or `GmLogoLoader` while something loads.
9. **Before adding a component**, check the showcase and this file. If one is close, add a parameter. A new component goes in `components/`, takes data and callbacks (no view models, no API types), and is added to the showcase in the same change.
10. **No one-off abstractions.** A component exists because two screens need it.
11. **Icons are Lucide, always.** Only `GmIcons` (Lucide path data); never `Icons.*` from Material or a drawable. A missing icon is copied from lucide.dev into `GmIcons`.
12. **Creating opens a sheet.** Every create or add flow is a `GmFormSheet` over the screen it was started from, never a screen of its own. Short pickers and one-field forms are a `GmBottomSheet`. A create sheet's view models are scoped to the sheet, so each New starts empty.

## Tokens

### Colour (`GmTheme.colors`)

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| `primary` / `primaryHover` / `primaryActive` | `#1C70D4` / `#1862BC` / `#14529E` | `#4C93EA` / `#6AA6EF` / `#8BBAF3` | Primary button (pressed = hover), selection, focus |
| `primarySubtle` | `#E8F1FC` | `#14284A` | Selected nav item, chosen chip |
| `background` | `#F6F8F9` | `#131416` | The page behind cards |
| `muted` | `#EEF1F4` | `#1A1B1E` | Tab tracks, secondary buttons, skeletons, inner blocks |
| `surface` / `surfaceElevated` | `#FFFFFF` / `#FFFFFF` | `#1E1F23` / `#26272C` | Cards, bars, fields / menus, dialogs, sheets |
| `border` / `borderStrong` / `divider` | `#ECEDF0` / `#E0E2E7` / `#F0F1F4` | `#28292F` / `#34353C` / `#222328` | Card and row hairlines / field and outline strokes |
| `textPrimary` / `textSecondary` / `textMuted` / `textPlaceholder` / `textLink` | `#09090B` / `#363636` / `#71717A` / `#8D9EB2` / `#1862BC` | `#F4F4F5` / `#D4D4D8` / `#A1A1AA` / `#71717A` / `#8BBAF3` | Text |
| `success*`, `warning*`, `error*`, `info*`, `pending*`, `neutral*` | colors.css | colors.css | Each has the tone, `Subtle` (fills) and `Text` (readable text) |
| `disabledBackground` / `disabledText` | `#EBEBF0` / `#A1A1AA` | `#26272C` / `#5B5C63` | Disabled controls |
| `plate*` | white, black | same | Number plates stay white in both themes |
| `brandSecondary` / `Hover` / `Active` / `Subtle` | `#FF1619` / `#E00F12` / `#BF0C0F` / `#FFE9E9` | `#FF4A4D` / `#FF6366` / `#BF0C0F` / `#3A1517` | Brand red from the logo's flag: chart series 4 and brand moments only |
| `chart1`…`chart5` | `#1C70D4` `#00A965` `#D1A04A` `#FF1619` `#808089` | `#4C93EA` `#2CC98A` `#E0B466` `#FF4A4D` `#A1A1AA` | Chart series in order: blue, green, amber, brand red, grey |
| `chartMuted` | `#CBDEFF` (blue200) | `#2C5391` (blue800) | Earlier periods beside the highlighted current one |
| `sidebar` / `sidebarHover` | `#363636` / `#424242` | `#1A1A1A` / `#2A2A2A` | The matte app bar and side menu (web `--sidebar*`), in both themes; unused while the app uses the bottom bar |
| `sidebarText` / `sidebarTextStrong` / `sidebarLabel` / `sidebarIcon` / `sidebarDivider` | `#C3CBD6` / `#F6F8F9` / `#A6B3C2` / `#8D9EB2` / `#8D9EB2` 25% | same | Menu labels, garage name, group headings, icons, the hairline |
| `sidebarActive` / `onSidebarActive` | `#1C70D4` / white | same | The current menu item's fill and ink |

"Secondary" in the Ghost-UI sense is the grey `muted` fill (`ButtonVariant.Secondary`). The brand red (`brandSecondary`) is for charts and brand moments only: never errors, which use `error`.

**Garage brand colour (CarVolf BMS only).** CarVolf Console doesn't use it: it always draws in CarVolf blue and never
calls `GmBrandTheme`. The note below is kept because GhostM is shared with the BMS app.

**Garage brand colour.** A garage on an active subscription can set its own colour on the web (Garage Profile →
Preferences); `/api/v1/me` sends it as `garage.brandColor`. Once signed in, `GmBrandTheme` swaps the blue for it in
`primary`, `primaryHover`, `primaryActive`, `primarySubtle`, `onPrimary`, `focusRing`, `textLink` and the side menu's
`sidebarActive` / `onSidebarActive`, for light and dark (`shared/.../brand/BrandColor.kt` builds the shades and keeps them readable). Everything else stays as above,
including `info`, `chart1` and the splash screen. So a screen that means "blue" whatever the garage uses must read
`info` or `chart1`, not `primary`.

`GmPalette` holds the raw scales, the same in both themes: `blue50`…`blue900` and `gray0`…`gray900` (with `gray850`). Screens use the semantic colours above; take a scale step only where none fits (a chart, an illustration).

### Type (`GmType`)

SJ Pro, the web's typeface, in five weights (300–700), bundled in `composeResources/font` as a Latin subset (Latin, Latin Extended, punctuation, ₹). `GhostMTheme` loads it and provides the scale; `GmType.body` and the rest read it, so they work only inside the theme (outside it they fall back to the platform font). Codes use the platform monospace: the web's Geist Mono isn't bundled.

| Style | Size/line | Weight | Use |
| --- | --- | --- | --- |
| `display` | 28/36 | SemiBold | One figure or sign-in heading |
| `h1` | 24/32 | SemiBold | Screen title |
| `h2` | 20/28 | SemiBold | Large section, sheet title |
| `h3` | 18/26 | SemiBold | Top bar, dialog title |
| `h4` | 16/24 | SemiBold | Card title |
| `bodyLarge` | 16/24 | Regular | List row title |
| `body` | 14/20 | Regular | Body, values, descriptions |
| `bodySmall` | 12/16 | Regular | Meta, timestamps |
| `label` / `labelSmall` | 14/20, 12/16 | Medium | Labels, buttons, tabs / badges |
| `caption` | 12/16 | Regular | Helper and error text |
| `overline` | 11/16, +0.06em | Medium | Group labels (upper case, never sentences) |
| `code` / `codeLarge` | 14/20, 18/26 | Medium/SemiBold, mono | Job IDs, part and registration numbers |
| `numeric` | 14/20 | tabular figures | Money, quantities, odometer |

H5 and H6 are not defined: a phone screen has no use for six heading levels, and the web uses four. At most three sizes on one screen.

### Space, shape, size

| Token | Values |
| --- | --- |
| `GmSpacing` | A 4dp grid: `xxs 2`, `xs 4`, `sm 8`, `md 12`, `lg 16`, `xl 20`, `xxl 24`, `xxxl 32`, `huge 48`. Role tokens, with Android's Material 3 values for phones: `page 8` (screen margin) and `section 8` (between blocks of a screen): the console app's choice, where CarVolf BMS uses 16, `stack 8` (between cards in a list or grid), `card 16` / `cardCompact 12` (inside cards), `rowHorizontal 16` / `rowVertical 12` (list rows and table cells), `field 16` (between fields), `label 4` (label to its field), `fieldInset 16` (inside fields and selects), `sheet 16` / `sheetBottom 24` (sheets), `dialog 24` (inside dialogs), `control 8` (between buttons), `inline 8` (icon to text). |
| `GmRadius` | `xs 4` (checkbox, thumb), `control 6` (every control), `card 16` (cards, dialogs, sheets), `surface 20` |
| `GmStroke` | `hairline` (1px), `default 1dp`, `focus 2dp`, `focusHalo 3dp` |
| `GmControlSize` | `xs 28`, `sm 32`, `md 40`, `lg 48`; every touch target is at least 48dp |
| `GmCardSize` | `stat 96` | minimum height for consistent stat cards |
| `GmIconSize` | `xs 14`, `sm 16`, `md 20`, `lg 24`, `xl 40` |
| `GmElevation` | `none`, `nav 4dp` (the bottom navigation's raised circle), `overlay 6dp` (menus), `floating 6dp` (FAB and floating navigation bar), `modal 12dp` (dialogs, sheets) |
| `GmMotion` | `fast 120ms` (press, colour), `medium 180ms` (tabs, switch), `slow 200ms` (overlays, sliding highlight), `chart 900ms` (bars grow in, `chartDelay 80` + `chartStagger 60` per bar), `loader 1600ms` (one pass of the loading logo); easings `easeOut` (standard), `easeExit`, `easeEmphasized` |
| `GmLayout` | `compact 600dp`, `expanded 840dp`, `contentMaxWidth 840`, `formMaxWidth 560`, `dialogMaxWidth 480`, `signInHeroHeight 194` and `signInLogoWidth 152` (the sign-in hero band and its wordmark), `topBarLogoWidth 112` (the wordmark in the console top bar) |

Z-order needs no tokens in Compose: dialogs, sheets, menus and toasts are windows or popups and always sit above the page.

## Components

| Component | Ghost-UI | Key parameters |
| --- | --- | --- |
| `GmButton` | `.cn-button` | `variant` (Primary, Outline, Secondary, Ghost, Destructive, Link), `size` (Small 32, Medium 40, Large 48), `leadingIcon`, `trailingIcon`, `loading`, `enabled`, `fullWidth` |
| `GmFab` | Material FAB, card-rounded | `contentDescription` (required, names what it creates: "New job card"), `onClick`, `icon` (default plus). 56dp, blue, bottom end: pass to `GmPage(floatingActionButton = …)`, or in a `Box` align it `BottomEnd` with `GmSpacing.page` padding and pad the list's end with `GmFabClearance` (`GmPageColumn(fabClearance = true)`). The only way to start a new record: every Add, New or Invite action is a FAB, never a button in the top bar, above a list or in a row. With filter views or tabs it creates for the current one and hides where nothing can be created; a screen without `GmPage` raises its toasts above it. `PagedListView(fabClearance = true)` keeps the last row clear. |
| `GmIconButton` | `size-icon*` | `icon`, `contentDescription` (required), `variant`, `size` |
| `GmButtonRow` | dialog footer | Buttons right-aligned, primary last |
| `GmFormField` | `.cn-field` | `label`, `required`, `optional`, `description`, `helper`, `error`, and the control |
| `GmTextField` | `.cn-input`, `.cn-textarea`, `.cn-input-group` | `state: TextFieldState`, `kind` (Text, Name, Email, Phone, Number, Decimal, Code, Search), `lines` (>1 = textarea), `prefix`, `suffix`, `leadingIcon`, `trailing`, `readOnly`, `inputTransformation` (`DigitsOnly(max)`, `UpperCase`), `size` |
| `GmPasswordField` | `.cn-input` + show/hide | `state`, Show/Hide button built in |
| `GmSearchField` | input group | magnifier, clear button, Search key |
| `GmSelectField` | `.cn-select-*` | `options: List<GmOption>`, `selected`, `onSelect`; popup list with a check on the current value. An option whose label is a symbol (∞) sets `spoken`, the words a screen reader says instead |
| `GmDateField` | date picker | `LocalDate`, shown as "12 Jan 2027" |
| `GmCheckbox`, `GmRadioGroup`, `GmSwitch` | `.cn-checkbox`, `.cn-radio-group-item`, `.cn-switch` | whole row is the target; `description`, `error`, `enabled` |
| `GmFieldGroup` | `.cn-field-group` | fields 20dp apart |
| `GmTabs` | `.cn-tabs-*` | `style` Underline (sections) or Segmented (views of one list), `GmTab(label, count, icon)`: an optional Lucide icon before the label, in the label's colour |
| `GmTopBar` | page header | `title`, `onBack`, `subtitle`, `monoTitle`, `divider`, `actions` |
| `GmAppBar` | phone header in `app-shell.tsx` | not used by the app now (bottom navigation instead). Matte bar: menu button (`onMenu`), white wordmark, `actions` (`GmAppBarButton`); pads for the status bar |
| `GmNavDrawer` | `mobile-nav.tsx` sheet + `sidebar-nav.tsx` | not used by the app now. Side menu around the content: `state`, `groups: List<GmMenuGroup>` of `GmMenuEntry(key, label, icon)`, `selectedKey`, `onSelect`, `context` (garage · branch), `gesturesEnabled`, `footer`; Back closes it |
| `GmMenuRow` | `nav-link.tsx` | a 40dp menu row, blue fill when `selected`; for a drawer `footer` |
| `GmBottomNav` | `bottom-nav.tsx` | `GmNavItem(label, icon)`. A full-width bar attached to the system navigation area, which it fills in its own colour (the system buttons sit on the bar), with two to five tabs. 16dp top corners (`GmRadius.card`), square at the bottom, a hairline and no shadow; only the raised circle casts a thin shadow. The active icon slides in a raised circle with a matching notch. All labels stay visible, blue for the active tab and muted for the others. Pages draw behind the bar and reserve `LocalGmBottomBarClearance` at the end of scrolling content. |
| `GmMenu`, `GmMenuItem`, `GmOverflowMenu`, `GmMenuHeader`, `GmMenuDivider` | `.cn-dropdown-menu-*` | Material 3 measures: 200–280dp wide (`GmLayout.menuMinWidth`/`menuMaxWidth`), 4dp below what opened it, 48dp items with 12dp sides; `destructive` items, icons; `GmMenuHeader(title, subtitle)` says what the menu is about (the account menu); `GmMenuDivider` separates groups with 8dp around the line |
| `GmFilterChip` | FilterChips | `selected`, `count`, `icon` (Lucide, muted, before the label; give every chip in a row one) |
| `GmCard` | `.cn-card` | `title`, `description`, `headerAction`, `footer`, `compact`, `onClick`, `contentPadding` |
| `GmListRow` | `.cn-item` | `title`, `description`, `meta` (`metaIsError`), `leading`, `trailing`, `titleTrailing`, `showChevron`, `onClick`. For rows inside one card (settings, a menu, Master Data's group list); a list of records (garages, plans, users, master rows) is `GmRecordCard`s |
| `GmVehicleCard` | — | `model`, `registration`, `makeYear`, `facts` (up to three: Last Service, Fuel Type, Mileage), `status` slot, `image` (car glyph on muted until vehicles have photos), `showImage`, `onClick` |
| `GmCustomerCard` | — | `name`, `tier` slot, `vehicles`, `lastVisit`, `phone`, `email`, `address` (null lines left out), `onClick` |
| `GmRecordCard` | — | Any console record (garage, plan, subscription, add-on, approval, console user, master row): `title`, `code` (blue mono top line; without it the title takes the top line), `badges` and `menu` slots at the top end, `subtitle`, `facts` (`GmFact(label, value, icon, spoken)`; `spoken` for a value that is a symbol) two to a row, each with its Lucide icon muted before it (null values left out), `footer` (muted line under a hairline), `content` slot (a comparison, buttons), `onClick`. Compact padding. Lists show one card per record, `GmSpacing.stack` apart, never dividers |
| `GmServiceCard` | — | `jobNumber`, `title`, `registration`, `status` slot, `facts` two to a row (null values left out), `timeValue` + `progress` (time to completion over a bar), `overdue` (red), `onClick`. Lists show one card per item, `GmSpacing.stack` apart |
| `GmKeyValue` | — | `label`, `value`, `mono`, `numeric`, `spoken` (for a value with a symbol in it), `trailing` |
| `GmStatCard`, `GmStatGrid` | StatCard | `icon` in a 28dp tile before the label (the label may take two lines beside it), the figure below; one figure size per grid (24sp, or 18sp when the cards are narrow) and equal card heights in a row, so every card matches; 2 per row on phones, 4 from 600dp, or a fixed `columns` (3 counts in one row); `hintTone` for a trend, optional `icon`, `onClick` |
| `GmBarChart`, `GmLineChart`, `GmDonutChart`, `GmProgressRing`, `GmMeter`, `GmLegend` | charts | series colours `chart1`…`chart5` in order (`GmColors.series(i)`), earlier periods `chartMuted`; a `GmChartSegment` can bring its own `color` (a status donut) and `legendValue` (a count); bars grow in with `GmMotion.chart`; `contentDescription` (required) says what the chart shows |
| `GmIconTile` | — | icon on a 6dp tinted square; `tone` only when it means something, else muted |
| `GmTimeline`, `GmTimelineEntry` | — | events joined by a hairline; square markers coloured by `tone`, the title carries the meaning |
| `GmTable`, `GmColumn` | `.cn-table-*` | a table from 600dp, stacked rows below; `align` End for numbers |
| `GmSection`, `GmInset`, `GmDivider`, `GmIconText` | — | page groups, muted inner block, hairline |
| `GmStatusBadge` | StatusBadge | `label`, `tone`, `icon`. Screens use `StatusBadge(group, key)` (`ui/Status.kt`), which adds the tone's icon: success CircleCheck, info Info, pending Clock, warning TriangleAlert, error CircleAlert, none for neutral |
| `GmPlate` | PlateNumber | registration on a white plate |
| `GmAvatar`, `GmAvatarGroup` | `.cn-avatar` | initials, 6dp corners, sizes 24/32/40 |
| `GmProgressBar`, `GmSpinner`, `GmSkeleton`, `GmListSkeleton` | `.cn-progress`, `.cn-skeleton` | progress has a required description |
| `GmAlert` | `.cn-alert` | `tone`, `title`, `action`; errors and warnings are announced |
| `GmLogoLoader` | — | the CarVolf Console logo with its stripes as the loading bar: they fill from the left, over and over. For a whole screen or sheet, through `GmLoadingState`; inside a field, card or button use `GmSpinner`. Not below 112dp wide |
| `GmEmptyState`, `GmErrorState`, `GmLoadingState` | `.cn-empty` | one sentence and the one next action; scrollable so pull to refresh works |
| `GmDialog`, `GmConfirmDialog` | `.cn-dialog-*`, alert dialog | title names the object; `destructive`; a long body scrolls, the buttons stay in view |
| `GmBottomSheet` | Sheet | phone form of the web's drawer; short pickers and one-field forms |
| `GmFormSheet` | Sheet (form) | every create flow: nearly full height, header with `title`/`subtitle`, Close and optional `onBack` (a step), scrolling content, `actions` pinned above the keyboard. Not dragged closed; while `unsaved` is set ("job card"), closing asks "Discard this job card?" first |
| `GmToastHost` | `.cn-toast` | through `GmPage(toasts = …)` |
| `GmPage`, `GmPageColumn`, `GmActionBar` | page layout | top bar, bottom bar, toasts; content capped at 840dp and centred; `drawBehindBottomBar` runs the content on under a see-through bottom bar |
| `BrandLogo` | `<Logo>` | follows light/dark |
| `BrandBadge` | app icon | the round CarVolf Console badge (wolf, wordmark, CONSOLE on its own dark circle), from `tokens/BadgeVector.kt`; fixed colours, square, at least 40dp. Not on screens for now: the console top bar uses `BrandLogo` |

Example:

```kotlin
GmPage(topBar = { GmTopBar("New Check-In", onBack = onBack) }, bottomBar = {
    GmActionBar { GmButton("Create Job Card", onClick = vm::create, size = ButtonSize.Large, loading = state.busy, modifier = Modifier.weight(1f)) }
}) {
    GmPageColumn(maxWidth = GmLayout.formMaxWidth) {
        GmFieldGroup {
            GmTextField(vm.registration, label = "Registration Number", kind = FieldKind.Code, inputTransformation = UpperCase, required = true, error = state.registrationError)
            GmTextField(vm.mobile, label = "Mobile Number", kind = FieldKind.Phone, prefix = "+91", inputTransformation = DigitsOnly(max = 10), required = true)
            GmSelectField(FUEL_OPTIONS, state.fuel, vm::setFuel, label = "Fuel Type")
        }
    }
}
```

## Forms

- Labels above fields, Title Case; `required = true` adds a red `*` (read as "required"); `optional = true` adds "(optional)". Mark whichever is rarer on the form.
- One error per field, one line, sentence case, under the field, with an icon; the field turns red. Errors come from the view model (client checks) or the API's `fieldErrors`.
- Text lives in `TextFieldState` in the view model, so it survives rotation and secrets aren't copied into Strings. Restrict input with `inputTransformation`, not by filtering in a callback.
- `kind` sets the keyboard. `imeAction` / `onImeAction` move to the next field or submit, so a form can be filled without touching the screen.
- Fields are 48dp on phones; `FieldSize.Medium` (40dp) only for filters and toolbars.
- Form actions: a sticky `GmActionBar` for task screens; otherwise a full-width primary button at the end of the form. Forms are at most 560dp wide on tablets.
- Never a toast for a validation error.

## Responsive behaviour

The app is designed and checked at 360dp (phone), 600dp (small tablet: the gate and QC) and 840dp+.

- **Content width:** `GmPage` caps content at 840dp and centres it; forms at 560dp; dialogs at 480dp.
- **Tables:** `GmTable` is a real table from 600dp and stacked label–value rows below, so nothing scrolls sideways on a phone.
- **Stat cards:** two per row below 600dp, four from 600dp; one figure size per grid (18sp when the cards are narrow) and equal heights in a row.
- **Tabs:** underline tabs scroll sideways when they don't fit; segmented tabs share the width.
- **Buttons:** sticky action bars split the width equally; `fullWidth` on phones for a form's main action.
- **Dialogs and sheets:** dialogs keep a 16dp margin on phones; sheets are full width.
- **Navigation:** `GmBottomNav` with one tab per console area the admin may open (`ConsoleSection.tabs`) and Account, five at most. Tab pages run behind it (`GmPage(drawBehindBottomBar = true)` in `App.kt`). Above the tabs, the console's top bar (`ConsoleTopBar` in `App.kt`) shows the `BrandLogo` wordmark in the left corner (`GmLayout.topBarLogoWidth`, 112dp); the tab's name is not drawn (the bottom navigation shows it) but names the screen for screen readers. A tab whose first row is `GmTabs` (Master Data: the web's groups, Vehicles, Services, Parts and Locations, as underline tabs, and each group's lists as segmented tabs under them) drops the top bar's hairline. `GmTopBar` draws no titles (`SHOW_SCREEN_TITLES` in `Navigation.kt`, as in CarVolf BMS) but still names each screen for screen readers. Screens opened from a tab keep their own Back `GmTopBar`. `GmAppBar` and `GmNavDrawer` (the web's side menu) stay in the library for a later tablet layout.

## Accessibility

Built in, so screens get it by using the components:

- Touch targets at least 48dp; checkbox, radio and switch rows are the target, label included.
- Every icon-only button requires a `contentDescription`.
- Fields expose their label and error to TalkBack; required is announced.
- Tabs, radios, checkboxes, switches and the select have the right roles and selected states.
- Headings (`GmTopBar`, card and section titles) are marked as headings.
- Error and warning alerts are polite live regions; dialogs and sheets announce their title.
- Focus: fields draw a 2dp blue stroke; buttons draw a halo under keyboard focus.
- Contrast: text tokens meet 4.5:1 on their surfaces, except `textPlaceholder` (examples only, never information), and field strokes follow the web's open decision on WCAG 1.4.11 (see the web doc).
- Motion is feedback only and under 200ms; the skeleton pulse, the spinner and the loading logo are the only repeating animations.

## Differences from the web, and open items

| Item | Here | Why |
| --- | --- | --- |
| Font | SJ Pro, Latin subset; platform mono for codes | The subset keeps the app small (about 350 KB for five weights). **Open: confirm the SJ Pro licence covers embedding in a distributed app before a store release.** |
| Default field height | 48dp | Phones are touch-only; the web uses 48 on tablets for the same reason |
| Navigation | Bottom navigation (five tabs at most) | The web uses a side menu; the app keeps a bottom bar, and areas beyond the tabs open from Account |
| Hover | Pressed state uses the web's hover colour | Touch screens have no hover |
| Dark mode | Follows the system | The web has tokens but no toggle yet; CarVolf BMS has a Light/Dark choice in Profile → Appearance that Console hasn't taken yet |
| Tablet layout | Content capped and centred | A navigation rail and two-pane detail screens come with the first tablet screen |
| Not built yet | Multi-select, date range, file upload, stepper, pagination, breadcrumbs, tooltip | No v1 screen needs them (lists scroll and refresh instead of paginating; the camera flow will define upload). Add each with its first screen. |
