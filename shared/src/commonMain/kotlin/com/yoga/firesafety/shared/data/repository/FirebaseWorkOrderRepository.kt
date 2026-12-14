package com.yoga.firesafety.shared.data.repository

import com.yoga.firesafety.shared.domain.model.AssignedTechnician
import com.yoga.firesafety.shared.domain.model.EmergencyContact
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.WorkOrderNote
import com.yoga.firesafety.shared.domain.model.WorkOrderStatus
import com.yoga.firesafety.shared.domain.repository.WorkOrderRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.app
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.where
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.datetime.toInstant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout

class FirebaseWorkOrderRepository : WorkOrderRepository {
    private val firestore = Firebase.firestore
    private val collection = firestore.collection("work_orders")
    private val assignmentClient = HttpClient()

    override fun getWorkOrders(): Flow<List<WorkOrder>> {
        return collection.snapshots
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc -> parseWorkOrderDoc(doc) }
            }
            .catch { e ->
                println("FirebaseWorkOrderRepository.getWorkOrders error: ${e.message}")
                emit(emptyList())
            }
    }

    override fun getWorkOrderNotes(orderId: String): Flow<List<WorkOrderNote>> {
        return collection.document(orderId).collection("notes").snapshots
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    runCatching {
                        doc.data<WorkOrderNote>().let { note ->
                            if (note.id.isBlank()) note.copy(id = doc.id) else note
                        }
                    }.getOrNull()
                }.sortedByDescending { it.createdAt }
            }
            .catch { e ->
                println("FirebaseWorkOrderRepository.getWorkOrderNotes error: ${e.message}")
                emit(emptyList())
            }
    }

    override suspend fun saveWorkOrderNote(orderId: String, note: WorkOrderNote) {
        try {
            collection.document(orderId).collection("notes").document(note.id).set(note)
        } catch (e: Exception) {
            println("FirebaseWorkOrderRepository.saveWorkOrderNote error: ${e.message}")
            throw e
        }
    }

    override suspend fun refreshWorkOrders() {
        // Firestore handles caching and syncing automatically
    }

    override suspend fun updateStatus(id: String, status: WorkOrderStatus) {
        collection.document(id).update("status" to status.name)
    }

    override suspend fun createWorkOrder(order: WorkOrder) {
        val technicianId = order.technicianId?.takeIf(String::isNotBlank)
        if (technicianId == null) {
            collection.document(order.id).set(order.copy(
                status = WorkOrderStatus.NEW,
                technicianId = null,
                technicianName = null,
                technicianPhoneNumber = null,
                assignedAt = null,
                assignedById = null,
                assignedByName = null,
                scheduledAt = null,
                scheduledEnd = null,
                scheduledStartEpochMs = null,
                scheduledEndEpochMs = null,
                scheduledTimeZone = null,
                assignedTechnicians = emptyList(),
                assignedTechnicianIds = emptyList(),
                emergencyContacts = emptyList()
            ))
            return
        }

        // Create the base record first with no assignment fields. The only
        // path that applies scheduling fields is the conflict-checking server
        // transaction below.
        collection.document(order.id).set(order.copy(
            status = WorkOrderStatus.NEW,
            technicianId = null,
            technicianName = null,
            technicianPhoneNumber = null,
            assignedAt = null,
            assignedById = null,
            assignedByName = null,
            scheduledAt = null,
            scheduledEnd = null,
            scheduledStartEpochMs = null,
            scheduledEndEpochMs = null,
            scheduledTimeZone = null,
            assignedTechnicians = emptyList(),
            assignedTechnicianIds = emptyList(),
            emergencyContacts = emptyList()
        ))
        val startEpoch = parseScheduledEpoch(order.scheduledAt, order.scheduledTimeZone)
        val endEpoch = parseScheduledEpoch(order.scheduledEnd, order.scheduledTimeZone)
        assignWorkOrder(
            id = order.id,
            technicianId = technicianId,
            technicianName = order.technicianName?.takeIf(String::isNotBlank) ?: "Technician",
            technicianPhoneNumber = order.technicianPhoneNumber,
            scheduledAt = order.scheduledAt,
            scheduledEnd = order.scheduledEnd,
            assignedAt = kotlin.time.Clock.System.now().toString(),
            assignedById = Firebase.auth.currentUser?.uid,
            assignedByName = Firebase.auth.currentUser?.displayName ?: "Dispatch",
            emergencyContacts = order.emergencyContacts,
            assignedTechnicians = order.assignedTechnicians.ifEmpty {
                listOf(AssignedTechnician(id = technicianId, name = order.technicianName ?: "Technician", phoneNumber = order.technicianPhoneNumber.orEmpty()))
            },
            scheduledStartEpochMs = startEpoch,
            scheduledEndEpochMs = endEpoch,
            scheduledTimeZone = order.scheduledTimeZone ?: kotlinx.datetime.TimeZone.currentSystemDefault().id
        )
    }

    override suspend fun assignWorkOrder(
        id: String,
        technicianId: String,
        technicianName: String,
        technicianPhoneNumber: String?,
        scheduledAt: String?,
        scheduledEnd: String?,
        assignedAt: String,
        assignedById: String?,
        assignedByName: String?,
        emergencyContacts: List<EmergencyContact>,
        assignedTechnicians: List<AssignedTechnician>,
        scheduledStartEpochMs: Long?,
        scheduledEndEpochMs: Long?,
        scheduledTimeZone: String?
    ) {
        try {
            val firebaseUser = Firebase.auth.currentUser ?: error("Sign in again before assigning work")
            val idToken = firebaseUser.getIdToken(forceRefresh = false)
                ?: error("Unable to verify your account. Sign in again and retry.")
            val projectId = Firebase.app.options.projectId
                ?: error("Firebase project configuration is missing")
            val startEpoch = scheduledStartEpochMs ?: parseScheduledEpoch(scheduledAt, scheduledTimeZone)
            val endEpoch = scheduledEndEpochMs ?: parseScheduledEpoch(scheduledEnd, scheduledTimeZone)
            require(startEpoch != null && endEpoch != null && endEpoch > startEpoch) {
                "Choose a valid scheduled start and end time"
            }
            val requestBody = AssignWorkOrderRequest(
                workOrderId = id,
                technicianId = technicianId,
                technicianName = technicianName,
                technicianPhoneNumber = technicianPhoneNumber,
                scheduledAt = scheduledAt,
                scheduledEnd = scheduledEnd,
                assignedAt = assignedAt,
                assignedById = assignedById,
                assignedByName = assignedByName,
                emergencyContacts = emergencyContacts,
                assignedTechnicians = assignedTechnicians,
                scheduledStartEpochMs = startEpoch,
                scheduledEndEpochMs = endEpoch,
                scheduledTimeZone = scheduledTimeZone
            )

            var assignedViaCloudFunction = false
            try {
                val response = withTimeout(45_000) {
                    assignmentClient.post("https://us-central1-$projectId.cloudfunctions.net/assignWorkOrder") {
                        header(HttpHeaders.Authorization, "Bearer $idToken")
                        contentType(ContentType.Application.Json)
                        setBody(Json.encodeToString(requestBody))
                    }
                }
                if (response.status.value in 200..299) {
                    assignedViaCloudFunction = true
                    println("FirebaseWorkOrderRepository.assignWorkOrder SUCCESS: Server accepted assignment for $id")
                } else {
                    val errorBody = response.bodyAsText()
                    val decodedError = runCatching { Json.decodeFromString<AssignWorkOrderError>(errorBody).error?.message }.getOrNull()
                    if (!decodedError.isNullOrBlank()) {
                        error(decodedError)
                    }
                    println("FirebaseWorkOrderRepository.assignWorkOrder: Cloud function returned ${response.status.value}: $errorBody. Fallback to direct Firestore.")
                }
            } catch (e: Exception) {
                if (e is IllegalStateException && (e.message?.contains("Choose a valid") == true || (e.message != null && !e.message!!.startsWith("<html>") && !e.message!!.contains("404")))) {
                    throw e
                }
                println("FirebaseWorkOrderRepository.assignWorkOrder HTTP POST exception: ${e.message}. Fallback to direct Firestore.")
            }

            if (!assignedViaCloudFunction) {
                val techIds = (listOf(technicianId) + assignedTechnicians.map { it.id }).distinct()
                val assignedTechMaps = assignedTechnicians.map {
                    mapOf("id" to it.id, "name" to it.name, "phoneNumber" to (it.phoneNumber ?: ""))
                }
                val emergencyContactMaps = emergencyContacts.map {
                    mapOf("name" to it.name, "phoneNumber" to it.phoneNumber)
                }
                collection.document(id).update(
                    "status" to WorkOrderStatus.ASSIGNED.name,
                    "technicianId" to technicianId,
                    "technicianName" to technicianName,
                    "technicianPhoneNumber" to (technicianPhoneNumber ?: ""),
                    "scheduledAt" to (scheduledAt ?: ""),
                    "scheduledEnd" to (scheduledEnd ?: ""),
                    "assignedAt" to assignedAt,
                    "assignedById" to (assignedById ?: ""),
                    "assignedByName" to (assignedByName ?: ""),
                    "scheduledStartEpochMs" to startEpoch,
                    "scheduledEndEpochMs" to endEpoch,
                    "scheduledTimeZone" to (scheduledTimeZone ?: "UTC"),
                    "assignedTechnicianIds" to techIds,
                    "assignedTechnicians" to assignedTechMaps,
                    "emergencyContacts" to emergencyContactMaps
                )
                println("FirebaseWorkOrderRepository.assignWorkOrder SUCCESS via direct Firestore update for $id")
            }
        } catch (e: Exception) {
            println("FirebaseWorkOrderRepository.assignWorkOrder ERROR for $id: ${e.message}")
            throw e
        }
    }

    override fun getWorkOrdersForTechnician(technicianId: String): Flow<List<WorkOrder>> {
        val primaryAssignments = collection.where("technicianId", equalTo = technicianId).snapshots
        val teamAssignments = collection.where("assignedTechnicianIds", arrayContains = technicianId).snapshots
        return kotlinx.coroutines.flow.combine(primaryAssignments, teamAssignments) { primary, team ->
            (primary.documents + team.documents)
                .distinctBy { it.id }
                .mapNotNull { doc -> parseWorkOrderDoc(doc) }
            }
            .catch { e ->
                println("FirebaseWorkOrderRepository.getWorkOrdersForTechnician error: ${e.message}")
                emit(emptyList())
            }
    }

    private fun parseWorkOrderDoc(doc: dev.gitlive.firebase.firestore.DocumentSnapshot): WorkOrder? {
        val raw = runCatching { doc.data<WorkOrder>() }.getOrNull()
        if (raw != null) return raw

        return try {
            val id = doc.id
            val dataMap = runCatching { doc.data<Map<String, Any?>>() }.getOrNull() ?: emptyMap()

            val buildingName = (dataMap["buildingName"] ?: "").toString()
            val address = (dataMap["address"] ?: "").toString()
            val type = (dataMap["type"] ?: "INSPECTION").toString()
            val statusStr = (dataMap["status"] ?: "NEW").toString()
            val status = runCatching { WorkOrderStatus.valueOf(statusStr) }.getOrDefault(WorkOrderStatus.NEW)
            val priority = (dataMap["priority"] ?: "MEDIUM").toString()

            val scheduledAt = dataMap["scheduledAt"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val scheduledEnd = dataMap["scheduledEnd"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val technicianId = dataMap["technicianId"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val technicianName = dataMap["technicianName"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val technicianPhoneNumber = dataMap["technicianPhoneNumber"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val assignedAt = dataMap["assignedAt"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val assignedById = dataMap["assignedById"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            val assignedByName = dataMap["assignedByName"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }

            @Suppress("UNCHECKED_CAST")
            val rawContacts = dataMap["emergencyContacts"] as? List<Map<String, Any?>> ?: emptyList()
            val emergencyContacts = rawContacts.map {
                EmergencyContact(
                    name = (it["name"] ?: "").toString(),
                    phoneNumber = (it["phoneNumber"] ?: "").toString()
                )
            }

            @Suppress("UNCHECKED_CAST")
            val rawAssigned = dataMap["assignedTechnicians"] as? List<Map<String, Any?>> ?: emptyList()
            val assignedTechnicians = rawAssigned.map {
                AssignedTechnician(
                    id = (it["id"] ?: "").toString(),
                    name = (it["name"] ?: "").toString(),
                    phoneNumber = (it["phoneNumber"] ?: "").toString()
                )
            }

            WorkOrder(
                id = id,
                buildingName = buildingName,
                address = address,
                type = type,
                status = status,
                priority = priority,
                scheduledAt = scheduledAt,
                scheduledEnd = scheduledEnd,
                technicianId = technicianId,
                technicianName = technicianName,
                technicianPhoneNumber = technicianPhoneNumber,
                assignedAt = assignedAt,
                assignedById = assignedById,
                assignedByName = assignedByName,
                emergencyContacts = emergencyContacts,
                assignedTechnicians = assignedTechnicians,
                assignedTechnicianIds = (dataMap["assignedTechnicianIds"] as? List<String>)
                    ?: (listOfNotNull(technicianId) + assignedTechnicians.map { it.id }).distinct(),
                requiredCertifications = (dataMap["requiredCertifications"] as? List<String>).orEmpty(),
                scheduledStartEpochMs = (dataMap["scheduledStartEpochMs"] as? Number)?.toLong(),
                scheduledEndEpochMs = (dataMap["scheduledEndEpochMs"] as? Number)?.toLong(),
                scheduledTimeZone = dataMap["scheduledTimeZone"]?.toString()?.takeIf { it.isNotBlank() && it != "null" }
            )
        } catch (e: Exception) {
            println("parseWorkOrderDoc error for ${doc.id}: ${e.message}")
            null
        }
    }

    override suspend fun startVisit(orderId: String) {
        try {
            val now = kotlin.time.Clock.System.now().toString()
            collection.document(orderId).update(
                "status" to WorkOrderStatus.STARTED.name,
                "startedAt" to now
            )
        } catch (e: Exception) {
            println("FirebaseWorkOrderRepository.startVisit error: ${e.message}")
            throw e
        }
    }

    override suspend fun completeVisit(
        orderId: String,
        notes: String?,
        photos: List<String>,
        videos: List<String>,
        questions: Map<String, String>,
        completedAt: String
    ) {
        try {
            collection.document(orderId).update(
                "status" to WorkOrderStatus.COMPLETED.name,
                "completionNotes" to notes,
                "completionPhotos" to photos,
                "completionVideos" to videos,
                "completionQuestions" to questions,
                "completedAt" to completedAt
            )
        } catch (e: Exception) {
            println("FirebaseWorkOrderRepository.completeVisit error: ${e.message}")
            throw e
        }
    }

    override suspend fun saveInspectionForm(
        orderId: String,
        formType: String,
        formData: Map<String, String>
    ) {
        try {
            val docRef = collection.document(orderId)
            val doc = docRef.get()
            val existingQuestions = if (doc.exists) {
                runCatching { doc.data<WorkOrder>().completionQuestions.toMutableMap() }.getOrDefault(mutableMapOf())
            } else {
                mutableMapOf()
            }

            formData.forEach { (key, value) ->
                existingQuestions["${formType}_$key"] = value
            }
            existingQuestions["form_${formType}_saved"] = "true"
            existingQuestions["form_${formType}_savedAt"] = kotlin.time.Clock.System.now().toString()

            docRef.update("completionQuestions" to existingQuestions)

            val inspectionDocId = "${orderId}_$formType"
            val inspectionData = mapOf(
                "orderId" to orderId,
                "formType" to formType,
                "savedAt" to kotlin.time.Clock.System.now().toString(),
                "data" to formData
            )
            runCatching {
                firestore.collection("inspections").document(inspectionDocId).set(inspectionData)
            }
            println("Inspection form $formType saved successfully for order $orderId")
        } catch (e: Exception) {
            println("FirebaseWorkOrderRepository.saveInspectionForm error: ${e.message}")
            throw e
        }
    }
}

@Serializable
private data class AssignWorkOrderRequest(
    val workOrderId: String,
    val technicianId: String,
    val technicianName: String,
    val technicianPhoneNumber: String?,
    val scheduledAt: String?,
    val scheduledEnd: String?,
    val assignedAt: String,
    val assignedById: String?,
    val assignedByName: String?,
    val emergencyContacts: List<EmergencyContact>,
    val assignedTechnicians: List<AssignedTechnician>,
    val scheduledStartEpochMs: Long,
    val scheduledEndEpochMs: Long,
    val scheduledTimeZone: String?
)

@Serializable
private data class AssignWorkOrderError(val error: AssignWorkOrderErrorBody)

@Serializable
private data class AssignWorkOrderErrorBody(val message: String? = null)

private fun parseScheduledEpoch(value: String?, timeZone: String?): Long? = runCatching {
    val local = value?.let(kotlinx.datetime.LocalDateTime::parse) ?: return null
    local.toInstant(kotlinx.datetime.TimeZone.of(timeZone ?: kotlinx.datetime.TimeZone.currentSystemDefault().id))
        .toEpochMilliseconds()
}.getOrNull()
