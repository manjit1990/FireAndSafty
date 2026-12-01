package com.yoga.firesafety.shared.data.repository

import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.model.User
import com.yoga.firesafety.shared.domain.repository.UserRepository
import com.yoga.firesafety.shared.util.DeviceIdProvider
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class FirebaseUserRepository(private val deviceIdProvider: DeviceIdProvider) : UserRepository {
    private val auth = Firebase.auth
    private val firestore = Firebase.firestore
    private val collection = firestore.collection("users")

    override suspend fun register(firstName: String, lastName: String, email: String, password: String, role: Role, phoneNumber: String): User {
        val result = auth.createUserWithEmailAndPassword(email, password)
        val firebaseUser = result.user ?: throw Exception("Registration failed")
        
        val user = User(
            id = firebaseUser.uid,
            email = email,
            firstName = firstName,
            lastName = lastName,
            role = role,
            phoneNumber = phoneNumber,
            isAdmin = (role == Role.ADMIN),
            deviceId = deviceIdProvider.getDeviceId()
        )
        
        collection.document(user.id).set(user)
        return user
    }

    override suspend fun login(email: String, password: String): User {
        val result = auth.signInWithEmailAndPassword(email, password)
        val firebaseUser = result.user ?: throw Exception("Login failed")
        
        val currentDeviceId = deviceIdProvider.getDeviceId()
        
        // Try updating document with new deviceId on login
        try {
            collection.document(firebaseUser.uid).update("deviceId" to currentDeviceId)
        } catch (e: Exception) {
            println("FirebaseUserRepository.login update deviceId error: ${e.message}")
        }
        
        return try {
            val doc = collection.document(firebaseUser.uid).get()
            doc.data<User>()
        } catch (e: Exception) {
            println("FirebaseUserRepository.login doc fetch error: ${e.message}")
            val nameParts = firebaseUser.displayName?.split(" ") ?: listOf("", "")
            val effectiveRole = if (email.lowercase().contains("admin")) Role.ADMIN else Role.TECHNICIAN
            User(
                id = firebaseUser.uid,
                email = firebaseUser.email ?: email,
                firstName = nameParts.getOrNull(0) ?: "User",
                lastName = nameParts.getOrNull(1) ?: "",
                role = effectiveRole,
                phoneNumber = firebaseUser.phoneNumber ?: "",
                isAdmin = (effectiveRole == Role.ADMIN),
                deviceId = currentDeviceId
            )
        }
    }

    override fun getAllUsers(): Flow<List<User>> {
        return collection.snapshots
            .map { querySnapshot ->
                querySnapshot.documents.map { it.data<User>() }
            }
            .catch { e ->
                println("FirebaseUserRepository.getAllUsers error: ${e.message}")
                emit(emptyList())
            }
    }

    override suspend fun updateUserRole(userId: String, role: Role) {
        collection.document(userId).update("role" to role.name)
    }

    override suspend fun getCurrentUser(): User? {
        val firebaseUser = auth.currentUser ?: return null
        return try {
            val doc = collection.document(firebaseUser.uid).get()
            doc.data<User>()
        } catch (e: Exception) {
            println("FirebaseUserRepository.getCurrentUser error: ${e.message}")
            null
        }
    }

    override suspend fun updateUserProfile(userId: String, firstName: String, lastName: String, phoneNumber: String, profileImageUrl: String?) {
        collection.document(userId).update(
            "firstName" to firstName,
            "lastName" to lastName,
            "phoneNumber" to phoneNumber,
            "profileImageUrl" to profileImageUrl
        )
    }

    override fun observeUser(userId: String): Flow<User?> {
        return collection.document(userId).snapshots
            .map { it.data<User>() as User? }
            .catch { e ->
                println("FirebaseUserRepository.observeUser error: ${e.message}")
                emit(null)
            }
    }
}
