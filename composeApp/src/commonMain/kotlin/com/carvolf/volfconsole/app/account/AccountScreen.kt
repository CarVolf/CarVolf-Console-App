package com.carvolf.volfconsole.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.AppEnvironment
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.AvatarSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmAvatar
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.shared.settings.ThemeChoice
import com.carvolf.volfconsole.app.ghostm.components.GmRadioGroup
import com.carvolf.volfconsole.app.ghostm.components.GmOption
import com.carvolf.volfconsole.app.ghostm.components.GmConfirmDialog
import com.carvolf.volfconsole.app.ghostm.components.GmKeyValue
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmSpinner
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.GmPageColumn
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.sections.ConsoleSection
import com.carvolf.volfconsole.app.signin.TrustedDevice
import com.carvolf.volfconsole.shared.api.Me
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Account tab: who is signed in, the console areas that aren't bottom tabs ([sections], only those this admin may
 * open), fingerprint unlock, forgetting a trusted phone, the app's version and sign-out.
 * [onOpenDesignSystem] is set only in debug builds; [onExitDemo] only in the debug demo, which has no session.
 */
@Composable
fun AccountScreen(
    sections: List<ConsoleSection>,
    onOpenSection: (ConsoleSection) -> Unit,
    onExitDemo: (() -> Unit)? = null,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = GmTheme.colors
    val version = koinInject<AppEnvironment>().version
    GmPageColumn {
        when (val s = state) {
            AccountState.NoSession -> Unit
            AccountState.Loading -> GmCard { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { GmSpinner() } }
            is AccountState.Failed -> GmAlert(s.message, tone = Tone.Error, action = {
                GmButton("Try Again", onClick = viewModel::load, variant = ButtonVariant.Outline, size = ButtonSize.Small)
            })
            is AccountState.Ready -> Ready(s.me)
        }

        Appearance(viewModel)
        if (state !is AccountState.NoSession) Security(viewModel, signedInEmail = (state as? AccountState.Ready)?.me?.user?.email)

        // Outside the account state so these open offline and in the demo too.
        if (sections.isNotEmpty()) GmCard(title = "Console", contentPadding = false) {
            sections.forEach { section ->
                GmListRow(section.title, description = section.description, leading = {
                    Icon(section.icon, contentDescription = null, tint = colors.textMuted)
                }, showChevron = true, onClick = { onOpenSection(section) })
            }
        }

        GmCard(title = "About") {
            Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                GmKeyValue("App", "CarVolf Console")
                if (version.isNotBlank()) GmKeyValue("Version", version)
            }
        }

        if (onExitDemo != null) GmButton("Exit Demo", onClick = onExitDemo, variant = ButtonVariant.Outline, fullWidth = true)
        else if (state is AccountState.Ready) GmButton("Sign Out", onClick = viewModel::signOut, variant = ButtonVariant.Outline, fullWidth = true)
    }
}

@Composable
private fun Ready(me: Me) {
    val colors = GmTheme.colors
    val name = me.user.name
    GmCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
            GmAvatar(name, size = AvatarSize.Large)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
                Text(name, style = GmType.h4, color = colors.textPrimary)
                Text(listOfNotNull(roleLabel(me.platform.role), me.user.email).joinToString(" · "), style = GmType.body, color = colors.textMuted)
            }
        }
    }
}

/** Light or Dark for the whole app, saved on this phone. Light until changed; it shows signed out too. */
@Composable
private fun Appearance(viewModel: AccountViewModel) {
    val choice by viewModel.themeChoice.collectAsStateWithLifecycle()
    GmCard(title = "Appearance") {
        GmRadioGroup(
            options = ThemeChoice.entries.map { GmOption(it, it.label) },
            selected = choice,
            onSelect = viewModel::setTheme,
            label = null,
        )
    }
}

/**
 * Fingerprint unlock and the trusted phone, when this phone has either. Both live on the phone, so this shows offline
 * too; [signedInEmail] is null until the account has loaded.
 */
@Composable
private fun Security(viewModel: AccountViewModel, signedInEmail: String?) {
    val trustedEmail by viewModel.trustedEmail.collectAsStateWithLifecycle()
    if (!viewModel.biometricAvailable && trustedEmail == null) return
    GmCard(title = "Security") {
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
            if (viewModel.biometricAvailable) {
                val enabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
                val message by viewModel.biometricMessage.collectAsStateWithLifecycle()
                GmSwitch(
                    checked = enabled,
                    onCheckedChange = viewModel::setBiometric,
                    label = "Sign In with Fingerprint",
                    description = "Open the app and sign in with your fingerprint instead of your password and code. Your password isn't stored.",
                )
                val signsIn by viewModel.fingerprintSignsIn.collectAsStateWithLifecycle()
                if (enabled && !signsIn) {
                    Text(
                        "For your security, this finishes turning on the next time you sign in with your password.",
                        style = GmType.caption, color = GmTheme.colors.textMuted,
                    )
                }
                message?.let { GmAlert(it, tone = Tone.Error) }
            }
            trustedEmail?.let { TrustedPhone(it, signedInEmail, onForget = viewModel::forgetThisPhone) }
        }
    }
}

/** "Trust This Phone" is on: say for whom, and offer to forget it after a confirm. */
@Composable
private fun TrustedPhone(trustedEmail: String, signedInEmail: String?, onForget: () -> Unit) {
    val colors = GmTheme.colors
    var confirming by rememberSaveable { mutableStateOf(false) }
    // The token may belong to someone else who signed in on this phone before; name it unless it's this account.
    val forSomeoneElse = signedInEmail == null || trustedEmail != TrustedDevice.normalize(signedInEmail)
    Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.sm)) {
        Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
            Text("Trusted Phone", style = GmType.bodyLarge, color = colors.textPrimary)
            Text(
                if (forSomeoneElse) "Sign-in as $trustedEmail skips the authenticator code on this phone."
                else "Sign-in skips the authenticator code on this phone. Your password is still needed.",
                style = GmType.body,
                color = colors.textMuted,
            )
        }
        GmButton("Forget This Phone", onClick = { confirming = true }, variant = ButtonVariant.Outline, size = ButtonSize.Small)
    }
    if (confirming) GmConfirmDialog(
        title = "Forget This Phone?",
        description = "The next sign-in${if (forSomeoneElse) " as $trustedEmail" else ""} on this phone will ask for a code from the authenticator app.",
        confirmLabel = "Forget Phone",
        onConfirm = {
            confirming = false
            onForget()
        },
        onDismiss = { confirming = false },
        destructive = true,
    )
}

/** "super_admin" → "Super Admin". */
private fun roleLabel(role: String?): String? =
    role?.split('_')?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
