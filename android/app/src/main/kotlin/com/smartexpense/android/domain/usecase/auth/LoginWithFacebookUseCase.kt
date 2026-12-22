package com.smartexpense.android.domain.usecase.auth

import com.smartexpense.android.data.remote.dto.request.FacebookLoginRequestDto
import com.smartexpense.android.data.remote.dto.response.AuthResponseDto
import com.smartexpense.android.domain.repository.AuthRepository

class LoginWithFacebookUseCase(private val repository: AuthRepository) {
    suspend fun execute(accessToken: String): Result<AuthResponseDto> =
        repository.loginWithFacebook(FacebookLoginRequestDto(accessToken))
}
