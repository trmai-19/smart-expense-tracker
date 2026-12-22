package com.smartexpense.api.infrastructure.auth

import com.smartexpense.api.application.port.out.FacebookProfile
import com.smartexpense.api.application.port.out.FacebookTokenVerifierPort
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestTemplate

/**
 * Xác thực access token Facebook bằng Graph API, theo 2 bước:
 *  1. debug_token (dùng app access token = APP_ID|APP_SECRET): token còn hiệu lực (is_valid)
 *     và được cấp cho đúng ứng dụng SET (app_id) -> chặn token của ứng dụng khác.
 *  2. /me: lấy id, tên, email, ảnh đại diện của chủ token.
 */
@Component
class FacebookGraphAdapter(
    private val restTemplate: RestTemplate,
    @Value("\${facebook.app-id:}") private val appId: String,
    @Value("\${facebook.app-secret:}") private val appSecret: String
) : FacebookTokenVerifierPort {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun isConfigured(): Boolean = appId.isNotBlank() && appSecret.isNotBlank()

    override fun verify(accessToken: String): FacebookProfile? {
        if (!isConfigured() || accessToken.isBlank()) return null

        // Bước 1: token có hợp lệ và có đúng của ứng dụng SET không
        val debug: Map<*, *> = try {
            restTemplate.getForObject(DEBUG_TOKEN_URL, Map::class.java, accessToken, "$appId|$appSecret") ?: return null
        } catch (e: RestClientException) {
            // Không log token / app secret để tránh lộ thông tin
            log.warn("Không kiểm tra được Facebook access token: {}", e.message?.take(200))
            return null
        }
        val data = debug["data"] as? Map<*, *> ?: return null
        if (data["is_valid"] != true) {
            log.warn("Facebook access token không hợp lệ hoặc đã hết hạn")
            return null
        }
        if (data["app_id"]?.toString() != appId) {
            log.warn("Facebook access token không cấp cho ứng dụng này")
            return null
        }
        val userIdFromDebug = data["user_id"]?.toString()

        // Bước 2: lấy thông tin người dùng
        val me: Map<*, *> = try {
            restTemplate.getForObject(ME_URL, Map::class.java, accessToken) ?: return null
        } catch (e: RestClientException) {
            log.warn("Không lấy được thông tin người dùng Facebook: {}", e.message?.take(200))
            return null
        }
        val id = me["id"]?.toString() ?: return null
        if (userIdFromDebug != null && userIdFromDebug != id) return null

        val picture = ((me["picture"] as? Map<*, *>)?.get("data") as? Map<*, *>)?.get("url")?.toString()
        return FacebookProfile(
            id = id,
            email = me["email"]?.toString()?.lowercase()?.takeIf { it.isNotBlank() },
            name = me["name"]?.toString(),
            pictureUrl = picture
        )
    }

    companion object {
        private const val DEBUG_TOKEN_URL =
            "https://graph.facebook.com/debug_token?input_token={token}&access_token={appToken}"
        private const val ME_URL =
            "https://graph.facebook.com/me?fields=id,name,email,picture.type(large)&access_token={token}"
    }
}
