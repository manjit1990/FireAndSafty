package com.yoga.firesafety.shared.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.repository.SessionRepository
import com.yoga.firesafety.shared.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SignupViewModel(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<SignupState>(SignupState.Initial)
    val uiState: StateFlow<SignupState> = _uiState

    fun signup(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        phoneNumber: String
    ) {
        viewModelScope.launch {
            _uiState.value = SignupState.Loading
            try {
                // Self-service signups are technicians; admins are assigned by an existing admin.
                val role = Role.TECHNICIAN
                
                val user = userRepository.register(firstName, lastName, email, password, role, phoneNumber)
                
                // Save session for auto-login
                sessionRepository.saveSession(user.id, email, user.firstName, user.lastName, user.role, "firebase_token")
                
                _uiState.value = SignupState.Success(user.role)
            } catch (e: Exception) {
                println("Signup Error Details: ${e.message}")
                val friendlyMessage = when {
                    e.message?.contains("network", ignoreCase = true) == true || 
                    e.message?.contains("unreachable", ignoreCase = true) == true ||
                    e.message?.contains("timeout", ignoreCase = true) == true -> 
                        "Network error: Please check your internet connection and try again."
                    e.message?.contains("email-already-in-use", ignoreCase = true) == true -> 
                        "This email address is already registered. Please sign in instead."
                    e.message?.contains("weak-password", ignoreCase = true) == true -> 
                        "Password is too weak. Please use at least 6 characters."
                    e.message?.contains("invalid-email", ignoreCase = true) == true -> 
                        "Please enter a valid email address."
                    else -> e.message ?: "Registration failed. Please try again."
                }
                _uiState.value = SignupState.Error(friendlyMessage)
            }
        }
    }
}

sealed class SignupState {
    object Initial : SignupState()
    object Loading : SignupState()
    data class Success(val role: Role) : SignupState()
    data class Error(val message: String) : SignupState()
}
