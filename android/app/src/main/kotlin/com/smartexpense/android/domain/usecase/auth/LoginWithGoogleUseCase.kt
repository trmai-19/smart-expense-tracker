package com.smartexpense.android.domain.usecase.auth

import com.smartexpense.android.data.remote.dto.request.GoogleLoginRequestDto
import com.smartexpense.android.data.remote.dto.response.AuthResponseDto
import com.smartexpense.android.domain.repository.AuthRepository

class LoginWithGoogleUseCase(private val repository: AuthRepository) {
    suspend fun execute(idToken: String): Result<AuthResponseDto> =
        repository.loginWithGoogle(GoogleLoginRequestDto(idToken))
}
