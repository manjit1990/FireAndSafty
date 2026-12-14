package com.yoga.firesafety.shared.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.repository.SessionRepository
import com.yoga.firesafety.shared.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<LoginState>(LoginState.Initial)
    val uiState: StateFlow<LoginState> = _uiState

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = LoginState.Loading
            try {
                val user = userRepository.login(email, password)
                
                val effectiveRole = user.role
                
                // Save session for auto-login (Token is handled by Firebase Auth, but we cache role/name)
                sessionRepository.saveSession(user.id, email, user.firstName, user.lastName, effectiveRole, "firebase_token")
                
                _uiState.value = LoginState.Success(effectiveRole)
            } catch (e: Exception) {
                // Printing the full error to help debugging
                println("Login Error Details: ${e.message}")
                val messageLower = e.message?.lowercase() ?: ""
                val friendlyMessage = when {
                    messageLower.contains("user-not-found") -> "No user found with this email."
                    messageLower.contains("wrong-password") -> "Incorrect password. Please try again."
                    messageLower.contains("invalid-credential") -> "Invalid email or password. Please check your credentials."
                    messageLower.contains("network") -> "Network error. Please check your internet connection."
                    messageLower.contains("invalid-email") -> "Invalid email format."
                    else -> e.message ?: "Authentication failed"
                }
                _uiState.value = LoginState.Error(friendlyMessage)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionRepository.clearSession()
        }
    }
}

sealed class LoginState {
    object Initial : LoginState()
    object Loading : LoginState()
    data class Success(val role: Role) : LoginState()
    data class Error(val message: String) : LoginState()
}
