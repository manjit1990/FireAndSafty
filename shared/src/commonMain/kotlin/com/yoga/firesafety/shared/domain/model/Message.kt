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
    val isRead: Boolean = false,
    val mediaUrl: String? = null,
    val mediaType: String? = null, // "PHOTO" or "VIDEO"
    val mediaUrls: List<String> = emptyList(),
    val mediaTypes: List<String> = emptyList()
) {
    val allMediaItems: List<Pair<String, String>>
        get() {
            val list = mutableListOf<Pair<String, String>>()
            if (mediaUrls.isNotEmpty()) {
                mediaUrls.forEachIndexed { idx, url ->
                    val type = mediaTypes.getOrNull(idx) ?: "PHOTO"
                    list.add(url to type)
                }
            } else if (!mediaUrl.isNullOrBlank()) {
                list.add(mediaUrl to (mediaType ?: "PHOTO"))
            }
            return list
        }
}
