package ai.maidmatch.`object`

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists sent message IDs per conversation so they can be correctly
 * identified as "mine" when reloaded from the API.
 *
 * Background: The chat server may return a different `user_id` for messages
 * the user sent (e.g., in interpreter-mediated chats the server stores messages
 * under the interpreter's user_id). The socket echo returns the correct sender,
 * but the REST API does not. This cache bridges that gap.
 */
object SentMessageCache {

    private const val PREFS_NAME = "sent_message_cache"
    private const val MAX_IDS_PER_CONVERSATION = 200

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(conversationId: Int): String = "conv_$conversationId"

    /**
     * Record a message ID as "sent by me" for the given conversation.
     */
    fun markAsSent(context: Context, conversationId: Int, messageId: Int) {
        val prefs = prefs(context)
        val k = key(conversationId)
        val existing = prefs.getStringSet(k, emptySet()) ?: emptySet()

        // Limit size to prevent unbounded growth
        val updated = if (existing.size >= MAX_IDS_PER_CONVERSATION) {
            // Keep the most recent half + new entry
            existing.toList()
                .mapNotNull { it.toIntOrNull() }
                .sortedDescending()
                .take(MAX_IDS_PER_CONVERSATION / 2)
                .map { it.toString() }
                .toMutableSet()
        } else {
            existing.toMutableSet()
        }

        updated.add(messageId.toString())
        prefs.edit().putStringSet(k, updated).apply()
    }

    /**
     * Check if a message ID was sent by the current user.
     */
    fun isMine(context: Context, conversationId: Int, messageId: Int): Boolean {
        val prefs = prefs(context)
        val k = key(conversationId)
        val ids = prefs.getStringSet(k, emptySet()) ?: emptySet()
        return ids.contains(messageId.toString())
    }

    /**
     * Get all sent message IDs for a conversation (for batch checking).
     */
    fun getSentIds(context: Context, conversationId: Int): Set<Int> {
        val prefs = prefs(context)
        val k = key(conversationId)
        val ids = prefs.getStringSet(k, emptySet()) ?: emptySet()
        return ids.mapNotNull { it.toIntOrNull() }.toSet()
    }

    /**
     * Clear cache for a conversation.
     */
    fun clear(context: Context, conversationId: Int) {
        prefs(context).edit().remove(key(conversationId)).apply()
    }
}

