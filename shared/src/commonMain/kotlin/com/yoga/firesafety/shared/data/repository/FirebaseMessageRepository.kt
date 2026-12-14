package com.yoga.firesafety.shared.data.repository

import com.yoga.firesafety.shared.domain.model.Message
import com.yoga.firesafety.shared.domain.repository.MessageRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.where
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class FirebaseMessageRepository : MessageRepository {
    private val firestore = Firebase.firestore
    private val collection = firestore.collection("messages")

    override fun observeMessages(userId: String, isAdmin: Boolean): Flow<List<Message>> {
        val messageSnapshots = if (isAdmin) {
            collection.snapshots.map { it.documents }
        } else {
            val sent = collection.where("senderId", equalTo = userId).snapshots
            val received = collection.where("recipientId", equalTo = userId).snapshots
            val broadcasts = collection.where("recipientId", equalTo = "ALL").snapshots
            combine(sent, received, broadcasts) { sentSnapshot, receivedSnapshot, broadcastSnapshot ->
                (sentSnapshot.documents + receivedSnapshot.documents + broadcastSnapshot.documents)
                    .distinctBy { it.id }
            }
        }
        return messageSnapshots
            .map { documents ->
                val docs = documents.mapNotNull { doc -> parseMessageDoc(doc) }
                println("FirebaseMessageRepository.observeMessages: Fetched ${docs.size} messages from Firestore for user $userId")
                docs.sortedBy { it.timestamp }
            }
            .catch { e ->
                println("FirebaseMessageRepository.observeMessages error: ${e.message}")
                emit(emptyList())
            }
    }

    override suspend fun sendMessage(message: Message) {
        try {
            val authUser = Firebase.auth.currentUser
            val authenticatedSenderId = authUser?.uid ?: throw IllegalStateException("Sign in before sending a message")
            require(message.senderId == authenticatedSenderId) { "Message sender does not match the signed-in user" }
            println("FirebaseMessageRepository: Writing message ${message.id} to Firestore (Auth uid: $authenticatedSenderId)")

            val docMap = mutableMapOf<String, Any?>(
                "id" to message.id,
                "senderId" to authenticatedSenderId,
                "senderName" to message.senderName,
                "recipientId" to message.recipientId,
                "messageText" to message.messageText,
                "timestamp" to message.timestamp,
                "isRead" to message.isRead,
                "mediaUrl" to message.mediaUrl,
                "mediaType" to message.mediaType,
                "mediaUrls" to message.mediaUrls,
                "mediaTypes" to message.mediaTypes
            )

            collection.document(message.id).set(docMap)
            println("FirebaseMessageRepository.sendMessage SUCCESS: Created document ${message.id} in 'messages'")
        } catch (e: Exception) {
            println("FirebaseMessageRepository.sendMessage ERROR for ${message.id}: ${e.message}")
            throw e
        }
    }

    override suspend fun markAsRead(messageId: String) {
        println("FirebaseMessageRepository.markAsRead: Updating message $messageId to isRead=true")
        collection.document(messageId).update("isRead" to true)
    }

    private fun parseMessageDoc(doc: dev.gitlive.firebase.firestore.DocumentSnapshot): Message? {
        val rawMsg = runCatching { doc.data<Message>() }.getOrNull()
        if (rawMsg != null) return rawMsg

        return try {
            val id = doc.id
            val dataMap = runCatching { doc.data<Map<String, Any?>>() }.getOrNull() ?: emptyMap()

            val senderId = (dataMap["senderId"] ?: "").toString()
            val senderName = (dataMap["senderName"] ?: "").toString()
            val recipientId = (dataMap["recipientId"] ?: "").toString()
            val messageText = (dataMap["messageText"] ?: "").toString()

            val rawTime = dataMap["timestamp"]
            val timestamp = when (rawTime) {
                is Long -> rawTime
                is Double -> rawTime.toLong()
                is Number -> rawTime.toLong()
                is String -> rawTime.toLongOrNull() ?: 0L
                else -> 0L
            }

            val isRead = (dataMap["isRead"] as? Boolean) ?: false
            val mediaUrl = dataMap["mediaUrl"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val mediaType = dataMap["mediaType"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }

            @Suppress("UNCHECKED_CAST")
            val mediaUrls = (dataMap["mediaUrls"] as? List<String>) ?: emptyList()
            @Suppress("UNCHECKED_CAST")
            val mediaTypes = (dataMap["mediaTypes"] as? List<String>) ?: emptyList()

            Message(
                id = id,
                senderId = senderId,
                senderName = senderName,
                recipientId = recipientId,
                messageText = messageText,
                timestamp = timestamp,
                isRead = isRead,
                mediaUrl = mediaUrl,
                mediaType = mediaType,
                mediaUrls = mediaUrls,
                mediaTypes = mediaTypes
            )
        } catch (e: Exception) {
            println("parseMessageDoc error for ${doc.id}: ${e.message}")
            null
        }
    }
}
