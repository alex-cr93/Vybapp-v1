package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.BitmapMemoryCache
import com.example.core.CallLogMessageCodec
import com.example.core.formatVoiceDuration
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.ui.theme.LocalVybColors
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale

private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val URL_EXTRACT_REGEX = Regex("(https?://[^\\s<>\"'\\)\\]]+)", RegexOption.IGNORE_CASE)

internal fun normalizeSearchFold(input: String): String {
    if (input.isEmpty()) return ""
    val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(decomposed, "").lowercase(Locale.ROOT)
}

/**
 * Returns matching message indices in [messages] ordered from newest to oldest,
 * using case- and accent-insensitive matching across visible message fields.
 */
fun findInChatSearchMatchIndices(
    messages: List<ChatMessage>,
    rawQuery: String
): List<Int> {
    val needle = normalizeSearchFold(rawQuery.trim())
    if (needle.isEmpty()) return emptyList()
    val matches = mutableListOf<Int>()
    for (index in messages.lastIndex downTo 0) {
        val msg = messages[index]
        if (msg.deletedForEveryone == true) continue
        if (msg.unlockConfig?.isActiveLocked() == true) continue
        if (msg.messageType == "text" && CallLogMessageCodec.parse(msg.text) != null) continue
        val searchable = buildString {
            append(msg.text)
            if (!msg.documentName.isNullOrBlank()) append(' ').append(msg.documentName)
            if (!msg.locationLabel.isNullOrBlank()) append(' ').append(msg.locationLabel)
            if (!msg.pollQuestion.isNullOrBlank()) append(' ').append(msg.pollQuestion)
            if (!msg.sharedContactName.isNullOrBlank()) append(' ').append(msg.sharedContactName)
        }
        if (normalizeSearchFold(searchable).contains(needle)) {
            matches.add(index)
        }
    }
    return matches
}

fun buildHighlightedSearchAnnotatedString(
    text: String,
    query: String,
    highlightBackground: Color,
    highlightTextColor: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val foldedQuery = normalizeSearchFold(cleanQuery)
    if (foldedQuery.isEmpty()) return AnnotatedString(text)

    // Map each folded character index back to its original character offset in `text`.
    val foldedBuilder = StringBuilder(text.length)
    val origIndexForFoldedChar = IntArray(text.length * 2)
    var foldedLen = 0
    for (origIdx in text.indices) {
        val piece = normalizeSearchFold(text[origIdx].toString())
        for (c in piece) {
            if (foldedLen < origIndexForFoldedChar.size) {
                origIndexForFoldedChar[foldedLen] = origIdx
            }
            foldedBuilder.append(c)
            foldedLen++
        }
    }
    val foldedText = foldedBuilder.toString()
    if (!foldedText.contains(foldedQuery)) return AnnotatedString(text)

    return buildAnnotatedString {
        append(text)
        var searchStart = 0
        while (searchStart <= foldedText.length - foldedQuery.length) {
            val found = foldedText.indexOf(foldedQuery, startIndex = searchStart)
            if (found < 0) break
            val startOrig = origIndexForFoldedChar[found]
            val endFoldedLast = (found + foldedQuery.length - 1).coerceAtMost(foldedLen - 1)
            val endOrigExclusive = (origIndexForFoldedChar[endFoldedLast] + 1).coerceAtMost(text.length)
            if (startOrig < endOrigExclusive) {
                addStyle(
                    style = SpanStyle(
                        background = highlightBackground,
                        color = highlightTextColor,
                        fontWeight = FontWeight.Bold
                    ),
                    start = startOrig,
                    end = endOrigExclusive
                )
            }
            searchStart = found + foldedQuery.length
        }
    }
}

data class SharedChatLinkItem(
    val messageId: String,
    val url: String,
    val hostLabel: String,
    val senderName: String,
    val dateLabel: String
)

fun extractSharedLinksFromMessages(messages: List<ChatMessage>): List<SharedChatLinkItem> {
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    val results = mutableListOf<SharedChatLinkItem>()
    val seenKeys = mutableSetOf<String>()
    for (index in messages.lastIndex downTo 0) {
        val msg = messages[index]
        if (msg.deletedForEveryone == true) continue
        if (msg.unlockConfig?.isActiveLocked() == true) continue
        if (msg.messageType == "text" && CallLogMessageCodec.parse(msg.text) != null) continue
        val matches = URL_EXTRACT_REGEX.findAll(msg.text)
        for (match in matches) {
            val rawUrl = match.value.trimEnd('.', ',', ';', '!', '?')
            val dedupKey = "${msg.id}|$rawUrl"
            if (!seenKeys.add(dedupKey)) continue
            val host = runCatching { Uri.parse(rawUrl).host }.getOrNull()
                ?.removePrefix("www.")
                ?.takeIf { it.isNotBlank() }
                ?: rawUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
            val dateLabel = msg.createdAt?.toDate()?.let { fmt.format(it) } ?: ""
            results.add(
                SharedChatLinkItem(
                    messageId = msg.id,
                    url = rawUrl,
                    hostLabel = host,
                    senderName = msg.senderName.ifBlank { "Usuario VYB" },
                    dateLabel = dateLabel
                )
            )
        }
    }
    return results
}

@Composable
fun ChatInChatSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    matchCount: Int,
    currentMatchPosition: Int,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        color = vybColors.glassSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_in_chat_search_bar")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 6.dp, end = 8.dp)
                        .size(20.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("chat_in_chat_search_input")
                    )
                }

                if (query.isNotBlank()) {
                    val counterLabel = if (matchCount > 0) {
                        "${currentMatchPosition + 1}/$matchCount"
                    } else {
                        "0/0"
                    }
                    Text(
                        text = counterLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (matchCount > 0) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .testTag("chat_search_match_counter")
                    )
                    IconButton(
                        onClick = onPrevMatch,
                        enabled = matchCount > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_search_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.chat_search_prev_cd),
                            tint = if (matchCount > 0) MaterialTheme.colorScheme.onSurface else vybColors.secondaryText
                        )
                    }
                    IconButton(
                        onClick = onNextMatch,
                        enabled = matchCount > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_search_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.chat_search_next_cd),
                            tint = if (matchCount > 0) MaterialTheme.colorScheme.onSurface else vybColors.secondaryText
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_search_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.chat_search_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun LiveTypingIndicatorRow(
    label: String,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val animationsActive = LocalVybAnimationsActive.current
    val dot0: Float
    val dot1: Float
    val dot2: Float
    if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "typing_dots_transition")
        dot0 = transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, delayMillis = 0, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "typing_dot_0"
        ).value
        dot1 = transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, delayMillis = 150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "typing_dot_1"
        ).value
        dot2 = transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, delayMillis = 300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "typing_dot_2"
        ).value
    } else {
        dot0 = 0.72f
        dot1 = 0.88f
        dot2 = 0.72f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
            tonalElevation = 2.dp,
            modifier = Modifier.testTag("chat_live_typing_bubble")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isRecording) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer {
                                alpha = dot0
                                scaleX = 0.9f + (0.18f * dot0)
                                scaleY = 0.9f + (0.18f * dot0)
                            }
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(dot0, dot1, dot2).forEach { pulse ->
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .graphicsLayer {
                                        alpha = pulse
                                        translationY = -(pulse - 0.35f) * 4f
                                    }
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardMessageSheet(
    sourceMessage: ChatMessage,
    chats: List<Chat>,
    currentUserId: String,
    isForwarding: Boolean,
    onConfirmForward: (List<Chat>) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var selectedChatIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val filteredChats = remember(chats, search, currentUserId) {
        val needle = normalizeSearchFold(search.trim())
        chats.filter { chat ->
            if (needle.isEmpty()) true
            else {
                val label = resolveChatDisplayTitle(chat, currentUserId)
                normalizeSearchFold(label).contains(needle)
            }
        }
    }

    val previewText = remember(sourceMessage) {
        when (sourceMessage.messageType) {
            "media" -> when (sourceMessage.mediaType) {
                "video" -> sourceMessage.text.ifBlank { "Video adjunto" }
                "audio" -> "Nota de voz"
                else -> sourceMessage.text.ifBlank { "Foto adjunta" }
            }
            "document" -> sourceMessage.documentName ?: "Documento"
            "location" -> sourceMessage.locationLabel ?: "Ubicación compartida"
            "contact" -> "Contacto: ${sourceMessage.sharedContactName ?: "Usuario VYB"}"
            "poll" -> "Encuesta: ${sourceMessage.pollQuestion ?: ""}"
            else -> sourceMessage.text
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isForwarding) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("forward_message_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Forward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.chat_forward_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(stringResource(R.string.chat_forward_search_placeholder)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("forward_search_input")
            )

            if (filteredChats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron chats disponibles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = vybColors.secondaryText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredChats, key = { it.id }) { targetChat ->
                        val displayTitle = resolveChatDisplayTitle(targetChat, currentUserId)
                        val peerUid = targetChat.participantUids.firstOrNull { it != currentUserId }
                        val avatarUrl = if (targetChat.chatType == "direct" && peerUid != null) {
                            targetChat.participantAvatars[peerUid]
                        } else {
                            null
                        }
                        val isSelected = targetChat.id in selectedChatIds

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isForwarding) {
                                    selectedChatIds = if (isSelected) {
                                        selectedChatIds - targetChat.id
                                    } else {
                                        selectedChatIds + targetChat.id
                                    }
                                }
                                .testTag("forward_chat_row_${targetChat.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                VybAvatar(
                                    avatarUrl = avatarUrl,
                                    displayName = displayTitle,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (targetChat.chatType == "group") {
                                            "Grupo · ${targetChat.participantUids.size} participantes"
                                        } else {
                                            "Chat directo"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vybColors.secondaryText
                                    )
                                }
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Seleccionado" else "No seleccionado",
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else vybColors.secondaryText
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = chats.filter { it.id in selectedChatIds }
                    if (chosen.isNotEmpty()) onConfirmForward(chosen)
                },
                enabled = selectedChatIds.isNotEmpty() && !isForwarding,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("forward_confirm_button")
            ) {
                if (isForwarding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Reenviando...")
                } else {
                    Text(
                        text = if (selectedChatIds.isEmpty()) {
                            "Selecciona al menos un chat"
                        } else {
                            "Reenviar (${selectedChatIds.size})"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun resolveChatDisplayTitle(chat: Chat, currentUserId: String): String {
    if (chat.chatType == "group") {
        return chat.title?.takeIf { it.isNotBlank() } ?: "Grupo VYB"
    }
    val peerUid = chat.participantUids.firstOrNull { it != currentUserId }
    return peerUid?.let { chat.participantNames[it] }?.takeIf { it.isNotBlank() } ?: "Chat VYB"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMediaGallerySheet(
    chatTitle: String,
    messages: List<ChatMessage>,
    canLoadOlderMessages: Boolean,
    isLoadingOlderMessages: Boolean,
    onLoadOlderMessages: () -> Unit,
    onOpenMediaMessage: (ChatMessage) -> Unit,
    onOpenDocumentMessage: (ChatMessage) -> Unit,
    onJumpToMessage: (ChatMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    val visualMedia = remember(messages) {
        messages.asReversed().filter { msg ->
            msg.deletedForEveryone != true &&
                msg.unlockConfig?.isActiveLocked() != true &&
                msg.bombDurationSec == null &&
                msg.messageType == "media" &&
                (msg.mediaType == "image" || msg.mediaType == "video")
        }
    }
    val filesAndAudio = remember(messages) {
        messages.asReversed().filter { msg ->
            msg.deletedForEveryone != true &&
                msg.unlockConfig?.isActiveLocked() != true &&
                msg.bombDurationSec == null &&
                (msg.messageType == "document" || (msg.messageType == "media" && msg.mediaType == "audio"))
        }
    }
    val sharedLinks = remember(messages) {
        extractSharedLinksFromMessages(messages)
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("chat_media_gallery_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chat_gallery_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = chatTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Fotos (${visualMedia.size})", maxLines = 1) },
                    modifier = Modifier.testTag("gallery_tab_media")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Archivos (${filesAndAudio.size})", maxLines = 1) },
                    modifier = Modifier.testTag("gallery_tab_files")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Enlaces (${sharedLinks.size})", maxLines = 1) },
                    modifier = Modifier.testTag("gallery_tab_links")
                )
            }

            HorizontalDivider(color = vybColors.hairlineBorder)

            when (selectedTab) {
                0 -> {
                    if (visualMedia.isEmpty()) {
                        GalleryEmptyPlaceholder(
                            icon = Icons.Filled.PhotoLibrary,
                            text = "Todavía no hay fotos ni videos en este chat."
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                        ) {
                            items(visualMedia, key = { it.id }) { msg ->
                                val bmp by produceState<ImageBitmap?>(
                                    initialValue = null,
                                    key1 = msg.mediaPreviewData
                                ) {
                                    value = BitmapMemoryCache.decodeDataUriCached(msg.mediaPreviewData)
                                }
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            onDismiss()
                                            onOpenMediaMessage(msg)
                                        }
                                        .testTag("gallery_media_item_${msg.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val loadedBmp = bmp
                                    if (loadedBmp != null) {
                                        Image(
                                            bitmap = loadedBmp,
                                            contentDescription = msg.text.ifBlank { "Archivo multimedia" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.PhotoLibrary,
                                            contentDescription = null,
                                            tint = vybColors.secondaryText
                                        )
                                    }
                                    if (msg.mediaType == "video") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayCircleFilled,
                                                contentDescription = "Video",
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (filesAndAudio.isEmpty()) {
                        GalleryEmptyPlaceholder(
                            icon = Icons.Filled.Description,
                            text = "No hay documentos ni notas de voz compartidas."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                        ) {
                            items(filesAndAudio, key = { it.id }) { msg ->
                                val isAudio = msg.messageType == "media" && msg.mediaType == "audio"
                                val title = if (isAudio) {
                                    "Nota de voz · ${formatVoiceDuration((msg.audioDurationSec ?: 1L).toInt())}"
                                } else {
                                    msg.documentName ?: "Documento"
                                }
                                val dateText = msg.createdAt?.toDate()?.let { dateFmt.format(it) } ?: ""
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onDismiss()
                                            if (isAudio) {
                                                onJumpToMessage(msg)
                                            } else {
                                                onOpenDocumentMessage(msg)
                                            }
                                        }
                                        .testTag("gallery_file_item_${msg.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isAudio) Icons.Filled.GraphicEq else Icons.Filled.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${msg.senderName.ifBlank { "Usuario" }} · $dateText",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (sharedLinks.isEmpty()) {
                        GalleryEmptyPlaceholder(
                            icon = Icons.Filled.Link,
                            text = "No se han compartido enlaces en este chat."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                        ) {
                            items(sharedLinks, key = { "${it.messageId}_${it.url}" }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                                                context.startActivity(intent)
                                            }.onFailure {
                                                Toast.makeText(
                                                    context,
                                                    "No se pudo abrir el enlace.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                        .testTag("gallery_link_item_${item.messageId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Link,
                                            contentDescription = null,
                                            tint = vybColors.linkAccent
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.hostLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = vybColors.linkAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.url,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.senderName} · ${item.dateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Abrir enlace",
                                            tint = vybColors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (canLoadOlderMessages) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = onLoadOlderMessages,
                        enabled = !isLoadingOlderMessages,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        if (isLoadingOlderMessages) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Cargando historial...")
                        } else {
                            Text("Cargar más historial del chat")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryEmptyPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val vybColors = LocalVybColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = vybColors.secondaryText,
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = vybColors.secondaryText
        )
    }
}
