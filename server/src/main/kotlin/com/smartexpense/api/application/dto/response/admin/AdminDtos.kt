package com.smartexpense.api.application.dto.response.admin

import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

/** Số liệu tổng quan toàn hệ thống cho trang Dashboard của admin. */
data class AdminStatsResponseDto(
    val totalUsers: Long,
    val lockedUsers: Long,
    val newUsersLast7Days: Long,
    val totalExpenses: Long,
    val expensesLast7Days: Long,
    val totalAmount: BigDecimal,
    val topCategories: List<AdminCategoryStatDto>
)

data class AdminCategoryStatDto(
    val category: String,
    val expenseCount: Long,
    val totalAmount: BigDecimal
)

/** Một dòng trong bảng quản lý người dùng. Không bao giờ trả về passwordHash. */
data class AdminUserDto(
    val id: UUID,
    val email: String,
    val displayName: String,
    val role: String,
    val locked: Boolean,
    val monthlyBudget: BigDecimal?,
    val streakDays: Int,
    val createdAt: LocalDateTime?,
    val expenseCount: Long,
    val totalAmount: BigDecimal
)

/** Body của PATCH /api/admin/users/{id}/lock */
data class LockUserRequestDto(
    val locked: Boolean
)
