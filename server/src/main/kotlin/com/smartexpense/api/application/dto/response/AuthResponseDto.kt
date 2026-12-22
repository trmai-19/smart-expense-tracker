package com.smartexpense.api.application.dto.response

import java.util.UUID

data class AuthResponseDto(
    val token: String,
    val refreshToken: String,
    val userId: UUID,
    val displayName: String,
    val email: String,
    /** "USER" hoặc "ADMIN" — trang web admin dùng để kiểm tra quyền sau khi đăng nhập. */
    val role: String = "USER"
)
