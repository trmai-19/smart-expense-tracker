package com.smartexpense.api.application.usecase.auth

import com.smartexpense.api.application.dto.request.GoogleLoginRequestDto
import com.smartexpense.api.application.dto.request.LoginRequestDto
import com.smartexpense.api.application.dto.request.RegisterRequestDto
import com.smartexpense.api.application.dto.response.AuthResponseDto
import com.smartexpense.api.application.port.`in`.AuthUseCase
import com.smartexpense.api.application.port.out.GoogleTokenVerifierPort
import com.smartexpense.api.application.port.out.JwtTokenPort
import com.smartexpense.api.application.port.out.PasswordEncoderPort
import com.smartexpense.api.domain.exception.AuthException
import com.smartexpense.api.domain.model.User
import com.smartexpense.api.domain.repository.UserRepository
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

@Service
class AuthUseCaseImpl(
    private val userRepository: UserRepository,
    private val passwordEncoderPort: PasswordEncoderPort,
    private val jwtTokenPort: JwtTokenPort,
    private val googleTokenVerifierPort: GoogleTokenVerifierPort
) : AuthUseCase {

    override fun login(request: LoginRequestDto): AuthResponseDto {
        val user = userRepository.findByEmail(request.email)
            ?: throw AuthException("Invalid email or password")

        if (!passwordEncoderPort.matches(request.password, user.passwordHash)) {
            throw AuthException("Invalid email or password")
        }
        if (user.locked) {
            throw AuthException("Tài khoản đã bị khoá. Vui lòng liên hệ quản trị viên.")
        }

        val token = jwtTokenPort.generateToken(user)
        val refreshToken = jwtTokenPort.generateRefreshToken(user)
        return AuthResponseDto(
            token = token,
            refreshToken = refreshToken,
            userId = user.id!!,
            displayName = user.displayName,
            email = user.email,
            role = user.role
        )
    }

    override fun register(request: RegisterRequestDto): AuthResponseDto {
        if (userRepository.existsByEmail(request.email)) {
            throw AuthException("Email is already in use")
        }

        val newUser = User(
            email = request.email,
            passwordHash = passwordEncoderPort.encode(request.password),
            displayName = request.displayName,
            monthlyBudget = BigDecimal.ZERO,
            streakDays = 0,
            themeColor = "#FFE600",
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        val savedUser = userRepository.save(newUser)
        val token = jwtTokenPort.generateToken(savedUser)
        val refreshToken = jwtTokenPort.generateRefreshToken(savedUser)

        return AuthResponseDto(
            token = token,
            refreshToken = refreshToken,
            userId = savedUser.id!!,
            displayName = savedUser.displayName,
            email = savedUser.email,
            role = savedUser.role
        )
    }

    override fun refreshToken(request: com.smartexpense.api.application.dto.request.RefreshTokenRequestDto): AuthResponseDto {
        if (!jwtTokenPort.validateToken(request.refreshToken)) {
            throw AuthException("Invalid or expired refresh token")
        }

        val email = jwtTokenPort.getEmailFromToken(request.refreshToken)
        val user = userRepository.findByEmail(email)
            ?: throw AuthException("User not found")
        if (user.locked) {
            throw AuthException("Tài khoản đã bị khoá. Vui lòng liên hệ quản trị viên.")
        }

        val newToken = jwtTokenPort.generateToken(user)
        val newRefreshToken = jwtTokenPort.generateRefreshToken(user)

        return AuthResponseDto(
            token = newToken,
            refreshToken = newRefreshToken,
            userId = user.id!!,
            displayName = user.displayName,
            email = user.email,
            role = user.role
        )
    }

    /**
     * Đăng nhập bằng Google:
     *  1. Xác thực ID token với Google (đúng ứng dụng, còn hạn, email đã xác minh).
     *  2. Email đã có tài khoản SET -> đăng nhập vào tài khoản đó (liên kết theo email).
     *     Chưa có -> tự tạo tài khoản mới, mật khẩu ngẫu nhiên (người dùng không cần biết).
     *  3. Cấp access token + refresh token của SET như đăng nhập thường.
     */
    override fun loginWithGoogle(request: GoogleLoginRequestDto): AuthResponseDto {
        if (!googleTokenVerifierPort.isConfigured()) {
            throw AuthException("Server chưa cấu hình đăng nhập Google (thiếu GOOGLE_CLIENT_ID).")
        }
        val profile = googleTokenVerifierPort.verify(request.idToken)
            ?: throw AuthException("Không xác thực được tài khoản Google. Vui lòng thử lại.")

        val user = userRepository.findByEmail(profile.email) ?: userRepository.save(
            User(
                email = profile.email,
                // Tài khoản Google không dùng mật khẩu; lưu một chuỗi băm ngẫu nhiên để không ai đoán được
                passwordHash = passwordEncoderPort.encode(UUID.randomUUID().toString()),
                displayName = profile.name?.takeIf { it.isNotBlank() } ?: profile.email.substringBefore("@"),
                avatarUrl = profile.pictureUrl,
                monthlyBudget = BigDecimal.ZERO,
                streakDays = 0,
                themeColor = "#FFE600",
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )
        if (user.locked) {
            throw AuthException("Tài khoản đã bị khoá. Vui lòng liên hệ quản trị viên.")
        }

        return AuthResponseDto(
            token = jwtTokenPort.generateToken(user),
            refreshToken = jwtTokenPort.generateRefreshToken(user),
            userId = user.id!!,
            displayName = user.displayName,
            email = user.email,
            role = user.role
        )
    }
}
