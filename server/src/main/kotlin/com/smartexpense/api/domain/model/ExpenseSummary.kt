package com.smartexpense.api.domain.model

import java.math.BigDecimal
import java.util.UUID

/** Tổng hợp chi tiêu của một người dùng (dùng cho trang admin). */
data class UserExpenseSummary(
    val userId: UUID,
    val expenseCount: Long,
    val totalAmount: BigDecimal
)

/** Tổng hợp chi tiêu theo danh mục trên toàn hệ thống (dùng cho trang admin). */
data class CategorySummary(
    val category: String,
    val expenseCount: Long,
    val totalAmount: BigDecimal
)
