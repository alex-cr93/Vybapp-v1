package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalVybColors

/**
 * Local SharedPreferences store for first-launch onboarding completion/skip state.
 */
object VybOnboardingPrefs {
    const val PREFS_NAME = "vyb_onboarding_prefs"
    const val KEY_COMPLETED = "onboarding_completed"

    fun isCompleted(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETED, false)

    fun markCompleted(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun reset(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_COMPLETED)
            .apply()
    }
}

/**
 * Tracks real on-screen bounds (in root coordinates) of target UI elements for the spotlight tour.
 */
@Stable
class VybCoachmarkRegistry {
    private val targets = mutableStateMapOf<String, Rect>()

    fun register(id: String, bounds: Rect) {
        if (bounds.width > 1f && bounds.height > 1f) {
            val previous = targets[id]
            if (previous == null ||
                kotlin.math.abs(previous.left - bounds.left) > 1f ||
                kotlin.math.abs(previous.top - bounds.top) > 1f ||
                kotlin.math.abs(previous.width - bounds.width) > 1f ||
                kotlin.math.abs(previous.height - bounds.height) > 1f
            ) {
                targets[id] = bounds
            }
        }
    }

    fun boundsFor(id: String): Rect? = targets[id]
}

val LocalVybCoachmarkRegistry = staticCompositionLocalOf<VybCoachmarkRegistry?> { null }

/**
 * Registers a composable as a highlightable spotlight target for the interactive onboarding tour.
 */
fun Modifier.vybCoachmarkTarget(id: String): Modifier = composed {
    val registry = LocalVybCoachmarkRegistry.current
    if (registry == null) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.register(id, coords.boundsInRoot())
            }
        }
    }
}

@Immutable
data class OnboardingGuideCard(
    val title: String,
    val body: String,
    val badge: String,
    val icon: ImageVector,
    val routeKey: String = "inicio",
    val targetId: String = "",
    val actionHint: String = "",
    val spotlightCornerDp: Float = 20f
)

val VybOnboardingCards: List<OnboardingGuideCard> = listOf(
    OnboardingGuideCard(
        title = "Sube historias al instante",
        body = "Toca el acceso directo de cámara arriba o tu círculo en Historias para compartir fotos de 24 horas y mostrar tu estado por color.",
        badge = "Inicio",
        icon = Icons.Filled.PhotoCamera,
        routeKey = "inicio",
        targetId = "home_camera_story",
        actionHint = "Acceso directo de cámara e historias",
        spotlightCornerDp = 24f
    ),
    OnboardingGuideCard(
        title = "Publica y comparte en tu feed",
        body = "Usa este compositor para publicar fotos, videos o momentos, y reacciona o comenta en las publicaciones de tus amigos.",
        badge = "Inicio",
        icon = Icons.Filled.Create,
        routeKey = "inicio",
        targetId = "home_post_composer",
        actionHint = "Compositor rápido y acciones del feed",
        spotlightCornerDp = 20f
    ),
    OnboardingGuideCard(
        title = "Chats, Bips y herramientas",
        body = "Inicia conversaciones aquí, abre el menú dentro de cada chat para enviar hasta 3 Bips diarios con vibración y comparte música o pagos SINPE.",
        badge = "Chats",
        icon = Icons.Filled.Bolt,
        routeKey = "chats",
        targetId = "chats_contacts_button",
        actionHint = "Nuevo chat, 3 Bips diarios y herramientas IA",
        spotlightCornerDp = 22f
    ),
    OnboardingGuideCard(
        title = "Llamadas de voz y video",
        body = "Inicia llamadas 1 a 1 o grupales desde aquí y recibe alertas claras incluso con la pantalla bloqueada.",
        badge = "Llamadas",
        icon = Icons.Filled.Videocam,
        routeKey = "llamadas",
        targetId = "calls_header_actions",
        actionHint = "Llamadas rápidas y alertas en bloqueo",
        spotlightCornerDp = 20f
    ),
    OnboardingGuideCard(
        title = "Tu perfil y temas VYB",
        body = "Abre Configuración para cambiar entre modo Claro y AMOLED, elegir la paleta VYB Vibe y personalizar tu portada con foto o video.",
        badge = "Perfil",
        icon = Icons.Filled.Palette,
        routeKey = "perfil",
        targetId = "profile_settings_button",
        actionHint = "Ajustes, apariencia y portada con video",
        spotlightCornerDp = 24f
    )
)

/**
 * Full-screen interactive spotlight / coachmark walkthrough rendered above the app Scaffold.
 * Highlights live UI targets across Inicio, Chats, Llamadas, and Perfil while staying safely
 * elevated above the bottom navigation bar so every control is crisp and fully interactive.
 */
@Composable
fun VybInteractiveSpotlightWalkthrough(
    visible: Boolean,
    registry: VybCoachmarkRegistry,
    onNavigateToRouteKey: (String) -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val density = LocalDensity.current
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, VybOnboardingCards.lastIndex)
    val currentCard = VybOnboardingCards[safeIndex]
    val isFirstStep = safeIndex == 0
    val isLastStep = safeIndex == VybOnboardingCards.lastIndex

    LaunchedEffect(visible, safeIndex) {
        if (visible) {
            onNavigateToRouteKey(currentCard.routeKey)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(160, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        val rawTarget = registry.boundsFor(currentCard.targetId)
        val hasTarget = rawTarget != null && rawTarget.width > 4f && rawTarget.height > 4f
        val padPx = with(density) { 8.dp.toPx() }
        val cornerPx = with(density) { currentCard.spotlightCornerDp.dp.toPx() }

        val targetLeft by animateFloatAsState(
            targetValue = if (hasTarget) (rawTarget!!.left - padPx).coerceAtLeast(0f) else 0f,
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "spotlight_left"
        )
        val targetTop by animateFloatAsState(
            targetValue = if (hasTarget) (rawTarget!!.top - padPx).coerceAtLeast(0f) else 0f,
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "spotlight_top"
        )
        val targetRight by animateFloatAsState(
            targetValue = if (hasTarget) rawTarget!!.right + padPx else 0f,
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "spotlight_right"
        )
        val targetBottom by animateFloatAsState(
            targetValue = if (hasTarget) rawTarget!!.bottom + padPx else 0f,
            animationSpec = tween(200, easing = FastOutSlowInEasing),
            label = "spotlight_bottom"
        )
        val spotlightAlpha by animateFloatAsState(
            targetValue = if (hasTarget) 1f else 0f,
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            label = "spotlight_alpha"
        )

        val pulseTransition = rememberInfiniteTransition(label = "spotlight_pulse")
        val pulseExpand by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = with(density) { 7.dp.toPx() },
            animationSpec = infiniteRepeatable(
                animation = tween(950, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlight_pulse_expand"
        )

        val scrimColor = if (vybColors.isDark) {
            Color(0xFF05060C).copy(alpha = 0.74f)
        } else {
            Color(0xFF0F172A).copy(alpha = 0.54f)
        }
        val glowBrush = vybColors.accentBrush
        val primaryAccent = MaterialTheme.colorScheme.primary

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* Absorb taps outside card so underlying views don't misfire */ }
                )
                .testTag("vyb_spotlight_overlay")
        ) {
            val viewportHeightPx = with(density) { maxHeight.toPx() }
            val placeCardNearTop = hasTarget && (rawTarget!!.center.y > viewportHeightPx * 0.56f)

            // Dimmed scrim with GPU offscreen rounded spotlight cutout & glowing border
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            ) {
                drawRect(color = scrimColor)

                val w = (targetRight - targetLeft).coerceAtLeast(0f)
                val h = (targetBottom - targetTop).coerceAtLeast(0f)
                if (spotlightAlpha > 0.02f && w > 4f && h > 4f) {
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(targetLeft, targetTop),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        blendMode = BlendMode.Clear
                    )
                    // Outer soft animated pulse ring
                    drawRoundRect(
                        color = primaryAccent.copy(alpha = 0.28f * spotlightAlpha),
                        topLeft = Offset(targetLeft - pulseExpand, targetTop - pulseExpand),
                        size = Size(w + pulseExpand * 2f, h + pulseExpand * 2f),
                        cornerRadius = CornerRadius(cornerPx + pulseExpand, cornerPx + pulseExpand),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Crisp inner gradient spotlight ring
                    drawRoundRect(
                        brush = glowBrush,
                        topLeft = Offset(targetLeft, targetTop),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        alpha = spotlightAlpha,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                }
            }

            // Elevated, generously sized coachmark card safely above the bottom navigation bar
            val cardModifier = if (placeCardNearTop) {
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 76.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
            }

            Surface(
                modifier = cardModifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .testTag("vyb_onboarding_floating_card"),
                shape = RoundedCornerShape(26.dp),
                color = if (vybColors.isDark) Color(0xFF151622) else Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 20.dp,
                border = BorderStroke(
                    width = 1.25.dp,
                    brush = vybColors.accentBrush
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    // Header row: icon + badge + step counter + Skip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(vybColors.accentBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = currentCard.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = if (vybColors.isDark) 0.85f else 0.92f
                                )
                            ) {
                                Text(
                                    text = "${currentCard.badge} · ${safeIndex + 1}/${VybOnboardingCards.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_skip_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Omitir",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = vybColors.secondaryText
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = currentCard,
                        transitionSpec = {
                            (fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.98f, animationSpec = tween(170, easing = FastOutSlowInEasing)))
                                .togetherWith(
                                    fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                        scaleOut(targetScale = 0.98f, animationSpec = tween(130, easing = FastOutSlowInEasing))
                                )
                        },
                        label = "onboarding_spotlight_step"
                    ) { card ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 23.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = card.body,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 21.sp
                                ),
                                color = vybColors.secondaryText
                            )
                            if (card.actionHint.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = vybColors.tileSurface,
                                    border = BorderStroke(0.8.dp, vybColors.hairlineBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = card.actionHint,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Step indicator dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VybOnboardingCards.indices.forEach { idx ->
                            val active = idx == safeIndex
                            val pillWidth by animateDpAsState(
                                targetValue = if (active) 26.dp else 8.dp,
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                label = "onboarding_dot_width"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(7.dp)
                                    .width(pillWidth)
                                    .clip(CircleShape)
                                    .then(
                                        if (active) Modifier.background(vybColors.horizontalAccentBrush)
                                        else Modifier.background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Fully interactive navigation buttons (Anterior + Siguiente / Entendido)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isFirstStep) {
                            OutlinedButton(
                                onClick = { stepIndex = (safeIndex - 1).coerceAtLeast(0) },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("onboarding_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Paso anterior",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Anterior",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        VybNeonGradientButton(
                            text = if (isLastStep) "Entendido" else "Siguiente",
                            icon = if (isLastStep) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            onClick = {
                                if (isLastStep) {
                                    onFinish()
                                } else {
                                    stepIndex = (safeIndex + 1).coerceAtMost(VybOnboardingCards.lastIndex)
                                }
                            },
                            heightDp = 48,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_next_button")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Legacy wrapper preserved for compatibility; delegates to [VybInteractiveSpotlightWalkthrough].
 */
@Composable
fun VybFloatingOnboardingCard(
    visible: Boolean,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val registry = LocalVybCoachmarkRegistry.current ?: remember { VybCoachmarkRegistry() }
    VybInteractiveSpotlightWalkthrough(
        visible = visible,
        registry = registry,
        onNavigateToRouteKey = {},
        onFinish = onFinish,
        onSkip = onSkip,
        modifier = modifier
    )
}
