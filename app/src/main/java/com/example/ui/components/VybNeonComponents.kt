package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.launch

/**
 * Shared Dark Premium + Neon Bottom Sheet shell with crisp hairline border,
 * clean drag pill, subtle bottom neon aura, and smooth Material 3 sheet transitions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybActionBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    showNeonBottomGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = vybColors.glassNavContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = if (vybColors.isDark) 0.70f else 0.45f),
        tonalElevation = 0.dp,
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.85.dp,
                        brush = vybColors.glassBorderBrush,
                        shape = sheetShape
                    )
                    .padding(top = 10.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (vybColors.isDark) {
                                Color.White.copy(alpha = 0.28f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                            }
                        )
                )
            }
        }
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                content = content
            )
        }
    }
}

@Composable
fun VybSheetSectionDivider(
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        thickness = 0.8.dp,
        color = vybColors.hairlineBorder.copy(alpha = if (vybColors.isDark) 0.72f else 0.85f)
    )
}

@Composable
fun VybSheetCategoryLabel(
    title: String,
    isDanger: Boolean = false,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 0.9.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = if (isDanger) {
            vybColors.destructiveRed.copy(alpha = 0.88f)
        } else {
            vybColors.secondaryText.copy(alpha = 0.85f)
        },
        modifier = modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

/**
 * Clean categorized action row for VYB Bottom Sheets.
 * Reserves red strictly for destructive actions (delete, block, logout).
 */
@Composable
fun VybSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @Suppress("UNUSED_PARAMETER") iconTint: Color? = null,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val vybColors = LocalVybColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberTactilePressScale(interactionSource, pressedScale = 0.985f)

    val resolvedIconColor = when {
        !enabled -> vybColors.secondaryText.copy(alpha = 0.50f)
        isDestructive -> vybColors.destructiveRed
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
    }
    val resolvedTextColor = when {
        !enabled -> vybColors.secondaryText.copy(alpha = 0.62f)
        isDestructive -> vybColors.destructiveRed
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.56f)
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(
                    color = if (isDestructive) vybColors.destructiveRed else MaterialTheme.colorScheme.onSurface
                ),
                role = Role.Button,
                onClick = onClick
            )
            .heightIn(min = 50.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedIconColor,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isDestructive) FontWeight.SemiBold else FontWeight.Medium,
                color = resolvedTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = vybColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Toggle row inside a Bottom Sheet (e.g. "Silenciar notificaciones" with inline Switch).
 */
@Composable
fun VybSheetToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val vybColors = LocalVybColors.current
    VybSheetActionRow(
        icon = icon,
        label = label,
        subtitle = subtitle,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = vybColors.electricBlue,
                    uncheckedThumbColor = Color(0xFFD8E0F5),
                    uncheckedTrackColor = vybColors.tileSurface,
                    uncheckedBorderColor = vybColors.hairlineBorder
                )
            )
        }
    )
}

/**
 * Neon electric-blue-to-violet gradient CTA button used consistently across VYB.
 */
@Composable
fun VybNeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    heightDp: Int = 46
) {
    val vybColors = LocalVybColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberTactilePressScale(interactionSource, pressedScale = 0.97f)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = heightDp.dp)
            .clip(shape)
            .background(
                brush = if (enabled) {
                    vybColors.accentBrush
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            vybColors.tileSurface,
                            vybColors.tileSurface
                        )
                    )
                }
            )
            .border(
                width = 0.8.dp,
                color = if (enabled) Color.White.copy(alpha = 0.22f) else vybColors.hairlineBorder,
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else vybColors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else vybColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Unified dense frosted-glass dialog matching VybLiquidGlassMenu's clean, high-legibility finish:
 * high-opacity tinted glass backdrop, subtle neutral top sheen, luminous hairline border, and zero neon glow.
 */
@Composable
fun VybGlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties()
) {
    val vybColors = LocalVybColors.current
    val dialogShape = RoundedCornerShape(26.dp)
    val glassBaseColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = if (vybColors.isDark) 0.94f else 0.96f
    )
    val neutralTopSheen = Brush.verticalGradient(
        colors = if (vybColors.isDark) {
            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
        }
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        Surface(
            shape = dialogShape,
            color = glassBaseColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(0.9.dp, vybColors.glassBorderBrush),
            tonalElevation = 0.dp,
            shadowElevation = if (vybColors.isDark) 18.dp else 14.dp,
            modifier = modifier
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(neutralTopSheen)
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        icon()
                    }
                }
                if (title != null) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                        ProvideTextStyle(
                            value = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (text != null) 12.dp else 18.dp),
                                contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                            ) {
                                title()
                            }
                        }
                    }
                }
                if (text != null) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        ProvideTextStyle(value = MaterialTheme.typography.bodyMedium) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .padding(bottom = 20.dp)
                            ) {
                                text()
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/**
 * Unified frosted-glass confirmation dialog.
 * Red button is used exclusively when isDestructive = true.
 */
@Composable
fun VybConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    cancelText: String = "Cancelar",
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    confirmTestTag: String? = null
) {
    val vybColors = LocalVybColors.current
    val accent = if (isDestructive) vybColors.destructiveRed else MaterialTheme.colorScheme.primary

    VybGlassAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDestructive) vybColors.destructiveRed else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                    modifier = Modifier.size(28.dp)
                )
            }
        } else {
            null
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = vybColors.secondaryText
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.White
                ),
                modifier = if (confirmTestTag != null) Modifier.testTag(confirmTestTag) else Modifier
            ) {
                Text(
                    text = confirmText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = cancelText,
                    color = vybColors.secondaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

/**
 * Floating right-aligned "Liquid Glass" contextual menu with frosted translucency,
 * specular glass border, active-theme tint, and silky 180ms GPU-accelerated entrance/exit.
 */
@Composable
fun VybLiquidGlassMenu(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    contentTestTag: String = "vyb_liquid_glass_menu",
    content: @Composable ColumnScope.(dismissAnimated: (() -> Unit) -> Unit) -> Unit
) {
    val vybColors = LocalVybColors.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
        )
    }

    fun closeWithAnimation(afterClose: (() -> Unit)? = null) {
        scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
            )
            onDismissRequest()
            afterClose?.invoke()
        }
    }

    Dialog(
        onDismissRequest = { closeWithAnimation() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.setDimAmount(0f)
        }

        val p = progress.value
        val menuShape = RoundedCornerShape(22.dp)
        val glassBaseColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = if (vybColors.isDark) 0.94f else 0.96f
        )
        val neutralTopSheen = Brush.verticalGradient(
            colors = if (vybColors.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.40f),
                    Color.Transparent
                )
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color.Black.copy(
                        alpha = (if (vybColors.isDark) 0.52f else 0.26f) * p
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { closeWithAnimation() }
                )
        ) {
            Box(
                modifier = modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 56.dp, end = 12.dp, bottom = 20.dp)
                    .widthIn(min = 248.dp, max = 288.dp)
                    .graphicsLayer {
                        translationX = (1f - p) * 56f
                        scaleX = 0.95f + (0.05f * p)
                        scaleY = 0.95f + (0.05f * p)
                        alpha = p
                        transformOrigin = TransformOrigin(1f, 0f)
                    }
                    .shadow(
                        elevation = if (vybColors.isDark) 18.dp else 14.dp,
                        shape = menuShape,
                        ambientColor = Color.Black.copy(alpha = 0.30f),
                        spotColor = Color.Black.copy(alpha = 0.35f)
                    )
                    .clip(menuShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag(contentTestTag)
            ) {
                // Dense, clean neutral frosted glass backing (high text legibility without blue glow)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(glassBaseColor)
                        .background(neutralTopSheen)
                )

                // Crisp foreground content + neutral subtle luminous rim
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(width = 0.9.dp, brush = vybColors.glassBorderBrush, shape = menuShape)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    content { action ->
                        closeWithAnimation(action)
                    }
                }
            }
        }
    }
}

