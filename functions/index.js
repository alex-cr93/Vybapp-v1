const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
const { getFirestore } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-vyb-b1f7dbb7-9d46-4609-8c96-2ec46e3c990e";

function resolveAndroidChannelId(channelType) {
  switch (channelType) {
    case "call":
      return "vyb_calls_channel";
    case "sinpe":
      return "vyb_sinpe_channel";
    case "request":
      return "vyb_requests_channel";
    case "buzz":
      return "vyb_buzz_channel";
    default:
      return "vyb_messages_channel";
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
    case "time_lock":
      return "🔒 Mensaje con llave de tiempo";
    case "location_lock":
      return "🔒 Mensaje con llave de lugar";
    case "time_and_location_lock":
      return "🔒 Mensaje con llave de tiempo y lugar";
    default:
      return null;
  }
}

async function computeTotalUnreadForUser(db, uid, mutedChats) {
  try {
    const snap = await db
      .collection("chats")
      .where("participantUids", "array-contains", uid)
      .get();
    let total = 0;
    const mutedSet = new Set(Array.isArray(mutedChats) ? mutedChats : []);
    snap.forEach((doc) => {
      if (mutedSet.has(doc.id)) return;
      const data = doc.data() || {};
      const counts = data.unreadCounts || {};
      const countVal = Number(counts[uid] || 0);
      if (Number.isFinite(countVal) && countVal > 0) {
        total += countVal;
      }
    });
    return Math.max(1, Math.min(999, total));
  } catch (err) {
    console.warn(`Unable to compute unread count for uid=${uid}: ${err.message}`);
    return 1;
  }
}

async function dispatchHighPriorityPush(
  db,
  recipientUids,
  senderId,
  channelType,
  payloadData,
  chatIdForMuteCheck = null,
  includeUnreadBadge = false
) {
  const uniqueRecipients = Array.from(
    new Set(recipientUids.filter((uid) => typeof uid === "string" && uid && uid !== senderId))
  );
  if (uniqueRecipients.length === 0) return;

  const privateSnaps = await Promise.all(
    uniqueRecipients.map((uid) => db.collection("users_private").doc(uid).get())
  );

  const deliveries = [];
  const seenTokens = new Set();
  for (const privSnap of privateSnaps) {
    if (!privSnap.exists) continue;
    const priv = privSnap.data() || {};
    const blocked = Array.isArray(priv.blockedUids) ? priv.blockedUids : [];
    if (senderId && blocked.includes(senderId)) continue;

    const mutedChats = Array.isArray(priv.mutedChatIds) ? priv.mutedChatIds : [];
    const isCallChannel = channelType === "call" || channelType === "call_cancel";
    if (chatIdForMuteCheck && !isCallChannel) {
      if (mutedChats.includes(chatIdForMuteCheck)) continue;
    }

    if (isCallChannel && priv.callAlertsEnabled === false) continue;
    if (!isCallChannel && priv.soundEnabled === false) continue;

    if (typeof priv.fcmToken === "string" && priv.fcmToken.trim()) {
      const cleanToken = priv.fcmToken.trim();
      if (!seenTokens.has(cleanToken)) {
        seenTokens.add(cleanToken);
        deliveries.push({
          uid: privSnap.id,
          token: cleanToken,
          mutedChats,
        });
      }
    }
  }

  if (deliveries.length === 0) return;

  const baseStringData = {};
  for (const [k, v] of Object.entries(payloadData || {})) {
    if (v !== undefined && v !== null) {
      baseStringData[k] = String(v);
    }
  }

  const isSilentCancel = channelType === "call_cancel";
  const ttlMs = channelType === "call" || isSilentCancel ? 45 * 1000 : 24 * 3600 * 1000;
  const androidChannelId = resolveAndroidChannelId(channelType);

  const messages = await Promise.all(
    deliveries.map(async (item) => {
      const perUserData = { ...baseStringData };
      let unreadTotal = null;
      if (includeUnreadBadge) {
        unreadTotal = await computeTotalUnreadForUser(db, item.uid, item.mutedChats);
        perUserData.unreadCount = String(unreadTotal);
      }

      const androidConfig = {
        priority: "high",
        ttl: ttlMs,
        directBootOk: true,
      };

      const message = {
        token: item.token,
        data: perUserData,
        android: androidConfig,
      };

      // Hybrid notification + data payload guarantees immediate OS-level delivery via
      // Google Play Services even when the app is completely closed, swiped away, or in Doze mode,
      // while still invoking VybMessagingService.onMessageReceived() when in foreground.
      if (!isSilentCancel) {
        const notifTitle = perUserData.title || "VYB";
        const notifBody = perUserData.body || "Tienes una notificación nueva en VYB";
        const tag =
          channelType === "call" && perUserData.callId
            ? `call_${perUserData.callId}`
            : perUserData.chatId
              ? `chat_${perUserData.chatId}`
              : perUserData.eventId || undefined;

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
    })
  );

  const response = await admin.messaging().sendEach(messages);

  if (response.failureCount > 0) {
    const cleanupOps = [];
    response.responses.forEach((resp, idx) => {
      if (!resp.success) {
        const code = resp.error && resp.error.code ? resp.error.code : "unknown";
        const ownerUid = deliveries[idx] ? deliveries[idx].uid : null;
        console.warn(`FCM delivery error (${code}) for uid=${ownerUid}`);
        if (
          ownerUid &&
          (code === "messaging/registration-token-not-registered" ||
            code === "messaging/invalid-registration-token")
        ) {
          cleanupOps.push(
            db.collection("users_private").doc(ownerUid).update({
              fcmToken: admin.firestore.FieldValue.delete(),
            }).catch(() => {})
          );
        }
      }
    });
    if (cleanupOps.length > 0) {
      await Promise.all(cleanupOps);
    }
  }
}

exports.sendChatMessagePush = onDocumentCreated(
  {
    document: "chats/{chatId}/messages/{messageId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const msg = snap.data() || {};
    if (msg.deletedForEveryone === true) return;

    const chatId = event.params.chatId;
    const messageId = event.params.messageId;
    const senderId = msg.senderId || "";
    const senderName = (msg.senderName || "Usuario VYB").slice(0, 60);

    const db = getFirestore(admin.app(), DATABASE_ID);
    const chatSnap = await db.collection("chats").doc(chatId).get();
    const chatData = chatSnap.exists ? chatSnap.data() || {} : {};

    const rawParticipants = Array.isArray(msg.participantUids) && msg.participantUids.length > 0
      ? msg.participantUids
      : (Array.isArray(chatData.participantUids) ? chatData.participantUids : []);
    const recipientUids = rawParticipants.filter((uid) => typeof uid === "string" && uid && uid !== senderId);
    if (recipientUids.length === 0) return;

    const isGroup = chatData.chatType === "group";
    const title = isGroup && chatData.title ? `${senderName} · ${chatData.title}` : senderName;

    const msgType = msg.messageType || "text";
    let channelType = "chat";
    const unlockPreview = resolveUnlockPreviewBody(msg);
    let body = unlockPreview || (msg.text || "Tienes un mensaje nuevo").slice(0, 200);

    if (unlockPreview) {
      channelType = "chat";
    } else if (msgType === "buzz") {
      channelType = "buzz";
      body = `${senderName} te envió un bip`;
    } else if (msgType === "sinpe" || msgType === "bill_split") {
      channelType = "sinpe";
    } else if (msgType === "media") {
      const mediaFallback = msg.mediaType === "video"
        ? "Video adjunto"
        : msg.mediaType === "audio"
          ? "Nota de voz"
          : "Foto adjunta";
      body = (msg.text || mediaFallback).slice(0, 200);
    } else if (msgType === "document") {
      body = (msg.documentName ? `Documento: ${msg.documentName}` : msg.text || "Documento adjunto").slice(0, 200);
    } else if (msgType === "location") {
      body = (msg.locationLabel ? `Ubicación: ${msg.locationLabel}` : "Ubicación compartida").slice(0, 200);
    } else if (msgType === "contact") {
      body = (msg.sharedContactName ? `Contacto: ${msg.sharedContactName}` : "Contacto compartido").slice(0, 200);
    } else if (msgType === "poll") {
      body = (msg.pollQuestion ? `Encuesta: ${msg.pollQuestion}` : "Nueva encuesta").slice(0, 200);
    } else if (msgType === "ai_summary") {
      body = (msg.aiSummaryTopic ? `Resumen: ${msg.aiSummaryTopic}` : "Resumen del chat").slice(0, 200);
    }

    await dispatchHighPriorityPush(
      db,
      recipientUids,
      senderId,
      channelType,
      {
        eventId: `msg_${chatId}_${messageId}`,
        channelType,
        type: channelType,
        chatId,
        messageId,
        senderId,
        senderName,
        title,
        body,
      },
      chatId,
      true
    );
  }
);

exports.sendLiveLocationPush = onDocumentCreated(
  {
    document: "chats/{chatId}/live_locations/{userId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const share = snap.data() || {};
    if (share.active !== true) return;

    const chatId = event.params.chatId;
    const senderId = event.params.userId || share.userId || "";
    const senderName = (share.displayName || "Contacto VYB").slice(0, 60);
    const db = getFirestore(admin.app(), DATABASE_ID);

    const chatSnap = await db.collection("chats").doc(chatId).get();
    const chatData = chatSnap.exists ? chatSnap.data() || {} : {};
    const participants = Array.isArray(share.participantUids) && share.participantUids.length > 0
      ? share.participantUids
      : (Array.isArray(chatData.participantUids) ? chatData.participantUids : []);
    const title = chatData.chatType === "group" && chatData.title
      ? `${senderName} · ${chatData.title}`
      : senderName;

    await dispatchHighPriorityPush(
      db,
      participants,
      senderId,
      "chat",
      {
        eventId: `live_loc_${chatId}_${senderId}_${Date.now()}`,
        channelType: "chat",
        type: "live_location",
        chatId,
        senderId,
        senderName,
        title,
        body: `${senderName} está compartiendo su ubicación en tiempo real.`,
      },
      chatId
    );
  }
);

exports.sendIncomingCallPush = onDocumentCreated(
  {
    document: "calls/{callId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const call = snap.data() || {};
    if (call.status !== "ringing") return;

    const callId = event.params.callId;
    const callerId = call.callerId || "";
    const callerName = (call.callerName || "Llamada VYB").slice(0, 60);
    const isVideo = call.callType === "video";
    const participants = Array.isArray(call.participantUids) && call.participantUids.length > 0
      ? call.participantUids
      : (call.calleeId ? [call.calleeId] : []);

    const db = getFirestore(admin.app(), DATABASE_ID);
    await dispatchHighPriorityPush(db, participants, callerId, "call", {
      eventId: `call_${callId}`,
      callId,
      channelType: "call",
      type: "call",
      isVideo: isVideo ? "true" : "false",
      openCalls: "true",
      senderId: callerId,
      senderName: callerName,
      title: call.groupCall && call.groupTitle ? `${callerName} · ${call.groupTitle}` : callerName,
      body: isVideo ? "Videollamada entrante en VYB" : "Llamada de voz entrante en VYB",
    });
  }
);

exports.sendCallEndedCancelPush = onDocumentUpdated(
  {
    document: "calls/{callId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const before = event.data && event.data.before ? event.data.before.data() || {} : {};
    const after = event.data && event.data.after ? event.data.after.data() || {} : {};
    if (before.status !== "ringing") return;
    if (!["ended", "declined", "missed"].includes(after.status)) return;

    const callId = event.params.callId;
    const callerId = after.callerId || before.callerId || "";
    const participants = Array.isArray(after.participantUids) && after.participantUids.length > 0
      ? after.participantUids
      : (after.calleeId ? [after.calleeId] : []);

    const db = getFirestore(admin.app(), DATABASE_ID);
    await dispatchHighPriorityPush(db, participants, callerId, "call_cancel", {
      eventId: `call_cancel_${callId}`,
      callId,
      channelType: "call_cancel",
      type: "call_cancel",
      senderId: callerId,
    });
  }
);

exports.sendChatRequestPush = onDocumentCreated(
  {
    document: "chat_requests/{requestId}",
    database: DATABASE_ID,
    region: "us-central1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const req = snap.data() || {};
    if (req.status && req.status !== "pending") return;

    const requestId = event.params.requestId;
    const fromUid = req.fromUid || "";
    const toUid = req.toUid || "";
    if (!toUid || toUid === fromUid) return;

    const fromName = (req.fromName || "Usuario VYB").slice(0, 60);
    const db = getFirestore(admin.app(), DATABASE_ID);
    await dispatchHighPriorityPush(db, [toUid], fromUid, "request", {
      eventId: `req_${requestId}`,
      channelType: "request",
      type: "request",
      openRequests: "true",
      senderId: fromUid,
      senderName: fromName,
      title: "Nueva solicitud en VYB",
      body: `${fromName} quiere conectar contigo.`,
    });
  }
);
