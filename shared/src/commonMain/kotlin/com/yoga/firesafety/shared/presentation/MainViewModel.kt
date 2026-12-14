package com.yoga.firesafety.shared.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoga.firesafety.shared.domain.repository.SessionRepository
import com.yoga.firesafety.shared.domain.repository.UserRepository
import com.yoga.firesafety.shared.domain.repository.UserSession
import com.yoga.firesafety.shared.util.DeviceIdProvider
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainViewModel(
    private val sessionRepository: SessionRepository,
    private val userRepository: UserRepository,
    private val deviceIdProvider: DeviceIdProvider
) : ViewModel() {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState
    
    private var monitoringJob: Job? = null

    init {
        checkSession()
    }

    private fun checkSession() {
        viewModelScope.launch {
            try {
                val currentSession = withTimeoutOrNull(SESSION_CHECK_TIMEOUT_MS) {
                    val firebaseUser = Firebase.auth.authStateChanged.first() ?: return@withTimeoutOrNull null
                    restoreSession(firebaseUser.uid)
                }

                if (currentSession != null) {
                    activateSession(currentSession)
                } else {
                    sessionRepository.clearSession()
                    _authState.value = AuthState.Unauthenticated
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                try {
                    sessionRepository.clearSession()
                } catch (ignored: Exception) {
                }
                _authState.value = AuthState.Unauthenticated
            }
        }
    }

    private suspend fun restoreSession(firebaseUserId: String): UserSession? {
        val cachedSession = sessionRepository.getSession()
        if (cachedSession?.userId == firebaseUserId) return cachedSession

        val user = userRepository.getCurrentUser()?.takeIf { it.id == firebaseUserId } ?: return null
        return UserSession(
            userId = user.id,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            role = user.role,
            token = "firebase_token"
        ).also { session ->
            sessionRepository.saveSession(
                session.userId,
                session.email,
                session.firstName,
                session.lastName,
                session.role,
                session.token
            )
        }
    }

    private fun activateSession(session: UserSession) {
        _authState.value = AuthState.Authenticated(session)
        startMonitoring(session.userId)
    }

    fun onAuthenticationCompleted() {
        viewModelScope.launch {
            try {
                val firebaseUser = Firebase.auth.currentUser
                    ?: Firebase.auth.authStateChanged.first()
                val session = firebaseUser?.let { restoreSession(it.uid) }
                if (session != null) {
                    activateSession(session)
                } else {
                    _authState.value = AuthState.Unauthenticated
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _authState.value = AuthState.Unauthenticated
            }
        }
    }

    private fun startMonitoring(userId: String) {
        monitoringJob?.cancel()
        monitoringJob = viewModelScope.launch {
            val currentDeviceId = deviceIdProvider.getDeviceId()
            var isFirstEmission = true
            userRepository.observeUser(userId)
                .filterNotNull()
                .collect { user ->
                    if (isFirstEmission) {
                        isFirstEmission = false
                        // On first emission, sync deviceId in DB if needed without triggering logout
                        if (user.deviceId != currentDeviceId) {
                            runCatching {
                                userRepository.updateUserProfile(
                                    user.id,
                                    user.firstName,
                                    user.lastName,
                                    user.phoneNumber,
                                    user.profileImageUrl
                                )
                            }
                        }
                    } else {
                        // Only logout if another device subsequently signs in and changes the DB deviceId
                        if (user.deviceId != null && user.deviceId != currentDeviceId) {
                            println("Device mismatch detected! DB: ${user.deviceId}, Current: $currentDeviceId. Auto logging out...")
                            logout()
                        }
                    }
                }
        }
    }

    fun logout() {
        monitoringJob?.cancel()
        viewModelScope.launch {
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                println("Logout auth error: ${e.message}")
            }
            try {
                sessionRepository.clearSession()
            } catch (e: Exception) {
                println("Logout session error: ${e.message}")
            }
            _authState.value = AuthState.Unauthenticated
        }
    }

    private companion object {
        const val SESSION_CHECK_TIMEOUT_MS = 30_000L
    }
}

sealed class AuthState {
    object Loading : AuthState()
    object Unauthenticated : AuthState()
    data class Authenticated(val session: UserSession) : AuthState()
}
