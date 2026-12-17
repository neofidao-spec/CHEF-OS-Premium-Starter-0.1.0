package com.chefos.app.domain.auth

enum class Role(val label: String) { ADMIN("Admin"), CHEF("Chef"), STAFF("Staf") }

enum class Permission {
    /** Daily kitchen work: receiving, transfers, production, waste requests, tasks, safety. */
    OPERATE,
    MANAGE_MASTER,
    PURCHASE,
    ADJUST_STOCK,
    APPROVE_WASTE,
    RECORD_SALES,
    VIEW_FINANCE,
    MANAGE_LABOUR,
    MANAGE_USERS,
    BACKUP_RESTORE
}

data class UserSession(val userId: Long, val name: String, val role: Role) {
    fun can(permission: Permission): Boolean = Access.can(role, permission)
}

object Access {
    private val chef = setOf(
        Permission.OPERATE, Permission.MANAGE_MASTER, Permission.PURCHASE, Permission.ADJUST_STOCK,
        Permission.APPROVE_WASTE, Permission.RECORD_SALES, Permission.VIEW_FINANCE
    )

    fun can(role: Role, permission: Permission): Boolean = when (role) {
        Role.ADMIN -> true
        Role.CHEF -> permission in chef
        Role.STAFF -> permission == Permission.OPERATE
    }
}
