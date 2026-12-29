"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  CHANNEL_IDS,
  resolveAndroidChannelId,
  resolveUnlockPreviewBody,
  shouldDeliverToRecipient,
  shouldCancelIncomingCallPush,
  redactPushPayloadForRecipient,
  buildFcmMessage,
  isStaleTokenErrorCode,
} = require("./pushHelpers");

test("resolveAndroidChannelId matches Android NotificationHelper channels exactly", () => {
  assert.equal(resolveAndroidChannelId("chat"), "vyb_messages_channel");
  assert.equal(resolveAndroidChannelId("buzz"), "vyb_buzz_channel");
  assert.equal(resolveAndroidChannelId("call"), "vyb_calls_ring_v2_channel");
  assert.equal(resolveAndroidChannelId("sinpe"), "vyb_sinpe_channel");
  assert.equal(resolveAndroidChannelId("request"), "vyb_request_channel");
  assert.equal(resolveAndroidChannelId("unknown"), CHANNEL_IDS.chat);
});

test("resolveUnlockPreviewBody masks invisible ink and locked messages (enum and legacy keys)", () => {
  assert.equal(
    resolveUnlockPreviewBody({ unlockConfig: { type: "INVISIBLE_INK", isUnlocked: false } }),
    "🌫️ Tinta invisible"
  );
  assert.equal(
    resolveUnlockPreviewBody({ unlockConfig: { type: "TIME", isUnlocked: false } }),
    "🔒 Mensaje con llave de tiempo"
  );
  assert.equal(
    resolveUnlockPreviewBody({ unlockConfig: { type: "LOCATION", isUnlocked: false } }),
    "🔒 Mensaje con llave de lugar"
  );
  assert.equal(
    resolveUnlockPreviewBody({ unlockConfig: { type: "TIME_AND_LOCATION", isUnlocked: false } }),
    "🔒 Mensaje con llave de tiempo y lugar"
  );
  assert.equal(
    resolveUnlockPreviewBody({ unlockConfig: { type: "TIME", isUnlocked: true } }),
    null
  );
  assert.equal(resolveUnlockPreviewBody({ text: "Hola" }), null);
});

test("buildFcmMessage sets high priority, directBootOk, and matching channelId", () => {
  const msg = buildFcmMessage({
    token: "fcm_token_123",
    channelType: "chat",
    data: {
      chatId: "chat_1",
      title: "Sofía",
      body: "Hola!",
    },
    unreadTotal: 3,
  });

  assert.equal(msg.token, "fcm_token_123");
  assert.equal(msg.android.priority, "high");
  assert.equal(msg.android.directBootOk, true);
  assert.equal(msg.android.notification.channelId, "vyb_messages_channel");
  assert.equal(msg.android.notification.priority, "high");
  assert.equal(msg.android.notification.notificationCount, 3);
  assert.equal(msg.data.unreadCount, "3");
  assert.equal(msg.notification.title, "Sofía");
  assert.equal(msg.notification.body, "Hola!");

  const callMsg = buildFcmMessage({
    token: "fcm_token_123",
    channelType: "call",
    data: { callId: "call_99", title: "Andrés", body: "Videollamada entrante en VYB" },
  });
  assert.equal(callMsg.android.priority, "high");
  assert.equal(callMsg.android.notification.channelId, "vyb_calls_ring_v2_channel");
  assert.equal(callMsg.android.notification.priority, "max");

  const silentCancel = buildFcmMessage({
    token: "fcm_token_123",
    channelType: "call_cancel",
    data: { callId: "call_99" },
  });
  assert.equal(silentCancel.android.priority, "high");
  assert.equal(silentCancel.notification, undefined);
  assert.equal(silentCancel.android.notification, undefined);
});

test("shouldDeliverToRecipient respects blocks, mutes, and notification preferences", () => {
  const basePriv = {
    fcmToken: "tok_abc",
    blockedUids: ["blocked_user"],
    mutedChatIds: ["muted_chat"],
    soundEnabled: true,
    callAlertsEnabled: true,
    sinpeAlertsEnabled: true,
  };

  assert.equal(shouldDeliverToRecipient(basePriv, "friend_1", "chat", "chat_1"), true);
  assert.equal(shouldDeliverToRecipient(basePriv, "blocked_user", "chat", "chat_1"), false);
  assert.equal(shouldDeliverToRecipient(basePriv, "friend_1", "chat", "muted_chat"), false);
  assert.equal(shouldDeliverToRecipient(basePriv, "friend_1", "call", "muted_chat"), true);
  assert.equal(
    shouldDeliverToRecipient({ ...basePriv, sinpeAlertsEnabled: false }, "friend_1", "sinpe", "chat_1"),
    false
  );
  assert.equal(
    shouldDeliverToRecipient({ ...basePriv, callAlertsEnabled: false }, "friend_1", "call", null),
    false
  );
  assert.equal(
    shouldDeliverToRecipient({ ...basePriv, fcmToken: "   " }, "friend_1", "chat", "chat_1"),
    false
  );
});

test("isStaleTokenErrorCode detects unregistered and invalid tokens only", () => {
  assert.equal(isStaleTokenErrorCode("messaging/registration-token-not-registered"), true);
  assert.equal(isStaleTokenErrorCode("messaging/invalid-registration-token"), true);
  assert.equal(isStaleTokenErrorCode("messaging/internal-error"), false);
});

test("shouldCancelIncomingCallPush triggers for ended, declined, rejected, and missed transitions from ringing", () => {
  assert.equal(shouldCancelIncomingCallPush("ringing", "rejected"), true);
  assert.equal(shouldCancelIncomingCallPush("ringing", "ended"), true);
  assert.equal(shouldCancelIncomingCallPush("ringing", "declined"), true);
  assert.equal(shouldCancelIncomingCallPush("ringing", "missed"), true);
  assert.equal(shouldCancelIncomingCallPush("ringing", "active"), false);
  assert.equal(shouldCancelIncomingCallPush("active", "ended"), false);
});

test("redactPushPayloadForRecipient hides previews for hideNotificationPreviews and lockedChatIds without touching calls", () => {
  const samplePayload = {
    chatId: "chat_secret",
    senderId: "u2",
    senderName: "Camila",
    senderAvatar: "https://example.com/a.jpg",
    title: "Camila",
    body: "Nos vemos a las 8 con el código 4491",
  };

  // Unlocked and previews allowed -> unchanged
  const unchanged = redactPushPayloadForRecipient(
    { hideNotificationPreviews: false, lockedChatIds: ["other_chat"] },
    "chat",
    samplePayload,
    "chat_secret"
  );
  assert.equal(unchanged.title, "Camila");
  assert.equal(unchanged.body, "Nos vemos a las 8 con el código 4491");
  assert.equal(unchanged.senderName, "Camila");

  // Locked chat -> redacted
  const lockedRedacted = redactPushPayloadForRecipient(
    { hideNotificationPreviews: false, lockedChatIds: ["chat_secret"] },
    "chat",
    samplePayload,
    "chat_secret"
  );
  assert.equal(lockedRedacted.title, "VYB");
  assert.equal(lockedRedacted.body, "Nuevo mensaje protegido");
  assert.equal(lockedRedacted.redacted, "true");
  assert.equal(lockedRedacted.senderName, undefined);
  assert.equal(lockedRedacted.senderAvatar, undefined);

  // Global hideNotificationPreviews -> redacted with channel-appropriate text
  const buzzRedacted = redactPushPayloadForRecipient(
    { hideNotificationPreviews: true, lockedChatIds: [] },
    "buzz",
    samplePayload,
    "chat_open"
  );
  assert.equal(buzzRedacted.title, "VYB");
  assert.equal(buzzRedacted.body, "Nuevo bip protegido");

  const sinpeRedacted = redactPushPayloadForRecipient(
    { hideNotificationPreviews: true },
    "sinpe",
    samplePayload,
    "chat_open"
  );
  assert.equal(sinpeRedacted.body, "Actualización protegida");

  // Calls stay unredacted so incoming call UI still works
  const callUnchanged = redactPushPayloadForRecipient(
    { hideNotificationPreviews: true, lockedChatIds: ["chat_secret"] },
    "call",
    samplePayload,
    "chat_secret"
  );
  assert.equal(callUnchanged.title, "Camila");
});
