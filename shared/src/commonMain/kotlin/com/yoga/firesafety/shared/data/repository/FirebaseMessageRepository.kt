package com.yoga.firesafety.shared.data.repository

import com.yoga.firesafety.shared.domain.model.Message
import com.yoga.firesafety.shared.domain.repository.MessageRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class FirebaseMessageRepository : MessageRepository {
    private val firestore = Firebase.firestore
    private val collection = firestore.collection("messages")

    override fun observeMessages(userId: String): Flow<List<Message>> {
        return collection.snapshots
            .map { querySnapshot ->
                querySnapshot.documents.map { doc -> doc.data<Message>() }
                    .filter {
                        it.recipientId == "ALL" ||
                        it.recipientId == "ADMIN" ||
                        it.recipientId == userId ||
                        it.senderId == userId ||
                        it.senderId == "ADMIN"
                    }
                    .sortedBy { it.timestamp }
            }
            .catch { e ->
                println("FirebaseMessageRepository.observeMessages error: ${e.message}")
                emit(emptyList())
            }
    }

    override suspend fun sendMessage(message: Message) {
        try {
            val authUser = Firebase.auth.currentUser
            println("FirebaseMessageRepository: Attempting to write message ${message.id} (Auth user: ${authUser?.uid ?: "UNAUTHENTICATED"})")

            collection.document(message.id).set(
                mapOf(
                    "id" to message.id,
                    "senderId" to message.senderId,
                    "senderName" to message.senderName,
                    "recipientId" to message.recipientId,
                    "messageText" to message.messageText,
                    "timestamp" to message.timestamp,
                    "isRead" to message.isRead
                )
            )
            println("FirebaseMessageRepository.sendMessage SUCCESS: Created document ${message.id} in 'messages' collection")
        } catch (e: Exception) {
            println("FirebaseMessageRepository.sendMessage ERROR for ${message.id}: ${e.message}")
            throw e
        }
    }

    override suspend fun markAsRead(messageId: String) {
        try {
            collection.document(messageId).update("isRead" to true)
        } catch (e: Exception) {}
    }
}
