package com.smartexpense.api.domain.model

import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

data class User(
    val id: UUID? = null,
    val email: String,
    val passwordHash: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val monthlyBudget: BigDecimal? = null,
    val streakDays: Int? = 0,
    val themeColor: String? = "#FFE600",
    /** Vai trò: "USER" (người dùng app) hoặc "ADMIN" (quản trị viên web admin). */
    val role: String = ROLE_USER,
    /** Tài khoản bị admin khoá thì không đăng nhập / gọi API được. */
    val locked: Boolean = false,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
) {
    companion object {
        const val ROLE_USER = "USER"
        const val ROLE_ADMIN = "ADMIN"
    }

    val isAdmin: Boolean get() = role == ROLE_ADMIN
}
