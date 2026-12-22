package com.smartexpense.api.application.dto.request

import jakarta.validation.constraints.NotBlank

/** Body của POST /api/auth/facebook: access token mà ứng dụng Android nhận được từ Facebook SDK. */
data class FacebookLoginRequestDto(
    @field:NotBlank(message = "accessToken is required")
    val accessToken: String
)
