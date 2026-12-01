package com.yoga.firesafety.shared.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Message(
    val id: String,
    val senderId: String,
    val senderName: String,
    val recipientId: String, // "ALL" for broadcast or specific technician userId
    val messageText: String,
    val timestamp: Long,
    val isRead: Boolean = false
)
