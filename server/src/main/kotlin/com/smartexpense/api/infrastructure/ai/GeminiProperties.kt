package com.smartexpense.api.infrastructure.ai

import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component

/**
 * Cấu hình dùng chung cho MỌI lời gọi Gemini (phân tích hoá đơn + chat).
 *
 * - API key và tên model đều đọc từ application.yml, giá trị thật lấy từ biến môi trường
 *   GEMINI_API_KEY / GEMINI_MODEL (hoặc file secrets.properties không đưa lên Git).
 * - API key được gửi qua header "x-goog-api-key" thay vì gắn vào URL (?key=...),
 *   để key không bị lộ trong log hay stack trace khi có lỗi.
 */
@Component
class GeminiProperties(
    @Value("\${gemini.api-key}") val apiKey: String,
    @Value("\${gemini.model}") val model: String,
    @Value("\${gemini.base-url:https://generativelanguage.googleapis.com/v1beta/models}") private val baseUrl: String
) {
    /** Endpoint generateContent của model đang cấu hình. */
    fun generateContentUrl(): String = "$baseUrl/$model:generateContent"

    /** Có key hợp lệ hay chưa (cho phép server vẫn chạy để demo khi chưa có key). */
    fun isConfigured(): Boolean = apiKey.isNotBlank()

    /** Header chuẩn cho mọi request tới Gemini. */
    fun headers(): HttpHeaders = HttpHeaders().apply {
        contentType = MediaType.APPLICATION_JSON
        set("x-goog-api-key", apiKey)
    }
}
