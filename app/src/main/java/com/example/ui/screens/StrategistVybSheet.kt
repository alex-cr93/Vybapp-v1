package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.getActiveDebugAppCheckToken
import com.example.data.model.AiModelChoice
import com.example.data.model.ChatMessage
import com.example.data.model.StrategistAnalysis
import com.example.data.model.StrategistOption
import com.example.ui.components.GoogleAiAccessHelper
import com.example.ui.components.GoogleAiLinkGateCard
import com.example.ui.theme.LocalVybColors
import com.example.ui.viewmodel.AssistantViewModel

/**
 * Minimalist geometric chess knight drawn with clean vector strokes and an optional
 * gradient accent along the crest/mane. Zero generic AI stars or sparkles.
 */
@Composable
fun ChessKnightIcon(
    modifier: Modifier = Modifier,
    strokeColor: Color = MaterialTheme.colorScheme.onSurface,
    accentBrush: Brush? = null,
    strokeWidthDp: Float = 1.75f,
    contentDesc: String? = null
) {
    val semanticModifier = if (contentDesc != null) {
        modifier.semantics { contentDescription = contentDesc }
    } else {
        modifier
    }
    Canvas(modifier = semanticModifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokePx = strokeWidthDp.dp.toPx()

        val knightBody = Path().apply {
            // Start at base of mane (right side above plinth)
            moveTo(16.6f * sx, 17.8f * sy)
            // Sculpted arched mane rising to the crown
            cubicTo(
                17.9f * sx, 13.4f * sy,
                17.6f * sx, 8.2f * sy,
                14.2f * sx, 4.9f * sy
            )
            // Pointed chess knight ear
            lineTo(12.2f * sx, 2.8f * sy)
            lineTo(11.3f * sx, 5.2f * sy)
            // Forehead angled down to refined muzzle
            lineTo(7.3f * sx, 8.0f * sy)
            cubicTo(
                6.0f * sx, 8.9f * sy,
                5.5f * sx, 10.3f * sy,
                6.2f * sx, 11.4f * sy
            )
            cubicTo(
                6.9f * sx, 12.3f * sy,
                8.2f * sx, 12.3f * sy,
                9.3f * sx, 11.6f * sy
            )
            // Clean jaw notch descending along chest to plinth
            lineTo(11.4f * sx, 10.5f * sy)
            cubicTo(
                10.5f * sx, 12.9f * sy,
                9.1f * sx, 15.2f * sy,
                7.6f * sx, 17.8f * sy
            )
            close()
        }

        // Subtle inner mane accent stroke
        val maneHighlight = Path().apply {
            moveTo(14.0f * sx, 7.2f * sy)
            cubicTo(
                15.3f * sx, 10.0f * sy,
                15.1f * sx, 13.1f * sy,
                14.3f * sx, 15.7f * sy
            )
        }

        val bodyStroke = Stroke(
            width = strokePx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        if (accentBrush != null) {
            drawPath(
                path = knightBody,
                brush = accentBrush,
                style = bodyStroke
            )
            drawPath(
                path = maneHighlight,
                brush = accentBrush,
                alpha = 0.65f,
                style = Stroke(width = strokePx * 0.8f, cap = StrokeCap.Round)
            )
            drawCircle(
                brush = accentBrush,
                radius = 0.95f * sx,
                center = Offset(10.1f * sx, 7.9f * sy)
            )
            drawLine(
                brush = accentBrush,
                start = Offset(5.2f * sx, 20.6f * sy),
                end = Offset(18.8f * sx, 20.6f * sy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        } else {
            drawPath(
                path = knightBody,
                color = strokeColor,
                style = bodyStroke
            )
            drawPath(
                path = maneHighlight,
                color = strokeColor.copy(alpha = 0.55f),
                style = Stroke(width = strokePx * 0.8f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = strokeColor,
                radius = 0.95f * sx,
                center = Offset(10.1f * sx, 7.9f * sy)
            )
            drawLine(
                color = strokeColor,
                start = Offset(5.2f * sx, 20.6f * sy),
                end = Offset(18.8f * sx, 20.6f * sy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Minimalist tactical reticle / crosshair icon for "Inversión Táctica".
 */
@Composable
fun TacticalCrosshairIcon(
    modifier: Modifier = Modifier,
    tint: Color,
    strokeWidthDp: Float = 1.65f
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.34f
        val outer = size.minDimension * 0.48f
        val inner = size.minDimension * 0.22f
        val strokePx = strokeWidthDp.dp.toPx()

        drawCircle(
            color = tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.08f,
            center = Offset(cx, cy)
        )
        // Cardinal ticks
        drawLine(tint, Offset(cx, cy - outer), Offset(cx, cy - inner), strokePx, StrokeCap.Round)
        drawLine(tint, Offset(cx, cy + inner), Offset(cx, cy + outer), strokePx, StrokeCap.Round)
        drawLine(tint, Offset(cx - outer, cy), Offset(cx - inner, cy), strokePx, StrokeCap.Round)
        drawLine(tint, Offset(cx + inner, cy), Offset(cx + outer, cy), strokePx, StrokeCap.Round)
    }
}

/**
 * Minimalist geometric shield icon for "Límite Firme".
 */
@Composable
fun TacticalShieldIcon(
    modifier: Modifier = Modifier,
    tint: Color,
    strokeWidthDp: Float = 1.65f
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokePx = strokeWidthDp.dp.toPx()

        val shield = Path().apply {
            moveTo(12f * sx, 3f * sy)
            lineTo(19.5f * sx, 6.2f * sy)
            lineTo(19.5f * sx, 11.8f * sy)
            cubicTo(
                19.5f * sx, 16.4f * sy,
                16.2f * sx, 19.6f * sy,
                12f * sx, 21.2f * sy
            )
            cubicTo(
                7.8f * sx, 19.6f * sy,
                4.5f * sx, 16.4f * sy,
                4.5f * sx, 11.8f * sy
            )
            lineTo(4.5f * sx, 6.2f * sy)
            close()
        }
        drawPath(
            path = shield,
            color = tint,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Clean inner tactical vertical crest line
        drawLine(
            color = tint.copy(alpha = 0.65f),
            start = Offset(12f * sx, 7.6f * sy),
            end = Offset(12f * sx, 16.4f * sy),
            strokeWidth = strokePx * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategistVybSheet(
    assistantViewModel: AssistantViewModel,
    modelChoice: AiModelChoice,
    messages: List<ChatMessage>,
    currentUserId: String,
    onSelectReplyDraft: (String) -> Unit,
    onGoogleLinked: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val uiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isGoogleLinked by remember { mutableStateOf(GoogleAiAccessHelper.isGoogleLinked()) }

    // Automatically capture the last 10-15 messages on open without writing anything to Firebase
    LaunchedEffect(isGoogleLinked) {
        if (isGoogleLinked && uiState.strategistResult == null && !uiState.isStrategistLoading) {
            assistantViewModel.analyzeChatForStrategist(
                modelChoice = modelChoice,
                messages = messages,
                currentUserId = currentUserId,
                regenerate = false
            )
        }
    }

    val sheetContainerColor = vybColors.sheetSurface.copy(
        alpha = if (vybColors.isDark) 0.94f else 0.97f
    )
    val sheetBorderBrush = Brush.linearGradient(
        colors = vybColors.accentColors.map {
            it.copy(alpha = if (vybColors.isDark) 0.42f else 0.28f)
        }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = if (vybColors.isDark) 0.68f else 0.42f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = sheetContainerColor,
                border = BorderStroke(1.dp, sheetBorderBrush),
                tonalElevation = if (vybColors.isDark) 2.dp else 4.dp,
                shadowElevation = if (vybColors.isDark) 0.dp else 10.dp,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .testTag("strategist_vyb_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .heightIn(max = 690.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Subtle gradient top drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    vybColors.accentColors.map { it.copy(alpha = 0.65f) }
                                )
                            )
                    )

                    // Header: Left (Chess Knight + ESTRATEGA VYB) | Right (ANÁLISIS DE DINÁMICA + Close)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        Brush.linearGradient(
                                            vybColors.accentColors.map {
                                                it.copy(alpha = if (vybColors.isDark) 0.22f else 0.12f)
                                            }
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = sheetBorderBrush,
                                        shape = RoundedCornerShape(11.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ChessKnightIcon(
                                    accentBrush = vybColors.accentBrush,
                                    strokeWidthDp = 1.85f,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.strategist_title),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vybColors.tileSurface.copy(alpha = if (vybColors.isDark) 0.9f else 0.95f),
                                border = BorderStroke(
                                    0.75.dp,
                                    vybColors.hairlineBorder
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.strategist_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.7.sp
                                    ),
                                    color = vybColors.secondaryText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("strategist_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.strategist_close_cd),
                                    tint = vybColors.secondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = vybColors.hairlineBorder.copy(alpha = 0.75f)
                    )

                    if (!isGoogleLinked) {
                        GoogleAiLinkGateCard(
                            featureTitle = "Estratega VYB",
                            onLinked = {
                                isGoogleLinked = true
                                onGoogleLinked()
                            },
                            onDismiss = onDismiss,
                            customIcon = {
                                ChessKnightIcon(
                                    strokeColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    accentBrush = vybColors.accentBrush,
                                    strokeWidthDp = 1.9f,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        )
                    } else {
                        val contentPhase = when {
                            uiState.isStrategistLoading -> StrategistPhase.LOADING
                            uiState.strategistResult != null -> StrategistPhase.SUCCESS
                            uiState.strategistError != null -> StrategistPhase.ERROR
                            else -> StrategistPhase.LOADING
                        }

                        AnimatedContent(
                            targetState = contentPhase,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically(
                                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                                ) { it / 12 }) togetherWith fadeOut(tween(130))
                            },
                            label = "strategist_phase_transition"
                        ) { phase ->
                            when (phase) {
                                StrategistPhase.LOADING -> {
                                    StrategistLoadingState()
                                }

                                StrategistPhase.ERROR -> {
                                    StrategistErrorState(
                                        context = context,
                                        errorMessage = uiState.strategistError
                                            ?: "No se pudo completar el análisis.",
                                        onRetry = {
                                            assistantViewModel.analyzeChatForStrategist(
                                                modelChoice = modelChoice,
                                                messages = messages,
                                                currentUserId = currentUserId,
                                                regenerate = false
                                            )
                                        }
                                    )
                                }

                                StrategistPhase.SUCCESS -> {
                                    val analysis = uiState.strategistResult
                                    if (analysis != null) {
                                        StrategistResultContent(
                                            analysis = analysis,
                                            isRegenerating = uiState.isStrategistLoading,
                                            onSelectOption = { option ->
                                                onSelectReplyDraft(option.respuesta)
                                                onDismiss()
                                            },
                                            onRegenerate = {
                                                assistantViewModel.analyzeChatForStrategist(
                                                    modelChoice = modelChoice,
                                                    messages = messages,
                                                    currentUserId = currentUserId,
                                                    regenerate = true
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}

private enum class StrategistPhase {
    LOADING,
    SUCCESS,
    ERROR
}

@Composable
private fun StrategistLoadingState() {
    val vybColors = LocalVybColors.current
    val pulseTransition = rememberInfiniteTransition(label = "strategist_loading_pulse")
    val ringAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )
    val shimmerAlpha by pulseTransition.animateFloat(
        initialValue = if (vybColors.isDark) 0.14f else 0.08f,
        targetValue = if (vybColors.isDark) 0.30f else 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("strategist_loading_state"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        vybColors.accentColors.map { it.copy(alpha = 0.14f * ringAlpha + 0.06f) }
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        vybColors.accentColors.map { it.copy(alpha = ringAlpha) }
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            ChessKnightIcon(
                accentBrush = vybColors.accentBrush,
                strokeWidthDp = 2.0f,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = stringResource(R.string.strategist_loading_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Minimalist skeleton preview matching Analysis + 3 Tactical Cards
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = vybColors.tileSurface.copy(alpha = 0.72f),
            border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier
                        .width(120.dp)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha))
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha))
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.78f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha))
                )
            }
        }

        repeat(3) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vybColors.tileSurface.copy(alpha = 0.55f),
                border = BorderStroke(0.75.dp, vybColors.hairlineBorder.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .width(136.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = shimmerAlpha))
                    )
                    Box(
                        Modifier
                            .fillMaxWidth(0.92f)
                            .height(13.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha))
                    )
                    Box(
                        Modifier
                            .fillMaxWidth(0.68f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = shimmerAlpha * 0.75f))
                    )
                }
            }
        }
    }
}

@Composable
private fun StrategistErrorState(
    context: Context,
    errorMessage: String,
    onRetry: () -> Unit
) {
    val isAppCheckRelated = errorMessage.contains("App Check", ignoreCase = true) ||
        errorMessage.contains("403", ignoreCase = true)
    val debugToken = remember { if (BuildConfig.DEBUG) getActiveDebugAppCheckToken(context) else null }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.82f),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("strategist_error_state")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )

            if (isAppCheckRelated && !debugToken.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = debugToken,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("App Check Debug Token", debugToken))
                                Toast.makeText(context, "Token de depuración copiado", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copiar token de depuración",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("strategist_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.strategist_retry_button),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StrategistResultContent(
    analysis: StrategistAnalysis,
    isRegenerating: Boolean,
    onSelectOption: (StrategistOption) -> Unit,
    onRegenerate: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val analysisBorderBrush = Brush.horizontalGradient(
        vybColors.accentColors.map { it.copy(alpha = if (vybColors.isDark) 0.55f else 0.38f) }
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Analysis Card at Top
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (vybColors.isDark) {
                vybColors.tileSurface.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(1.dp, analysisBorderBrush),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("strategist_analysis_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            vybColors.accentColors.map {
                                it.copy(alpha = if (vybColors.isDark) 0.10f else 0.05f)
                            }
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(R.string.strategist_analysis_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    ),
                    color = vybColors.linkAccent
                )
                Text(
                    text = analysis.analisis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 2. Three Tactical Option Cards
        analysis.opciones.forEachIndexed { index, option ->
            StrategistOptionCard(
                option = option,
                index = index,
                onSelect = { onSelectOption(option) }
            )
        }

        // 3. Footer: Regenerar alternativas
        Spacer(Modifier.height(2.dp))
        OutlinedButton(
            onClick = onRegenerate,
            enabled = !isRegenerating,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    vybColors.accentColors.map {
                        it.copy(alpha = if (vybColors.isDark) 0.55f else 0.42f)
                    }
                )
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("strategist_regenerate_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.strategist_regenerate_button),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StrategistOptionCard(
    option: StrategistOption,
    index: Int,
    onSelect: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val optionAccent = when (option.tipo) {
        "desapego" -> MaterialTheme.colorScheme.primary
        "inversion" -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.tertiary
    }
    val cardBg = if (vybColors.isDark) {
        vybColors.tileSurface.copy(alpha = 0.84f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(
            width = 0.9.dp,
            color = optionAccent.copy(alpha = if (vybColors.isDark) 0.34f else 0.26f)
        ),
        tonalElevation = if (vybColors.isDark) 1.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect)
            .testTag("strategist_option_card_${option.tipo}_$index")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Top row: Tactical pill badge (left) + "Usar" action pill (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = optionAccent.copy(alpha = if (vybColors.isDark) 0.18f else 0.11f),
                    border = BorderStroke(0.75.dp, optionAccent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (option.tipo) {
                            "desapego" -> ChessKnightIcon(
                                strokeColor = optionAccent,
                                strokeWidthDp = 1.6f,
                                modifier = Modifier.size(14.dp)
                            )
                            "inversion" -> TacticalCrosshairIcon(
                                tint = optionAccent,
                                strokeWidthDp = 1.6f,
                                modifier = Modifier.size(14.dp)
                            )
                            else -> TacticalShieldIcon(
                                tint = optionAccent,
                                strokeWidthDp = 1.6f,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = option.enfoque,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.75.sp
                            ),
                            color = optionAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Explicit "Usar" button with >= 48.dp touch area
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSelect)
                        .testTag("strategist_use_button_${option.tipo}"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(vybColors.accentBrush)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.strategist_use_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Suggested human reply text
            Text(
                text = option.respuesta,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 21.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            // 1-line strategy note
            if (option.estrategia.isNotBlank()) {
                val strategyPrefix = stringResource(R.string.strategist_strategy_prefix)
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                color = optionAccent
                            )
                        ) {
                            append("$strategyPrefix ")
                        }
                        withStyle(
                            SpanStyle(
                                color = vybColors.secondaryText
                            )
                        ) {
                            append(option.estrategia)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 17.5.sp
                    )
                )
            }
        }
    }
}
