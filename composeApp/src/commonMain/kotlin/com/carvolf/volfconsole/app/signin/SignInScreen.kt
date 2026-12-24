package com.carvolf.volfconsole.app.signin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.BrandLogo
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
import com.carvolf.volfconsole.app.ghostm.components.GmCheckbox
import com.carvolf.volfconsole.app.ghostm.components.GmFieldGroup
import com.carvolf.volfconsole.app.ghostm.components.GmIconButton
import com.carvolf.volfconsole.app.ghostm.components.GmPasswordField
import com.carvolf.volfconsole.app.ghostm.components.GmTextField
import com.carvolf.volfconsole.app.ghostm.components.DigitsOnly
import com.carvolf.volfconsole.app.ghostm.components.FieldKind
import com.carvolf.volfconsole.app.ghostm.tokens.GmLayout
import com.carvolf.volfconsole.app.ghostm.tokens.GmSpacing
import com.carvolf.volfconsole.app.ghostm.tokens.GmType
import com.carvolf.volfconsole.app.ghostm.tokens.Tone
import com.carvolf.volfconsole.app.resources.Res
import com.carvolf.volfconsole.app.resources.garage_hero
import com.carvolf.volfconsole.shared.api.CodeMethod
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

private enum class LoginPage { SignIn, Code, ForgotPassword }

/**
 * Sign-in in two steps (email and password, then the authenticator code), plus what to do about a forgotten password.
 * [askFingerprint] is false while the splash still covers the screen, so the fingerprint prompt waits for it.
 * [onExploreDemo] (debug builds only) opens the console shell without a session.
 */
@Composable
fun SignInScreen(viewModel: SignInViewModel = koinViewModel(), askFingerprint: Boolean = true, onExploreDemo: (() -> Unit)? = null) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fingerprintReady by viewModel.fingerprintReady.collectAsStateWithLifecycle()
    val fingerprintEnded by viewModel.fingerprintEnded.collectAsStateWithLifecycle()
    LaunchedEffect(askFingerprint) { if (askFingerprint) viewModel.offerFingerprint() }
    val focus = LocalFocusManager.current
    // Once the password is accepted, Android's password manager (if any) offers to save the email and password.
    val autofill = LocalAutofillManager.current
    val colors = GmTheme.colors
    var forgot by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    val page = when {
        state.step == SignInStep.Code -> LoginPage.Code
        forgot -> LoginPage.ForgotPassword
        else -> LoginPage.SignIn
    }

    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.password.text.toString() }.collect { viewModel.onPasswordChanged() }
    }
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.email.text.toString() }.collect { viewModel.onEmailChanged() }
    }
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.code.text.toString() }.collect { viewModel.onCodeChanged() }
    }

    val pageTitle = when (page) {
        LoginPage.SignIn -> "Sign In"
        LoginPage.Code -> "Two-Step Sign-In"
        LoginPage.ForgotPassword -> "Forgot Password?"
    }
    val subtitle = when (page) {
        LoginPage.SignIn -> "Sign in with your CarVolf Console account."
        LoginPage.Code -> if (state.method == CodeMethod.Authenticator) {
            "Enter the 6-digit code from your authenticator app for CarVolf Console."
        } else {
            "Enter one of the backup codes you saved when you set up two-step sign-in. Each code works once."
        }
        LoginPage.ForgotPassword -> "Console passwords are reset by a Super Admin."
    }

    Box(Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                .widthIn(max = GmLayout.formMaxWidth).fillMaxWidth(),
        ) {
            Box(Modifier.fillMaxWidth().height(GmLayout.signInHeroHeight)) {
                Image(
                    painter = painterResource(Res.drawable.garage_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(colors.surface.copy(alpha = 0.02f), colors.surface.copy(alpha = 0.82f)))
                    )
                )
                Column(
                    Modifier.align(Alignment.BottomStart).padding(horizontal = GmSpacing.xxl, vertical = GmSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(GmSpacing.sm),
                ) {
                    Text("TRUST  •  EXPERTISE  •  TECHNOLOGY", style = GmType.overline, color = colors.textSecondary)
                    BrandLogo(Modifier.width(GmLayout.signInLogoWidth))
                }
                if (page != LoginPage.SignIn) {
                    Row(
                        Modifier.align(Alignment.TopStart).padding(start = GmSpacing.md, top = GmSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GmIconButton(
                            GmIcons.ArrowLeft, "Back",
                            onClick = {
                                if (page == LoginPage.Code) viewModel.cancelCode() else forgot = false
                                notice = null
                            },
                            size = ButtonSize.Medium,
                            enabled = !state.busy,
                        )
                        Text("CarVolf Console", style = GmType.h4, color = colors.textPrimary)
                    }
                }
            }

            Column(
                Modifier.padding(horizontal = GmSpacing.xxl, vertical = GmSpacing.xxl)
                    .widthIn(max = GmLayout.formMaxWidth).fillMaxWidth(),
            ) {
                Text(pageTitle, style = GmType.h1, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(GmSpacing.xs))
                Text(subtitle, style = GmType.body, color = colors.textMuted)
                Spacer(Modifier.height(GmSpacing.xxl))

                when (page) {
                    LoginPage.SignIn -> GmFieldGroup {
                        if (fingerprintEnded) {
                            GmAlert("Fingerprint sign-in has ended on this phone. Sign in with your password once to turn it back on.", tone = Tone.Info)
                        }
                        GmTextField(
                            state = viewModel.email, label = "Email", placeholder = "Enter email address",
                            kind = FieldKind.Email, imeAction = ImeAction.Next,
                            onImeAction = { focus.moveFocus(FocusDirection.Down) },
                            enabled = !state.busy, error = state.emailError,
                            fieldModifier = Modifier.semantics { contentType = ContentType.Username + ContentType.EmailAddress },
                        )
                        GmPasswordField(
                            state = viewModel.password, label = "Password", placeholder = "Enter password",
                            enabled = !state.busy, error = state.passwordError,
                            onImeAction = { focus.clearFocus(); viewModel.signIn(onPasswordAccepted = { autofill?.commit() }) },
                            fieldModifier = Modifier.semantics { contentType = ContentType.Password },
                        )
                        state.error?.let { GmAlert(it, tone = Tone.Error) }
                        GmButton("Continue", onClick = { focus.clearFocus(); viewModel.signIn(onPasswordAccepted = { autofill?.commit() }) },
                            size = ButtonSize.Large, loading = state.busy, fullWidth = true)
                        if (fingerprintReady) {
                            GmButton("Sign In with Fingerprint", onClick = { focus.clearFocus(); viewModel.signInWithFingerprint() },
                                variant = ButtonVariant.Outline, size = ButtonSize.Large, enabled = !state.busy, fullWidth = true)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                            Text("Forgot password?", style = GmType.caption, color = colors.textMuted)
                            GmButton("Ask a Super Admin", onClick = { forgot = true; notice = null },
                                variant = ButtonVariant.Link, size = ButtonSize.Small)
                        }
                        if (onExploreDemo != null) {
                            GmButton("Explore Demo", onClick = onExploreDemo, variant = ButtonVariant.Ghost, fullWidth = true)
                        }
                    }

                    LoginPage.Code -> GmFieldGroup {
                        val authenticator = state.method == CodeMethod.Authenticator
                        GmTextField(
                            state = viewModel.code,
                            label = if (authenticator) "Authenticator Code" else "Backup Code",
                            placeholder = if (authenticator) "6-digit code" else "Backup code",
                            kind = if (authenticator) FieldKind.Number else FieldKind.Code,
                            inputTransformation = if (authenticator) DigitsOnly(max = 6) else null,
                            imeAction = ImeAction.Done,
                            onImeAction = { focus.clearFocus(); viewModel.verify() },
                            enabled = !state.busy, error = state.codeError,
                            fieldModifier = Modifier.semantics { contentType = ContentType.SmsOtpCode },
                        )
                        if (authenticator && state.canTrust) {
                            GmCheckbox(
                                checked = state.trustDevice,
                                onCheckedChange = viewModel::onTrustDeviceChanged,
                                label = "Trust This Phone for 30 Days",
                                description = "Next time, sign in with your password and fingerprint or screen lock instead of a code.",
                                enabled = !state.busy,
                            )
                        }
                        state.error?.let { GmAlert(it, tone = Tone.Error) }
                        GmButton("Verify", onClick = { focus.clearFocus(); viewModel.verify() },
                            size = ButtonSize.Large, loading = state.busy, fullWidth = true)
                        GmButton(
                            if (authenticator) "Use a backup code instead" else "Use the authenticator app instead",
                            onClick = { viewModel.useMethod(if (authenticator) CodeMethod.BackupCode else CodeMethod.Authenticator) },
                            variant = ButtonVariant.Link, size = ButtonSize.Small, enabled = !state.busy,
                        )
                        Text(
                            "Lost your phone? A Super Admin can reset your two-step sign-in in the CarVolf Console on the web.",
                            style = GmType.caption, color = colors.textMuted,
                        )
                    }

                    LoginPage.ForgotPassword -> GmFieldGroup {
                        GmAlert(
                            "Ask another Super Admin to send you a new set-password link from the CarVolf Console on the web. " +
                                "Links are never sent through this app.",
                            tone = Tone.Info,
                        )
                        GmButton("Back to Sign In", onClick = { forgot = false }, variant = ButtonVariant.Outline,
                            size = ButtonSize.Large, fullWidth = true)
                    }
                }
            }
        }
    }
}
