package dev.prasad.ctdou.di

import dev.prasad.ctdou.data.local.InMemoryMessageDataSource
import dev.prasad.ctdou.data.repository.MessageRepository

class AppContainer {
    val messageRepository = MessageRepository(InMemoryMessageDataSource())
}