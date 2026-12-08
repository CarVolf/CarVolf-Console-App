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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.AvatarSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmAvatar
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmCard
import com.carvolf.volfconsole.app.ghostm.components.GmListRow
import com.carvolf.volfconsole.app.ghostm.components.GmSpinner
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.GmPageColumn
import com.carvolf.volfconsole.app.ghostm.components.GmSwitch
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.sections.ConsoleSection
import com.carvolf.volfconsole.shared.api.Me
import org.koin.compose.viewmodel.koinViewModel

/**
 * Account tab: who is signed in, the console areas that aren't bottom tabs ([sections], only those this admin may
 * open), fingerprint unlock and sign-out.
 * [onOpenDesignSystem] is set only in debug builds; [onExitDemo] only in the debug demo, which has no session.
 */
@Composable
fun AccountScreen(
    sections: List<ConsoleSection>,
    onOpenSection: (ConsoleSection) -> Unit,
    onExitDemo: (() -> Unit)? = null,
    onOpenDesignSystem: (() -> Unit)? = null,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = GmTheme.colors
    GmPageColumn {
        when (val s = state) {
            AccountState.NoSession -> Unit
            AccountState.Loading -> GmCard { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { GmSpinner() } }
            is AccountState.Failed -> GmAlert(s.message, tone = Tone.Error, action = {
                GmButton("Try Again", onClick = viewModel::load, variant = ButtonVariant.Outline, size = ButtonSize.Small)
            })
            is AccountState.Ready -> Ready(s.me, viewModel)
        }

        // Outside the account state so these open offline and in the demo too.
        if (sections.isNotEmpty()) GmCard(title = "Console", contentPadding = false) {
            sections.forEach { section ->
                GmListRow(section.title, description = section.description, leading = {
                    Icon(section.icon, contentDescription = null, tint = colors.textMuted)
                }, showChevron = true, onClick = { onOpenSection(section) })
            }
        }

        if (onOpenDesignSystem != null) GmCard(title = "Developer", description = "Shown in debug builds only.", contentPadding = false) {
            GmListRow("GhostM", description = "Design system: tokens and every component", leading = {
                Icon(GmIcons.Palette, contentDescription = null, tint = colors.textMuted)
            }, showChevron = true, onClick = onOpenDesignSystem)
        }

        if (onExitDemo != null) GmButton("Exit Demo", onClick = onExitDemo, variant = ButtonVariant.Outline, fullWidth = true)
        else if (state is AccountState.Ready) GmButton("Sign Out", onClick = viewModel::signOut, variant = ButtonVariant.Outline, fullWidth = true)
    }
}

@Composable
private fun Ready(me: Me, viewModel: AccountViewModel) {
    val colors = GmTheme.colors
    val name = me.user.name
    Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.section)) {
        GmCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                GmAvatar(name, size = AvatarSize.Large)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GmSpacing.xxs)) {
                    Text(name, style = GmType.h4, color = colors.textPrimary)
                    Text(listOfNotNull(roleLabel(me.platform.role), me.user.email).joinToString(" · "), style = GmType.body, color = colors.textMuted)
                }
            }
        }

        if (viewModel.biometricAvailable) {
            val enabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
            val message by viewModel.biometricMessage.collectAsStateWithLifecycle()
            GmCard(title = "Security") {
                Column(verticalArrangement = Arrangement.spacedBy(GmSpacing.md)) {
                    GmSwitch(
                        checked = enabled,
                        onCheckedChange = viewModel::setBiometric,
                        label = "Unlock with Fingerprint",
                        description = "Ask for your fingerprint or phone PIN each time the app opens. Your password isn't stored.",
                    )
                    message?.let { GmAlert(it, tone = Tone.Error) }
                }
            }
        }
    }
}

/** "super_admin" → "Super Admin". */
private fun roleLabel(role: String?): String? =
    role?.split('_')?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
