package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiModelChoice
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

@Serializable
data class CustomStickerRecord(
    val id: String,
    val label: String,
    val filePath: String,
    val previewPath: String? = null,
    val mimeType: String = "video/mp4",
    val isVideo: Boolean = true,
    val hasSound: Boolean = true,
    val durationSec: Int = 3,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class ChatFolderRecord(
    val id: String,
    val name: String,
    val emoji: String = "📁",
    val chatIds: Set<String> = emptySet()
)

private val stickerPrefsJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private val Context.vybDataStore: DataStore<Preferences> by preferencesDataStore(name = "vyb_preferences")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val BOOKMARKS = stringSetPreferencesKey("bookmarked_post_ids")
        val PRIVATE_LOCATION_ENABLED = booleanPreferencesKey("private_location_enabled")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val LAST_BG_SYNC_EPOCH_MS = longPreferencesKey("last_bg_sync_epoch_ms")
        val NOTIFIED_EVENT_KEYS = stringSetPreferencesKey("notified_event_keys")
        val REQUESTED_PERMISSIONS = stringSetPreferencesKey("requested_permissions")
        val RECENT_COMPOSER_URIS = stringPreferencesKey("recent_composer_uris")
        val HAS_PROMPTED_NOTIFICATIONS_ONCE = booleanPreferencesKey("has_prompted_notifications_once")
        val LAST_UPDATE_CHECK_EPOCH_MS = longPreferencesKey("last_update_check_epoch_ms")
        val PERMISSION_DENIAL_COUNTS = stringPreferencesKey("permission_denial_counts")
        val PINNED_CHAT_IDS = stringSetPreferencesKey("pinned_chat_ids")
        val MUTED_CHAT_IDS = stringSetPreferencesKey("muted_chat_ids")
        val ARCHIVED_CHAT_IDS = stringSetPreferencesKey("archived_chat_ids")
        val CHAT_FOLDERS_JSON = stringPreferencesKey("chat_folders_json")
        val LAST_LOGIN_IDENTIFIER = stringPreferencesKey("last_login_identifier")
        val HIDDEN_MESSAGE_IDS = stringSetPreferencesKey("hidden_message_ids")
        val SOUND_ALERTS_ENABLED = booleanPreferencesKey("sound_alerts_enabled")
        val CALL_ALERTS_ENABLED = booleanPreferencesKey("call_alerts_enabled")
        val UNREAD_BADGE_COUNT = intPreferencesKey("unread_badge_count")
        val SEND_LONG_PRESS_TOOLTIP_DISMISSED = booleanPreferencesKey("send_long_press_tooltip_dismissed")
        val INSTANT_BG_ALERTS_ENABLED = booleanPreferencesKey("instant_bg_alerts_enabled")
        val VOICE_PLAYBACK_SPEED = floatPreferencesKey("voice_playback_speed")
        val SELECTED_VOICE_EFFECT = stringPreferencesKey("selected_voice_effect")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val CUSTOM_STICKERS_JSON = stringPreferencesKey("custom_stickers_json")
        val USE_VYB_INTEGRATED_KEYBOARD = booleanPreferencesKey("use_vyb_integrated_keyboard")
        // VYB Shield Security keys
        val APP_LOCK_ENABLED = booleanPreferencesKey("vyb_app_lock_enabled")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("vyb_app_lock_pin_hash")
        val APP_LOCK_PIN_SALT = stringPreferencesKey("vyb_app_lock_pin_salt")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("vyb_biometric_unlock_enabled")
        val APP_LOCK_TIMEOUT_SEC = longPreferencesKey("vyb_app_lock_timeout_sec")
        val SCREENSHOT_PROTECTION_ENABLED = booleanPreferencesKey("vyb_screenshot_protection_enabled")
        val HIDE_NOTIFICATION_PREVIEWS = booleanPreferencesKey("vyb_hide_notification_previews")
        val LOCKED_CHAT_IDS = stringSetPreferencesKey("vyb_locked_chat_ids")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("vyb_pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL_MS = longPreferencesKey("vyb_pin_lockout_until_ms")
    }

    private val safeData: Flow<Preferences> = context.vybDataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    val themeMode: Flow<ThemeMode> = safeData.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.AMOLED
    }

    val aiModel: Flow<AiModelChoice> = safeData.map { prefs ->
        val raw = prefs[Keys.AI_MODEL]
        AiModelChoice.entries.firstOrNull { it.name == raw } ?: AiModelChoice.LITE
    }

    val bookmarkedPostIds: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.BOOKMARKS] ?: emptySet()
    }

    val privateLocationEnabled: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.PRIVATE_LOCATION_ENABLED] ?: false
    }

    val fcmToken: Flow<String?> = safeData.map { prefs ->
        prefs[Keys.FCM_TOKEN]?.takeIf { it.isNotBlank() }
    }

    val requestedPermissions: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.REQUESTED_PERMISSIONS] ?: emptySet()
    }

    val pinnedChatIds: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.PINNED_CHAT_IDS] ?: emptySet()
    }

    val mutedChatIds: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.MUTED_CHAT_IDS] ?: emptySet()
    }

    val archivedChatIds: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.ARCHIVED_CHAT_IDS] ?: emptySet()
    }

    val chatFolders: Flow<List<ChatFolderRecord>> = safeData.map { prefs ->
        val raw = prefs[Keys.CHAT_FOLDERS_JSON] ?: return@map emptyList()
        runCatching {
            stickerPrefsJson.decodeFromString<List<ChatFolderRecord>>(raw)
        }.getOrElse { emptyList() }
    }

    val lastLoginIdentifier: Flow<String?> = safeData.map { prefs ->
        prefs[Keys.LAST_LOGIN_IDENTIFIER]?.trim()?.takeIf { it.isNotBlank() }
    }

    val hiddenMessageIds: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.HIDDEN_MESSAGE_IDS] ?: emptySet()
    }

    val sendLongPressTooltipDismissed: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.SEND_LONG_PRESS_TOOLTIP_DISMISSED] ?: false
    }

    val instantBackgroundAlertsEnabled: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.INSTANT_BG_ALERTS_ENABLED] ?: true
    }

    val voicePlaybackSpeed: Flow<Float> = safeData.map { prefs ->
        normalizeVoicePlaybackSpeed(prefs[Keys.VOICE_PLAYBACK_SPEED] ?: 1.0f)
    }

    val selectedVoiceEffect: Flow<VoiceEffectId> = safeData.map { prefs ->
        VoiceEffectId.fromId(prefs[Keys.SELECTED_VOICE_EFFECT])
    }

    val recentEmojis: Flow<List<String>> = safeData.map { prefs ->
        prefs[Keys.RECENT_EMOJIS]
            ?.split("\u001F")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    val customStickers: Flow<List<CustomStickerRecord>> = safeData.map { prefs ->
        val raw = prefs[Keys.CUSTOM_STICKERS_JSON] ?: return@map emptyList()
        runCatching {
            stickerPrefsJson.decodeFromString<List<CustomStickerRecord>>(raw)
        }.getOrElse { emptyList() }
    }

    val useVybIntegratedKeyboard: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.USE_VYB_INTEGRATED_KEYBOARD] ?: true
    }

    val appLockEnabled: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.APP_LOCK_ENABLED] ?: false
    }

    val appLockPinHash: Flow<String?> = safeData.map { prefs ->
        prefs[Keys.APP_LOCK_PIN_HASH]?.takeIf { it.isNotBlank() }
    }

    val appLockPinSalt: Flow<String?> = safeData.map { prefs ->
        prefs[Keys.APP_LOCK_PIN_SALT]?.takeIf { it.isNotBlank() }
    }

    val hasConfiguredAppLockPin: Flow<Boolean> = safeData.map { prefs ->
        !prefs[Keys.APP_LOCK_PIN_HASH].isNullOrBlank() && !prefs[Keys.APP_LOCK_PIN_SALT].isNullOrBlank()
    }

    val biometricUnlockEnabled: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: true
    }

    val appLockTimeoutSec: Flow<Long> = safeData.map { prefs ->
        (prefs[Keys.APP_LOCK_TIMEOUT_SEC] ?: 0L).coerceAtLeast(0L)
    }

    val screenshotProtectionEnabled: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.SCREENSHOT_PROTECTION_ENABLED] ?: false
    }

    val hideNotificationPreviews: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.HIDE_NOTIFICATION_PREVIEWS] ?: false
    }

    val lockedChatIds: Flow<Set<String>> = safeData.map { prefs ->
        prefs[Keys.LOCKED_CHAT_IDS] ?: emptySet()
    }

    val pinFailedAttempts: Flow<Int> = safeData.map { prefs ->
        (prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0).coerceAtLeast(0)
    }

    val pinLockoutUntilMs: Flow<Long> = safeData.map { prefs ->
        (prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L).coerceAtLeast(0L)
    }

    val recentComposerMediaUris: Flow<List<String>> = safeData.map { prefs ->
        prefs[Keys.RECENT_COMPOSER_URIS]
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    suspend fun rememberComposerMediaUri(uriString: String) {
        val clean = uriString.trim()
        if (clean.isBlank()) return
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_COMPOSER_URIS]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                .orEmpty()
            val updated = (listOf(clean) + current.filterNot { it == clean }).take(10)
            prefs[Keys.RECENT_COMPOSER_URIS] = updated.joinToString("\n")
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vybDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAiModel(choice: AiModelChoice) {
        context.vybDataStore.edit { it[Keys.AI_MODEL] = choice.name }
    }

    suspend fun toggleBookmark(postId: String) {
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS] ?: emptySet()
            prefs[Keys.BOOKMARKS] = if (postId in current) current - postId else current + postId
        }
    }

    suspend fun setBookmarkedPostIds(ids: Set<String>) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.BOOKMARKS] = ids
        }
    }

    suspend fun setPrivateLocationEnabled(enabled: Boolean) {
        context.vybDataStore.edit { it[Keys.PRIVATE_LOCATION_ENABLED] = enabled }
    }

    suspend fun hasPromptedNotificationsOnce(): Boolean {
        return safeData.first()[Keys.HAS_PROMPTED_NOTIFICATIONS_ONCE] ?: false
    }

    suspend fun markNotificationsPromptedOnce() {
        context.vybDataStore.edit { it[Keys.HAS_PROMPTED_NOTIFICATIONS_ONCE] = true }
    }

    suspend fun getLastUpdateCheckEpochMs(): Long {
        return safeData.first()[Keys.LAST_UPDATE_CHECK_EPOCH_MS] ?: 0L
    }

    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        context.vybDataStore.edit { it[Keys.LAST_UPDATE_CHECK_EPOCH_MS] = epochMs }
    }

    suspend fun incrementPermissionDenialCount(permission: String): Int {
        var nextCount = 1
        context.vybDataStore.edit { prefs ->
            val map = parseCountMap(prefs[Keys.PERMISSION_DENIAL_COUNTS])
            nextCount = (map[permission] ?: 0) + 1
            map[permission] = nextCount
            prefs[Keys.PERMISSION_DENIAL_COUNTS] = serializeCountMap(map)
        }
        return nextCount
    }

    suspend fun getPermissionDenialCount(permission: String): Int {
        val raw = safeData.first()[Keys.PERMISSION_DENIAL_COUNTS]
        return parseCountMap(raw)[permission] ?: 0
    }

    suspend fun resetPermissionDenialCount(permission: String) {
        context.vybDataStore.edit { prefs ->
            val map = parseCountMap(prefs[Keys.PERMISSION_DENIAL_COUNTS])
            if (map.remove(permission) != null) {
                prefs[Keys.PERMISSION_DENIAL_COUNTS] = serializeCountMap(map)
            }
        }
    }

    private fun parseCountMap(raw: String?): MutableMap<String, Int> {
        val map = linkedMapOf<String, Int>()
        raw?.split(";")?.forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0) {
                val key = entry.substring(0, idx).trim()
                val value = entry.substring(idx + 1).trim().toIntOrNull()
                if (key.isNotEmpty() && value != null) {
                    map[key] = value
                }
            }
        }
        return map
    }

    private fun serializeCountMap(map: Map<String, Int>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }

    suspend fun setFcmToken(token: String?) {
        context.vybDataStore.edit { prefs ->
            if (token.isNullOrBlank()) {
                prefs.remove(Keys.FCM_TOKEN)
            } else {
                prefs[Keys.FCM_TOKEN] = token.trim().take(512)
            }
        }
    }

    suspend fun getLastBgSyncEpochMs(): Long {
        return safeData.first()[Keys.LAST_BG_SYNC_EPOCH_MS] ?: 0L
    }

    suspend fun setLastBgSyncEpochMs(epochMs: Long) {
        context.vybDataStore.edit { it[Keys.LAST_BG_SYNC_EPOCH_MS] = epochMs }
    }

    suspend fun markEventNotifiedIfNew(eventKey: String): Boolean {
        var isNew = false
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFIED_EVENT_KEYS] ?: emptySet()
            if (eventKey !in current) {
                isNew = true
                val trimmed = (current + eventKey).toList().takeLast(80).toSet()
                prefs[Keys.NOTIFIED_EVENT_KEYS] = trimmed
            }
        }
        return isNew
    }

    suspend fun recordRequestedPermissions(permissions: Collection<String>) {
        if (permissions.isEmpty()) return
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.REQUESTED_PERMISSIONS] ?: emptySet()
            prefs[Keys.REQUESTED_PERMISSIONS] = current + permissions
        }
    }

    suspend fun togglePinnedChat(chatId: String): Boolean {
        if (chatId.isBlank()) return false
        var nowPinned = false
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_CHAT_IDS] ?: emptySet()
            if (chatId in current) {
                prefs[Keys.PINNED_CHAT_IDS] = current - chatId
                nowPinned = false
            } else {
                prefs[Keys.PINNED_CHAT_IDS] = current + chatId
                nowPinned = true
            }
        }
        return nowPinned
    }

    suspend fun toggleMutedChat(chatId: String): Boolean {
        if (chatId.isBlank()) return false
        var nowMuted = false
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_CHAT_IDS] ?: emptySet()
            if (chatId in current) {
                prefs[Keys.MUTED_CHAT_IDS] = current - chatId
                nowMuted = false
            } else {
                prefs[Keys.MUTED_CHAT_IDS] = current + chatId
                nowMuted = true
            }
        }
        return nowMuted
    }

    suspend fun getLastLoginIdentifier(): String? {
        return safeData.first()[Keys.LAST_LOGIN_IDENTIFIER]?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun setLastLoginIdentifier(identifier: String?) {
        val clean = identifier?.trim()?.take(120)
        context.vybDataStore.edit { prefs ->
            if (clean.isNullOrBlank()) {
                prefs.remove(Keys.LAST_LOGIN_IDENTIFIER)
            } else {
                prefs[Keys.LAST_LOGIN_IDENTIFIER] = clean
            }
        }
    }

    suspend fun getMutedChatIds(): Set<String> {
        return safeData.first()[Keys.MUTED_CHAT_IDS] ?: emptySet()
    }

    suspend fun setAlertPreferences(soundEnabled: Boolean, callAlertsEnabled: Boolean) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.SOUND_ALERTS_ENABLED] = soundEnabled
            prefs[Keys.CALL_ALERTS_ENABLED] = callAlertsEnabled
        }
    }

    suspend fun getAlertPreferences(): Pair<Boolean, Boolean> {
        val prefs = safeData.first()
        val sound = prefs[Keys.SOUND_ALERTS_ENABLED] ?: true
        val calls = prefs[Keys.CALL_ALERTS_ENABLED] ?: true
        return sound to calls
    }

    suspend fun hideMessageForMe(messageId: String) {
        if (messageId.isBlank()) return
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_MESSAGE_IDS] ?: emptySet()
            prefs[Keys.HIDDEN_MESSAGE_IDS] = (current + messageId).toList().takeLast(500).toSet()
        }
    }

    suspend fun setUnreadBadgeCount(count: Int) {
        val clamped = count.coerceIn(0, 999)
        context.vybDataStore.edit { prefs ->
            prefs[Keys.UNREAD_BADGE_COUNT] = clamped
        }
    }

    suspend fun getUnreadBadgeCount(): Int {
        return (safeData.first()[Keys.UNREAD_BADGE_COUNT] ?: 0).coerceIn(0, 999)
    }

    suspend fun incrementUnreadBadgeCount(): Int {
        var next = 1
        context.vybDataStore.edit { prefs ->
            next = ((prefs[Keys.UNREAD_BADGE_COUNT] ?: 0) + 1).coerceIn(1, 999)
            prefs[Keys.UNREAD_BADGE_COUNT] = next
        }
        return next
    }

    suspend fun dismissSendLongPressTooltip() {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.SEND_LONG_PRESS_TOOLTIP_DISMISSED] = true
        }
    }

    suspend fun setInstantBackgroundAlertsEnabled(enabled: Boolean) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.INSTANT_BG_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun isInstantBackgroundAlertsEnabled(): Boolean {
        return safeData.first()[Keys.INSTANT_BG_ALERTS_ENABLED] ?: true
    }

    suspend fun setVoicePlaybackSpeed(speed: Float) {
        val safe = normalizeVoicePlaybackSpeed(speed)
        context.vybDataStore.edit { prefs ->
            prefs[Keys.VOICE_PLAYBACK_SPEED] = safe
        }
    }

    suspend fun setSelectedVoiceEffect(effect: VoiceEffectId) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.SELECTED_VOICE_EFFECT] = effect.id
        }
    }

    suspend fun recordRecentEmoji(emoji: String) {
        val clean = emoji.trim()
        if (clean.isEmpty()) return
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_EMOJIS]
                ?.split("\u001F")
                ?.filter { it.isNotBlank() }
                .orEmpty()
            val updated = (listOf(clean) + current.filterNot { it == clean }).take(32)
            prefs[Keys.RECENT_EMOJIS] = updated.joinToString("\u001F")
        }
    }

    suspend fun saveCustomSticker(record: CustomStickerRecord) {
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_STICKERS_JSON]
                ?.let { raw ->
                    runCatching { stickerPrefsJson.decodeFromString<List<CustomStickerRecord>>(raw) }
                        .getOrNull()
                }
                .orEmpty()
            val updated = (listOf(record) + current.filterNot { it.id == record.id }).take(48)
            prefs[Keys.CUSTOM_STICKERS_JSON] = stickerPrefsJson.encodeToString(updated)
        }
    }

    suspend fun deleteCustomSticker(stickerId: String) {
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_STICKERS_JSON]
                ?.let { raw ->
                    runCatching { stickerPrefsJson.decodeFromString<List<CustomStickerRecord>>(raw) }
                        .getOrNull()
                }
                .orEmpty()
            val updated = current.filterNot { it.id == stickerId }
            prefs[Keys.CUSTOM_STICKERS_JSON] = stickerPrefsJson.encodeToString(updated)
        }
    }

    suspend fun setUseVybIntegratedKeyboard(enabled: Boolean) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.USE_VYB_INTEGRATED_KEYBOARD] = enabled
        }
    }

    suspend fun toggleArchivedChat(chatId: String): Boolean {
        if (chatId.isBlank()) return false
        var nowArchived = false
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.ARCHIVED_CHAT_IDS] ?: emptySet()
            if (chatId in current) {
                prefs[Keys.ARCHIVED_CHAT_IDS] = current - chatId
                nowArchived = false
            } else {
                prefs[Keys.ARCHIVED_CHAT_IDS] = current + chatId
                nowArchived = true
            }
        }
        return nowArchived
    }

    suspend fun setMutedChatIds(chatIds: Set<String>) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.MUTED_CHAT_IDS] = chatIds.filter { it.isNotBlank() }.take(200).toSet()
        }
    }

    suspend fun setArchivedChatIds(chatIds: Set<String>) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.ARCHIVED_CHAT_IDS] = chatIds.filter { it.isNotBlank() }.take(200).toSet()
        }
    }

    suspend fun getArchivedChatIds(): Set<String> {
        return safeData.first()[Keys.ARCHIVED_CHAT_IDS] ?: emptySet()
    }

    suspend fun saveChatFolder(folder: ChatFolderRecord) {
        val cleanName = folder.name.trim().take(24)
        if (cleanName.isBlank()) return
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.CHAT_FOLDERS_JSON]
                ?.let { raw ->
                    runCatching { stickerPrefsJson.decodeFromString<List<ChatFolderRecord>>(raw) }
                        .getOrNull()
                }
                .orEmpty()
            val normalized = folder.copy(
                name = cleanName,
                emoji = folder.emoji.trim().ifBlank { "📁" }.take(8)
            )
            val updated = (current.filterNot { it.id == normalized.id } + normalized).take(12)
            prefs[Keys.CHAT_FOLDERS_JSON] = stickerPrefsJson.encodeToString(updated)
        }
    }

    suspend fun toggleChatInFolder(folderId: String, chatId: String) {
        if (folderId.isBlank() || chatId.isBlank()) return
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.CHAT_FOLDERS_JSON]
                ?.let { raw ->
                    runCatching { stickerPrefsJson.decodeFromString<List<ChatFolderRecord>>(raw) }
                        .getOrNull()
                }
                .orEmpty()
            val updated = current.map { folder ->
                if (folder.id == folderId) {
                    val nextIds = if (chatId in folder.chatIds) folder.chatIds - chatId else folder.chatIds + chatId
                    folder.copy(chatIds = nextIds)
                } else {
                    folder
                }
            }
            prefs[Keys.CHAT_FOLDERS_JSON] = stickerPrefsJson.encodeToString(updated)
        }
    }

    suspend fun deleteChatFolder(folderId: String) {
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.CHAT_FOLDERS_JSON]
                ?.let { raw ->
                    runCatching { stickerPrefsJson.decodeFromString<List<ChatFolderRecord>>(raw) }
                        .getOrNull()
                }
                .orEmpty()
            val updated = current.filterNot { it.id == folderId }
            prefs[Keys.CHAT_FOLDERS_JSON] = stickerPrefsJson.encodeToString(updated)
        }
    }

    // ---- VYB Shield Security Controls ----

    suspend fun setAppLockPin(pin: String, enableBiometrics: Boolean? = null) {
        val cleanPin = pin.trim()
        require(cleanPin.length in 4..8 && cleanPin.all { it.isDigit() }) {
            "El PIN debe tener entre 4 y 8 dígitos."
        }
        val salt = VybCryptoVault.generateSaltBase64()
        val hash = VybCryptoVault.hashPinPbkdf2(cleanPin, salt)
        context.vybDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_PIN_SALT] = salt
            prefs[Keys.APP_LOCK_PIN_HASH] = hash
            prefs[Keys.APP_LOCK_ENABLED] = true
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
            if (enableBiometrics != null) {
                prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = enableBiometrics
            }
        }
    }

    suspend fun disableAppLock() {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = false
            prefs.remove(Keys.APP_LOCK_PIN_HASH)
            prefs.remove(Keys.APP_LOCK_PIN_SALT)
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun verifyAppLockPin(candidatePin: String): Boolean {
        val prefs = safeData.first()
        val salt = prefs[Keys.APP_LOCK_PIN_SALT]
        val hash = prefs[Keys.APP_LOCK_PIN_HASH]
        return VybCryptoVault.verifyPinConstantTime(candidatePin, salt, hash)
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled
        }
    }

    suspend fun setAppLockTimeoutSec(seconds: Long) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_TIMEOUT_SEC] = seconds.coerceAtLeast(0L)
        }
    }

    suspend fun setScreenshotProtectionEnabled(enabled: Boolean) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.SCREENSHOT_PROTECTION_ENABLED] = enabled
        }
    }

    suspend fun setHideNotificationPreviews(hide: Boolean) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.HIDE_NOTIFICATION_PREVIEWS] = hide
        }
    }

    suspend fun getHideNotificationPreviews(): Boolean {
        return safeData.first()[Keys.HIDE_NOTIFICATION_PREVIEWS] ?: false
    }

    suspend fun toggleLockedChat(chatId: String): Boolean {
        if (chatId.isBlank()) return false
        var nowLocked = false
        context.vybDataStore.edit { prefs ->
            val current = prefs[Keys.LOCKED_CHAT_IDS] ?: emptySet()
            if (chatId in current) {
                prefs[Keys.LOCKED_CHAT_IDS] = current - chatId
                nowLocked = false
            } else {
                prefs[Keys.LOCKED_CHAT_IDS] = (current + chatId).take(200).toSet()
                nowLocked = true
            }
        }
        return nowLocked
    }

    suspend fun setLockedChatIds(chatIds: Set<String>) {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.LOCKED_CHAT_IDS] = chatIds.filter { it.isNotBlank() }.take(200).toSet()
        }
    }

    suspend fun getLockedChatIds(): Set<String> {
        return safeData.first()[Keys.LOCKED_CHAT_IDS] ?: emptySet()
    }

    suspend fun recordPinFailure(nowMs: Long = System.currentTimeMillis()): Pair<Int, Long> {
        var attempts = 1
        var lockoutUntil = 0L
        context.vybDataStore.edit { prefs ->
            attempts = (prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0) + 1
            val lockoutDuration = VybSecurityManager.computeLockoutDurationMs(attempts)
            lockoutUntil = if (lockoutDuration > 0L) nowMs + lockoutDuration else 0L
            prefs[Keys.PIN_FAILED_ATTEMPTS] = attempts
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = lockoutUntil
        }
        return attempts to lockoutUntil
    }

    suspend fun resetPinFailures() {
        context.vybDataStore.edit { prefs ->
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
        }
    }
}
