package com.smartexpense.api.application.port.`in`

import com.smartexpense.api.application.dto.request.FacebookLoginRequestDto
import com.smartexpense.api.application.dto.request.GoogleLoginRequestDto
import com.smartexpense.api.application.dto.request.LoginRequestDto
import com.smartexpense.api.application.dto.request.RegisterRequestDto
import com.smartexpense.api.application.dto.response.AuthResponseDto

import com.smartexpense.api.application.dto.request.RefreshTokenRequestDto

interface AuthUseCase {
    fun login(request: LoginRequestDto): AuthResponseDto
    fun register(request: RegisterRequestDto): AuthResponseDto
    fun refreshToken(request: RefreshTokenRequestDto): AuthResponseDto

    /** Đăng nhập bằng tài khoản Google (tự tạo tài khoản SET nếu email chưa tồn tại). */
    fun loginWithGoogle(request: GoogleLoginRequestDto): AuthResponseDto

    /** Đăng nhập bằng tài khoản Facebook (tự tạo tài khoản SET nếu chưa tồn tại). */
    fun loginWithFacebook(request: FacebookLoginRequestDto): AuthResponseDto
}
