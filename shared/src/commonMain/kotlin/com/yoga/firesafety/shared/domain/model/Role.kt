package com.yoga.firesafety.shared.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Role {
    SUPERADMIN,
    SUPER_ADMIN,
    ADMIN,
    SUBADMIN,
    SUB_ADMIN,
    DISPATCHER,
    TECHNICIAN,
    MANAGER
}
