package com.carvolf.volfconsole.app.signin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmIconTile
import com.carvolf.volfconsole.app.ghostm.components.GmPage
import com.carvolf.volfconsole.app.ghostm.tokens.GmControlSize
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.shared.auth.FingerprintResult
import com.carvolf.volfconsole.shared.auth.FingerprintSignIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

/**
 * Shown instead of the app while a fingerprint-locked session waits. It asks for the fingerprint as soon as it
 * opens; the buttons are only for after the person closes the prompt. "Use Password Instead" forgets the
 * session on this phone and goes to sign-in.
 */
@Composable
fun UnlockScreen(lock: BiometricLock, fingerprint: FingerprintSignIn, onUsePassword: () -> Unit) {
    val colors = GmTheme.colors
    val signsIn by fingerprint.ready.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun unlock() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            // The locked session has usually ended (30 idle minutes), so get a new one with the same fingerprint
            // rather than open the old one and ask again.
            if (signsIn) {
                when (val result = fingerprint.signIn()) {
                    FingerprintResult.SignedIn, FingerprintResult.Cancelled -> Unit
                    is FingerprintResult.Failed -> error = result.message
                    FingerprintResult.PasswordNeeded -> onUsePassword()
                }
                busy = false
                return@launch
            }
            when (val result = lock.unlock()) {
                UnlockResult.Unlocked, UnlockResult.Cancelled -> Unit
                is UnlockResult.Failed -> error = result.message
                // The sealed session is gone; App() shows sign-in on its own. Nothing to show here.
                is UnlockResult.SignInAgain -> Unit
            }
            busy = false
        }
    }

    LaunchedEffect(Unit) { unlock() }

    GmPage {
        Box(Modifier.fillMaxSize().padding(it).padding(GmSpacing.page), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = GmLayout.formMaxWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GmSpacing.lg),
            ) {
                GmIconTile(GmIcons.Lock, size = GmControlSize.lg)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                    Text("CarVolf Console is Locked", style = GmType.h3, color = colors.textPrimary, textAlign = TextAlign.Center)
                    Text(
                        if (signsIn) "Use your fingerprint to open it." else "Use your fingerprint or phone PIN to open it.",
                        style = GmType.body, color = colors.textSecondary, textAlign = TextAlign.Center,
                    )
                }
                error?.let { GmAlert(it, tone = Tone.Error) }
                GmButton("Unlock", onClick = ::unlock, size = ButtonSize.Large, loading = busy, fullWidth = true)
                GmButton("Use Password Instead", onClick = onUsePassword, variant = ButtonVariant.Ghost, enabled = !busy, fullWidth = true)
            }
        }
    }
}
