package ai.maidmatch.models

sealed class ChatItem {
    data class DateHeader(val date: String) : ChatItem()
    data class MessageItem(val message: ConversationListResponse) : ChatItem()
    data class NewMessagesSeparator(val count: Int) : ChatItem()
}
