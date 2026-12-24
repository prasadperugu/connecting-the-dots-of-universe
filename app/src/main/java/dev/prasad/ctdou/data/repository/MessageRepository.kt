package dev.prasad.ctdou.data.repository

import dev.prasad.ctdou.data.local.MessageLocalDataSource

class MessageRepository(private val local: MessageLocalDataSource) {
    fun observeMessage() = local.observeMessage()
}