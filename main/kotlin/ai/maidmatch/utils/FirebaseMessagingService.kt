package ai.maidmatch.utils

import ai.maidmatch.BuildConfig
import ai.maidmatch.`object`.ChatPushEvents
import ai.maidmatch.`object`.ChatVisibilityManager
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.utils.Utils.Companion.sendNotification
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.json.JSONObject

class FirebaseMessagingService : FirebaseMessagingService() {
    // onNewToken(String) is deprecated in the FCM SDK but is still the delivered callback.
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onNewToken(s: String) {
        super.onNewToken(s)
        try {
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_DEVICE_TOKEN, s,
                applicationContext
            )
            // The FCM token is a per-device credential — never log it in release builds (AN-5).
            if (BuildConfig.DEBUG) Log.i("FCM", "device token:$s")
        } catch (ex: Exception) {
            ex.reportNonFatal()
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        // Notification payloads can carry message content / IDs — only log in debug builds (AN-5).
        if (BuildConfig.DEBUG) {
            Log.i("FCM", "Notification Received")
            Log.i("FCM", "Notification data " + remoteMessage.data)
        }

        if (!DataStoreUtils.getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, this)) {
            return
        }

        val data = remoteMessage.data
        if (data.isEmpty()) return

        val chatData = mutableMapOf<String, String>()
        val eventType = data["event_type"] ?: "unknown"
        var incomingChatId = ""

        if (eventType == "chat_app") {
            chatData["type"] = eventType
            // Carry the chat payload (incl. event_id) as VALID JSON so the tap handler can parse it
            // and open the specific conversation. The old data.toString() produced a Kotlin map
            // literal ("{event_id=123}") that is NOT valid JSON, so JSONObject(...) threw downstream
            // and the conversation id was lost — chat notifications never reached the chat screen.
            chatData["dictionary"] = JSONObject(data as Map<*, *>).toString()
            // Preserve display text so the notification isn't blank for data-only messages
            data["title"]?.let { chatData["title"] = it }
            (data["body"] ?: data["message"])?.let { chatData["body"] = it }
            incomingChatId = data["event_id"] ?: ""

            // Suppress notification if user is currently viewing this conversation
            if (incomingChatId.isNotEmpty() &&
                ChatVisibilityManager.currentChatId == incomingChatId
            ) {
                if (BuildConfig.DEBUG) Log.i("FCM", "Suppressed: user is in the same chat ($incomingChatId)")
                ChatPushEvents.notifyChatUpdated()
                return
            }

            // Suppress notification if the sender is the current user (echo/ack message)
            val senderId = data["sender_id"] ?: data["user_id"] ?: ""
            val currentUserId = DataStoreUtils.getIntDataFromPreferences(
                Constants.PREFERENCE_KEY_USER_ID, this
            ).toString()
            if (senderId.isNotEmpty() && senderId == currentUserId) {
                if (BuildConfig.DEBUG) Log.i("FCM", "Suppressed: message sent by current user (echo)")
                ChatPushEvents.notifyChatUpdated()
                return
            }
        }

        // Suppress all push notifications while the chat screen is visible
        if (ChatVisibilityManager.isChatScreenVisible) {
            if (BuildConfig.DEBUG) Log.i("FCM", "Suppressed: chat screen is visible")
            ChatPushEvents.notifyChatUpdated()
            return
        }

        ChatPushEvents.notifyChatUpdated()

        val finalData = if (eventType == "chat_app") chatData else data
        sendNotification(remoteMessage.notification?.title, remoteMessage, finalData, this)
    }
}
