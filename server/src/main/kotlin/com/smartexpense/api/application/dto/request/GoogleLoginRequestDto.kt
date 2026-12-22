package com.smartexpense.api.application.dto.request

import jakarta.validation.constraints.NotBlank

/** Body của POST /api/auth/google: ID token mà ứng dụng Android nhận được từ Google. */
data class GoogleLoginRequestDto(
    @field:NotBlank(message = "idToken is required")
    val idToken: String
)
