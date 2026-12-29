"use strict";

const CHANNEL_IDS = Object.freeze({
  chat: "vyb_messages_channel",
  buzz: "vyb_buzz_channel",
  call: "vyb_calls_ring_v2_channel",
  sinpe: "vyb_sinpe_channel",
  request: "vyb_request_channel",
});

function resolveAndroidChannelId(channelType) {
  switch (channelType) {
    case "call":
      return CHANNEL_IDS.call;
    case "sinpe":
      return CHANNEL_IDS.sinpe;
    case "request":
      return CHANNEL_IDS.request;
    case "buzz":
      return CHANNEL_IDS.buzz;
    default:
      return CHANNEL_IDS.chat;
  }
}

function resolveUnlockPreviewBody(msg) {
  const cfg = msg && msg.unlockConfig;
  if (!cfg || typeof cfg !== "object" || cfg.isUnlocked === true) {
    return null;
  }
  const uType = String(cfg.type || "").trim().toLowerCase();
  switch (uType) {
    case "invisible_ink":
      return "🌫️ Tinta invisible";
    case "time":
    case "time_lock":
      return "🔒 Mensaje con llave de tiempo";
    case "location":
    case "location_lock":
      return "🔒 Mensaje con llave de lugar";
    case "time_and_location":
    case "time_and_location_lock":
      return "🔒 Mensaje con llave de tiempo y lugar";
    default:
      return null;
  }
}

function shouldDeliverToRecipient(priv, senderId, channelType, chatIdForMuteCheck = null) {
  if (!priv || typeof priv !== "object") return false;
  if (typeof priv.fcmToken !== "string" || !priv.fcmToken.trim()) return false;

  const blocked = Array.isArray(priv.blockedUids) ? priv.blockedUids : [];
  if (senderId && blocked.includes(senderId)) return false;

  const isCallChannel = channelType === "call" || channelType === "call_cancel";
  const mutedChats = Array.isArray(priv.mutedChatIds) ? priv.mutedChatIds : [];
  if (chatIdForMuteCheck && !isCallChannel && mutedChats.includes(chatIdForMuteCheck)) {
    return false;
  }

  if (isCallChannel && priv.callAlertsEnabled === false) return false;
  if (channelType === "sinpe" && priv.sinpeAlertsEnabled === false) return false;
  if (!isCallChannel && priv.soundEnabled === false) return false;

  return true;
}

function buildFcmMessage({ token, channelType, data, unreadTotal = null }) {
  const stringData = {};
  for (const [k, v] of Object.entries(data || {})) {
    if (v !== undefined && v !== null) {
      stringData[k] = String(v);
    }
  }
  if (unreadTotal !== null && unreadTotal !== undefined) {
    stringData.unreadCount = String(unreadTotal);
  }

  const isSilentCancel = channelType === "call_cancel";
  const ttlMs = channelType === "call" || isSilentCancel ? 45 * 1000 : 24 * 3600 * 1000;
  const androidChannelId = resolveAndroidChannelId(channelType);

  const androidConfig = {
    priority: "high",
    ttl: ttlMs,
    directBootOk: true,
  };

  const message = {
    token,
    data: stringData,
    android: androidConfig,
  };

  // Hybrid notification + data payload guarantees immediate OS wake-up via Google Play Services
  // even when the app is closed, swiped away, or in Doze mode.
  if (!isSilentCancel) {
    const notifTitle = stringData.title || "VYB";
    const notifBody = stringData.body || "Tienes una notificación nueva en VYB";
    const tag =
      channelType === "call" && stringData.callId
        ? `call_${stringData.callId}`
        : stringData.chatId
          ? `chat_${stringData.chatId}`
          : stringData.eventId || undefined;

    message.notification = {
      title: notifTitle,
      body: notifBody,
    };
    androidConfig.notification = {
      channelId: androidChannelId,
      icon: "ic_vyb_notification",
      color: "#2563EB",
      priority: channelType === "call" ? "max" : "high",
      visibility: channelType === "call" ? "public" : "private",
      defaultSound: true,
      defaultVibrateTimings: true,
      ...(tag ? { tag } : {}),
      ...(unreadTotal ? { notificationCount: unreadTotal } : {}),
    };
  }

  return message;
}

function isStaleTokenErrorCode(code) {
  return (
    code === "messaging/registration-token-not-registered" ||
    code === "messaging/invalid-registration-token"
  );
}

const CALL_CANCEL_TERMINAL_STATUSES = Object.freeze(["ended", "declined", "rejected", "missed"]);

function shouldCancelIncomingCallPush(beforeStatus, afterStatus) {
  return beforeStatus === "ringing" && CALL_CANCEL_TERMINAL_STATUSES.includes(afterStatus);
}

/**
 * Redacts sender name, avatar, and message preview server-side before FCM dispatch
 * whenever the recipient enabled global notification privacy or locked this specific chat.
 */
function redactPushPayloadForRecipient(priv, channelType, payloadData, chatId = null) {
  if (!payloadData || typeof payloadData !== "object") return payloadData;
  if (channelType === "call" || channelType === "call_cancel") return payloadData;

  const hideAll = Boolean(priv && priv.hideNotificationPreviews === true);
  const lockedChats = Array.isArray(priv && priv.lockedChatIds) ? priv.lockedChatIds : [];
  const effectiveChatId = chatId || payloadData.chatId || null;
  const isLockedChat = Boolean(effectiveChatId && lockedChats.includes(effectiveChatId));

  if (!hideAll && !isLockedChat) {
    return payloadData;
  }

  let redactedBody = "Nuevo mensaje protegido";
  if (channelType === "buzz") {
    redactedBody = "Nuevo bip protegido";
  } else if (channelType === "sinpe") {
    redactedBody = "Actualización protegida";
  } else if (channelType === "request") {
    redactedBody = "Nueva solicitud protegida";
  }

  const sanitized = { ...payloadData };
  sanitized.title = "VYB";
  sanitized.body = redactedBody;
  sanitized.redacted = "true";
  delete sanitized.senderName;
  delete sanitized.senderAvatar;
  delete sanitized.senderAvatarUrl;
  delete sanitized.avatarUrl;
  return sanitized;
}

module.exports = {
  CHANNEL_IDS,
  CALL_CANCEL_TERMINAL_STATUSES,
  resolveAndroidChannelId,
  resolveUnlockPreviewBody,
  shouldDeliverToRecipient,
  shouldCancelIncomingCallPush,
  redactPushPayloadForRecipient,
  buildFcmMessage,
  isStaleTokenErrorCode,
};
