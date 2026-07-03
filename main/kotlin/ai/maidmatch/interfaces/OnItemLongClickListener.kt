package ai.maidmatch.interfaces

import ai.maidmatch.models.ConversationListResponse

interface OnItemLongClickListener{
    fun onItemLongClick(message: ConversationListResponse)
}