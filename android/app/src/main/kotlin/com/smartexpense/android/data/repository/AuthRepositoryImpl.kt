package com.smartexpense.android.data.repository

import com.smartexpense.android.data.remote.api.AuthApi
import com.smartexpense.android.data.remote.dto.request.FacebookLoginRequestDto
import com.smartexpense.android.data.remote.dto.request.GoogleLoginRequestDto
import com.smartexpense.android.data.remote.dto.request.LoginRequestDto
import com.smartexpense.android.data.remote.dto.request.RegisterRequestDto
import com.smartexpense.android.data.remote.dto.response.AuthResponseDto
import com.smartexpense.android.domain.repository.AuthRepository
import org.json.JSONObject
import retrofit2.HttpException

class AuthRepositoryImpl(private val api: AuthApi) : AuthRepository {
    override suspend fun login(request: LoginRequestDto): Result<AuthResponseDto> {
        return try {
            val response = api.login(request)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(Exception(readableError(e, "Đăng nhập thất bại"), e))
        }
    }

    override suspend fun loginWithGoogle(request: GoogleLoginRequestDto): Result<AuthResponseDto> {
        return try {
            Result.success(api.loginWithGoogle(request))
        } catch (e: Exception) {
            Result.failure(Exception(readableError(e, "Đăng nhập Google thất bại"), e))
        }
    }

    override suspend fun loginWithFacebook(request: FacebookLoginRequestDto): Result<AuthResponseDto> {
        return try {
            Result.success(api.loginWithFacebook(request))
        } catch (e: Exception) {
            Result.failure(Exception(readableError(e, "Đăng nhập Facebook thất bại"), e))
        }
    }

    override suspend fun register(request: RegisterRequestDto): Result<AuthResponseDto> {
        return try {
            val response = api.register(request)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(Exception(readableError(e, "Đăng ký thất bại"), e))
        }
    }

    /**
     * Server trả lỗi dạng {"message": "..."} (vd. "Tài khoản đã bị khoá...").
     * Retrofit chỉ báo "HTTP 401", nên đọc errorBody để hiện đúng lý do cho người dùng.
     */
    private fun readableError(e: Exception, prefix: String): String {
        if (e !is HttpException) {
            return "$prefix: không kết nối được máy chủ. Kiểm tra server và mạng rồi thử lại."
        }
        val serverMessage = try {
            e.response()?.errorBody()?.string()
                ?.let { JSONObject(it).optString("message") }
                ?.takeIf { it.isNotBlank() }
        } catch (ignored: Exception) {
            null
        }
        val message = when (serverMessage) {
            "Invalid email or password" -> "Sai email hoặc mật khẩu."
            "Email is already in use" -> "Email này đã được sử dụng."
            null -> when (e.code()) {
                400 -> "Dữ liệu không hợp lệ (mật khẩu tối thiểu 6 ký tự)."
                401, 403 -> "Sai email hoặc mật khẩu."
                else -> "Lỗi máy chủ (HTTP ${e.code()})."
            }
            else -> serverMessage
        }
        return "$prefix: $message"
    }
}
