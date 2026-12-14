package com.yoga.firesafety.web

import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.repository.SessionRepository
import com.yoga.firesafety.shared.domain.repository.UserSession
import kotlinx.browser.window

class WebSessionRepository : SessionRepository {
    override suspend fun getSession(): UserSession? {
        val storage = window.localStorage
        val userId = storage.getItem(USER_ID_KEY)?.takeIf(String::isNotBlank) ?: return null
        val email = storage.getItem(EMAIL_KEY) ?: return null
        val roleName = storage.getItem(ROLE_KEY) ?: return null
        val role = Role.entries.firstOrNull { it.name == roleName } ?: return null

        return UserSession(
            userId = userId,
            email = email,
            firstName = storage.getItem(FIRST_NAME_KEY)?.ifBlank { null },
            lastName = storage.getItem(LAST_NAME_KEY)?.ifBlank { null },
            role = role,
            token = storage.getItem(TOKEN_KEY) ?: SESSION_TOKEN
        )
    }

    override suspend fun saveSession(
        userId: String,
        email: String,
        firstName: String?,
        lastName: String?,
        role: Role,
        token: String
    ) {
        val storage = window.localStorage
        storage.removeItem(USER_ID_KEY)
        storage.setItem(EMAIL_KEY, email)
        firstName?.let { storage.setItem(FIRST_NAME_KEY, it) } ?: storage.removeItem(FIRST_NAME_KEY)
        lastName?.let { storage.setItem(LAST_NAME_KEY, it) } ?: storage.removeItem(LAST_NAME_KEY)
        storage.setItem(ROLE_KEY, role.name)
        storage.setItem(TOKEN_KEY, token)
        storage.setItem(USER_ID_KEY, userId)
    }

    override suspend fun clearSession() {
        val storage = window.localStorage
        listOf(USER_ID_KEY, EMAIL_KEY, FIRST_NAME_KEY, LAST_NAME_KEY, ROLE_KEY, TOKEN_KEY)
            .forEach(storage::removeItem)
    }

    private companion object {
        const val SESSION_TOKEN = "firebase_token"
        const val USER_ID_KEY = "firesafety.session.userId"
        const val EMAIL_KEY = "firesafety.session.email"
        const val FIRST_NAME_KEY = "firesafety.session.firstName"
        const val LAST_NAME_KEY = "firesafety.session.lastName"
        const val ROLE_KEY = "firesafety.session.role"
        const val TOKEN_KEY = "firesafety.session.token"
    }
}
