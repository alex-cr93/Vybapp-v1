package com.example.ui.components

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.imageLoader
import coil.request.ImageRequest
import com.example.core.CustomStickerRecord
import com.example.core.GiphyGifItem
import com.example.core.GiphyLoadResult
import com.example.core.GiphyRepository
import com.example.core.StickerCreatorEngine
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

enum class VybMultimediaTab {
    EMOJIS,
    GIFS,
    STICKERS
}

/**
 * Returns VYB's shared singleton Coil [ImageLoader] (configured in [com.example.VybApplication]
 * with shared RAM/disk caches and animated GIF & WebP decoding), falling back cleanly in
 * isolated test environments whose Application does not implement [ImageLoaderFactory].
 */
@Composable
fun rememberVybAnimatedImageLoader(context: Context = LocalContext.current): ImageLoader {
    val appContext = context.applicationContext
    if (appContext is ImageLoaderFactory) {
        return appContext.imageLoader
    }
    return remember(appContext) {
        ImageLoader.Builder(appContext)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(false)
            .build()
    }
}

/**
 * Deletes the last complete Unicode extended grapheme cluster (including ZWJ sequences,
 * skin-tone modifiers, variation selectors, keycap sequences, tag sequences, combining marks,
 * CRLF pairs, and regional indicator flags) deterministically across all JDK & Android versions.
 */
internal fun deleteLastGraphemeCluster(text: String): String {
    if (text.isEmpty()) return text
    var index = text.length

    // 1. Handle CRLF (\r\n) as a single grapheme cluster
    if (index >= 2 && text[index - 1] == '\n' && text[index - 2] == '\r') {
        return text.substring(0, index - 2)
    }

    val lastCp = Character.codePointBefore(text, index)

    // 2. Handle Regional Indicator flag pairs (e.g., 🇨🇷, 🇺🇸🇨🇷)
    if (isRegionalIndicator(lastCp)) {
        var riStart = index
        var riCount = 0
        while (riStart > 0) {
            val cp = Character.codePointBefore(text, riStart)
            if (isRegionalIndicator(cp)) {
                riStart -= Character.charCount(cp)
                riCount++
            } else {
                break
            }
        }
        val toRemove = if (riCount >= 2 && riCount % 2 == 0) 2 else 1
        var cut = index
        repeat(toRemove) {
            val cp = Character.codePointBefore(text, cut)
            cut -= Character.charCount(cp)
        }
        return text.substring(0, cut)
    }

    // 3. Handle Emoji Tag Sequences (e.g., subdivision flags ending in U+E007F)
    if (lastCp == 0xE007F) {
        index -= Character.charCount(lastCp)
        while (index > 0) {
            val cp = Character.codePointBefore(text, index)
            if (cp in 0xE0020..0xE007E) {
                index -= Character.charCount(cp)
            } else {
                break
            }
        }
        if (index > 0) {
            val baseCp = Character.codePointBefore(text, index)
            index -= Character.charCount(baseCp)
        }
        return text.substring(0, index)
    }

    // 4. Consume trailing extenders/modifiers, base code point, and any preceding ZWJ chain
    while (index > 0) {
        while (index > 0) {
            val cp = Character.codePointBefore(text, index)
            if (isGraphemeExtender(cp)) {
                index -= Character.charCount(cp)
            } else {
                break
            }
        }
        if (index > 0) {
            val baseCp = Character.codePointBefore(text, index)
            index -= Character.charCount(baseCp)
        }
        // If preceded by Zero Width Joiner (U+200D), consume ZWJ and continue walking back
        if (index > 0 && Character.codePointBefore(text, index) == 0x200D) {
            index -= 1 // U+200D is 1 UTF-16 char
        } else {
            break
        }
    }

    return text.substring(0, index.coerceAtLeast(0))
}

private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF

private fun isGraphemeExtender(cp: Int): Boolean {
    if (cp == 0xFE0E || cp == 0xFE0F || cp == 0x20E3) return true
    if (cp in 0x1F3FB..0x1F3FF) return true // Fitzpatrick skin tone modifiers
    return when (Character.getType(cp)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }
}

/**
 * Unified VYB dark minimalist multimedia selector anchored beneath the chat input capsule.
 * - Top: Rounded search bar with dynamic Spanish placeholder ("Buscar emojis...", "Buscar GIFs...", "Buscar stickers...")
 *        plus minimalist pill tab switcher (Emojis | GIFs | Stickers).
 * - Middle:
 *   - Emojis: 100% Spanish native Compose picker with "Uso de emojis recientes" ALWAYS visible at top
 *     (completely clean empty area beneath it when unused; populates and pushes/scrolls categories naturally when used).
 *   - GIFs: Real GIPHY API trending & live search with looping animated previews.
 *   - Stickers: "+ Crear sticker" studio trigger + searchable user stickers (images & sound videos).
 * - Bottom: Ergonomic utility bar with Keyboard toggle (left) and Backspace (right).
 */
@Composable
fun ChatUnicodeEmojiPanel(
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onSwitchToKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    activeTab: VybMultimediaTab = VybMultimediaTab.EMOJIS,
    onSelectTab: ((VybMultimediaTab) -> Unit)? = null,
    recentEmojis: List<String> = emptyList(),
    customStickers: List<CustomStickerRecord> = emptyList(),
    onGifSelected: (GiphyGifItem) -> Unit = {},
    onStickerSelected: (CustomStickerRecord) -> Unit = {},
    onRequestCreateSticker: () -> Unit = {},
    onDeleteCustomSticker: (CustomStickerRecord) -> Unit = {},
    giphyRepository: GiphyRepository = remember { GiphyRepository() }
) {
    val vybColors = LocalVybColors.current
    val latestOnEmojiSelected = rememberUpdatedState(onEmojiSelected)
    var internalTab by remember { mutableStateOf(activeTab) }
    val currentTab = if (onSelectTab != null) activeTab else internalTab
    val selectTab: (VybMultimediaTab) -> Unit = { tab ->
        if (onSelectTab != null) onSelectTab(tab) else internalTab = tab
    }

    var searchQuery by remember { mutableStateOf("") }
    LaunchedEffect(currentTab) {
        searchQuery = ""
    }

    val emojiSearchResults = remember(searchQuery, currentTab) {
        if (currentTab == VybMultimediaTab.EMOJIS && searchQuery.isNotBlank()) {
            EmojiSearchCatalog.search(searchQuery)
        } else {
            emptyList()
        }
    }

    val filteredStickers = remember(searchQuery, customStickers) {
        val q = normalizeEmojiSearchQuery(searchQuery)
        if (q.isEmpty()) customStickers
        else customStickers.filter { rec ->
            normalizeEmojiSearchQuery(rec.label).contains(q)
        }
    }

    // GIPHY live loading state
    var gifReloadToken by remember { mutableIntStateOf(0) }
    var isLoadingGifs by remember { mutableStateOf(false) }
    var giphyResult by remember { mutableStateOf<GiphyLoadResult?>(null) }

    LaunchedEffect(currentTab, searchQuery, gifReloadToken) {
        if (currentTab != VybMultimediaTab.GIFS) return@LaunchedEffect
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            delay(280L)
        }
        isLoadingGifs = true
        giphyResult = if (trimmed.isEmpty()) {
            giphyRepository.fetchTrending(limit = 24)
        } else {
            giphyRepository.searchGifs(trimmed, limit = 24)
        }
        isLoadingGifs = false
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    // Standard ~310dp total keyboard-like height when browsing; compact above native IME when searching
    val contentHeight = if (isImeVisible) 118.dp else 212.dp

    val panelSurfaceColor = if (vybColors.isDark) Color(0xFF0A0B10) else MaterialTheme.colorScheme.surfaceContainerLow
    val searchFieldBgColor = if (vybColors.isDark) Color(0xFF151822) else MaterialTheme.colorScheme.surface
    val searchFieldBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (vybColors.isDark) 0.48f else 0.72f
    )
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (vybColors.isDark) 0.28f else 0.56f
    )

    val dynamicPlaceholder = when (currentTab) {
        VybMultimediaTab.EMOJIS -> "Buscar emojis..."
        VybMultimediaTab.GIFS -> "Buscar GIFs..."
        VybMultimediaTab.STICKERS -> "Buscar stickers..."
    }
    val searchContentDesc = when (currentTab) {
        VybMultimediaTab.EMOJIS -> "Buscar emojis por palabra clave"
        VybMultimediaTab.GIFS -> "Buscar GIFs en línea"
        VybMultimediaTab.STICKERS -> "Buscar tus stickers por nombre"
    }

    Surface(
        color = panelSurfaceColor,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_unicode_emoji_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
        ) {
            HorizontalDivider(thickness = 0.75.dp, color = dividerColor)

            // Top: Sleek rounded search bar with dynamic placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = searchFieldBgColor,
                    tonalElevation = 0.dp,
                    border = BorderStroke(0.85.dp, searchFieldBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {}
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = vybColors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = dynamicPlaceholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = vybColors.secondaryText.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    contentDescription = searchContentDesc
                                }
                                .testTag("emoji_panel_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("emoji_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = vybColors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                }
            }

            // Minimalist Tab Strip: Emojis | GIFs | Stickers
            MultimediaTabSelectorBar(
                activeTab = currentTab,
                onSelectTab = selectTab,
                isDark = vybColors.isDark
            )

            // Main content body with smooth tab transitions
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(contentHeight)
                    .background(panelSurfaceColor)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(140)) togetherWith fadeOut(animationSpec = tween(110))
                    },
                    label = "multimedia_panel_tab_transition"
                ) { tab ->
                    when (tab) {
                        VybMultimediaTab.EMOJIS -> {
                            SpanishEmojiBrowserContent(
                                searchQuery = searchQuery,
                                searchResults = emojiSearchResults,
                                recentEmojis = recentEmojis,
                                onEmojiSelected = { latestOnEmojiSelected.value(it) },
                                onResetSearch = { searchQuery = "" },
                                showCategoryJumpBar = !isImeVisible,
                                isDark = vybColors.isDark,
                                secondaryTextColor = vybColors.secondaryText
                            )
                        }

                        VybMultimediaTab.GIFS -> {
                            GiphyBrowserContent(
                                isLoading = isLoadingGifs,
                                result = giphyResult,
                                searchQuery = searchQuery,
                                onGifSelected = onGifSelected,
                                onRetry = { gifReloadToken++ },
                                isDark = vybColors.isDark,
                                secondaryTextColor = vybColors.secondaryText
                            )
                        }

                        VybMultimediaTab.STICKERS -> {
                            StickersBrowserContent(
                                stickers = filteredStickers,
                                totalStickerCount = customStickers.size,
                                searchQuery = searchQuery,
                                onStickerSelected = onStickerSelected,
                                onRequestCreateSticker = onRequestCreateSticker,
                                onDeleteCustomSticker = onDeleteCustomSticker,
                                isDark = vybColors.isDark,
                                secondaryTextColor = vybColors.secondaryText
                            )
                        }
                    }
                }
            }

            if (!isImeVisible) {
                HorizontalDivider(thickness = 0.65.dp, color = dividerColor)

                // Bottom utility bar (Keyboard icon left, Backspace right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 6.dp)
                        .testTag("emoji_panel_bottom_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onSwitchToKeyboard,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("emoji_panel_keyboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Keyboard,
                            contentDescription = "Volver al teclado",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    when {
                        currentTab == VybMultimediaTab.EMOJIS && searchQuery.isNotBlank() && emojiSearchResults.isNotEmpty() -> {
                            Text(
                                text = if (emojiSearchResults.size == 1) "1 emoji" else "${emojiSearchResults.size} emojis",
                                style = MaterialTheme.typography.labelMedium,
                                color = vybColors.secondaryText
                            )
                        }
                        currentTab == VybMultimediaTab.GIFS -> {
                            Text(
                                text = "Powered by GIPHY",
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText.copy(alpha = 0.72f)
                            )
                        }
                        currentTab == VybMultimediaTab.STICKERS -> {
                            Text(
                                text = if (customStickers.isEmpty()) "Stickers VYB" else "${customStickers.size} stickers",
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText.copy(alpha = 0.78f)
                            )
                        }
                        else -> {
                            Spacer(Modifier.width(1.dp))
                        }
                    }

                    IconButton(
                        onClick = onBackspace,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("emoji_panel_backspace_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Borrar último carácter o emoji",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultimediaTabSelectorBar(
    activeTab: VybMultimediaTab,
    onSelectTab: (VybMultimediaTab) -> Unit,
    isDark: Boolean
) {
    val containerColor = if (isDark) Color(0xFF141722) else MaterialTheme.colorScheme.surfaceContainerHigh
    val activePillColor = MaterialTheme.colorScheme.primary
    val inactiveContent = if (isDark) Color(0xFF9CA3AF) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("multimedia_tab_selector"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = containerColor,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            ) {}
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val tabs = listOf(
                    Triple(VybMultimediaTab.EMOJIS, "Emojis", Icons.Filled.Mood),
                    Triple(VybMultimediaTab.GIFS, "GIFs", Icons.Filled.GifBox),
                    Triple(VybMultimediaTab.STICKERS, "Stickers", VybStickerIcon)
                )
                tabs.forEach { (tab, label, icon) ->
                    val selected = activeTab == tab
                    val tag = when (tab) {
                        VybMultimediaTab.EMOJIS -> "multimedia_tab_emojis"
                        VybMultimediaTab.GIFS -> "multimedia_tab_gifs"
                        VybMultimediaTab.STICKERS -> "multimedia_tab_stickers"
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onSelectTab(tab) }
                            .semantics { contentDescription = "Pestaña $label" }
                            .testTag(tag)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) activePillColor else Color.Transparent,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else inactiveContent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else inactiveContent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpanishEmojiBrowserContent(
    searchQuery: String,
    searchResults: List<String>,
    recentEmojis: List<String>,
    onEmojiSelected: (String) -> Unit,
    onResetSearch: () -> Unit,
    showCategoryJumpBar: Boolean,
    isDark: Boolean,
    secondaryTextColor: Color
) {
    if (searchQuery.isNotBlank()) {
        if (searchResults.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .testTag("emoji_search_empty_state"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Sin resultados para \"${searchQuery.trim()}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onResetSearch,
                    modifier = Modifier.testTag("emoji_search_empty_reset_button")
                ) {
                    Text(
                        text = "Ver todos los emojis",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("emoji_search_results_grid")
            ) {
                items(
                    items = searchResults,
                    key = { it }
                ) { emoji ->
                    EmojiGridCell(
                        emoji = emoji,
                        testTag = "emoji_search_item_$emoji",
                        onClick = { onEmojiSelected(emoji) }
                    )
                }
            }
        }
        return
    }

    val categories = remember { EmojiSearchCatalog.categories }
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()

    // Compute exact grid item index for each category header so quick-jump chips scroll cleanly
    val categoryScrollIndices = remember(recentEmojis.size, categories) {
        val map = IntArray(categories.size)
        // Index 0 = "Uso de emojis recientes" header; followed by recentEmojis.size items
        var cursor = 1 + recentEmojis.size
        categories.forEachIndexed { idx, section ->
            map[idx] = cursor
            cursor += 1 + section.emojis.size
        }
        map
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Unified scrollable grid: "Uso de emojis recientes" at top -> recents (when used) -> Spanish categories
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 48.dp),
            state = gridState,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat_emoji_picker_view")
        ) {
            // Always visible header — ZERO placeholder/empty text beneath it when unused!
            item(
                key = "header_recents",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                Text(
                    text = "Uso de emojis recientes",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryTextColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 6.dp,
                            end = 6.dp,
                            top = 4.dp,
                            bottom = if (recentEmojis.isEmpty()) 2.dp else 4.dp
                        )
                        .testTag("emoji_recents_header")
                )
            }

            if (recentEmojis.isNotEmpty()) {
                items(
                    items = recentEmojis,
                    key = { emoji -> "recent_$emoji" }
                ) { emoji ->
                    EmojiGridCell(
                        emoji = emoji,
                        testTag = "emoji_recent_item_$emoji",
                        onClick = { onEmojiSelected(emoji) }
                    )
                }
            }

            categories.forEach { section ->
                item(
                    key = "header_${section.id}",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Text(
                        text = section.titleEs,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryTextColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 4.dp)
                            .testTag("emoji_category_header_${section.id}")
                    )
                }
                items(
                    items = section.emojis,
                    key = { emoji -> "${section.id}_$emoji" }
                ) { emoji ->
                    EmojiGridCell(
                        emoji = emoji,
                        testTag = "emoji_item_$emoji",
                        onClick = { onEmojiSelected(emoji) }
                    )
                }
            }
        }

        // Compact category quick-jump strip with 48dp accessible touch height
        if (showCategoryJumpBar) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(if (isDark) Color(0xFF0E1018) else MaterialTheme.colorScheme.surfaceContainer)
                    .testTag("emoji_category_jump_bar")
            ) {
                item(key = "jump_recents") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                coroutineScope.launch { gridState.animateScrollToItem(0) }
                            }
                            .semantics { contentDescription = "Ir a uso de emojis recientes" }
                    ) {
                        Text(text = "🕒", fontSize = 17.sp)
                    }
                }
                itemsIndexed(categories, key = { _, s -> "jump_${s.id}" }) { idx, section ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                coroutineScope.launch {
                                    gridState.animateScrollToItem(categoryScrollIndices[idx])
                                }
                            }
                            .semantics { contentDescription = "Ir a ${section.titleEs}" }
                    ) {
                        Text(text = section.iconEmoji, fontSize = 17.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiGridCell(
    emoji: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "Insertar emoji $emoji"
            }
            .testTag(testTag)
    ) {
        Text(
            text = emoji,
            fontSize = 25.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GiphyBrowserContent(
    isLoading: Boolean,
    result: GiphyLoadResult?,
    searchQuery: String,
    onGifSelected: (GiphyGifItem) -> Unit,
    onRetry: () -> Unit,
    isDark: Boolean,
    secondaryTextColor: Color
) {
    val context = LocalContext.current
    val animatedLoader = rememberVybAnimatedImageLoader(context)

    when {
        isLoading && result == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("gif_panel_loading"),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp
                )
            }
        }

        result is GiphyLoadResult.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .testTag("gif_panel_error"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = result.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("gif_panel_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Reintentar")
                }
            }
        }

        result is GiphyLoadResult.Success && result.items.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .testTag("gif_panel_empty"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) {
                        "No hay GIFs disponibles ahora"
                    } else {
                        "Sin GIFs para \"${searchQuery.trim()}\""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )
            }
        }

        result is GiphyLoadResult.Success -> {
            val tileBg = if (isDark) Color(0xFF151924) else MaterialTheme.colorScheme.surfaceContainerHigh
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("gif_results_grid")
            ) {
                items(
                    items = result.items,
                    key = { it.id }
                ) { gif ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.15f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tileBg)
                            .clickable { onGifSelected(gif) }
                            .semantics {
                                contentDescription = if (gif.title.isNotBlank()) {
                                    "Enviar GIF ${gif.title}"
                                } else {
                                    "Enviar GIF"
                                }
                            }
                            .testTag("gif_item_${gif.id}")
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(gif.previewUrl)
                                .build(),
                            imageLoader = animatedLoader,
                            contentDescription = gif.title.ifBlank { "GIF" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        else -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StickersBrowserContent(
    stickers: List<CustomStickerRecord>,
    totalStickerCount: Int,
    searchQuery: String,
    onStickerSelected: (CustomStickerRecord) -> Unit,
    onRequestCreateSticker: () -> Unit,
    onDeleteCustomSticker: (CustomStickerRecord) -> Unit,
    isDark: Boolean,
    secondaryTextColor: Color
) {
    val context = LocalContext.current
    val animatedLoader = rememberVybAnimatedImageLoader(context)
    var stickerIdPendingDelete by remember { mutableStateOf<String?>(null) }

    val tileBg = if (isDark) Color(0xFF141824) else MaterialTheme.colorScheme.surfaceContainerHigh
    val createAccentBg = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.12f)
    val createAccentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("stickers_results_grid")
    ) {
        // First card: "+ Crear"
        item(key = "create_sticker_tile") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = createAccentBg,
                border = BorderStroke(1.dp, createAccentBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onRequestCreateSticker)
                    .semantics { contentDescription = "Crear sticker" }
                    .testTag("sticker_create_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Crear",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
            }
        }

        if (stickers.isEmpty()) {
            item(
                key = "stickers_empty_hint",
                span = { GridItemSpan(3) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (totalStickerCount == 0) {
                            "Crea stickers personalizados"
                        } else {
                            "Sin stickers para \"${searchQuery.trim()}\""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (totalStickerCount == 0) {
                            "Toca \"Crear\" para hacer uno con o sin sonido, o envía stickers desde Gboard y Samsung."
                        } else {
                            "Prueba con otra etiqueta o crea un nuevo sticker."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor
                    )
                }
            }
        } else {
            items(
                items = stickers,
                key = { it.id }
            ) { sticker ->
                val resolvedPreviewFile by produceState<File?>(
                    initialValue = sticker.previewPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L },
                    key1 = sticker.id,
                    key2 = sticker.previewPath,
                    key3 = sticker.filePath
                ) {
                    val existing = sticker.previewPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                    value = when {
                        existing != null -> existing
                        sticker.isVideo -> StickerCreatorEngine.ensureLocalVideoPreviewFile(File(sticker.filePath))
                        else -> File(sticker.filePath).takeIf { it.exists() && it.length() > 0L }
                    }
                }
                val customLabel = remember(sticker.label) {
                    StickerCreatorEngine.displayLabelOrNull(sticker.label)
                }
                val isDeletingThis = stickerIdPendingDelete == sticker.id

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tileBg)
                        .combinedClickable(
                            onClick = {
                                if (isDeletingThis) {
                                    stickerIdPendingDelete = null
                                } else {
                                    onStickerSelected(sticker)
                                }
                            },
                            onLongClick = {
                                stickerIdPendingDelete = if (isDeletingThis) null else sticker.id
                            }
                        )
                        .semantics {
                            contentDescription = if (customLabel != null) {
                                "Enviar sticker $customLabel"
                            } else {
                                "Enviar sticker"
                            }
                        }
                        .testTag("sticker_item_${sticker.id}")
                ) {
                    if (resolvedPreviewFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(resolvedPreviewFile)
                                .build(),
                            imageLoader = animatedLoader,
                            contentDescription = customLabel ?: "Sticker",
                            contentScale = if (sticker.isVideo) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (sticker.isVideo) 0.dp else 4.dp)
                        )
                    }

                    // Sound badge only when sticker has audio
                    if (sticker.hasSound) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Sticker con sonido",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    // Show custom label scrim ONLY if user explicitly typed a name
                    if (customLabel != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.56f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("sticker_item_label_${sticker.id}")
                        ) {
                            Text(
                                text = customLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Long-press delete confirmation overlay
                    if (isDeletingThis) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.72f))
                                .clickable {
                                    stickerIdPendingDelete = null
                                    onDeleteCustomSticker(sticker)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Eliminar sticker",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Eliminar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
