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
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.carvolf.volfconsole.app.ghostm.GmIcons
import com.carvolf.volfconsole.app.ghostm.GmTheme
import com.carvolf.volfconsole.app.ghostm.components.BrandLogo
import com.carvolf.volfconsole.app.ghostm.components.ButtonSize
import com.carvolf.volfconsole.app.ghostm.components.ButtonVariant
import com.carvolf.volfconsole.app.ghostm.components.GmAlert
import com.carvolf.volfconsole.app.ghostm.components.GmButton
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
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

private enum class LoginPage { SignIn, ForgotPassword, NewPassword, Verification }

/**
 * Sign-in plus the account recovery screens, using the shared web sign-in design language.
 * [onExploreDemo] (debug builds only) opens the console shell without a session.
 */
@Composable
fun SignInScreen(viewModel: SignInViewModel = koinViewModel(), onExploreDemo: (() -> Unit)? = null) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val colors = GmTheme.colors
    var page by rememberSaveable { mutableStateOf(LoginPage.SignIn) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    val newPassword = remember { TextFieldState() }
    val confirmPassword = remember { TextFieldState() }
    val verificationCode = remember { TextFieldState() }

    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.password.text.toString() }.collect { viewModel.onPasswordChanged() }
    }
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.email.text.toString() }.collect { viewModel.onEmailChanged() }
    }

    val pageTitle = when (page) {
        LoginPage.SignIn -> "Sign In"
        LoginPage.ForgotPassword -> "Forgot Password?"
        LoginPage.NewPassword -> "Create New Password"
        LoginPage.Verification -> "2FA Verification"
    }
    val subtitle = when (page) {
        LoginPage.SignIn -> "Welcome back to CarVolf Console."
        LoginPage.ForgotPassword -> "Enter your registered workshop email below. We'll send you a secure link to reset your manager account password."
        LoginPage.NewPassword -> "Choose a strong, secure password for your workspace account."
        LoginPage.Verification -> "Enter the 6-digit verification code sent to your registered device."
    }

    Box(Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                .widthIn(max = GmLayout.formMaxWidth).fillMaxWidth(),
        ) {
            Box(Modifier.fillMaxWidth().height(194.dp)) {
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
                    BrandLogo(Modifier.width(152.dp))
                }
                if (page != LoginPage.SignIn) {
                    GmIconButton(
                        GmIcons.ArrowLeft, "Back",
                        onClick = { page = LoginPage.SignIn; notice = null },
                        modifier = Modifier.align(Alignment.TopStart).padding(start = GmSpacing.md, top = GmSpacing.sm),
                        size = ButtonSize.Medium,
                    )
                    Text("CarVolf Console", style = GmType.h4, color = colors.textPrimary,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 58.dp, top = 19.dp))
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
                            onImeAction = { focus.clearFocus(); viewModel.signIn() },
                            fieldModifier = Modifier.semantics { contentType = ContentType.Password },
                        )
                        state.error?.let { GmAlert(it, tone = Tone.Error) }
                        GmButton("Sign In", onClick = { focus.clearFocus(); viewModel.signIn() },
                            size = ButtonSize.Large, loading = state.busy, fullWidth = true)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs)) {
                            Text("Forgot password?", style = GmType.caption, color = colors.textMuted)
                            GmButton("Ask a super admin", onClick = { page = LoginPage.ForgotPassword; notice = null },
                                variant = ButtonVariant.Link, size = ButtonSize.Small)
                        }
                        if (onExploreDemo != null) {
                            GmButton("Explore Demo", onClick = onExploreDemo, variant = ButtonVariant.Ghost, fullWidth = true)
                        }
                    }

                    LoginPage.ForgotPassword -> GmFieldGroup {
                        GmTextField(
                            state = viewModel.email, label = "Registered Email",
                            placeholder = "Enter registered email address", kind = FieldKind.Email,
                            enabled = true, error = state.emailError,
                            fieldModifier = Modifier.semantics { contentType = ContentType.EmailAddress },
                        )
                        notice?.let { GmAlert(it, tone = Tone.Info) }
                        GmButton("Send Reset Link", onClick = {
                            notice = "Console password resets are handled by the CarVolf platform team. Ask another super admin for a reset link."
                        }, size = ButtonSize.Large, fullWidth = true)
                        GmButton("I have a reset link", onClick = { page = LoginPage.NewPassword; notice = null },
                            variant = ButtonVariant.Link, size = ButtonSize.Small)
                    }

                    LoginPage.NewPassword -> GmFieldGroup {
                        GmPasswordField(state = newPassword, label = "New Password", placeholder = "Create a password")
                        PasswordStrength(newPassword.text.toString())
                        GmPasswordField(state = confirmPassword, label = "Confirm New Password", placeholder = "Re-enter password")
                        Text("Password requirements:", style = GmType.label, color = colors.textPrimary)
                        RequirementLine("Minimum 12 characters", newPassword.text.length >= 12)
                        RequirementLine("At least one uppercase letter and number",
                            newPassword.text.any(Char::isUpperCase) && newPassword.text.any(Char::isDigit))
                        RequirementLine("At least one special symbol",
                            newPassword.text.any { !it.isLetterOrDigit() })
                        notice?.let { GmAlert(it, tone = Tone.Info) }
                        GmButton("Reset Password", onClick = {
                            notice = if (newPassword.text.length < 12 || newPassword.text.toString() != confirmPassword.text.toString()) {
                                "Check that both passwords match and meet the requirements."
                            } else {
                                "Password reset isn't connected yet. Ask another super admin for help."
                            }
                        }, size = ButtonSize.Large, fullWidth = true)
                        GmButton("Continue to verification", onClick = { page = LoginPage.Verification; notice = null },
                            variant = ButtonVariant.Link, size = ButtonSize.Small)
                    }

                    LoginPage.Verification -> GmFieldGroup {
                        GmTextField(
                            state = verificationCode, label = null, placeholder = "Enter 6-digit code",
                            kind = FieldKind.Number, inputTransformation = DigitsOnly(max = 6),
                        )
                        notice?.let { GmAlert(it, tone = Tone.Info) }
                        GmButton("Verify", onClick = {
                            notice = if (verificationCode.text.length == 6) "Two-step verification isn't connected yet." else "Enter the 6-digit code."
                        }, size = ButtonSize.Large, fullWidth = true)
                        Column(Modifier.fillMaxWidth().padding(top = GmSpacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Didn't receive the code?", style = GmType.caption, color = colors.textMuted)
                            GmButton("Resend code", onClick = {
                                notice = "Code delivery isn't connected yet. Ask another super admin for help."
                            }, variant = ButtonVariant.Link, size = ButtonSize.Small)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordStrength(password: String) {
    val colors = GmTheme.colors
    val strong = password.length >= 12 && password.any(Char::isUpperCase) &&
        password.any(Char::isDigit) && password.any { !it.isLetterOrDigit() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(4) { index ->
            Spacer(
                Modifier.weight(1f).height(3.dp)
                    .background(if (strong || index < password.length / 4) colors.success else colors.border)
            )
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (strong) "Strong password" else "Password strength", style = GmType.caption,
            color = if (strong) colors.successText else colors.textMuted)
        Text(if (strong) "Safe to proceed" else "Add length and variety", style = GmType.caption, color = colors.textMuted)
    }
}

@Composable
private fun RequirementLine(label: String, met: Boolean) {
    val colors = GmTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(GmSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(if (met) "✓" else "○", style = GmType.label, color = if (met) colors.success else colors.textMuted)
        Text(label, style = GmType.caption, color = colors.textMuted)
    }
}
