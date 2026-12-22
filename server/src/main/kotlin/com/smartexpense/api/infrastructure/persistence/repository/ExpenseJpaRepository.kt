package com.smartexpense.api.infrastructure.persistence.repository

import java.math.BigDecimal
import java.time.LocalDateTime

import com.smartexpense.api.infrastructure.persistence.entity.ExpenseEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface ExpenseJpaRepository : JpaRepository<ExpenseEntity, UUID> {
    fun findAllByUserIdOrderByExpenseDateDesc(userId: UUID): List<ExpenseEntity>

    @Query("SELECT e FROM ExpenseEntity e WHERE e.id = :id AND e.user.id = :userId")
    fun findByIdAndUserId(@Param("id") id: UUID, @Param("userId") userId: UUID): ExpenseEntity?

    fun deleteByIdAndUserId(id: UUID, userId: UUID)

    @Query("SELECT MAX(e.createdAt) FROM ExpenseEntity e WHERE e.user.id = :userId")
    fun findLatestCreatedAtByUserId(@Param("userId") userId: UUID): LocalDateTime?

    @Query(
        "SELECT COALESCE(SUM(e.amount), 0) FROM ExpenseEntity e " +
        "WHERE e.user.id = :userId AND e.expenseDate >= :fromDate AND e.expenseDate < :toDate"
    )
    fun sumAmountByUserIdBetween(
        @Param("userId") userId: UUID,
        @Param("fromDate") from: LocalDateTime,
        @Param("toDate") to: LocalDateTime
    ): BigDecimal

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM ExpenseEntity e")
    fun sumAllAmount(): BigDecimal

    fun countByCreatedAtAfter(since: LocalDateTime): Long

    @Query("SELECT e.user.id, COUNT(e), COALESCE(SUM(e.amount), 0) FROM ExpenseEntity e GROUP BY e.user.id")
    fun summarizeByUser(): List<Array<Any>>

    @Query(
        "SELECT e.category, COUNT(e), COALESCE(SUM(e.amount), 0) FROM ExpenseEntity e " +
        "GROUP BY e.category ORDER BY SUM(e.amount) DESC"
    )
    fun summarizeByCategory(): List<Array<Any>>
}
