package com.chefos.app.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessTest {
    @Test fun adminHasEveryPermission() {
        Permission.values().forEach { permission ->
            assertTrue("Admin should have $permission", Access.can(Role.ADMIN, permission))
        }
    }

    @Test fun chefCanRunKitchenAndViewOperationalFinanceButCannotAdminister() {
        val allowed = setOf(
            Permission.OPERATE,
            Permission.MANAGE_MASTER,
            Permission.PURCHASE,
            Permission.ADJUST_STOCK,
            Permission.APPROVE_WASTE,
            Permission.RECORD_SALES,
            Permission.VIEW_FINANCE
        )
        Permission.values().forEach { permission ->
            assertEquals("Unexpected Chef access for $permission", permission in allowed,
                Access.can(Role.CHEF, permission))
        }
        assertFalse(Access.can(Role.CHEF, Permission.MANAGE_USERS))
        assertFalse(Access.can(Role.CHEF, Permission.BACKUP_RESTORE))
        assertFalse(Access.can(Role.CHEF, Permission.MANAGE_LABOUR))
    }

    @Test fun staffCanOperateButCannotAccessManagementOrFinancialPermissions() {
        Permission.values().forEach { permission ->
            assertEquals("Unexpected Staff access for $permission",
                permission == Permission.OPERATE, Access.can(Role.STAFF, permission))
        }
    }
}
