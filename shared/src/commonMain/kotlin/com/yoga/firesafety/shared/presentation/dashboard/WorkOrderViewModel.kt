package com.yoga.firesafety.shared.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.repository.WorkOrderRepository
import com.yoga.firesafety.shared.domain.model.TimeEntry
import com.yoga.firesafety.shared.domain.repository.TimesheetRepository
import com.yoga.firesafety.shared.domain.repository.MessageRepository
import com.yoga.firesafety.shared.domain.repository.UserRepository
import com.yoga.firesafety.shared.domain.model.User
import com.yoga.firesafety.shared.domain.model.Message
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.LocalDate

class WorkOrderViewModel(
    private val repository: WorkOrderRepository,
    private val timesheetRepository: TimesheetRepository,
    private val messageRepository: MessageRepository,
    private val userRepository: UserRepository
) : ViewModel() {
    val activeEntries: StateFlow<List<TimeEntry>> = timesheetRepository.observeAllActiveEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = userRepository.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex: StateFlow<Int> = _selectedTabIndex

    private val _selectedDate = MutableStateFlow<LocalDate?>(null)
    val selectedDate: StateFlow<LocalDate?> = _selectedDate

    fun updateSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    private val _assignmentState = MutableStateFlow<AssignmentState>(AssignmentState.Idle)
    val assignmentState: StateFlow<AssignmentState> = _assignmentState

    private val _technicianId = MutableStateFlow<String?>(null)
    
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<Message>> = _technicianId
        .filterNotNull()
        .flatMapLatest { id -> messageRepository.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun sendMessage(senderId: String, senderName: String, recipientId: String, text: String) {
        viewModelScope.launch {
            try {
                val msg = Message(
                    id = "MSG-" + Clock.System.now().toEpochMilliseconds(),
                    senderId = senderId,
                    senderName = senderName,
                    recipientId = recipientId,
                    messageText = text,
                    timestamp = Clock.System.now().toEpochMilliseconds(),
                    isRead = false
                )
                println("ViewModel sending message from $senderName ($senderId) to $recipientId: $text")
                messageRepository.sendMessage(msg)
                println("ViewModel message sent successfully!")
            } catch (e: Exception) {
                println("ViewModel sendMessage failed: ${e.message}")
            }
        }
    }
    
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val technicianWorkOrders: StateFlow<List<WorkOrder>> = _technicianId
        .filterNotNull()
        .flatMapLatest { id -> repository.getWorkOrdersForTechnician(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workOrders: StateFlow<List<WorkOrder>> = repository.getWorkOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTechnicianFilter(id: String) {
        _technicianId.value = id
    }

    fun updateSelectedTab(index: Int) {
        _selectedTabIndex.value = index
    }

    fun getWorkOrdersForTechnician(technicianId: String): StateFlow<List<WorkOrder>> {
        setTechnicianFilter(technicianId)
        return technicianWorkOrders
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshWorkOrders()
        }
    }

    fun createOrder(order: WorkOrder) {
        viewModelScope.launch {
            repository.createWorkOrder(order)
        }
    }

    fun assignOrder(
        orderId: String,
        technicianId: String,
        technicianName: String,
        technicianPhoneNumber: String?,
        scheduledAt: String?,
        scheduledEnd: String?,
        assignedAt: String,
        assignedById: String?,
        assignedByName: String?,
        emergencyContacts: List<com.yoga.firesafety.shared.domain.model.EmergencyContact> = emptyList(),
        assignedTechnicians: List<com.yoga.firesafety.shared.domain.model.AssignedTechnician> = emptyList()
    ) {
        viewModelScope.launch {
            _assignmentState.value = AssignmentState.Loading
            try {
                repository.assignWorkOrder(
                    id = orderId,
                    technicianId = technicianId,
                    technicianName = technicianName,
                    technicianPhoneNumber = technicianPhoneNumber,
                    scheduledAt = scheduledAt,
                    scheduledEnd = scheduledEnd,
                    assignedAt = assignedAt,
                    assignedById = assignedById,
                    assignedByName = assignedByName,
                    emergencyContacts = emergencyContacts,
                    assignedTechnicians = assignedTechnicians
                )
                _assignmentState.value = AssignmentState.Success
            } catch (e: Exception) {
                _assignmentState.value = AssignmentState.Error(e.message ?: "Unable to assign work order")
            }
        }
    }

    fun clearAssignmentState() {
        _assignmentState.value = AssignmentState.Idle
    }

    fun startVisit(orderId: String) {
        viewModelScope.launch {
            try {
                repository.startVisit(orderId)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun completeVisit(
        orderId: String,
        notes: String?,
        photos: List<String>,
        videos: List<String>,
        questions: Map<String, String>,
        completedAt: String
    ) {
        viewModelScope.launch {
            try {
                repository.completeVisit(orderId, notes, photos, videos, questions, completedAt)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }
}

sealed class AssignmentState {
    object Idle : AssignmentState()
    object Loading : AssignmentState()
    object Success : AssignmentState()
    data class Error(val message: String) : AssignmentState()
}
