package com.yoga.firesafety.shared.domain.repository

import com.yoga.firesafety.shared.domain.model.AssignedTechnician
import com.yoga.firesafety.shared.domain.model.EmergencyContact
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.WorkOrderNote
import com.yoga.firesafety.shared.domain.model.WorkOrderStatus
import kotlinx.coroutines.flow.Flow

interface WorkOrderRepository {
    fun getWorkOrders(): Flow<List<WorkOrder>>
    fun getWorkOrderNotes(orderId: String): Flow<List<WorkOrderNote>>
    suspend fun saveWorkOrderNote(orderId: String, note: WorkOrderNote)
    suspend fun refreshWorkOrders()
    suspend fun updateStatus(id: String, status: WorkOrderStatus)
    suspend fun createWorkOrder(order: WorkOrder)
    suspend fun assignWorkOrder(
        id: String,
        technicianId: String,
        technicianName: String,
        technicianPhoneNumber: String?,
        scheduledAt: String?,
        scheduledEnd: String?,
        assignedAt: String,
        assignedById: String?,
        assignedByName: String?,
        emergencyContacts: List<EmergencyContact> = emptyList(),
        assignedTechnicians: List<AssignedTechnician> = emptyList(),
        scheduledStartEpochMs: Long? = null,
        scheduledEndEpochMs: Long? = null,
        scheduledTimeZone: String? = null
    )
    fun getWorkOrdersForTechnician(technicianId: String): Flow<List<WorkOrder>>
    suspend fun startVisit(orderId: String)
    suspend fun completeVisit(
        orderId: String,
        notes: String?,
        photos: List<String>,
        videos: List<String>,
        questions: Map<String, String>,
        completedAt: String
    )
    suspend fun saveInspectionForm(
        orderId: String,
        formType: String,
        formData: Map<String, String>
    )
}
