package dev.prasad.ctdou.data.local

import dev.prasad.ctdou.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface MessageLocalDataSource {
    fun observeMessage(): Flow<Message>
}

class InMemoryMessageDataSource : MessageLocalDataSource {
    override fun observeMessage() = flowOf(Message("1", "Happy Life"))
}