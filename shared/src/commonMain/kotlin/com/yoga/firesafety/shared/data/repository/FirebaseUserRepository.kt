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
            isAdmin = (role == Role.SUPER_ADMIN || role == Role.SUPERADMIN || role == Role.ADMIN),
            deviceId = deviceIdProvider.getDeviceId()
        )
        
        runCatching {
            collection.document(user.id).set(user)
        }
        return user
    }

    override suspend fun login(email: String, password: String): User {
        val result = auth.signInWithEmailAndPassword(email, password)
        val firebaseUser = result.user ?: throw Exception("Login failed")
        
        val currentDeviceId = deviceIdProvider.getDeviceId()
        
        runCatching {
            collection.document(firebaseUser.uid).update("deviceId" to currentDeviceId)
        }
        
        return try {
            val doc = collection.document(firebaseUser.uid).get()
            if (doc.exists) {
                parseUserDoc(doc, currentDeviceId)
            } else {
                val user = User(
                    id = firebaseUser.uid,
                    email = email,
                    firstName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    lastName = "User",
                    role = Role.TECHNICIAN,
                    phoneNumber = "",
                    isAdmin = false,
                    deviceId = currentDeviceId
                )
                runCatching { collection.document(user.id).set(user) }
                user
            }
        } catch (e: Exception) {
            User(
                id = firebaseUser.uid,
                email = email,
                firstName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                lastName = "User",
                role = Role.TECHNICIAN,
                phoneNumber = "",
                isAdmin = false,
                deviceId = currentDeviceId
            )
        }
    }

    override fun getAllUsers(): Flow<List<User>> {
        return collection.snapshots
            .map { querySnapshot ->
                querySnapshot.documents.map { doc -> parseUserDoc(doc) }
            }
            .catch { e ->
                println("FirebaseUserRepository.getAllUsers error: ${e.message}")
                emit(emptyList())
            }
    }

    override suspend fun updateUserRole(userId: String, role: Role) {
        try {
            val isAdminFlag = (role == Role.SUPER_ADMIN || role == Role.SUPERADMIN || role == Role.ADMIN)
            collection.document(userId).update(
                "role" to role.name,
                "isAdmin" to isAdminFlag
            )
        } catch (e: Exception) {
            println("updateUserRole error: ${e.message}")
        }
    }

    override suspend fun getCurrentUser(): User? {
        val firebaseUser = auth.currentUser ?: return null
        val currentDeviceId = deviceIdProvider.getDeviceId()
        return try {
            val doc = collection.document(firebaseUser.uid).get()
            if (doc.exists) {
                parseUserDoc(doc, currentDeviceId)
            } else {
                val email = firebaseUser.email ?: ""
                val user = User(
                    id = firebaseUser.uid,
                    email = email,
                    firstName = firebaseUser.displayName?.substringBefore(" ") ?: email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    lastName = firebaseUser.displayName?.substringAfter(" ", "User") ?: "User",
                    role = Role.TECHNICIAN,
                    phoneNumber = "",
                    isAdmin = false,
                    deviceId = currentDeviceId
                )
                runCatching { collection.document(user.id).set(user) }
                user
            }
        } catch (e: Exception) {
            println("FirebaseUserRepository.getCurrentUser error: ${e.message}")
            val email = firebaseUser.email ?: ""
            User(
                id = firebaseUser.uid,
                email = email,
                firstName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                lastName = "User",
                role = Role.TECHNICIAN,
                phoneNumber = "",
                isAdmin = false,
                deviceId = currentDeviceId
            )
        }
    }

    override suspend fun updateUserProfile(
        userId: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        profileImageUrl: String?
    ) {
        try {
            collection.document(userId).update(
                "firstName" to firstName,
                "lastName" to lastName,
                "phoneNumber" to phoneNumber,
                "profileImageUrl" to profileImageUrl
            )
        } catch (e: Exception) {
            println("updateUserProfile error: ${e.message}")
        }
    }

    override suspend fun updateTechnicianSchedule(
        userId: String,
        availabilityDays: List<Int>,
        availabilityTimeZone: String?,
        availabilityStart: String?,
        availabilityEnd: String?,
        unavailableDates: List<String>,
        certifications: List<String>,
        travelBufferMinutes: Int
    ) {
        require(availabilityDays.all { it in 1..7 }) { "Available weekdays must use values from 1 to 7" }
        require(travelBufferMinutes in 0..240) { "Travel buffer must be between 0 and 240 minutes" }
        collection.document(userId).update(
            "availabilityDays" to availabilityDays.distinct().sorted(),
            "availabilityTimeZone" to availabilityTimeZone?.takeIf(String::isNotBlank),
            "availabilityStart" to availabilityStart?.takeIf(String::isNotBlank),
            "availabilityEnd" to availabilityEnd?.takeIf(String::isNotBlank),
            "unavailableDates" to unavailableDates.distinct(),
            "certifications" to certifications.distinct(),
            "travelBufferMinutes" to travelBufferMinutes
        )
    }

    override fun observeUser(userId: String): Flow<User?> {
        return collection.document(userId).snapshots
            .map { doc -> if (doc.exists) parseUserDoc(doc) else null }
            .catch { emit(null) }
    }

    private fun parseUserDoc(doc: dev.gitlive.firebase.firestore.DocumentSnapshot, currentDeviceId: String? = null): User {
        val rawUser = runCatching { doc.data<User>() }.getOrNull()
        if (rawUser != null) {
            val devId = currentDeviceId ?: rawUser.deviceId
            return rawUser.copy(deviceId = devId)
        }

        val email = runCatching { doc.get<String>("email") }.getOrDefault("")
        val roleStr = runCatching { doc.get<String>("role") }.getOrNull()
        val parsedRole = parseRoleString(roleStr)
        val isAdminFlag = runCatching { doc.get<Boolean>("isAdmin") }.getOrDefault(parsedRole == Role.SUPER_ADMIN || parsedRole == Role.SUPERADMIN || parsedRole == Role.ADMIN)
        val firstName = runCatching { doc.get<String>("firstName") }.getOrDefault("")
        val lastName = runCatching { doc.get<String>("lastName") }.getOrDefault("")
        val phone = runCatching { doc.get<String>("phoneNumber") }.getOrDefault("")
        val active = runCatching { doc.get<Boolean>("isActive") }.getOrDefault(true)
        val photoUrl = runCatching { doc.get<String>("profileImageUrl") }.getOrNull()

        return User(
            id = doc.id,
            email = email,
            firstName = firstName,
            lastName = lastName,
            role = parsedRole,
            phoneNumber = phone,
            isAdmin = isAdminFlag,
            isActive = active,
            profileImageUrl = photoUrl,
            deviceId = currentDeviceId
        )
    }

    private fun parseRoleString(roleStr: String?): Role {
        if (roleStr.isNullOrBlank()) return Role.TECHNICIAN
        val clean = roleStr.uppercase().trim()
        return when {
            clean == "SUPERADMIN" || clean == "SUPER_ADMIN" || clean == "SUPER" -> Role.SUPER_ADMIN
            clean == "ADMIN" || clean == "SUBADMIN" || clean == "SUB_ADMIN" -> Role.ADMIN
            clean == "DISPATCHER" -> Role.DISPATCHER
            clean == "MANAGER" -> Role.MANAGER
            else -> Role.TECHNICIAN
        }
    }
}
