package com.yoga.firesafety.shared.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: Role,
    val phoneNumber: String,
    val isAdmin: Boolean = false,
    val isActive: Boolean = true,
    val profileImageUrl: String? = null,
    val deviceId: String? = null,
    /** ISO weekday numbers, 1=Monday through 7=Sunday; empty means unrestricted. */
    val availabilityDays: List<Int> = emptyList(),
    val availabilityTimeZone: String? = null,
    val availabilityStart: String? = null,
    val availabilityEnd: String? = null,
    val unavailableDates: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    val travelBufferMinutes: Int = 30
)
