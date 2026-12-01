package com.yoga.firesafety.shared.domain.repository

import com.yoga.firesafety.shared.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    fun observeMessages(userId: String): Flow<List<Message>>
    suspend fun sendMessage(message: Message)
    suspend fun markAsRead(messageId: String)
}
