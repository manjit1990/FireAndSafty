package com.yoga.firesafety.shared.data.repository

import com.yoga.firesafety.shared.db.FireSafetyDatabase
import com.yoga.firesafety.shared.db.TimeEntryEntity
import com.yoga.firesafety.shared.domain.model.TimeEntry
import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.model.TimeTrackType
import com.yoga.firesafety.shared.domain.repository.TimesheetRepository
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.where
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class TimesheetRepositoryImpl(database: FireSafetyDatabase) : TimesheetRepository {
    private val queries = database.fireSafetyDatabaseQueries
    private val firestore = Firebase.firestore
    private val collection = firestore.collection("time_entries")
    private val auth = Firebase.auth

    override suspend fun clockIn(
        userId: String,
        type: TimeTrackType,
        workOrderId: String?,
        workOrderTitle: String?,
        notes: String?
    ): TimeEntry = withContext(Dispatchers.Default) {
        requireCurrentUser(userId)
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val dateStr = getTodayDateString(nowMs)
        val id = "TE-" + nowMs

        val entry = TimeEntry(
            id = id,
            userId = userId,
            clockInTime = nowMs,
            clockOutTime = null,
            type = type,
            workOrderId = workOrderId,
            workOrderTitle = workOrderTitle,
            notes = notes,
            date = dateStr
        )

        // Save to local SQLite
        queries.insertTimeEntry(
            id = id,
            userId = userId,
            clockInTime = nowMs,
            clockOutTime = null,
            type = type.name,
            workOrderId = workOrderId,
            workOrderTitle = workOrderTitle,
            notes = notes,
            date = dateStr
        )

        // Save to Firestore DB for cross-device sync
        runCatching {
            collection.document(id).set(entry)
        }.onFailure { e ->
            println("TimesheetRepositoryImpl.clockIn firestore error: ${e.message}")
        }

        entry
    }

    override suspend fun clockOut(entryId: String, clockOutTime: Long, notes: String?) {
        withContext(Dispatchers.Default) {
            val currentUserId = auth.currentUser?.uid ?: error("Sign in before clocking out")
            val localEntry = queries.getTimeEntryById(entryId).awaitAsOneOrNull()?.toDomain()
            val entry = localEntry ?: runCatching {
                collection.document(entryId).get().takeIf { it.exists }?.data<TimeEntry>()
            }.getOrNull() ?: error("This timesheet entry is unavailable offline")
            require(entry.userId == currentUserId || currentUserCanDispatch()) {
                "You can only clock out your own timesheet entry"
            }

            if (localEntry == null) {
                queries.insertTimeEntry(
                    id = entry.id,
                    userId = entry.userId,
                    clockInTime = entry.clockInTime,
                    clockOutTime = entry.clockOutTime,
                    type = entry.type.name,
                    workOrderId = entry.workOrderId,
                    workOrderTitle = entry.workOrderTitle,
                    notes = entry.notes,
                    date = entry.date
                )
            }

            // Update local SQLite
            if (localEntry != null) {
                queries.updateClockOutWithNotes(
                    clockOutTime = clockOutTime,
                    notes = notes,
                    id = entryId
                )
            }

            // Update Firestore DB for cross-device sync
            runCatching {
                collection.document(entryId).update(
                    "clockOutTime" to clockOutTime,
                    "notes" to notes
                )
            }.onFailure { e ->
                println("TimesheetRepositoryImpl.clockOut firestore error: ${e.message}")
            }
        }
    }

    override suspend fun getActiveEntry(userId: String): TimeEntry? = withContext(Dispatchers.Default) {
        syncLocalEntries(userId)
        runCatching {
            val docSnap = collection.where("userId", equalTo = userId).get()
            docSnap.documents
                .map { it.data<TimeEntry>() }
                .filter { it.clockOutTime == null }
                .maxByOrNull { it.clockInTime }
        }.getOrNull() ?: if (canReadLocalUserEntries(userId)) {
            queries.getActiveTimeEntry(userId).awaitAsOneOrNull()?.toDomain()
        } else null
    }

    override fun observeActiveEntry(userId: String): Flow<TimeEntry?> {
        return collection.where("userId", equalTo = userId).snapshots
            .onStart { syncLocalEntries(userId) }
            .map { querySnapshot ->
                querySnapshot.documents
                    .map { doc -> doc.data<TimeEntry>() }
                    .filter { entry -> entry.clockOutTime == null }
                    .maxByOrNull { it.clockInTime }
            }
            .catch { e ->
                println("TimesheetRepositoryImpl.observeActiveEntry firestore error: ${e.message}")
                emit(withContext(Dispatchers.Default) {
                    if (canReadLocalUserEntries(userId)) queries.getActiveTimeEntry(userId).awaitAsOneOrNull()?.toDomain() else null
                })
            }
    }

    override fun observeAllActiveEntries(): Flow<List<TimeEntry>> {
        return collection.snapshots
            .onStart {
                auth.currentUser?.uid?.let { syncLocalEntries(it) }
            }
            .map { querySnapshot ->
                querySnapshot.documents
                    .map { doc -> doc.data<TimeEntry>() }
                    .filter { entry -> entry.clockOutTime == null }
                    .sortedByDescending { it.clockInTime }
            }
            .catch { e ->
                println("TimesheetRepositoryImpl.observeAllActiveEntries firestore error: ${e.message}")
                emit(withContext(Dispatchers.Default) {
                    if (currentUserCanDispatch()) {
                        queries.getAllActiveTimeEntries().awaitAsList().map { it.toDomain() }
                    } else {
                        auth.currentUser?.uid?.let { uid ->
                            queries.getActiveTimeEntry(uid).awaitAsOneOrNull()?.toDomain()?.let(::listOf)
                        }.orEmpty()
                    }
                })
            }
    }

    override fun observeTimeEntries(userId: String): Flow<List<TimeEntry>> {
        return collection.where("userId", equalTo = userId).snapshots
            .onStart { syncLocalEntries(userId) }
            .map { querySnapshot ->
                querySnapshot.documents
                    .map { doc -> doc.data<TimeEntry>() }
                    .sortedByDescending { it.clockInTime }
            }
            .catch { e ->
                println("TimesheetRepositoryImpl.observeTimeEntries firestore error: ${e.message}")
                emit(withContext(Dispatchers.Default) {
                    if (canReadLocalUserEntries(userId)) queries.getTimeEntriesForUser(userId).awaitAsList().map { it.toDomain() } else emptyList()
                })
            }
    }

    override suspend fun getTimeEntriesForDate(userId: String, date: String): List<TimeEntry> = withContext(Dispatchers.Default) {
        syncLocalEntries(userId)
        runCatching {
            collection.where("userId", equalTo = userId).where("date", equalTo = date).get().documents
                .map { it.data<TimeEntry>() }
                .sortedByDescending { it.clockInTime }
        }.getOrElse {
            if (canReadLocalUserEntries(userId)) {
                queries.getTimeEntriesForUserAndDate(userId, date).awaitAsList().map { it.toDomain() }
            } else emptyList()
        }
    }

    private fun TimeEntryEntity.toDomain(): TimeEntry {
        val trackType = try {
            TimeTrackType.valueOf(type)
        } catch (e: Exception) {
            TimeTrackType.GENERAL
        }
        return TimeEntry(
            id = id,
            userId = userId,
            clockInTime = clockInTime,
            clockOutTime = clockOutTime,
            type = trackType,
            workOrderId = workOrderId,
            workOrderTitle = workOrderTitle,
            notes = notes,
            date = date
        )
    }

    /** Uploads local-only entries left by earlier app versions/rule denials. The
     * Firestore SDK then owns its offline write queue and retries on reconnect. */
    private suspend fun syncLocalEntries(userId: String) {
        if (auth.currentUser?.uid != userId) return
        runCatching {
            val localEntries = queries.getTimeEntriesForUser(userId).awaitAsList().map { it.toDomain() }
            if (localEntries.isEmpty()) return
            val remoteEntries = collection.where("userId", equalTo = userId).get().documents
                .mapNotNull { doc -> runCatching { doc.data<TimeEntry>() }.getOrNull()?.let { it.id to it } }
                .toMap()
            localEntries.forEach { local ->
                val remote = remoteEntries[local.id]
                when {
                    remote == null -> collection.document(local.id).set(local)
                    remote.clockOutTime == null && local.clockOutTime != null -> collection.document(local.id).update(
                        "clockOutTime" to local.clockOutTime,
                        "notes" to local.notes
                    )
                    remote.notes.isNullOrBlank() && !local.notes.isNullOrBlank() -> collection.document(local.id).update("notes" to local.notes)
                }
            }
        }.onFailure { error -> println("TimesheetRepositoryImpl offline sync deferred: ${error.message}") }
    }

    private fun requireCurrentUser(userId: String) {
        require(auth.currentUser?.uid == userId) { "Timesheets can only be created for the signed-in user" }
    }

    private suspend fun canReadLocalUserEntries(userId: String): Boolean =
        auth.currentUser?.uid == userId || currentUserCanDispatch()

    private suspend fun currentUserCanDispatch(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return runCatching {
            val user = firestore.collection("users").document(uid).get()
            val role = user.get<String>("role")?.uppercase()
            val adminFlag = user.get<Boolean>("isAdmin") == true
            adminFlag || role in setOf(
                Role.SUPERADMIN.name,
                Role.SUPER_ADMIN.name,
                Role.ADMIN.name,
                Role.SUBADMIN.name,
                Role.SUB_ADMIN.name,
                Role.DISPATCHER.name
            )
        }.getOrDefault(false)
    }

    private fun getTodayDateString(epochMs: Long): String {
        val instant = Instant.fromEpochMilliseconds(epochMs)
        val localDate = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
        return localDate.toString() // YYYY-MM-DD
    }
}
