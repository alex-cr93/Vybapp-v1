package com.example.ui.screens

import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.StickerCreatorEngine
import com.example.data.model.ChatMessage
import com.example.ui.components.LocalVybAnimationsActive
import com.example.ui.components.rememberVybAnimatedImageLoader
import com.example.ui.components.trackViewportVisibility
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

/**
 * Builds an [ExoPlayer] configured for maximum cross-device compatibility:
 * - Always enables Media3 automatic decoder fallback ([DefaultRenderersFactory.setEnableDecoderFallback]).
 * - When [preferSoftwareDecoder] is true (automatically used after a hardware codec error),
 *   prioritizes Android's universal software decoders (`c2.android.*` / `OMX.google.*`) so
 *   video stickers play reliably even on devices with buggy or exhausted hardware decoders.
 */
@OptIn(UnstableApi::class)
internal fun buildCompatibleStickerExoPlayer(
    context: Context,
    preferSoftwareDecoder: Boolean = false
): ExoPlayer {
    val renderersFactory = DefaultRenderersFactory(context.applicationContext)
        .setEnableDecoderFallback(true)
    if (preferSoftwareDecoder) {
        renderersFactory.setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val codecs = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            codecs.sortedByDescending { info ->
                val name = info.name
                name.startsWith("c2.android.", ignoreCase = true) ||
                    name.startsWith("OMX.google.", ignoreCase = true) ||
                    name.contains(".sw.", ignoreCase = true)
            }
        }
    }
    return ExoPlayer.Builder(context.applicationContext, renderersFactory).build()
}

private fun decodeDataUriBytesIfNeeded(raw: String?): Any? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    com.example.core.SecurityValidators.requireHttpsUrl(trimmed)?.let { return it }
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

    val decodedPreview by produceState<Any?>(initialValue = null, key1 = msg.mediaPreviewData) {
        val raw = msg.mediaPreviewData?.trim().orEmpty()
        value = when {
            raw.isEmpty() -> null
            raw.startsWith("https://", ignoreCase = true) -> com.example.core.SecurityValidators.requireHttpsUrl(raw)
            raw.startsWith("http://", ignoreCase = true) -> null
            else -> withContext(Dispatchers.Default) { decodeDataUriBytesIfNeeded(raw) }
        }
    }

    val imageModel = fullFile ?: decodedPreview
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

    val decodedPreview by produceState<Any?>(initialValue = null, key1 = msg.mediaPreviewData) {
        val raw = msg.mediaPreviewData?.trim().orEmpty()
        value = when {
            raw.isEmpty() -> null
            raw.startsWith("https://", ignoreCase = true) -> com.example.core.SecurityValidators.requireHttpsUrl(raw)
            raw.startsWith("http://", ignoreCase = true) -> null
            else -> withContext(Dispatchers.Default) { decodeDataUriBytesIfNeeded(raw) }
        }
    }

    val stickerModel = fullFile ?: decodedPreview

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
 * Uses a TextureView-backed Media3 PlayerView (`R.layout.vyb_texture_player_view`),
 * automatic software-decoder fallback, and a layered poster thumbnail underneath so video
 * stickers render cleanly without black boxes on every Android device and OEM.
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

    var retryAttempt by remember(msg.id) { mutableIntStateOf(0) }
    var isLoadingVideo by remember(msg.id) { mutableStateOf(!msg.mediaId.isNullOrBlank()) }
    var useSoftwareDecoder by remember(msg.id) { mutableStateOf(false) }
    var playbackFailed by remember(msg.id) { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(msg.id) { mutableStateOf(false) }

    val videoFile by produceState<File?>(
        initialValue = null,
        key1 = msg.mediaId,
        key2 = retryAttempt
    ) {
        val mid = msg.mediaId
        if (mid.isNullOrBlank()) {
            isLoadingVideo = false
            value = null
            return@produceState
        }
        isLoadingVideo = true
        val loaded = runCatching { loadFullMediaFile(mid) }.getOrNull()
        value = loaded?.takeIf { it.exists() && it.length() > 0L }
        isLoadingVideo = false
    }

    val animationsActive = LocalVybAnimationsActive.current
    var isVisibleOnScreen by remember(msg.id) { mutableStateOf(true) }
    val shouldPlayVideo = animationsActive && isVisibleOnScreen && !isSpotlightPreview

    val decodedPreview by produceState<Any?>(initialValue = null, key1 = msg.mediaPreviewData) {
        val raw = msg.mediaPreviewData?.trim().orEmpty()
        value = when {
            raw.isEmpty() -> null
            raw.startsWith("https://", ignoreCase = true) -> com.example.core.SecurityValidators.requireHttpsUrl(raw)
            raw.startsWith("http://", ignoreCase = true) -> null
            else -> withContext(Dispatchers.Default) { decodeDataUriBytesIfNeeded(raw) }
        }
    }

    // Fallback poster extracted locally from the downloaded clip if message had no mediaPreviewData
    val extractedFallbackThumb by produceState<File?>(
        initialValue = null,
        key1 = videoFile,
        key2 = decodedPreview
    ) {
        val file = videoFile
        value = if (decodedPreview == null && file != null) {
            StickerCreatorEngine.ensureLocalVideoPreviewFile(file)
        } else {
            null
        }
    }
    val effectivePreviewModel: Any? = decodedPreview ?: extractedFallbackThumb

    // Allocate ExoPlayer ONLY while visible and active to avoid exhausting MediaCodec slots on budget phones
    val exoPlayer = remember(videoFile, shouldPlayVideo, useSoftwareDecoder, playbackFailed, retryAttempt) {
        val file = videoFile ?: return@remember null
        if (!shouldPlayVideo || playbackFailed) return@remember null
        hasRenderedFirstFrame = false
        runCatching {
            buildCompatibleStickerExoPlayer(
                context = context,
                preferSoftwareDecoder = useSoftwareDecoder
            ).apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                playWhenReady = true
                prepare()
            }
        }.onFailure {
            if (!useSoftwareDecoder) {
                useSoftwareDecoder = true
            } else {
                playbackFailed = true
            }
        }.getOrNull()
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer
        val listener = if (player != null) {
            object : Player.Listener {
                override fun onRenderedFirstFrame() {
                    hasRenderedFirstFrame = true
                }

                override fun onPlayerError(error: PlaybackException) {
                    hasRenderedFirstFrame = false
                    if (!useSoftwareDecoder) {
                        useSoftwareDecoder = true
                    } else {
                        playbackFailed = true
                    }
                }
            }.also { player.addListener(it) }
        } else {
            null
        }
        onDispose {
            if (player != null) {
                if (listener != null) runCatching { player.removeListener(listener) }
                runCatching { player.release() }
            }
            hasRenderedFirstFrame = false
        }
    }

    LaunchedEffect(exoPlayer, isSoundPlaying, hasSound, shouldPlayVideo) {
        exoPlayer?.volume = if (hasSound && isSoundPlaying && shouldPlayVideo) 1f else 0f
    }

    Column(
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        modifier = Modifier.trackViewportVisibility { isVisibleOnScreen = it }
    ) {
        Box(
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF141824))
                .then(if (isSpotlightPreview) Modifier else Modifier.testTag("msg_video_sticker_${msg.id}"))
                .combinedClickable(
                    onClick = {
                        if (!isSpotlightPreview) {
                            when {
                                playbackFailed || (videoFile == null && !isLoadingVideo) -> {
                                    playbackFailed = false
                                    useSoftwareDecoder = true
                                    retryAttempt += 1
                                }
                                hasSound -> onToggleSound()
                            }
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
                        "Sticker"
                    }
                }
        ) {
            // Layer 1: Poster thumbnail always rendered underneath to prevent any black frame flash
            if (effectivePreviewModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(effectivePreviewModel)
                        .build(),
                    imageLoader = animatedLoader,
                    contentDescription = msg.text.ifBlank { "Sticker" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Layer 2: TextureView-backed Media3 PlayerView (clips cleanly inside LazyColumn on all OEMs)
            if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.vyb_texture_player_view, null, false) as PlayerView).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (hasRenderedFirstFrame) 1f else 0.01f)
                        .testTag("video_sticker_player_view_${msg.id}")
                )
            }

            // Layer 3: Subtle loading indicator only while fetching without a preview yet, or tap-to-retry icon if failed
            if (isLoadingVideo && effectivePreviewModel == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            } else if ((playbackFailed || (videoFile == null && !isLoadingVideo)) && !isSpotlightPreview) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                        .testTag("video_sticker_retry_badge_${msg.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Reintentar reproducción del sticker",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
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
