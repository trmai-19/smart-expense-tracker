package com.smartexpense.api.application.port.`in`

import com.smartexpense.api.application.dto.response.ExpenseResponseDto
import com.smartexpense.api.application.dto.response.admin.AdminStatsResponseDto
import com.smartexpense.api.application.dto.response.admin.AdminUserDto
import java.util.UUID

interface AdminUseCase {
    fun getStats(): AdminStatsResponseDto
    fun getUsers(): List<AdminUserDto>
    fun getUserExpenses(userId: UUID): List<ExpenseResponseDto>
    fun setUserLocked(adminEmail: String, userId: UUID, locked: Boolean): AdminUserDto
}
