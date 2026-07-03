package ai.maidmatch.`object`

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object ChatPushEvents {

    private val _chatCountUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val chatCountUpdated = _chatCountUpdated.asSharedFlow()

    fun notifyChatUpdated() {
        _chatCountUpdated.tryEmit(Unit)
    }
}
