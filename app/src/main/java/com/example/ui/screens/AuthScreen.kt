package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import com.example.ui.components.VybGlassAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AuthCredentialHelper
import com.example.core.findActivityOrNull
import com.example.core.vybAutofill
import com.example.data.model.ThemeMode
import com.example.data.model.UsernameAvailability
import com.example.ui.components.CostaRicaPhoneVisualTransformation
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybGoogleButton
import com.example.ui.components.VybLogoBadge
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.formatCostaRicaPhone
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.RegistrationViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun AuthScreen(
    authViewModel: AuthViewModel,
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    @Suppress("UNUSED_PARAMETER") isSplashFinished: Boolean = true
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val vybColors = LocalVybColors.current
    val scrollState = rememberScrollState()
    val passwordSectionRequester = remember { BringIntoViewRequester() }
    val signInButtonRequester = remember { BringIntoViewRequester() }
    val imeVisible = WindowInsets.isImeVisible

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Iniciar sesión, 1 = Crear cuenta
    var passwordFocused by remember { mutableStateOf(false) }
    var showLoginPassword by remember { mutableStateOf(false) }
    var showRegisterPassword by remember { mutableStateOf(false) }
    var showRegisterConfirmPassword by remember { mutableStateOf(false) }
    var showSmsFallback by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetIdentifier by remember { mutableStateOf("") }

    LaunchedEffect(context) {
        authViewModel.loadRememberedIdentifier(context)
    }

    LaunchedEffect(passwordFocused, imeVisible, selectedTab) {
        if (selectedTab == 0 && passwordFocused) {
            delay(140L)
            signInButtonRequester.bringIntoView()
        }
    }

    val backdropPrimary = MaterialTheme.colorScheme.primary
    val backdropTertiary = MaterialTheme.colorScheme.tertiary
    val backdropIsDark = vybColors.isDark

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            backdropPrimary.copy(alpha = if (backdropIsDark) 0.16f else 0.09f),
                            backdropTertiary.copy(alpha = if (backdropIsDark) 0.08f else 0.045f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = maxOf(size.width, size.height) * 0.72f
                    )
                    onDrawBehind {
                        drawRect(brush = glowBrush)
                    }
                }
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    CompactAuthThemeCapsule(
                        currentMode = themeMode,
                        onSelect = onSelectTheme
                    )
                }

                Spacer(Modifier.height(16.dp))

                VybLogoBadge(size = 74.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "VYB",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Conecta · Comparte · Vibra",
                    style = MaterialTheme.typography.bodyMedium,
                    color = vybColors.secondaryText
                )

                Spacer(Modifier.height(22.dp))

                // Translucent glass capsule tabs: Iniciar sesión | Crear cuenta
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (vybColors.isDark) vybColors.glassSurface else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (vybColors.isDark) vybColors.glassBorderBrush
                        else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("Iniciar sesión", "Crear cuenta").forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            val pillColor by animateColorAsState(
                                targetValue = when {
                                    active && vybColors.isDark -> vybColors.glassNavActivePill
                                    active -> MaterialTheme.colorScheme.surface
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "auth_tab_pill_$idx"
                            )
                            val pillBorderColor by animateColorAsState(
                                targetValue = when {
                                    active && vybColors.isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "auth_tab_border_$idx"
                            )
                            val tabTextColor by animateColorAsState(
                                targetValue = when {
                                    active && vybColors.isDark -> MaterialTheme.colorScheme.primary
                                    active -> vybColors.linkAccent
                                    else -> vybColors.secondaryText
                                },
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "auth_tab_text_$idx"
                            )
                            Surface(
                                shape = RoundedCornerShape(17.dp),
                                color = pillColor,
                                shadowElevation = 0.dp,
                                border = BorderStroke(1.dp, pillBorderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .clickable {
                                        if (selectedTab != idx) {
                                            selectedTab = idx
                                            authViewModel.clearMessages()
                                        }
                                    }
                                    .testTag("auth_tab_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                        color = tabTextColor
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (vybColors.isDark) vybColors.glassCardSurface else MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (vybColors.isDark) vybColors.cardElevationDp else 0.dp),
                    border = BorderStroke(
                        1.dp,
                        if (vybColors.isDark) vybColors.glassBorderBrush
                        else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            )
                            .padding(20.dp)
                    ) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 180,
                                        delayMillis = 40,
                                        easing = FastOutSlowInEasing
                                    )
                                ) togetherWith fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 120,
                                        easing = FastOutSlowInEasing
                                    )
                                ) using SizeTransform(clip = false)
                            },
                            label = "auth_tab_content"
                        ) { tab ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (tab == 0) "Bienvenido de nuevo" else "Crea tu cuenta VYB",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (tab == 0) {
                                        "Entra con tu correo, @usuario o teléfono (+506) y tu contraseña."
                                    } else {
                                        "Empieza en segundos con Google o crea tu acceso con correo y contraseña."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vybColors.secondaryText
                                )

                                Spacer(Modifier.height(18.dp))

                                if (tab == 0) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = uiState.identifierInput,
                                        onValueChange = authViewModel::updateIdentifierInput,
                                        label = {
                                            Text(
                                                text = "Teléfono (+506), @usuario o correo",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        placeholder = {
                                            Text(
                                                text = "Teléfono, @usuario o correo",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Person, contentDescription = "Identificador de cuenta")
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .vybAutofill(
                                                autofillTypes = listOf(AutofillType.EmailAddress, AutofillType.Username),
                                                onFill = authViewModel::updateIdentifierInput
                                            )
                                            .testTag("login_identifier_input")
                                    )

                                    Spacer(Modifier.height(12.dp))
                                    val cleanLoginPassword = AuthCredentialHelper.sanitizePassword(uiState.passwordInput)
                                    OutlinedTextField(
                                        value = uiState.passwordInput,
                                        onValueChange = authViewModel::updatePasswordInput,
                                        label = {
                                            Text(
                                                text = "Contraseña",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        supportingText = {
                                            Text(
                                                text = "Mínimo 8 caracteres",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = vybColors.secondaryText
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Lock, contentDescription = "Contraseña")
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showLoginPassword = !showLoginPassword },
                                                modifier = Modifier.testTag("login_password_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = if (showLoginPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (showLoginPassword) "Ocultar contraseña" else "Mostrar contraseña"
                                                )
                                            }
                                        },
                                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { authViewModel.signInWithPassword(context) }
                                        ),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .vybAutofill(
                                                autofillTypes = listOf(AutofillType.Password),
                                                onFill = authViewModel::updatePasswordInput
                                            )
                                            .bringIntoViewRequester(passwordSectionRequester)
                                            .onFocusChanged { focusState ->
                                                passwordFocused = focusState.isFocused
                                            }
                                            .testTag("login_password_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                resetIdentifier = uiState.identifierInput.trim()
                                                authViewModel.clearMessages()
                                                showForgotPasswordDialog = true
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("forgot_password_button")
                                        ) {
                                            Text(
                                                text = "¿Olvidaste tu contraseña?",
                                                color = vybColors.linkAccent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))
                                    VybPrimaryGradientButton(
                                        text = "Iniciar sesión",
                                        onClick = { authViewModel.signInWithPassword(context) },
                                        enabled = uiState.identifierInput.trim().isNotBlank() &&
                                            cleanLoginPassword.length >= AuthCredentialHelper.MIN_PASSWORD_LENGTH,
                                        isLoading = uiState.isLoading && uiState.smsVerificationId == null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bringIntoViewRequester(signInButtonRequester),
                                        testTag = "password_sign_in_button"
                                    )

                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        HorizontalDivider(
                                            modifier = Modifier.weight(1f),
                                            color = vybColors.hairlineBorder
                                        )
                                        Text(
                                            text = "  o continúa con  ",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = vybColors.secondaryText
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.weight(1f),
                                            color = vybColors.hairlineBorder
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))

                                    VybGoogleButton(
                                        text = "Continuar con Google",
                                        onClick = { activity?.let { authViewModel.signInWithGoogle(it) } },
                                        enabled = !uiState.isLoading,
                                        isLoading = uiState.isLoading && uiState.smsVerificationId == null,
                                        testTag = "google_sign_in_button"
                                    )

                                    Spacer(Modifier.height(8.dp))
                                    TextButton(
                                        onClick = { showSmsFallback = !showSmsFallback },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("toggle_sms_login_button")
                                    ) {
                                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (showSmsFallback || uiState.smsVerificationId != null) {
                                                "Ocultar acceso por código SMS"
                                            } else {
                                                "¿Prefieres entrar con código SMS?"
                                            }
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = if (showSmsFallback || uiState.smsVerificationId != null) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = showSmsFallback || uiState.smsVerificationId != null) {
                                        Column(modifier = Modifier.padding(top = 8.dp)) {
                                            if (uiState.smsVerificationId == null) {
                                                val phoneMask = remember { CostaRicaPhoneVisualTransformation() }
                                                val phoneIncomplete = uiState.phoneDigits.isNotEmpty() && uiState.phoneDigits.length < 8
                                                OutlinedTextField(
                                                    value = uiState.phoneDigits,
                                                    onValueChange = authViewModel::updatePhoneDigits,
                                                    label = { Text("Teléfono Costa Rica (+506)") },
                                                    placeholder = {
                                                        Text(
                                                            text = "8888-8888",
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    prefix = {
                                                        Text(
                                                            "+506 ",
                                                            style = VybMonoTabularStyle,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(Icons.Filled.PhoneAndroid, contentDescription = "Teléfono")
                                                    },
                                                    visualTransformation = phoneMask,
                                                    isError = phoneIncomplete,
                                                    supportingText = {
                                                        Text(
                                                            text = if (phoneIncomplete) {
                                                                "Debe tener exactamente 8 dígitos (XXXX-XXXX)"
                                                            } else {
                                                                "Formato Costa Rica: XXXX-XXXX (8 dígitos)"
                                                            },
                                                            color = if (phoneIncomplete) MaterialTheme.colorScheme.error else vybColors.secondaryText
                                                        )
                                                    },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    singleLine = true,
                                                    textStyle = VybMonoTabularStyle,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("phone_input")
                                                )

                                                Spacer(Modifier.height(10.dp))
                                                OutlinedButton(
                                                    onClick = { activity?.let { authViewModel.sendPhoneOtp(it) } },
                                                    enabled = !uiState.isLoading && uiState.phoneDigits.length == 8,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("send_sms_button")
                                                ) {
                                                    Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Enviar código SMS de 6 dígitos")
                                                }
                                            } else {
                                                OutlinedTextField(
                                                    value = uiState.otpCode,
                                                    onValueChange = authViewModel::updateOtpCode,
                                                    label = { Text("Código OTP de 6 dígitos") },
                                                    placeholder = { Text("123456") },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    singleLine = true,
                                                    textStyle = VybMonoTabularStyle,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("otp_input")
                                                )

                                                Spacer(Modifier.height(10.dp))
                                                Button(
                                                    onClick = authViewModel::verifyOtpCode,
                                                    enabled = !uiState.isLoading && uiState.otpCode.length == 6,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("verify_otp_button")
                                                ) {
                                                    Text("Verificar código")
                                                }

                                                Spacer(Modifier.height(6.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    TextButton(
                                                        onClick = authViewModel::resetPhoneStep,
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text("Cambiar número")
                                                    }
                                                    TextButton(
                                                        enabled = uiState.resendSecondsLeft == 0 && !uiState.isLoading,
                                                        onClick = { activity?.let { authViewModel.sendPhoneOtp(it) } },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        val label = if (uiState.resendSecondsLeft > 0) {
                                                            "Reenviar (${uiState.resendSecondsLeft}s)"
                                                        } else {
                                                            "Reenviar SMS"
                                                        }
                                                        Text(label, style = VybMonoTabularStyle)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Create account tab: Highlighted Google Sign-Up on top, clean Email + Password below
                                val cleanRegEmail = AuthCredentialHelper.sanitizeEmail(uiState.registerEmailInput)
                                val cleanRegPass = AuthCredentialHelper.sanitizePassword(uiState.registerPasswordInput)
                                val cleanRegConfirm = AuthCredentialHelper.sanitizePassword(uiState.registerConfirmPasswordInput)
                                val regEmailValid = AuthCredentialHelper.validateEmail(cleanRegEmail) == null
                                val regPassLongEnough = cleanRegPass.length >= AuthCredentialHelper.MIN_PASSWORD_LENGTH
                                val regPassMatch = cleanRegConfirm.isNotEmpty() && cleanRegPass == cleanRegConfirm

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    VybGoogleButton(
                                        text = "Continuar con Google",
                                        onClick = { activity?.let { authViewModel.signInWithGoogle(it) } },
                                        enabled = !uiState.isLoading,
                                        isLoading = uiState.isLoading && uiState.smsVerificationId == null,
                                        testTag = "google_sign_in_button"
                                    )

                                    Spacer(Modifier.height(18.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        HorizontalDivider(
                                            modifier = Modifier.weight(1f),
                                            color = vybColors.hairlineBorder
                                        )
                                        Text(
                                            text = "  o regístrate con correo  ",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = vybColors.secondaryText
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.weight(1f),
                                            color = vybColors.hairlineBorder
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))

                                    OutlinedTextField(
                                        value = uiState.registerEmailInput,
                                        onValueChange = authViewModel::updateRegisterEmailInput,
                                        label = { Text("Correo electrónico") },
                                        placeholder = {
                                            Text(
                                                text = "nombre@ejemplo.com",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Email, contentDescription = "Correo electrónico")
                                        },
                                        isError = uiState.registerEmailInput.isNotBlank() && !regEmailValid,
                                        supportingText = if (uiState.registerEmailInput.isNotBlank() && !regEmailValid) {
                                            {
                                                Text(
                                                    text = "Ingresa un correo válido (ej. nombre@correo.com)",
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .vybAutofill(
                                                autofillTypes = listOf(AutofillType.EmailAddress),
                                                onFill = authViewModel::updateRegisterEmailInput
                                            )
                                            .testTag("register_email_input")
                                    )

                                    val hasLetters = cleanRegPass.any { it.isLetter() }
                                    val hasDigitOrSymbol = cleanRegPass.any { it.isDigit() || !it.isLetterOrDigit() }
                                    val passwordStrength = when {
                                        cleanRegPass.isEmpty() -> 0
                                        cleanRegPass.length < AuthCredentialHelper.MIN_PASSWORD_LENGTH -> 1
                                        cleanRegPass.length >= 10 && hasLetters && hasDigitOrSymbol -> 3
                                        else -> 2
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = uiState.registerPasswordInput,
                                        onValueChange = authViewModel::updateRegisterPasswordInput,
                                        label = { Text("Contraseña") },
                                        placeholder = { Text("Mínimo 8 caracteres") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Lock, contentDescription = "Contraseña nueva")
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showRegisterPassword = !showRegisterPassword },
                                                modifier = Modifier.testTag("register_password_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = if (showRegisterPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (showRegisterPassword) "Ocultar contraseña" else "Mostrar contraseña"
                                                )
                                            }
                                        },
                                        visualTransformation = if (showRegisterPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Next
                                        ),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .vybAutofill(
                                                autofillTypes = listOf(AutofillType.NewPassword),
                                                onFill = authViewModel::updateRegisterPasswordInput
                                            )
                                            .testTag("register_password_input")
                                    )

                                    AnimatedVisibility(
                                        visible = cleanRegPass.isNotEmpty(),
                                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                                    ) {
                                        val activeBarColor = when (passwordStrength) {
                                            1 -> MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                            2 -> Color(0xFFD97706)
                                            else -> vybColors.sinpeEmerald
                                        }
                                        val inactiveBarColor = MaterialTheme.colorScheme.onSurface.copy(
                                            alpha = if (vybColors.isDark) 0.12f else 0.10f
                                        )
                                        val strengthText = when (passwordStrength) {
                                            1 -> "Mínimo 8 caracteres (${cleanRegPass.length}/8)"
                                            2 -> "Contraseña aceptable"
                                            else -> "Contraseña segura"
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp, start = 2.dp, end = 2.dp)
                                                .testTag("register_password_strength_bar"),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                for (segment in 1..3) {
                                                    val segmentColor by animateColorAsState(
                                                        targetValue = if (passwordStrength >= segment) activeBarColor else inactiveBarColor,
                                                        animationSpec = tween(220),
                                                        label = "pwd_strength_seg_$segment"
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(3.dp)
                                                            .clip(CircleShape)
                                                            .background(segmentColor)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = strengthText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (passwordStrength >= 2) activeBarColor else vybColors.secondaryText
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = uiState.registerConfirmPasswordInput,
                                        onValueChange = authViewModel::updateRegisterConfirmPasswordInput,
                                        label = { Text("Confirmar contraseña") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Lock, contentDescription = "Confirmar contraseña")
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showRegisterConfirmPassword = !showRegisterConfirmPassword },
                                                modifier = Modifier.testTag("register_confirm_password_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = if (showRegisterConfirmPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (showRegisterConfirmPassword) "Ocultar confirmación" else "Mostrar confirmación"
                                                )
                                            }
                                        },
                                        visualTransformation = if (showRegisterConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (regEmailValid && regPassLongEnough && regPassMatch) {
                                                    authViewModel.signUpWithEmailAndPassword(context)
                                                }
                                            }
                                        ),
                                        isError = uiState.registerConfirmPasswordInput.isNotEmpty() && !regPassMatch,
                                        supportingText = if (uiState.registerConfirmPasswordInput.isNotEmpty()) {
                                            {
                                                Text(
                                                    text = if (regPassMatch) "Las contraseñas coinciden" else "Las contraseñas no coinciden",
                                                    color = if (regPassMatch) vybColors.sinpeEmerald else MaterialTheme.colorScheme.error
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .vybAutofill(
                                                autofillTypes = listOf(AutofillType.NewPassword),
                                                onFill = authViewModel::updateRegisterConfirmPasswordInput
                                            )
                                            .testTag("register_confirm_password_input")
                                    )

                                    Spacer(Modifier.height(14.dp))
                                    VybPrimaryGradientButton(
                                        text = "Crear cuenta",
                                        onClick = { authViewModel.signUpWithEmailAndPassword(context) },
                                        enabled = regEmailValid && regPassLongEnough && regPassMatch,
                                        isLoading = uiState.isLoading && uiState.smsVerificationId == null,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "register_email_submit_button"
                                    )
                                }
                            }
                            }
                        }

                        uiState.infoMessage?.let { msg ->
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = vybColors.sinpeContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = vybColors.sinpeEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vybColors.sinpeOnContainer
                                    )
                                }
                            }
                        }

                        uiState.errorMessage?.let { err ->
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Tu cuenta y tus chats están protegidos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showForgotPasswordDialog) {
        VybGlassAlertDialog(
            onDismissRequest = { if (!uiState.isLoading) showForgotPasswordDialog = false },
            title = { Text("Recuperar contraseña") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ingresa tu correo electrónico, @usuario o teléfono (+506) y te enviaremos un enlace para restablecer tu contraseña.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                    OutlinedTextField(
                        value = resetIdentifier,
                        onValueChange = { resetIdentifier = it.take(120) },
                        label = { Text("Correo, @usuario o teléfono") },
                        placeholder = {
                            Text(
                                text = "correo@ejemplo.com o @usuario",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (resetIdentifier.trim().isNotBlank() && !uiState.isLoading) {
                                    authViewModel.sendPasswordReset(context, resetIdentifier) {
                                        showForgotPasswordDialog = false
                                    }
                                }
                            }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .vybAutofill(
                                autofillTypes = listOf(AutofillType.EmailAddress, AutofillType.Username),
                                onFill = { resetIdentifier = it }
                            )
                            .testTag("forgot_password_identifier_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        authViewModel.sendPasswordReset(context, resetIdentifier) {
                            showForgotPasswordDialog = false
                        }
                    },
                    enabled = resetIdentifier.trim().isNotBlank() && !uiState.isLoading,
                    modifier = Modifier.testTag("forgot_password_send_button")
                ) {
                    Text(if (uiState.isLoading) "Enviando..." else "Enviar enlace")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotPasswordDialog = false },
                    enabled = !uiState.isLoading
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CompactAuthThemeCapsule(
    currentMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    val vybColors = LocalVybColors.current
    val options: List<Triple<ThemeMode, ImageVector, Pair<String, String>>> = listOf(
        Triple(ThemeMode.SYSTEM, Icons.Filled.SettingsBrightness, "Tema automático" to "theme_option_system"),
        Triple(ThemeMode.LIGHT, Icons.Filled.LightMode, "Tema claro" to "theme_option_light"),
        Triple(ThemeMode.AMOLED, Icons.Filled.DarkMode, "Tema oscuro" to "theme_option_amoled")
    )
    Surface(
        shape = CircleShape,
        color = vybColors.glassSurface,
        border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
        shadowElevation = if (vybColors.isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (mode, icon, meta) ->
                val (description, tag) = meta
                val selected = currentMode == mode
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = if (vybColors.isDark) 0.14f else 0.10f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(180),
                    label = "compact_theme_bg_${mode.name}"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.46f)
                    },
                    animationSpec = tween(180),
                    label = "compact_theme_tint_${mode.name}"
                )
                IconButton(
                    onClick = { onSelect(mode) },
                    modifier = Modifier.testTag(tag)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(pillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = description,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingProfileScreen(
    registrationViewModel: RegistrationViewModel,
    initialDisplayName: String,
    initialEmail: String?,
    initialPhone: String?,
    initialAvatarUrl: String?,
    isAccountVerified: Boolean,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val uiState by registrationViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialDisplayName, initialEmail, initialPhone, initialAvatarUrl) {
        registrationViewModel.seedInitialAccount(
            displayName = initialDisplayName,
            email = initialEmail,
            phone = initialPhone,
            avatarUrl = initialAvatarUrl
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (vybColors.isDark) 0.14f else 0.08f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = if (vybColors.isDark) 0.06f else 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(540f, 240f),
                        radius = 920f
                    )
                )
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                VybLogoBadge(size = 56.dp)
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = CircleShape,
                    color = vybColors.glassPillSurface,
                    border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                    modifier = Modifier.testTag("onboarding_step_pill")
                ) {
                    Text(
                        text = "Paso 2 de 2",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vybColors.secondaryText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Solo un paso más",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Elige cómo te verán en VYB. Podrás personalizar el resto después.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = vybColors.glassCardSurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(0.9.dp, vybColors.glassBorderBrush),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        // Compact live profile preview
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = vybColors.glassSurface,
                            border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VybAvatar(
                                    avatarUrl = uiState.avatarUrl,
                                    displayName = uiState.displayName.ifBlank { "VYB" },
                                    size = 48.dp,
                                    showGradientRing = true,
                                    isVerified = isAccountVerified
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.displayName.ifBlank { "Tu nombre en VYB" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val phonePreview = formatCostaRicaPhone(uiState.normalizedPhone)
                                    Text(
                                        text = buildString {
                                            append("@")
                                            append(uiState.cleanUsername.ifBlank { "usuario" })
                                            if (!phonePreview.isNullOrBlank()) {
                                                append(" · ")
                                                append(phonePreview)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vybColors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = uiState.displayName,
                            onValueChange = registrationViewModel::updateDisplayName,
                            label = { Text("Nombre visible") },
                            placeholder = { Text("Ej. Sofía Vargas") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        Spacer(Modifier.height(12.dp))
                        val showUsernameSupport = uiState.username.isNotBlank() ||
                            uiState.usernameAvailability != UsernameAvailability.IDLE
                        OutlinedTextField(
                            value = uiState.username,
                            onValueChange = registrationViewModel::updateUsername,
                            label = { Text("Usuario único") },
                            prefix = { Text("@", fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                            trailingIcon = {
                                when (uiState.usernameAvailability) {
                                    UsernameAvailability.CHECKING -> CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                    UsernameAvailability.AVAILABLE -> Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Disponible",
                                        tint = vybColors.sinpeEmerald
                                    )
                                    UsernameAvailability.TAKEN -> Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = "En uso",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    else -> Unit
                                }
                            },
                            supportingText = if (showUsernameSupport) {
                                {
                                    val supportMsg = when (uiState.usernameAvailability) {
                                        UsernameAvailability.CHECKING -> "Comprobando disponibilidad..."
                                        UsernameAvailability.AVAILABLE -> "@${uiState.cleanUsername} disponible"
                                        UsernameAvailability.TAKEN -> "Ese @usuario ya está ocupado."
                                        UsernameAvailability.INVALID,
                                        UsernameAvailability.IDLE -> "Mínimo 3 caracteres (letras, números o _)"
                                    }
                                    val supportColor = when (uiState.usernameAvailability) {
                                        UsernameAvailability.AVAILABLE -> vybColors.sinpeEmerald
                                        UsernameAvailability.TAKEN -> MaterialTheme.colorScheme.error
                                        else -> vybColors.secondaryText
                                    }
                                    Text(supportMsg, color = supportColor)
                                }
                            } else {
                                null
                            },
                            isError = uiState.usernameAvailability == UsernameAvailability.TAKEN,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_username_input")
                        )

                        Spacer(Modifier.height(12.dp))
                        val onboardingPhoneMask = remember { CostaRicaPhoneVisualTransformation() }
                        val onboardingPhoneError = uiState.phoneDigits.isNotEmpty() && uiState.phoneDigits.length < 8
                        OutlinedTextField(
                            value = uiState.phoneDigits,
                            onValueChange = registrationViewModel::updatePhoneDigits,
                            label = { Text("Teléfono (+506, opcional)") },
                            placeholder = {
                                Text(
                                    text = "8888-8888",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            prefix = {
                                Text(
                                    "+506 ",
                                    style = VybMonoTabularStyle,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                            visualTransformation = onboardingPhoneMask,
                            isError = onboardingPhoneError,
                            supportingText = if (onboardingPhoneError) {
                                {
                                    Text(
                                        text = "Debe tener exactamente 8 dígitos (XXXX-XXXX)",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (uiState.isFormValid && !uiState.isSaving) {
                                        registrationViewModel.submitRegistration(context, isAccountVerified)
                                    }
                                }
                            ),
                            singleLine = true,
                            textStyle = VybMonoTabularStyle,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_phone_input")
                        )

                        Spacer(Modifier.height(18.dp))
                        VybPrimaryGradientButton(
                            text = "Entrar a VYB",
                            enabled = uiState.isFormValid,
                            isLoading = uiState.isSaving,
                            onClick = { registrationViewModel.submitRegistration(context, isAccountVerified) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "complete_onboarding_button"
                        )
                    }
                }

                if (!uiState.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cerrar sesión")
                }
            }
        }
    }
}
