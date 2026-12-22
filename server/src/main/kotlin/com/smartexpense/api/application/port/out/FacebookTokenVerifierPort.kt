package com.smartexpense.api.application.port.out

/**
 * Cổng ra (output port) để xác thực access token do Facebook cấp cho ứng dụng Android.
 * Cách làm giống GoogleTokenVerifierPort: tầng application không biết chi tiết gọi Graph API.
 */
interface FacebookTokenVerifierPort {

    /** Đã cấu hình FACEBOOK_APP_ID và FACEBOOK_APP_SECRET trên server hay chưa. */
    fun isConfigured(): Boolean

    /**
     * Kiểm tra access token. Trả về thông tin tài khoản Facebook nếu token còn hiệu lực
     * và được cấp cho đúng ứng dụng SET, ngược lại trả về null.
     */
    fun verify(accessToken: String): FacebookProfile?
}

data class FacebookProfile(
    /** ID người dùng Facebook (theo từng ứng dụng). */
    val id: String,
    /** Có thể null nếu tài khoản Facebook đăng ký bằng số điện thoại hoặc người dùng không cấp quyền email. */
    val email: String?,
    val name: String?,
    val pictureUrl: String?
)
