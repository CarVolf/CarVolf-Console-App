package com.carvolf.volfconsole.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.carvolf.volfconsole.app.account.AccountScreen
import com.carvolf.volfconsole.app.garages.GarageDetailScreen
import com.carvolf.volfconsole.app.garages.GaragesScreen
import com.carvolf.volfconsole.app.ghostm.GhostMTheme
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmBottomNav
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmEmptyState
import com.carvolf.volfconsole.app.ghostm.components.GmNavItem
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.components.GmLoadingState
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.approvals.ApprovalsScreen
import com.carvolf.volfconsole.app.branding.BrandingScreen
import com.carvolf.volfconsole.app.features.FeaturesScreen
import com.carvolf.volfconsole.app.features.GarageFeaturesScreen
import com.carvolf.volfconsole.app.master.MasterScreen
import com.carvolf.volfconsole.app.plans.PlansScreen
import com.carvolf.volfconsole.app.users.UsersScreen
import com.carvolf.volfconsole.app.sections.ConsoleSection
import com.carvolf.volfconsole.app.sections.SectionScreen
import com.carvolf.volfconsole.app.signin.BiometricLock
import com.carvolf.volfconsole.app.signin.SignInScreen
import com.carvolf.volfconsole.app.signin.UnlockScreen
import com.carvolf.volfconsole.app.splash.SplashScreen
import com.carvolf.volfconsole.shared.api.ApiException
import com.carvolf.volfconsole.shared.auth.AuthRepository
import com.carvolf.volfconsole.shared.auth.FingerprintSignIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import com.carvolf.volfconsole.shared.settings.ThemeSetting
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.BrandLogo
import com.carvolf.volfconsole.app.ghostm.components.GmDivider
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize

/*
 * One route type per bottom tab ([ConsoleSection.tab]). They must be distinct types: switching tabs pops to the
 * start tab with saveState/restoreState and launchSingleTop, and Navigation tells destinations apart by type, so
 * tabs that shared one type with an argument all resolved to the start tab and the bar never moved.
 */
@Serializable data object GaragesTab
@Serializable data object ApprovalsTab
@Serializable data object PlansTab
@Serializable data object MasterTab

private fun tabRoute(section: ConsoleSection): Any = when (section) {
    ConsoleSection.Garages -> GaragesTab
    ConsoleSection.Approvals -> ApprovalsTab
    ConsoleSection.Plans -> PlansTab
    ConsoleSection.Master -> MasterTab
    else -> error("${section.name} isn't a tab")
}

private fun NavDestination.tabSection(): ConsoleSection? = when {
    hasRoute(GaragesTab::class) -> ConsoleSection.Garages
    hasRoute(ApprovalsTab::class) -> ConsoleSection.Approvals
    hasRoute(PlansTab::class) -> ConsoleSection.Plans
    hasRoute(MasterTab::class) -> ConsoleSection.Master
    else -> null
}
/** An area opened from Account, with a back arrow. */
@Serializable data class SectionRoute(val section: String)
@Serializable data object AccountRoute
/** One garage, opened from the Garages tab. */
@Serializable data class GarageRoute(val id: String)

/** One master list ([MasterList] name). */

/** One garage's features. */
@Serializable data class GarageFeaturesRoute(val id: String)

/** [SplashScreen] over the app: playing, fading out, gone. */
private enum class SplashStage { Playing, Leaving, Done }

private val ACCOUNT_ITEM = GmNavItem("Account", GmIcons.User)

/**
 * Root: sign-in until a session exists, then the console. A 401 anywhere returns to sign-in. A session locked with
 * "Unlock with fingerprint" shows [UnlockScreen] first. Debug builds can browse the shell without a session
 * ("Explore Demo"); [startSection] (a [ConsoleSection] name from the launch intent) opens that demo on one area,
 * without the opening [SplashScreen].
 */
@Composable
fun App(startSection: String? = null) {
    // Light unless the person picked Dark in Account → Appearance; the phone's own setting isn't followed.
    val theme by koinInject<ThemeSetting>().choice.collectAsStateWithLifecycle()
    GhostMTheme(dark = theme.dark) {
        val auth = koinInject<AuthRepository>()
        val environment = koinInject<AppEnvironment>()
        val lock = koinInject<BiometricLock>()
        val fingerprint = koinInject<FingerprintSignIn>()
        val signedIn by auth.signedIn.collectAsStateWithLifecycle()
        val locked by lock.locked.collectAsStateWithLifecycle()
        var demo by rememberSaveable { mutableStateOf(environment.developerTools && startSection != null) }
        // Once per launch: saved, so turning the phone or coming back to a restored app doesn't replay it.
        var splash by rememberSaveable { mutableStateOf(if (startSection == null) SplashStage.Playing else SplashStage.Done) }
        Box(Modifier.fillMaxSize()) {
            // The app starts underneath, so its first load runs during the splash; screen readers get it when the splash goes.
            Box(if (splash == SplashStage.Playing) Modifier.fillMaxSize().clearAndSetSemantics { } else Modifier.fillMaxSize()) {
                when {
                    // The unlock screen asks for the fingerprint as soon as it opens, so it waits for the splash.
                    signedIn && locked -> if (splash != SplashStage.Playing) UnlockScreen(lock, fingerprint, onUsePassword = auth::forgetOnThisDevice)
                    signedIn -> SignedIn()
                    demo -> Main(startSection = startSection, onExitDemo = { demo = false })
                    else -> SignInScreen(askFingerprint = splash != SplashStage.Playing, onExploreDemo = if (environment.developerTools) ({ demo = true }) else null)
                }
            }
            if (splash != SplashStage.Done) {
                SplashScreen(onLeaving = { splash = SplashStage.Leaving }, onFinished = { splash = SplashStage.Done })
            }
        }
    }
}

/**
 * Reads /me before showing the console. The server decides who is a console admin and refuses everyone else; the app
 * only hides the areas the admin hasn't been given ([com.carvolf.volfconsole.shared.api.Platform.areas]). The server
 * checks every call regardless.
 */
@Composable
private fun SignedIn() {
    val auth = koinInject<AuthRepository>()
    val me by auth.current.collectAsStateWithLifecycle()
    val lock = koinInject<BiometricLock>()
    val fingerprint = koinInject<FingerprintSignIn>()
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    // Fingerprint is on but this phone has no sign-in key for this person yet (switched on in an earlier version, or
    // someone else signed in): set it up quietly.
    val email = me?.user?.email
    LaunchedEffect(email) { if (email != null && lock.enabled.value) fingerprint.enrol(email) }
    LaunchedEffect(attempt) {
        if (auth.current.value != null) return@LaunchedEffect
        error = null
        try {
            auth.me()
        } catch (e: ApiException) {
            error = e.message
        }
    }
    when {
        me != null -> Main(areas = me?.platform?.areas ?: emptyList(), superAdmin = me?.platform?.superAdmin == true)
        error != null -> GmPage {
            val scope = rememberCoroutineScope()
            GmEmptyState(error ?: "", icon = GmIcons.CircleAlert, action = {
                Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
                    GmButton("Try Again", onClick = { attempt++ }, variant = ButtonVariant.Outline)
                    GmButton("Sign Out", onClick = { scope.launch { auth.signOut() } }, variant = ButtonVariant.Ghost)
                }
            })
        }
        else -> GmPage { GmLoadingState() }
    }
}

/**
 * The console: one bottom tab per [ConsoleSection.tabs] entry the admin may open, then Account. [areas] are the
 * admin's console areas; null in the debug demo, which has no session and shows every area without data.
 * [superAdmin] offers what only a Super Admin may do (the server checks again). [onExitDemo] is set only in the demo.
 */
@Composable
private fun Main(areas: List<String>? = null, superAdmin: Boolean = false, startSection: String? = null, onExitDemo: (() -> Unit)? = null) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val environment = koinInject<AppEnvironment>()

    val demo = areas == null
    val tabs = ConsoleSection.tabs.filter { it.openTo(areas) }
    val more = ConsoleSection.more.filter { it.openTo(areas) }
    val routes: List<Any> = tabs.map(::tabRoute) + AccountRoute
    val items = tabs.map { GmNavItem(it.title, it.icon) } + ACCOUNT_ITEM
    val current = when {
        destination?.hasRoute(AccountRoute::class) == true -> routes.lastIndex
        destination?.tabSection() != null -> tabs.indexOf(destination.tabSection())
        else -> -1
    }

    GmPage(
        systemBarInsets = false,
        drawBehindBottomBar = true,
        topBar = { if (current >= 0) ConsoleTopBar(items[current].label, divider = tabs.getOrNull(current) != ConsoleSection.Master) },
        bottomBar = {
            if (current >= 0) GmBottomNav(items, current, onSelect = { index ->
                nav.navigate(routes[index]) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            })
        },
    ) {
        val start = ConsoleSection.byName(startSection ?: "")?.takeIf { it.tab && it in tabs }?.let(::tabRoute) ?: routes.first()
        if (startSection != null && ConsoleSection.byName(startSection)?.let { !it.tab && it in more } == true) {
            LaunchedEffect(Unit) { nav.navigate(SectionRoute(startSection)) }
        }
        Box(Modifier.fillMaxSize()) {
            NavHost(nav, startDestination = start) {
                // In the demo (no session) every tab shows its "Not Connected" placeholder.
                composable<GaragesTab> {
                    if (demo) SectionScreen(ConsoleSection.Garages) else GaragesScreen(onOpen = { nav.navigate(GarageRoute(it)) })
                }
                composable<ApprovalsTab> { if (demo) SectionScreen(ConsoleSection.Approvals) else ApprovalsScreen() }
                composable<PlansTab> { if (demo) SectionScreen(ConsoleSection.Plans) else PlansScreen(superAdmin = superAdmin) }
                composable<MasterTab> {
                    if (demo) SectionScreen(ConsoleSection.Master) else MasterScreen(areas, superAdmin = superAdmin)
                }
                composable<SectionRoute> { e ->
                    val back = { nav.popBackStack(); Unit }
                    when (val section = ConsoleSection.byName(e.toRoute<SectionRoute>().section)) {
                        null -> Unit
                        ConsoleSection.Features -> if (demo) SectionScreen(section, onBack = back) else FeaturesScreen(onBack = back)
                        ConsoleSection.Users -> if (demo) SectionScreen(section, onBack = back) else UsersScreen(onBack = back, superAdmin = superAdmin)
                        ConsoleSection.Branding -> if (demo) SectionScreen(section, onBack = back) else BrandingScreen(onBack = back)
                        else -> SectionScreen(section, onBack = back)
                    }
                }
                if (!demo) composable<GarageRoute> { e ->
                    val id = e.toRoute<GarageRoute>().id
                    GarageDetailScreen(
                        id,
                        onBack = { nav.popBackStack() },
                        onOpenFeatures = if (ConsoleSection.Features.openTo(areas)) ({ nav.navigate(GarageFeaturesRoute(id)) }) else null,
                    )
                }
                if (!demo) composable<GarageFeaturesRoute> { e ->
                    GarageFeaturesScreen(e.toRoute<GarageFeaturesRoute>().id, onBack = { nav.popBackStack() })
                }
                composable<AccountRoute> {
                    AccountScreen(
                        sections = more,
                        onOpenSection = { nav.navigate(SectionRoute(it.name)) },
                        onExitDemo = onExitDemo,
                    )
                }
            }
        }
    }
}

/**
 * The console's top bar above every tab: the CarVolf Console wordmark ([BrandLogo]) in the left corner, on the
 * surface colour with a hairline under it ([divider] false when the tab draws its own [GmTabs] right under it). The
 * tab's name isn't drawn (the bottom navigation shows it, as [GmTopBar] draws no titles) but names the screen for
 * screen readers. Screens opened from a tab keep their own Back [GmTopBar].
 */
@Composable
private fun ConsoleTopBar(title: String, divider: Boolean = true) {
    val colors = GmTheme.colors
    Column(Modifier.fillMaxWidth().background(colors.surface).windowInsetsPadding(WindowInsets.statusBars).semantics { paneTitle = title }) {
        Row(
            Modifier.fillMaxWidth().height(GmControlSize.lg + GmSpacing.sm).padding(horizontal = GmSpacing.page),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandLogo(Modifier.width(GmLayout.topBarLogoWidth))
        }
        if (divider) GmDivider()
    }
}

