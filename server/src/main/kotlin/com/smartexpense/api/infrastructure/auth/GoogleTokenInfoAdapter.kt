package com.smartexpense.api.infrastructure.auth

import com.smartexpense.api.application.port.out.GoogleProfile
import com.smartexpense.api.application.port.out.GoogleTokenVerifierPort
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestTemplate

/**
 * Xác thực Google ID token bằng endpoint tokeninfo chính thức của Google.
 *
 * Google tự kiểm tra chữ ký và hạn sử dụng của token, server chỉ cần kiểm tra thêm:
 *  - aud (audience) phải đúng Web Client ID của dự án -> token được cấp cho đúng ứng dụng SET
 *  - iss phải là accounts.google.com
 *  - email_verified = true
 */
@Component
class GoogleTokenInfoAdapter(
    private val restTemplate: RestTemplate,
    @Value("\${google.client-id:}") private val clientId: String
) : GoogleTokenVerifierPort {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun isConfigured(): Boolean = clientId.isNotBlank()

    override fun verify(idToken: String): GoogleProfile? {
        if (!isConfigured() || idToken.isBlank()) return null

        val info: Map<*, *> = try {
            restTemplate.getForObject(TOKEN_INFO_URL, Map::class.java, idToken) ?: return null
        } catch (e: RestClientException) {
            // Token sai / hết hạn -> Google trả 400. Không log token để tránh lộ thông tin.
            log.warn("Google ID token không hợp lệ: {}", e.message?.take(200))
            return null
        }

        val audience = info["aud"]?.toString()
        val issuer = info["iss"]?.toString()
        val email = info["email"]?.toString()
        val emailVerified = info["email_verified"]?.toString() == "true"

        if (audience != clientId) {
            log.warn("Google ID token sai audience (token không cấp cho ứng dụng này)")
            return null
        }
        if (issuer != "accounts.google.com" && issuer != "https://accounts.google.com") return null
        if (email.isNullOrBlank() || !emailVerified) return null

        return GoogleProfile(
            email = email.lowercase(),
            name = info["name"]?.toString(),
            pictureUrl = info["picture"]?.toString()
        )
    }

    companion object {
        private const val TOKEN_INFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token={token}"
    }
}
