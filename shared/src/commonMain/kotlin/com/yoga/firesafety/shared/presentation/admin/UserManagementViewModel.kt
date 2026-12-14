package com.yoga.firesafety.shared.presentation.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.model.TimeEntry
import com.yoga.firesafety.shared.domain.model.User
import com.yoga.firesafety.shared.domain.repository.TimesheetRepository
import com.yoga.firesafety.shared.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserManagementViewModel(
    private val userRepository: UserRepository,
    private val timesheetRepository: TimesheetRepository
) : ViewModel() {
    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser

    val activeEntries: StateFlow<List<TimeEntry>> = timesheetRepository.observeAllActiveEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        loadUsers()
        loadCurrentUser()
    }

    fun loadCurrentUser() {
        viewModelScope.launch {
            try {
                _currentUser.value = userRepository.getCurrentUser()
            } catch (_: Exception) {}
        }
    }

    fun loadUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                userRepository.getAllUsers().collect {
                    _users.value = it
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                val rawMsg = e.message ?: "Failed to load users"
                val displayMsg = if (rawMsg.contains("Access Denied")) {
                    "Access Denied: You do not have Admin privileges."
                } else {
                    rawMsg
                }
                _error.value = displayMsg
                _isLoading.value = false
            }
        }
    }

    fun promoteToAdmin(userId: String) {
        updateUserRole(userId, Role.ADMIN)
    }

    fun demoteToTechnician(userId: String) {
        updateUserRole(userId, Role.TECHNICIAN)
    }

    fun updateTechnicianSchedule(
        userId: String,
        availabilityDays: List<Int>,
        availabilityTimeZone: String?,
        availabilityStart: String?,
        availabilityEnd: String?,
        unavailableDates: List<String>,
        certifications: List<String>,
        travelBufferMinutes: Int,
        onComplete: (String?) -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                userRepository.updateTechnicianSchedule(
                    userId,
                    availabilityDays,
                    availabilityTimeZone,
                    availabilityStart,
                    availabilityEnd,
                    unavailableDates,
                    certifications,
                    travelBufferMinutes
                )
            }.onSuccess { onComplete(null) }
                .onFailure { onComplete(it.message ?: "Unable to save technician availability") }
        }
    }

    fun updateUserRole(userId: String, newRole: Role) {
        val performer = _currentUser.value
        
        // Prevent self role change
        if (performer != null) {
            val targetUser = _users.value.find { it.id == userId }
            val isSelf = userId == performer.id || (targetUser != null && targetUser.email.equals(performer.email, ignoreCase = true))
            if (isSelf) {
                _error.value = "Self-role change is not allowed. You cannot promote or demote your own account."
                return
            }
        }

        // Prevent making another user Super Admin
        if (newRole == Role.SUPER_ADMIN || newRole == Role.SUPERADMIN) {
            _error.value = "Access Denied: Promoting users to Super Admin via app is prohibited."
            return
        }

        val isPerformerSuperAdmin = performer?.role == Role.SUPER_ADMIN || performer?.role == Role.SUPERADMIN
        if (performer != null && !isPerformerSuperAdmin) {
            _error.value = "Access Denied: Only Super Admin can promote or demote user roles."
            return
        }

        viewModelScope.launch {
            try {
                userRepository.updateUserRole(userId, newRole)
            } catch (e: Exception) {
                _error.value = "Failed to update role: ${e.message}"
            }
        }
    }
}
