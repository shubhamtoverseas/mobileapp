package ai.maidmatch.models

import androidx.recyclerview.widget.DiffUtil

class ChatDiffCallback(
    private val oldList: List<ChatItem>,
    private val newList: List<ChatItem>
) : DiffUtil.Callback() {

    override fun getOldListSize() = oldList.size
    override fun getNewListSize() = newList.size

    override fun areItemsTheSame(oldPos: Int, newPos: Int): Boolean {
        val old = oldList[oldPos]
        val new = newList[newPos]

        return when {
            old is ChatItem.MessageItem && new is ChatItem.MessageItem ->
                old.message.localId == new.message.localId

            old is ChatItem.DateHeader && new is ChatItem.DateHeader ->
                old.date == new.date

            old is ChatItem.NewMessagesSeparator && new is ChatItem.NewMessagesSeparator ->
                true

            else -> false
        }
    }

    override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean {
        val old = oldList[oldPos]
        val new = newList[newPos]

        return when {

            // ⭐ DO NOT include status or translation here
            old is ChatItem.MessageItem && new is ChatItem.MessageItem -> {
                val o = old.message
                val n = new.message

                o.content == n.content &&
                        o.mediaLink == n.mediaLink
            }

            old is ChatItem.DateHeader && new is ChatItem.DateHeader -> true

            old is ChatItem.NewMessagesSeparator && new is ChatItem.NewMessagesSeparator ->
                old.count == new.count

            else -> false
        }
    }

    // 🔥 THIS IS THE IMPORTANT PART
    override fun getChangePayload(oldPos: Int, newPos: Int): Any? {

        val old = oldList[oldPos]
        val new = newList[newPos]

        if (old is ChatItem.MessageItem && new is ChatItem.MessageItem) {

            // tick update
            if (old.message.status != new.message.status) {
                return "status_only"
            }

            // translation update
            if (old.message.isTranslated != new.message.isTranslated) {
                return "translation_toggle"
            }
        }

        return null
    }
}
