package com.smartexpense.api.infrastructure.persistence.repository

import com.smartexpense.api.domain.model.CategorySummary
import com.smartexpense.api.domain.model.UserExpenseSummary
import java.math.BigDecimal
import java.time.LocalDateTime

import com.smartexpense.api.domain.model.Expense
import com.smartexpense.api.domain.repository.ExpenseRepository
import com.smartexpense.api.infrastructure.persistence.mapper.ExpenseMapper
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ExpenseRepositoryImpl(
    private val jpaRepository: ExpenseJpaRepository,
    private val mapper: ExpenseMapper
) : ExpenseRepository {

    override fun findAllByUserIdOrderByExpenseDateDesc(userId: UUID): List<Expense> {
        return jpaRepository.findAllByUserIdOrderByExpenseDateDesc(userId)
            .map { mapper.toDomain(it) }
    }

    override fun findByIdAndUserId(id: UUID, userId: UUID): Expense? {
        return jpaRepository.findByIdAndUserId(id, userId)?.let { mapper.toDomain(it) }
    }

    override fun save(expense: Expense): Expense {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(expense)))
    }

    override fun deleteByIdAndUserId(id: UUID, userId: UUID) {
        jpaRepository.deleteByIdAndUserId(id, userId)
    }

    override fun findLatestCreatedAtByUserId(userId: UUID): LocalDateTime? =
        jpaRepository.findLatestCreatedAtByUserId(userId)

    override fun sumAmountByUserIdBetween(userId: UUID, from: LocalDateTime, to: LocalDateTime): BigDecimal =
        jpaRepository.sumAmountByUserIdBetween(userId, from, to)

    override fun countAll(): Long = jpaRepository.count()

    override fun sumAllAmount(): BigDecimal = jpaRepository.sumAllAmount()

    override fun countCreatedSince(since: LocalDateTime): Long = jpaRepository.countByCreatedAtAfter(since)

    override fun summarizeByUser(): List<UserExpenseSummary> =
        jpaRepository.summarizeByUser().map {
            UserExpenseSummary(it[0] as UUID, (it[1] as Number).toLong(), toBigDecimal(it[2]))
        }

    override fun summarizeByCategory(): List<CategorySummary> =
        jpaRepository.summarizeByCategory().map {
            CategorySummary(it[0] as String, (it[1] as Number).toLong(), toBigDecimal(it[2]))
        }

    private fun toBigDecimal(value: Any?): BigDecimal = when (value) {
        is BigDecimal -> value
        is Number -> BigDecimal(value.toString())
        else -> BigDecimal.ZERO
    }
}
