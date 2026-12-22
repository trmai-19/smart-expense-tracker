package com.smartexpense.api.application.port.out

/**
 * Cổng ra (output port) để xác thực ID token do Google cấp cho ứng dụng Android.
 *
 * Tầng application chỉ biết "đưa token vào, nhận thông tin người dùng ra",
 * còn việc gọi sang Google thế nào là chuyện của tầng infrastructure.
 */
interface GoogleTokenVerifierPort {

    /** Đã cấu hình GOOGLE_CLIENT_ID trên server hay chưa. */
    fun isConfigured(): Boolean

    /**
     * Kiểm tra ID token. Trả về thông tin tài khoản Google nếu token hợp lệ
     * (đúng chữ ký, đúng client ID của ứng dụng, còn hạn, email đã xác minh), ngược lại trả về null.
     */
    fun verify(idToken: String): GoogleProfile?
}

data class GoogleProfile(
    val email: String,
    val name: String?,
    val pictureUrl: String?
)
