package com.yoga.firesafety.web

import com.yoga.firesafety.shared.db.FireSafetyDatabase
import com.yoga.firesafety.shared.domain.model.TimeEntry
import kotlinx.browser.window
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/** Imports timesheets created by the previous browser-local-only version. New
 * entries use the shared SQLDelight cache plus Firestore sync path. */
object WebTimesheetMigration {
    suspend fun importLegacyEntries(database: FireSafetyDatabase) {
        val legacyEntries = runCatching {
            val stored = window.localStorage.getItem(STORAGE_KEY) ?: return
            json.decodeFromString<List<TimeEntry>>(stored)
        }.getOrElse { error ->
            println("Unable to read saved browser timesheets: ${error.message}")
            return
        }

        val queries = database.fireSafetyDatabaseQueries
        legacyEntries.forEach { entry ->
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
        window.localStorage.removeItem(STORAGE_KEY)
        println("Imported ${legacyEntries.size} legacy browser timesheet entries into the shared offline cache")
    }

    private const val STORAGE_KEY = "firesafety.timesheets.v1"
    private val json = Json { ignoreUnknownKeys = true }
}
