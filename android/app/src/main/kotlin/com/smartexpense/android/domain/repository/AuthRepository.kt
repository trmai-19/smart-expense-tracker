package com.smartexpense.android.domain.repository

import com.smartexpense.android.data.remote.dto.request.FacebookLoginRequestDto
import com.smartexpense.android.data.remote.dto.request.GoogleLoginRequestDto
import com.smartexpense.android.data.remote.dto.request.LoginRequestDto
import com.smartexpense.android.data.remote.dto.request.RegisterRequestDto
import com.smartexpense.android.data.remote.dto.response.AuthResponseDto

interface AuthRepository {
    suspend fun login(request: LoginRequestDto): Result<AuthResponseDto>
    suspend fun loginWithGoogle(request: GoogleLoginRequestDto): Result<AuthResponseDto>
    suspend fun loginWithFacebook(request: FacebookLoginRequestDto): Result<AuthResponseDto>
    suspend fun register(request: RegisterRequestDto): Result<AuthResponseDto>
}
