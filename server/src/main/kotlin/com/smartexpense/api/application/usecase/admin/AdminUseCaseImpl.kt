package com.smartexpense.api.application.usecase.admin

import com.smartexpense.api.application.dto.response.ExpenseResponseDto
import com.smartexpense.api.application.dto.response.admin.AdminCategoryStatDto
import com.smartexpense.api.application.dto.response.admin.AdminStatsResponseDto
import com.smartexpense.api.application.dto.response.admin.AdminUserDto
import com.smartexpense.api.application.port.`in`.AdminUseCase
import com.smartexpense.api.domain.model.User
import com.smartexpense.api.domain.model.UserExpenseSummary
import com.smartexpense.api.domain.repository.ExpenseRepository
import com.smartexpense.api.domain.repository.UserRepository
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

@Service
class AdminUseCaseImpl(
    private val userRepository: UserRepository,
    private val expenseRepository: ExpenseRepository
) : AdminUseCase {

    override fun getStats(): AdminStatsResponseDto {
        val users = userRepository.findAll()
        val sevenDaysAgo = LocalDateTime.now().minusDays(7)
        return AdminStatsResponseDto(
            totalUsers = users.size.toLong(),
            lockedUsers = users.count { it.locked }.toLong(),
            newUsersLast7Days = userRepository.countCreatedSince(sevenDaysAgo),
            totalExpenses = expenseRepository.countAll(),
            expensesLast7Days = expenseRepository.countCreatedSince(sevenDaysAgo),
            totalAmount = expenseRepository.sumAllAmount(),
            topCategories = expenseRepository.summarizeByCategory()
                .take(8)
                .map { AdminCategoryStatDto(it.category, it.expenseCount, it.totalAmount) }
        )
    }

    override fun getUsers(): List<AdminUserDto> {
        // 1 truy vấn GROUP BY cho toàn bộ user thay vì N truy vấn (tránh lỗi N+1)
        val summaries = expenseRepository.summarizeByUser().associateBy { it.userId }
        return userRepository.findAll().map { toDto(it, summaries[it.id]) }
    }

    override fun getUserExpenses(userId: UUID): List<ExpenseResponseDto> {
        findUser(userId)
        return expenseRepository.findAllByUserIdOrderByExpenseDateDesc(userId).map {
            ExpenseResponseDto(
                id = it.id!!,
                amount = it.amount,
                category = it.category,
                photoUrl = it.photoUrl,
                caption = it.caption,
                expenseDate = it.expenseDate
            )
        }
    }

    override fun setUserLocked(adminEmail: String, userId: UUID, locked: Boolean): AdminUserDto {
        val target = findUser(userId)
        require(target.email != adminEmail) { "Không thể tự khoá tài khoản của chính mình" }
        require(!target.isAdmin) { "Không thể khoá tài khoản quản trị viên khác" }

        val saved = userRepository.save(target.copy(locked = locked, updatedAt = LocalDateTime.now()))
        val summary = expenseRepository.summarizeByUser().firstOrNull { it.userId == userId }
        return toDto(saved, summary)
    }

    private fun findUser(userId: UUID): User =
        userRepository.findById(userId) ?: throw NoSuchElementException("Không tìm thấy người dùng")

    private fun toDto(user: User, summary: UserExpenseSummary?) = AdminUserDto(
        id = user.id!!,
        email = user.email,
        displayName = user.displayName,
        role = user.role,
        locked = user.locked,
        monthlyBudget = user.monthlyBudget,
        streakDays = user.streakDays ?: 0,
        createdAt = user.createdAt,
        expenseCount = summary?.expenseCount ?: 0,
        totalAmount = summary?.totalAmount ?: BigDecimal.ZERO
    )
}
