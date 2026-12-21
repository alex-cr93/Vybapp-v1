package com.example.ui.components

import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.PublicUser
import com.example.reactions.ReactionAnimatorHelper
import com.example.reactions.ReactionCatalog
import com.example.reactions.VybReaction

@Immutable
data class EspectroReactionCelebration(
    val eventId: Long,
    val reactionKey: String,
    val label: String
)

@Immutable
data class EspectroViewerReactionRow(
    val user: PublicUser,
    val reaction: VybReaction?
)

/**
 * Renders any official Pulso VYB reaction using Android's [ReactionAnimatorHelper]
 * so every icon exhibits its genuine Pulso VYB idle motion or signature burst + particles.
 */
@Composable
fun AnimatedPulsoVybReactionIcon(
    reactionKey: String,
    drawableResId: Int,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    startDelayMs: Long = 0L,
    intensityScale: Float = 0.95f,
    playSignatureBurst: Boolean = false
) {
    AndroidView(
        factory = { context ->
            ImageView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                importantForAccessibility = if (contentDescription.isNullOrBlank()) {
                    ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
                } else {
                    ImageView.IMPORTANT_FOR_ACCESSIBILITY_YES
                }
                this.contentDescription = contentDescription
                setImageResource(drawableResId)
                tag = "$reactionKey:$playSignatureBurst"
                post {
                    if (!isAttachedToWindow) return@post
                    if (playSignatureBurst) {
                        ReactionAnimatorHelper.playSignatureMicroAnimation(this, reactionKey)
                        ReactionAnimatorHelper.attachIdleAnimation(this, reactionKey, 1180L, 1.05f)
                    } else {
                        ReactionAnimatorHelper.attachIdleAnimation(
                            this,
                            reactionKey,
                            startDelayMs,
                            intensityScale
                        )
                    }
                }
            }
        },
        update = { imageView ->
            imageView.contentDescription = contentDescription
            val expectedTag = "$reactionKey:$playSignatureBurst"
            if (imageView.tag != expectedTag) {
                imageView.tag = expectedTag
                imageView.setImageResource(drawableResId)
                ReactionAnimatorHelper.clearAnimation(imageView)
                imageView.post {
                    if (!imageView.isAttachedToWindow) return@post
                    if (playSignatureBurst) {
                        ReactionAnimatorHelper.playSignatureMicroAnimation(imageView, reactionKey)
                        ReactionAnimatorHelper.attachIdleAnimation(imageView, reactionKey, 1180L, 1.05f)
                    } else {
                        ReactionAnimatorHelper.attachIdleAnimation(
                            imageView,
                            reactionKey,
                            startDelayMs,
                            intensityScale
                        )
                    }
                }
            }
        },
        onRelease = { imageView ->
            ReactionAnimatorHelper.clearAnimation(imageView)
        },
        modifier = modifier.size(size)
    )
}

/**
 * Dedicated, uncluttered bottom footer bar for the Espectro VYB viewer.
 *
 * - Collapsed state: Left side shows the WhatsApp-style "Visto por" avatars pill (zero duplicate
 *   reaction badges outside "Visto por"), and right side shows a single compact frosted trigger.
 * - Expanded state (tap or swipe left from the right): Smoothly stretches horizontally from the
 *   right into a full-width Pulso VYB reactions carousel, temporarily hiding "Visto por" while
 *   the user picks a reaction, then collapses cleanly back to the right.
 */
@Composable
fun EspectroBottomFooterBar(
    viewCount: Int,
    previewViewers: List<PublicUser>,
    reactionsMap: Map<String, List<String>>,
    currentUid: String,
    accentColor: Color,
    isCarouselExpanded: Boolean,
    onCarouselExpandedChange: (Boolean) -> Unit,
    onOpenViewers: () -> Unit,
    onSelectReaction: (reactionKey: String, label: String, wasAlreadySelected: Boolean) -> Unit,
    showCommentBar: Boolean = false,
    commentDraft: String = "",
    onCommentDraftChange: (String) -> Unit = {},
    onSendComment: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val allReactions = remember { ReactionCatalog.getAll() }
    val haptics = LocalHapticFeedback.current
    val myReaction = remember(reactionsMap, currentUid) {
        allReactions.firstOrNull { r -> reactionsMap[r.key]?.contains(currentUid) == true }
    }
    val activeTint = remember(myReaction, accentColor) {
        myReaction?.let { Color(ReactionAnimatorHelper.resolvePrimaryAccentColor(it.key)) } ?: accentColor
    }
    var dragAccumX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 58.dp)
            .heightIn(min = 56.dp)
            .pointerInput(isCarouselExpanded) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumX += dragAmount
                    },
                    onDragEnd = {
                        if (!isCarouselExpanded && dragAccumX < -24f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCarouselExpandedChange(true)
                        } else if (isCarouselExpanded && dragAccumX > 24f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCarouselExpandedChange(false)
                        }
                        dragAccumX = 0f
                    },
                    onDragCancel = { dragAccumX = 0f }
                )
            }
            .testTag("espectro_bottom_footer_bar")
    ) {
        // Collapsed state: Left viewers icon/pill + optional Center direct comment bar + Right reactions trigger
        AnimatedVisibility(
            visible = !isCarouselExpanded,
            enter = fadeIn(tween(160)) + slideInHorizontally(initialOffsetX = { -it / 6 }),
            exit = fadeOut(tween(110)) + slideOutHorizontally(targetOffsetX = { -it / 6 }),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VybViewersPill(
                    viewCount = viewCount,
                    previewViewers = previewViewers,
                    onClick = onOpenViewers,
                    compact = showCommentBar,
                    emptyLabel = "Sin vistas aún",
                    testTagName = "espectro_viewer_views_counter"
                )

                if (showCommentBar) {
                    val canSend = commentDraft.trim().isNotEmpty()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xD9141822),
                        border = BorderStroke(
                            width = if (canSend) 1.1.dp else 0.9.dp,
                            color = if (canSend) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("espectro_comment_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (commentDraft.isEmpty()) {
                                    Text(
                                        text = "Comentar...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.58f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = commentDraft,
                                    onValueChange = onCommentDraftChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                    cursorBrush = SolidColor(accentColor),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (commentDraft.trim().isNotEmpty()) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSendComment()
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("espectro_comment_input")
                                )
                            }
                            if (canSend) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSendComment()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("espectro_comment_send_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Enviar comentario al chat",
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCarouselExpandedChange(true)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xD9141822),
                    border = BorderStroke(
                        width = if (myReaction != null) 1.25.dp else 0.9.dp,
                        color = if (myReaction != null) activeTint.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f)
                    ),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("espectro_reactions_slide_handle")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Deslizar para abrir reacciones",
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(18.dp)
                        )
                        if (myReaction != null) {
                            AnimatedPulsoVybReactionIcon(
                                reactionKey = myReaction.key,
                                drawableResId = myReaction.drawableResId,
                                contentDescription = "Tu reacción: ${myReaction.label}",
                                size = 28.dp,
                                intensityScale = 0.95f
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddReaction,
                                contentDescription = "Reaccionar al recuerdo",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Expanded: Horizontal carousel stretching smoothly from right to left across the footer
        AnimatedVisibility(
            visible = isCarouselExpanded,
            enter = expandHorizontally(
                expandFrom = Alignment.End,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(150)),
            exit = shrinkHorizontally(
                shrinkTowards = Alignment.End,
                animationSpec = tween(170)
            ) + fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xEB121620),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("espectro_official_reactions_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 6.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(
                            items = allReactions,
                            key = { _, reaction -> reaction.key }
                        ) { index, reaction ->
                            val isSelectedByMe = reactionsMap[reaction.key]?.contains(currentUid) == true
                            val reactionAccent = remember(reaction.key) {
                                Color(ReactionAnimatorHelper.resolvePrimaryAccentColor(reaction.key))
                            }
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val pressScale by animateFloatAsState(
                                targetValue = when {
                                    isPressed -> 0.84f
                                    isSelectedByMe -> 1.12f
                                    else -> 1f
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "espectro_carousel_scale_${reaction.key}"
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSelectReaction(reaction.key, reaction.label, isSelectedByMe)
                                    }
                                    .testTag("espectro_reaction_${reaction.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .graphicsLayer(scaleX = pressScale, scaleY = pressScale)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelectedByMe) reactionAccent.copy(alpha = 0.28f)
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = if (isSelectedByMe) 1.5.dp else 0.dp,
                                            color = if (isSelectedByMe) reactionAccent else Color.Transparent,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedPulsoVybReactionIcon(
                                        reactionKey = reaction.key,
                                        drawableResId = reaction.drawableResId,
                                        contentDescription = reaction.label,
                                        size = 32.dp,
                                        startDelayMs = index * 85L,
                                        intensityScale = 1.0f
                                    )
                                }
                            }
                        }
                    }

                    // Right-side collapse handle to fold carousel back to the right edge
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCarouselExpandedChange(false)
                            }
                            .testTag("espectro_reactions_close_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Cerrar carrusel de reacciones",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Center-screen animated celebration displaying the chosen Pulso VYB reaction large and alive
 * for ~2 seconds with radial glow, signature physics + particles, and label pill.
 */
@Composable
fun EspectroCenterReactionCelebration(
    celebration: EspectroReactionCelebration?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = celebration != null,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.44f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(tween(340)) + scaleOut(
            targetScale = 0.82f,
            animationSpec = tween(320)
        ),
        modifier = modifier.testTag("espectro_center_reaction_celebration")
    ) {
        val current = celebration ?: return@AnimatedVisibility
        val reaction = remember(current.reactionKey) {
            ReactionCatalog.findByKey(current.reactionKey) ?: ReactionCatalog.getAll().first()
        }
        val primaryGlow = remember(current.reactionKey) {
            Color(ReactionAnimatorHelper.resolvePrimaryAccentColor(current.reactionKey))
        }
        val secondaryGlow = remember(current.reactionKey) {
            Color(ReactionAnimatorHelper.resolveSecondaryAccentColor(current.reactionKey))
        }

        key(current.eventId) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    primaryGlow.copy(alpha = 0.42f),
                                    secondaryGlow.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedPulsoVybReactionIcon(
                        reactionKey = reaction.key,
                        drawableResId = reaction.drawableResId,
                        contentDescription = reaction.label,
                        size = 112.dp,
                        playSignatureBurst = true
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xD90E1118),
                    border = BorderStroke(1.2.dp, primaryGlow.copy(alpha = 0.88f)),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = current.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

/**
 * Modal bottom sheet displaying everyone who viewed a memory.
 * Reactions appear strictly inside this sheet — and only when at least one reaction exists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspectroViewersAndReactionsSheet(
    viewCount: Int,
    rows: List<EspectroViewerReactionRow>,
    reactionsMap: Map<String, List<String>>,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeReactions = remember(reactionsMap) {
        ReactionCatalog.getAll().filter { !reactionsMap[it.key].isNullOrEmpty() }
    }
    val totalReactors = remember(reactionsMap) {
        reactionsMap.values.flatten().distinct().size
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("espectro_viewers_reactions_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (viewCount > 0) "Visto por $viewCount" else "Visto por 0",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (totalReactors > 0) {
                                "$totalReactors ${if (totalReactors == 1) "persona reaccionó" else "personas reaccionaron"}"
                            } else {
                                "Personas que vieron este recuerdo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (activeReactions.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeReactions.take(5).forEach { reaction ->
                            Image(
                                painter = painterResource(id = reaction.drawableResId),
                                contentDescription = reaction.label,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (isLoading && rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                }
            } else if (rows.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (viewCount > 0) "Vistas registradas sin perfil público" else "Aún nadie ha visto este recuerdo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cuando alguien vea este recuerdo aparecerá aquí.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(rows, key = { it.user.userId.ifBlank { it.user.id } }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VybAvatar(
                                avatarUrl = entry.user.avatarUrl,
                                displayName = entry.user.displayName.ifBlank { "Usuario VYB" },
                                size = 42.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.user.displayName.ifBlank { "Usuario VYB" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.user.username.isNotBlank()) {
                                    Text(
                                        text = "@${entry.user.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (entry.reaction != null) {
                                val badgeAccent = Color(
                                    ReactionAnimatorHelper.resolvePrimaryAccentColor(entry.reaction.key)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(0.85.dp, badgeAccent.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = entry.reaction.drawableResId),
                                            contentDescription = entry.reaction.label,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = entry.reaction.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
