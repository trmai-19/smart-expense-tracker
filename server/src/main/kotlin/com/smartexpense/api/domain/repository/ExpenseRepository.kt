package com.smartexpense.api.domain.repository

import com.smartexpense.api.domain.model.CategorySummary
import com.smartexpense.api.domain.model.UserExpenseSummary
import java.math.BigDecimal
import java.time.LocalDateTime

import com.smartexpense.api.domain.model.Expense
import java.util.UUID

interface ExpenseRepository {
    fun findAllByUserIdOrderByExpenseDateDesc(userId: UUID): List<Expense>
    fun findByIdAndUserId(id: UUID, userId: UUID): Expense?
    fun save(expense: Expense): Expense
    fun deleteByIdAndUserId(id: UUID, userId: UUID)

    /** Thời điểm ghi chép gần nhất của người dùng (dùng tính streak). */
    fun findLatestCreatedAtByUserId(userId: UUID): LocalDateTime?

    /** Tổng chi của người dùng trong khoảng [from, to) (dùng cảnh báo ngân sách). */
    fun sumAmountByUserIdBetween(userId: UUID, from: LocalDateTime, to: LocalDateTime): BigDecimal

    // ----- Thống kê toàn hệ thống cho trang admin -----
    fun countAll(): Long
    fun sumAllAmount(): BigDecimal
    fun countCreatedSince(since: LocalDateTime): Long
    fun summarizeByUser(): List<UserExpenseSummary>
    fun summarizeByCategory(): List<CategorySummary>
}
