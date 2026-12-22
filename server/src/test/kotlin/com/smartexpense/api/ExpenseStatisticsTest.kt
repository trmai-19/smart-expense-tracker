package com.smartexpense.api

import com.smartexpense.api.application.dto.response.BarEntryDto
import com.smartexpense.api.application.port.`in`.FileUseCase
import com.smartexpense.api.application.port.out.AiReceiptPort
import com.smartexpense.api.application.usecase.expense.ExpenseUseCaseImpl
import com.smartexpense.api.domain.model.Expense
import com.smartexpense.api.domain.model.User
import com.smartexpense.api.domain.repository.ExpenseRepository
import com.smartexpense.api.domain.repository.NotificationRepository
import com.smartexpense.api.domain.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

class ExpenseStatisticsTest {
    @Test
    fun customRangeIncludesEndDateAndGroupsByDay() {
        val userId = UUID.randomUUID()
        val email = "test@example.com"
        val users = mock(UserRepository::class.java)
        val expenses = mock(ExpenseRepository::class.java)
        `when`(users.findByEmail(email)).thenReturn(User(userId, email, "hash", "Test"))

        fun expense(date: String, amount: Long) = Expense(
            userId = userId,
            amount = BigDecimal.valueOf(amount),
            category = "Food",
            photoUrl = "",
            expenseDate = LocalDateTime.parse(date)
        )

        `when`(expenses.findAllByUserIdOrderByExpenseDateDesc(userId)).thenReturn(
            listOf(
                expense("2026-12-23T00:00:00", 100),
                expense("2026-12-22T23:59:59", 30),
                expense("2026-12-22T12:00:00", 20),
                expense("2026-12-21T10:00:00", 10)
            )
        )
        val useCase = ExpenseUseCaseImpl(
            expenses, users, mock(NotificationRepository::class.java),
            mock(FileUseCase::class.java), mock(AiReceiptPort::class.java)
        )

        val result = useCase.getStatistics(
            email, "CUSTOM", "2026-12-21T00:00:00", "2026-12-22T00:00:00"
        )

        assertEquals(60.0, result.totalAmount)
        assertEquals(listOf(BarEntryDto("21/12", 10.0), BarEntryDto("22/12", 50.0)), result.bars)
    }
}
