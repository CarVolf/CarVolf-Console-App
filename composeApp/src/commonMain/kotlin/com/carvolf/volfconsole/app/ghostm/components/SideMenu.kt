package com.carvolf.volfconsole.app.ghostm.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmIconSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmRadius
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmStroke
import com.carvolf.volfconsole.app.ghostm.tokens.GmType

/*
 * The app's top-level navigation, as the web shows it on a phone (app-shell.tsx, mobile-nav.tsx): a matte-black
 * bar with the menu button, the white wordmark and the notifications bell, and a side menu that slides in from
 * the left with the sections in groups. Matte black in both themes; the current section is the brand blue.
 */

/** One side-menu entry. [key] identifies it to the caller (a route, a section id). */
data class GmMenuEntry(val key: String, val label: String, val icon: ImageVector)

/** A titled run of side-menu entries, e.g. "Finance": Payments. A group with no items isn't drawn. */
data class GmMenuGroup(val label: String, val items: List<GmMenuEntry>)

/** The side menu's width, as the web's `w-72`. */
private val MenuWidth = 288.dp

/**
 * The matte-black app bar: menu button, wordmark in the middle, [actions] (the bell) at the end. It pads itself
 * below the status bar. Pages draw their own [GmTopBar] under it for the page title.
 */
@Composable
fun GmAppBar(onMenu: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val colors = GmTheme.colors
    Box(modifier.fillMaxWidth().background(colors.sidebar).windowInsetsPadding(WindowInsets.statusBars).height(56.dp)) {
        Row(Modifier.align(Alignment.CenterStart).padding(start = GmSpacing.sm)) {
            GmAppBarButton(GmIcons.Menu, "Open navigation", onMenu)
        }
        BrandLogo(Modifier.align(Alignment.Center).width(112.dp), onDark = true)
        Row(Modifier.align(Alignment.CenterEnd).padding(end = GmSpacing.sm), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** An icon button for the matte bar: sidebar ink. For [GmAppBar]'s actions too. */
@Composable
fun GmAppBarButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    val colors = GmTheme.colors
    Box(
        Modifier.size(GmControlSize.minTouchTarget).padding(GmSpacing.sm)
            .background(colors.sidebar, GmRadius.controlShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = colors.sidebarText, modifier = Modifier.size(GmIconSize.md)) }
}

/**
 * The side menu around [content]: open it with [state] (the app bar's menu button), swipe or tap outside to
 * close. The sheet shows the wordmark, [context] (garage and branch) under it, then [groups] with [selectedKey]
 * filled blue. [onSelect] gets the tapped item's key; close the menu there. [footer] sits under the groups.
 * Back closes an open menu. [gesturesEnabled] false (on a screen without the menu button) stops the edge swipe.
 */
@Composable
fun GmNavDrawer(
    state: DrawerState,
    groups: List<GmMenuGroup>,
    selectedKey: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    context: String? = null,
    gesturesEnabled: Boolean = true,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = GmTheme.colors
    ModalNavigationDrawer(
        drawerState = state,
        modifier = modifier,
        gesturesEnabled = gesturesEnabled || state.isOpen,
        scrimColor = colors.scrim,
        drawerContent = {
            ModalDrawerSheet(
                drawerState = state,
                modifier = Modifier.width(MenuWidth).fillMaxHeight(),
                drawerShape = RectangleShape,
                drawerContainerColor = colors.sidebar,
                drawerContentColor = colors.sidebarText,
                windowInsets = WindowInsets(0),
            ) {
                Column(
                    Modifier.fillMaxHeight().verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars),
                ) {
                    Column(Modifier.padding(start = GmSpacing.sm, end = GmSpacing.sm, top = GmSpacing.sm, bottom = GmSpacing.sm)) {
                        BrandLogo(Modifier.width(144.dp), onDark = true)
                        if (context != null) Text(
                            context,
                            style = GmType.bodySmall,
                            color = colors.sidebarLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = GmSpacing.sm),
                        )
                    }
                    Column(
                        Modifier.padding(horizontal = GmSpacing.sm).selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(GmSpacing.lg),
                    ) {
                        groups.filter { it.items.isNotEmpty() }.forEach { group ->
                            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
                                Text(
                                    group.label.uppercase(),
                                    style = GmType.overline,
                                    color = colors.sidebarLabel,
                                    modifier = Modifier.padding(start = GmSpacing.sm, bottom = GmSpacing.sm).semantics { heading() },
                                )
                                group.items.forEach { item -> MenuRow(item, item.key == selectedKey) { onSelect(item.key) } }
                            }
                        }
                    }
                    Box(Modifier.padding(GmSpacing.sm).fillMaxWidth().hairlineHeight().background(colors.sidebarDivider))
                    Column(Modifier.padding(horizontal = GmSpacing.sm, vertical = GmSpacing.sm), content = footer)
                }
            }
        },
        content = content,
    )
}

/** A side-menu row, as the web's NavLink: 40dp, icon and label, blue fill when current. */
@Composable
fun GmMenuRow(label: String, icon: ImageVector, onClick: () -> Unit, selected: Boolean = false) {
    MenuRow(GmMenuEntry(label, label, icon), selected, onClick)
}

@Composable
private fun MenuRow(item: GmMenuEntry, selected: Boolean, onClick: () -> Unit) {
    val colors = GmTheme.colors
    val ink = if (selected) colors.onSidebarActive else colors.sidebarText
    Row(
        Modifier.fillMaxWidth().height(GmControlSize.md)
            .background(if (selected) colors.sidebarActive else colors.sidebar, GmRadius.controlShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = GmSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GmSpacing.md),
    ) {
        Icon(item.icon, contentDescription = null, tint = if (selected) colors.onSidebarActive else colors.sidebarIcon, modifier = Modifier.size(GmIconSize.md))
        Text(item.label, style = GmType.label, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
