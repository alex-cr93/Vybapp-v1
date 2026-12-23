package com.example.ui.screens

import android.net.Uri
import android.util.Base64
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.StickerCreatorEngine
import com.example.data.model.ChatMessage
import com.example.ui.components.rememberVybAnimatedImageLoader
import com.example.ui.theme.LocalVybColors
import java.io.File

internal fun ChatMessage.isVybGifMessage(): Boolean =
    messageType == "media" &&
        (documentName == StickerCreatorEngine.TAG_GIF ||
            documentMimeType.equals("image/gif", ignoreCase = true))

internal fun ChatMessage.isVybImageStickerMessage(): Boolean =
    messageType == "media" &&
        mediaType == "image" &&
        documentName == StickerCreatorEngine.TAG_STICKER_IMAGE

internal fun ChatMessage.isVybVideoStickerMessage(): Boolean =
    messageType == "media" &&
        mediaType == "video" &&
        (documentName == StickerCreatorEngine.TAG_STICKER_VIDEO_SOUND ||
            documentName == StickerCreatorEngine.TAG_STICKER_VIDEO_MUTED)

internal fun ChatMessage.isVybSoundVideoSticker(): Boolean =
    isVybVideoStickerMessage() && documentName == StickerCreatorEngine.TAG_STICKER_VIDEO_SOUND

private fun decodeDataUriBytesIfNeeded(raw: String?): Any? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        return trimmed
    }
    if (trimmed.startsWith("data:")) {
        val commaIdx = trimmed.indexOf(',')
        if (commaIdx > 0 && commaIdx < trimmed.length - 1) {
            return runCatching {
                Base64.decode(trimmed.substring(commaIdx + 1), Base64.DEFAULT)
            }.getOrNull()
        }
    }
    return null
}

/**
 * Looping animated GIF message with rounded corners, subtle "GIF" badge,
 * optimized Coil-GIF decoding, and compact floating timestamp pill.
 */
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatGifMessageContent(
    msg: ChatMessage,
    isMine: Boolean,
    isSpotlightPreview: Boolean,
    loadFullMediaFile: suspend (String) -> File?,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    timestampContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val animatedLoader = rememberVybAnimatedImageLoader(context)

    val fullFile by produceState<File?>(initialValue = null, key1 = msg.mediaId) {
        val mid = msg.mediaId
        if (!mid.isNullOrBlank()) {
            value = loadFullMediaFile(mid)
        }
    }

    val imageModel = remember(fullFile, msg.mediaPreviewData) {
        fullFile ?: decodeDataUriBytesIfNeeded(msg.mediaPreviewData)
    }
    val aspect = (msg.mediaAspectRatio ?: 1.25).toFloat().coerceIn(0.65f, 1.85f)
    val surfaceBg = if (vybColors.isDark) Color(0xFF141824) else MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = Modifier
            .widthIn(min = 190.dp, max = 256.dp)
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceBg)
            .combinedClickable(
                onClick = {},
                onDoubleClick = { if (!isSpotlightPreview) onDoubleTap() },
                onLongClick = { if (!isSpotlightPreview) onLongPress() }
            )
            .semantics { contentDescription = "GIF animado" }
            .then(if (isSpotlightPreview) Modifier else Modifier.testTag("msg_gif_${msg.id}"))
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageModel)
                    .build(),
                imageLoader = animatedLoader,
                contentDescription = msg.text.ifBlank { "GIF" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }

        // Minimalist GIF badge top-start
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.56f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "GIF",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        // Floating timestamp pill bottom-end
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(7.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)) {
                timestampContent()
            }
        }
    }
}

/**
 * Frameless transparent WebP/PNG static or animated sticker (NO background bubble),
 * with tiny floating timestamp pill tucked beneath the corner.
 */
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatFramelessStickerMessageContent(
    msg: ChatMessage,
    isMine: Boolean,
    isSpotlightPreview: Boolean,
    loadFullMediaFile: suspend (String) -> File?,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    timestampContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val animatedLoader = rememberVybAnimatedImageLoader(context)

    val fullFile by produceState<File?>(initialValue = null, key1 = msg.mediaId) {
        val mid = msg.mediaId
        if (!mid.isNullOrBlank()) {
            value = loadFullMediaFile(mid)
        }
    }

    val stickerModel = remember(fullFile, msg.mediaPreviewData) {
        fullFile ?: decodeDataUriBytesIfNeeded(msg.mediaPreviewData)
    }

    Column(
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        modifier = if (isSpotlightPreview) Modifier else Modifier.testTag("msg_sticker_${msg.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(164.dp)
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = { if (!isSpotlightPreview) onDoubleTap() },
                    onLongClick = { if (!isSpotlightPreview) onLongPress() }
                )
                .semantics { contentDescription = "Sticker ${msg.text}" }
        ) {
            if (stickerModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(stickerModel)
                        .build(),
                    imageLoader = animatedLoader,
                    contentDescription = msg.text.ifBlank { "Sticker" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }

        Spacer(Modifier.height(3.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.50f)
        ) {
            Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)) {
                timestampContent()
            }
        }
    }
}

/**
 * Frameless looping video sticker (NO background bubble) supporting optional audio.
 * Plays smoothly muted in a loop; tapping toggles sound ON/OFF when [hasSound] is true.
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatVideoSoundStickerMessageContent(
    msg: ChatMessage,
    isMine: Boolean,
    isSoundPlaying: Boolean,
    isSpotlightPreview: Boolean,
    loadFullMediaFile: suspend (String) -> File?,
    onToggleSound: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    timestampContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val hasSound = msg.isVybSoundVideoSticker()
    val animatedLoader = rememberVybAnimatedImageLoader(context)

    val videoFile by produceState<File?>(initialValue = null, key1 = msg.mediaId) {
        val mid = msg.mediaId
        if (!mid.isNullOrBlank()) {
            value = loadFullMediaFile(mid)
        }
    }

    val previewModel = remember(msg.mediaPreviewData) {
        decodeDataUriBytesIfNeeded(msg.mediaPreviewData)
    }

    val exoPlayer = remember(videoFile) {
        val file = videoFile ?: return@remember null
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }

    LaunchedEffect(exoPlayer, isSoundPlaying, hasSound) {
        exoPlayer?.volume = if (hasSound && isSoundPlaying) 1f else 0f
    }

    Column(
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        modifier = if (isSpotlightPreview) Modifier else Modifier.testTag("msg_video_sticker_${msg.id}")
    ) {
        Box(
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(22.dp))
                .combinedClickable(
                    onClick = {
                        if (!isSpotlightPreview && hasSound) {
                            onToggleSound()
                        }
                    },
                    onDoubleClick = { if (!isSpotlightPreview) onDoubleTap() },
                    onLongClick = { if (!isSpotlightPreview) onLongPress() }
                )
                .semantics {
                    contentDescription = if (hasSound) {
                        if (isSoundPlaying) "Sticker con sonido reproduciéndose, toca para silenciar"
                        else "Sticker con sonido silenciado, toca para reproducir audio"
                    } else {
                        "Sticker de video"
                    }
                }
        ) {
            if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) view.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (previewModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(previewModel).build(),
                    imageLoader = animatedLoader,
                    contentDescription = msg.text.ifBlank { "Sticker de video" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF141824)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }

            // Discrete speaker badge indicating sound sticker & current mute state
            if (hasSound) {
                Surface(
                    shape = CircleShape,
                    color = if (isSoundPlaying) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                    } else {
                        Color.Black.copy(alpha = 0.62f)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .testTag("video_sticker_sound_badge_${msg.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSoundPlaying) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = if (isSoundPlaying) "Sonido activo" else "Sonido silenciado",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Floating timestamp pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)) {
                    timestampContent()
                }
            }
        }
    }
}
