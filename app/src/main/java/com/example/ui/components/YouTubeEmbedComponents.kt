package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class ParsedYouTubeLink(
    val videoId: String,
    val rawUrl: String,
    val isYouTubeMusic: Boolean,
    val accompanyingText: String
) {
    val canonicalWatchUrl: String
        get() = if (isYouTubeMusic) {
            "https://music.youtube.com/watch?v=$videoId"
        } else {
            "https://www.youtube.com/watch?v=$videoId"
        }

    val thumbnailUrl: String
        get() = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    val sourceLabel: String
        get() = if (isYouTubeMusic) "YouTube Music" else "YouTube"
}

@Immutable
data class YouTubeTrackMetadata(
    val videoId: String,
    val title: String,
    val authorName: String,
    val thumbnailUrl: String
)

object YouTubeLinkParser {
    private val urlRegex = Regex(
        """https?://(?:(?:www|m|music)\.)?(?:youtube\.com/(?:watch\?[^\s]*v=([A-Za-z0-9_-]{11})[^\s]*|shorts/([A-Za-z0-9_-]{11})(?:[/?#][^\s]*)?|embed/([A-Za-z0-9_-]{11})(?:[/?#][^\s]*)?|live/([A-Za-z0-9_-]{11})(?:[/?#][^\s]*)?)|youtu\.be/([A-Za-z0-9_-]{11})(?:[/?#][^\s]*)?)""",
        RegexOption.IGNORE_CASE
    )

    fun extractFirst(text: String?): ParsedYouTubeLink? {
        if (text.isNullOrBlank()) return null
        val match = urlRegex.find(text) ?: return null
        val videoId = (1..5).firstNotNullOfOrNull { idx ->
            match.groupValues.getOrNull(idx)?.takeIf { it.length == 11 }
        } ?: return null

        val rawUrl = match.value.trimEnd('.', ',', ')', ']', ';', '!', '?')
        val isMusic = rawUrl.contains("music.youtube.com", ignoreCase = true)
        val remainder = text.replace(match.value, "").trim()
            .replace(Regex("\\s{2,}"), " ")

        return ParsedYouTubeLink(
            videoId = videoId,
            rawUrl = rawUrl,
            isYouTubeMusic = isMusic,
            accompanyingText = remainder
        )
    }

    fun buildShareMessage(link: ParsedYouTubeLink, note: String): String {
        val cleanNote = note.trim()
        return if (cleanNote.isNotBlank()) {
            "$cleanNote\n${link.canonicalWatchUrl}"
        } else {
            link.canonicalWatchUrl
        }
    }
}

object YouTubeOEmbedCache {
    private val cache = ConcurrentHashMap<String, YouTubeTrackMetadata>()

    fun peek(videoId: String): YouTubeTrackMetadata? = cache[videoId]

    suspend fun fetch(link: ParsedYouTubeLink): YouTubeTrackMetadata {
        cache[link.videoId]?.let { return it }
        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val encodedUrl = URLEncoder.encode(
                    "https://www.youtube.com/watch?v=${link.videoId}",
                    "UTF-8"
                )
                val endpoint = URL("https://www.youtube.com/oembed?url=$encodedUrl&format=json")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4500
                    readTimeout = 4500
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "VYB-Android/1.0")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(body)
                        val title = json.optString("title").trim()
                        val author = json.optString("author_name").trim()
                        val thumb = json.optString("thumbnail_url").trim().ifBlank { link.thumbnailUrl }
                        if (title.isNotBlank()) {
                            YouTubeTrackMetadata(
                                videoId = link.videoId,
                                title = title,
                                authorName = author.ifBlank { link.sourceLabel },
                                thumbnailUrl = thumb
                            )
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
        val resolved = fetched ?: YouTubeTrackMetadata(
            videoId = link.videoId,
            title = if (link.isYouTubeMusic) "Canción en YouTube Music" else "Video de YouTube",
            authorName = link.sourceLabel,
            thumbnailUrl = link.thumbnailUrl
        )
        cache[link.videoId] = resolved
        return resolved
    }
}

enum class YouTubeInlinePlaybackState {
    LOADING,
    READY,
    PLAYING,
    BUFFERING,
    PAUSED,
    ENDED,
    ERROR
}

data class YouTubeEmbedError(
    val code: Int,
    val isEmbedRestricted: Boolean,
    val userMessage: String
)

internal fun buildYouTubeEmbedOrigin(packageName: String): String {
    val cleanPkg = packageName.trim().lowercase(Locale.US)
        .filter { it.isLetterOrDigit() || it == '.' || it == '-' }
        .trim('.')
        .ifBlank { "vyb.app" }
    return "https://$cleanPkg"
}

internal fun classifyYouTubeError(errorCode: Int): YouTubeEmbedError = when (errorCode) {
    101, 150 -> YouTubeEmbedError(
        code = errorCode,
        isEmbedRestricted = true,
        userMessage = "El autor restringió la reproducción embebida"
    )
    100 -> YouTubeEmbedError(
        code = errorCode,
        isEmbedRestricted = false,
        userMessage = "Video no disponible o privado"
    )
    153 -> YouTubeEmbedError(
        code = errorCode,
        isEmbedRestricted = true,
        userMessage = "YouTube bloqueó el reproductor embebido"
    )
    else -> YouTubeEmbedError(
        code = errorCode,
        isEmbedRestricted = false,
        userMessage = "No se pudo reproducir aquí"
    )
}

private val ALLOWED_YOUTUBE_EMBED_MAIN_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtube-nocookie.com",
    "www.youtube-nocookie.com"
)

internal fun isAllowedYouTubeMainFrameUrl(url: String?, embedOrigin: String): Boolean {
    val safeHttpsUrl = com.example.core.SecurityValidators.requireHttpsUrl(url) ?: return false
    val safeOrigin = com.example.core.SecurityValidators.requireHttpsUrl(embedOrigin) ?: return false
    return runCatching {
        val targetUri = java.net.URI(safeHttpsUrl)
        val originUri = java.net.URI(safeOrigin)
        val targetHost = targetUri.host?.lowercase(Locale.US) ?: return false
        val originHost = originUri.host?.lowercase(Locale.US) ?: return false
        val targetPath = targetUri.path.orEmpty()

        val matchesEmbedOrigin = targetHost == originHost &&
            targetUri.port == originUri.port &&
            (targetPath.isEmpty() || targetPath == "/")
        if (matchesEmbedOrigin) return true

        targetHost in ALLOWED_YOUTUBE_EMBED_MAIN_HOSTS &&
            targetUri.port == -1 &&
            targetPath.startsWith("/embed/", ignoreCase = true)
    }.getOrDefault(false)
}

internal fun isAllowedYouTubeSubframeUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    if (url.equals("about:blank", ignoreCase = true)) return true
    val safeHttpsUrl = com.example.core.SecurityValidators.requireHttpsUrl(url) ?: return false
    val host = runCatching { java.net.URI(safeHttpsUrl).host?.lowercase(Locale.US) }.getOrNull()
        ?: return false
    return host == "youtube.com" ||
        host.endsWith(".youtube.com") ||
        host == "youtube-nocookie.com" ||
        host.endsWith(".youtube-nocookie.com") ||
        host == "googlevideo.com" ||
        host.endsWith(".googlevideo.com") ||
        host == "ytimg.com" ||
        host.endsWith(".ytimg.com") ||
        host == "ggpht.com" ||
        host.endsWith(".ggpht.com") ||
        host == "gstatic.com" ||
        host.endsWith(".gstatic.com") ||
        host == "google.com" ||
        host.endsWith(".google.com")
}

internal fun buildYouTubeEmbedHtml(videoId: String, embedOrigin: String): String {
    val safeId = videoId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(11)
    val encodedOrigin = URLEncoder.encode(embedOrigin, "UTF-8")
    val iframeSrc =
        "https://www.youtube.com/embed/$safeId" +
            "?enablejsapi=1&autoplay=1&playsinline=1&rel=0&modestbranding=1&fs=1&iv_load_policy=3" +
            "&origin=$encodedOrigin&widget_referrer=$encodedOrigin"
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="referrer" content="strict-origin-when-cross-origin" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                html, body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    background-color: #000000;
                    overflow: hidden;
                }
                #player {
                    position: absolute;
                    top: 0;
                    left: 0;
                    width: 100%;
                    height: 100%;
                    border: 0;
                }
            </style>
        </head>
        <body>
            <iframe
                id="player"
                src="$iframeSrc"
                frameborder="0"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                referrerpolicy="strict-origin-when-cross-origin"
                allowfullscreen
                onload="try { if (window.VybPlayerBridge) window.VybPlayerBridge.onIframeLoaded(); } catch (e) {}">
            </iframe>
            <script src="https://www.youtube.com/iframe_api" async></script>
            <script>
                var player;
                function onYouTubeIframeAPIReady() {
                    try {
                        player = new YT.Player('player', {
                            events: {
                                onReady: function(event) {
                                    try { if (window.VybPlayerBridge) window.VybPlayerBridge.onPlayerReady(); } catch (e) {}
                                    try { event.target.playVideo(); } catch (e) {}
                                },
                                onStateChange: function(event) {
                                    try { if (window.VybPlayerBridge) window.VybPlayerBridge.onPlayerState(event.data); } catch (e) {}
                                },
                                onError: function(event) {
                                    try { if (window.VybPlayerBridge) window.VybPlayerBridge.onPlayerError(event.data); } catch (e) {}
                                }
                            }
                        });
                    } catch (e) {
                        try { if (window.VybPlayerBridge) window.VybPlayerBridge.onPlayerError(-1); } catch (err) {}
                    }
                }
            </script>
        </body>
        </html>
    """.trimIndent()
}

private class VybYouTubePlayerBridge(
    private val mainHandler: Handler,
    private val onIframeLoadedCallback: () -> Unit,
    private val onReadyCallback: () -> Unit,
    private val onStateCallback: (Int) -> Unit,
    private val onErrorCallback: (Int) -> Unit
) {
    @JavascriptInterface
    fun onIframeLoaded() {
        mainHandler.post { onIframeLoadedCallback() }
    }

    @JavascriptInterface
    fun onPlayerReady() {
        mainHandler.post { onReadyCallback() }
    }

    @JavascriptInterface
    fun onPlayerState(state: Int) {
        mainHandler.post { onStateCallback(state) }
    }

    @JavascriptInterface
    fun onPlayerError(errorCode: Int) {
        mainHandler.post { onErrorCallback(errorCode) }
    }
}

private fun openYouTubeExternally(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeEmbeddedWebPlayer(
    videoId: String,
    reloadKey: Int,
    onIframeLoaded: () -> Unit,
    onPlayerReady: () -> Unit,
    onPlayerStateChanged: (Int) -> Unit,
    onPlayerError: (Int) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val embedOrigin = remember(context.packageName) {
        buildYouTubeEmbedOrigin(context.packageName)
    }
    val html = remember(videoId, embedOrigin) {
        buildYouTubeEmbedHtml(videoId, embedOrigin)
    }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bridge = remember(videoId, reloadKey) {
        VybYouTubePlayerBridge(
            mainHandler = mainHandler,
            onIframeLoadedCallback = onIframeLoaded,
            onReadyCallback = onPlayerReady,
            onStateCallback = onPlayerStateChanged,
            onErrorCallback = onPlayerError
        )
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(AndroidColor.BLACK)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)

                val currentWebView = this
                runCatching {
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(currentWebView, false)
                    }
                }

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    allowFileAccess = false
                    allowContentAccess = false
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        safeBrowsingEnabled = true
                    }
                    // Remove Android WebView "; wv" token so YouTube serves the full mobile HTML5 player
                    userAgentString = userAgentString.replace("; wv", "")
                }

                addJavascriptInterface(bridge, "VybPlayerBridge")

                webChromeClient = object : WebChromeClient() {
                    override fun getDefaultVideoPoster(): Bitmap {
                        return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
                            eraseColor(AndroidColor.BLACK)
                        }
                    }

                    override fun onPermissionRequest(request: PermissionRequest?) {
                        val req = request ?: return
                        // Allow protected media ID (EME/DRM) for YouTube/VEVO streams; deny camera/mic.
                        val protectedMedia = req.resources.filter {
                            it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                        }.toTypedArray()
                        if (protectedMedia.isNotEmpty()) {
                            req.grant(protectedMedia)
                        } else {
                            req.deny()
                        }
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val req = request ?: return false
                        val targetUrl = req.url?.toString().orEmpty()
                        if (!req.isForMainFrame) {
                            return !isAllowedYouTubeSubframeUrl(targetUrl)
                        }
                        // Main-frame link tap (e.g. user tapped "Watch on YouTube") -> strict host/path check
                        val safeHttpsUrl = com.example.core.SecurityValidators.requireHttpsUrl(targetUrl)
                        if (safeHttpsUrl != null) {
                            if (isAllowedYouTubeMainFrameUrl(safeHttpsUrl, embedOrigin)) {
                                return false
                            }
                            onOpenExternalUrl(safeHttpsUrl)
                            return true
                        }
                        return true
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: android.webkit.WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onPlayerError(-2)
                        }
                    }
                }

                onResume()
                resumeTimers()
                tag = "${videoId}_$reloadKey"
                loadDataWithBaseURL(
                    "$embedOrigin/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { webView ->
            val expectedTag = "${videoId}_$reloadKey"
            if (webView.tag != expectedTag) {
                webView.tag = expectedTag
                webView.removeJavascriptInterface("VybPlayerBridge")
                webView.addJavascriptInterface(bridge, "VybPlayerBridge")
                webView.onResume()
                webView.loadDataWithBaseURL(
                    "$embedOrigin/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        onRelease = { webView ->
            runCatching {
                webView.removeJavascriptInterface("VybPlayerBridge")
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.onPause()
                webView.removeAllViews()
                webView.destroy()
            }
        },
        modifier = modifier
    )
}

/**
 * Interactive YouTube / YouTube Music card rendered directly inside a chat bubble.
 * Shows thumbnail + fetched title by default and expands into the official embedded
 * YouTube IFrame Player inline inside VYB when tapped, with real error detection
 * and one-tap fallback to YouTube for copyright/VEVO embed-restricted videos.
 */
@Composable
fun YouTubeInlineChatCard(
    link: ParsedYouTubeLink,
    isPlaying: Boolean,
    isMine: Boolean,
    onStartPlaying: () -> Unit,
    onStopPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    var metadata by remember(link.videoId) {
        mutableStateOf(YouTubeOEmbedCache.peek(link.videoId))
    }
    var playbackState by remember(link.videoId, isPlaying) {
        mutableStateOf(YouTubeInlinePlaybackState.LOADING)
    }
    var embedError by remember(link.videoId, isPlaying) {
        mutableStateOf<YouTubeEmbedError?>(null)
    }
    var iframeLoaded by remember(link.videoId, isPlaying) {
        mutableStateOf(false)
    }
    var showSlowLoadHint by remember(link.videoId, isPlaying) {
        mutableStateOf(false)
    }
    var reloadKey by remember(link.videoId) { mutableIntStateOf(0) }

    LaunchedEffect(link.videoId) {
        if (metadata == null) {
            metadata = YouTubeOEmbedCache.fetch(link)
        }
    }

    LaunchedEffect(isPlaying, reloadKey, playbackState) {
        if (isPlaying && playbackState == YouTubeInlinePlaybackState.LOADING) {
            showSlowLoadHint = false
            delay(7_500L)
            if (playbackState == YouTubeInlinePlaybackState.LOADING) {
                showSlowLoadHint = true
            }
        } else {
            showSlowLoadHint = false
        }
    }

    val titleText = metadata?.title
        ?: if (link.isYouTubeMusic) "Canción de YouTube Music" else "Video de YouTube"
    val authorText = metadata?.authorName ?: link.sourceLabel
    val thumbUrl = metadata?.thumbnailUrl ?: link.thumbnailUrl

    val statusSuffix = if (!isPlaying) {
        null
    } else {
        when (playbackState) {
            YouTubeInlinePlaybackState.LOADING,
            YouTubeInlinePlaybackState.BUFFERING -> "Cargando…"
            YouTubeInlinePlaybackState.READY,
            YouTubeInlinePlaybackState.PLAYING -> "Reproduciendo en VYB"
            YouTubeInlinePlaybackState.PAUSED -> "En pausa"
            YouTubeInlinePlaybackState.ENDED -> "Finalizado"
            YouTubeInlinePlaybackState.ERROR ->
                if (embedError?.isEmbedRestricted == true) "Restringido en embebido" else "Error de reproducción"
        }
    }

    val cardBg = if (isMine) {
        Color.Black.copy(alpha = 0.24f)
    } else if (vybColors.isDark) {
        Color(0xFF1A1A26)
    } else {
        Color(0xFFF6F7FB)
    }
    val cardBorder = if (isMine) {
        Color.White.copy(alpha = 0.22f)
    } else {
        vybColors.hairlineBorder
    }
    val primaryInk = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (isMine) Color.White.copy(alpha = 0.80f) else vybColors.secondaryText

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(min = 236.dp, max = 300.dp)
            .testTag("youtube_chat_card_${link.videoId}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Direct conditional switch (no AnimatedContent alpha layer) to prevent Samsung/HWUI black WebView surfaces.
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                ) {
                    val activeError = embedError
                    if (activeError != null) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = titleText,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.78f))
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = activeError.userMessage,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { openYouTubeExternally(context, link.canonicalWatchUrl) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("youtube_open_external_error_${link.videoId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Abrir en YouTube",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        embedError = null
                                        iframeLoaded = false
                                        playbackState = YouTubeInlinePlaybackState.LOADING
                                        reloadKey++
                                    },
                                    modifier = Modifier.testTag("youtube_retry_button_${link.videoId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Reintentar",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        YouTubeEmbeddedWebPlayer(
                            videoId = link.videoId,
                            reloadKey = reloadKey,
                            onIframeLoaded = {
                                iframeLoaded = true
                            },
                            onPlayerReady = {
                                embedError = null
                                if (playbackState == YouTubeInlinePlaybackState.LOADING) {
                                    playbackState = YouTubeInlinePlaybackState.READY
                                }
                            },
                            onPlayerStateChanged = { state ->
                                when (state) {
                                    1 -> {
                                        embedError = null
                                        playbackState = YouTubeInlinePlaybackState.PLAYING
                                    }
                                    2 -> playbackState = YouTubeInlinePlaybackState.PAUSED
                                    3 -> playbackState = YouTubeInlinePlaybackState.BUFFERING
                                    0 -> playbackState = YouTubeInlinePlaybackState.ENDED
                                    5 -> playbackState = YouTubeInlinePlaybackState.READY
                                }
                            },
                            onPlayerError = { code ->
                                embedError = classifyYouTubeError(code)
                                playbackState = YouTubeInlinePlaybackState.ERROR
                            },
                            onOpenExternalUrl = { url ->
                                openYouTubeExternally(context, url)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("youtube_webview_${link.videoId}")
                        )

                        // Show clean thumbnail + spinner until the iframe is ready so the user never stares at a black box
                        if (!iframeLoaded && playbackState == YouTubeInlinePlaybackState.LOADING) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        if (showSlowLoadHint) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.80f),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                                onClick = { openYouTubeExternally(context, link.canonicalWatchUrl) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                                    .testTag("youtube_slow_fallback_${link.videoId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "¿No carga? Abrir en YouTube",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color(0xFF0E0E14))
                        .clickable(onClick = onStartPlaying)
                        .testTag("youtube_play_trigger_${link.videoId}"),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = titleText,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.16f),
                                        Color.Black.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    // Source badge top-left
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = link.sourceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    // Center Play button (50dp touch target)
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(vybColors.accentBrush)
                            .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Reproducir en VYB",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (statusSuffix != null) "$authorText · $statusSuffix" else authorText,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isPlaying) {
                    IconButton(
                        onClick = { openYouTubeExternally(context, link.canonicalWatchUrl) },
                        modifier = Modifier.testTag("youtube_open_external_${link.videoId}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Abrir en YouTube",
                            tint = secondaryInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = if (isPlaying) onStopPlaying else onStartPlaying,
                    modifier = Modifier.testTag("youtube_toggle_button_${link.videoId}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPlaying) {
                                    Color.White.copy(alpha = if (isMine) 0.22f else 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isMine) 0.25f else 0.14f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Detener reproducción" else "Reproducir",
                            tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom sheet launched from "Compartir en VYB -> Música".
 * Supports sharing YouTube / YouTube Music tracks with instant preview (played inline in chat)
 * as well as picking a local audio file from the device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybMusicShareBottomSheet(
    onSendYouTubeLink: (messageText: String) -> Unit,
    onPickLocalAudioFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var linkInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    val parsedLink = remember(linkInput) { YouTubeLinkParser.extractFirst(linkInput) }
    var previewMetadata by remember(parsedLink?.videoId) {
        mutableStateOf(parsedLink?.videoId?.let { YouTubeOEmbedCache.peek(it) })
    }
    var isFetchingPreview by remember(parsedLink?.videoId) { mutableStateOf(false) }

    LaunchedEffect(parsedLink?.videoId) {
        val current = parsedLink
        if (current != null && previewMetadata == null) {
            isFetchingPreview = true
            previewMetadata = YouTubeOEmbedCache.fetch(current)
            isFetchingPreview = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = vybColors.sheetSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = vybColors.neonBorder) }
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(vybColors.accentBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Compartir música",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "YouTube, YouTube Music o audio local",
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar",
                            tint = vybColors.secondaryText
                        )
                    }
                }

                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    label = { Text("Enlace de YouTube o YouTube Music") },
                    placeholder = { Text("https://music.youtube.com/watch?v=...") },
                    singleLine = true,
                    isError = linkInput.isNotBlank() && parsedLink == null,
                    supportingText = {
                        if (linkInput.isNotBlank() && parsedLink == null) {
                            Text("Pega un enlace válido de YouTube o YouTube Music.")
                        } else {
                            Text("Se reproducirá dentro del chat sin salir de VYB.")
                        }
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                if (!pasted.isNullOrBlank()) {
                                    linkInput = pasted.trim()
                                }
                            },
                            modifier = Modifier.testTag("music_paste_clipboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "Pegar enlace",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = vybColors.hairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_youtube_link_input")
                )

                AnimatedVisibility(visible = parsedLink != null) {
                    parsedLink?.let { validLink ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = vybColors.tileSurface,
                            border = BorderStroke(1.dp, vybColors.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_youtube_preview_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 88.dp, height = 56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = previewMetadata?.thumbnailUrl ?: validLink.thumbnailUrl,
                                        contentDescription = previewMetadata?.title ?: validLink.sourceLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(vybColors.accentBrush),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (isFetchingPreview) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Cargando información...",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = vybColors.secondaryText
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = previewMetadata?.title ?: validLink.sourceLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${previewMetadata?.authorName ?: validLink.sourceLabel} · Listo para reproducir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vybColors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (parsedLink != null) {
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { if (it.length <= 160) noteInput = it },
                        label = { Text("Comentario opcional") },
                        placeholder = { Text("Escucha esta canción...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_youtube_note_input")
                    )
                }

                val sendEnabled = parsedLink != null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (sendEnabled) {
                                vybColors.horizontalAccentBrush
                            } else {
                                Brush.horizontalGradient(
                                    listOf(
                                        vybColors.nestedSurface,
                                        vybColors.nestedSurface
                                    )
                                )
                            }
                        )
                        .clickable(enabled = sendEnabled) {
                            parsedLink?.let { valid ->
                                onSendYouTubeLink(YouTubeLinkParser.buildShareMessage(valid, noteInput))
                            }
                        }
                        .testTag("music_send_youtube_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            tint = if (sendEnabled) Color.White else vybColors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Enviar al chat",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (sendEnabled) Color.White else vybColors.secondaryText
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = vybColors.hairlineBorder
                )

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onPickLocalAudioFile()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("music_pick_local_audio_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AudioFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Subir archivo de audio local",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
