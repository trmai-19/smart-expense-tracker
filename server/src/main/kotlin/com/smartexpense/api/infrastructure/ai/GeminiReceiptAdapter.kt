package com.smartexpense.api.infrastructure.ai

import com.fasterxml.jackson.databind.ObjectMapper
import com.smartexpense.api.application.port.out.AiReceiptPort
import com.smartexpense.api.application.port.out.ReceiptAnalysis
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.util.Base64

/**
 * Adapter gọi Gemini để phân tích ảnh hoá đơn + caption, trả về số tiền và danh mục.
 * Dùng chung GeminiProperties (API key, model, endpoint) với GeminiAiAdapter.
 */
@Component
class GeminiReceiptAdapter(
    private val props: GeminiProperties,
    private val restTemplate: RestTemplate,
    private val objectMapper: ObjectMapper
) : AiReceiptPort {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private val FALLBACK = ReceiptAnalysis(amount = 0, category = "Khác")
        private val JSON_REGEX = "\\{.*\\}".toRegex(RegexOption.DOT_MATCHES_ALL)

        private val PROMPT = """
            You are an AI assistant that extracts expense information from a receipt image and user caption.
            Extract the total amount and classify the category.
            The category should be a broad, general expense category in Vietnamese (e.g., 'Ăn uống', 'Di chuyển', 'Mua sắm', 'Giải trí', 'Hóa đơn', 'Sức khỏe', 'Mỹ phẩm', 'Giáo dục'). Avoid overly specific items (for example, use 'Ăn uống' instead of 'Cà phê' or 'Trà sữa', use 'Mỹ phẩm' instead of 'Son môi'). Do not restrict strictly to a predefined list, but keep it at a high, general level.
            If the user provides a caption, analyze it deeply to extract the total expense amount in VND. Users often use Vietnamese slang, misspellings, or abbreviations. Apply this reasoning flexibly:
            - Multipliers: 'k', 'cành', 'cá' = * 1,000; 'chục' = * 10,000; 'lít', 'loét' = * 100,000; 'củ', 'triệu', 'trịu', 'm' = * 1,000,000; 'tỏi' = * 1,000,000,000.
            - Decimals/Fractions: 'rưỡi' adds half of the previous unit (e.g. '2 củ rưỡi' = 2,500,000).
            - Continuations: 'một trịu 2' = 1,200,000; 'hai trăm năm chục' = 250,000.
            Use your natural language understanding to interpret any variation or misspelling of these slangs contextually. Always prioritize the amount mentioned in the caption over the image. If the caption hints at the item, use it to accurately categorize (e.g. lipstick -> 'Mỹ phẩm').
            Return ONLY a valid JSON object without markdown formatting, with keys 'amount' (number) and 'category' (string).
            For example: {"amount": 50000, "category": "Mỹ phẩm"}
        """.trimIndent()
    }

    override fun analyzeReceipt(imageBytes: ByteArray, mimeType: String, caption: String?): ReceiptAnalysis {
        if (!props.isConfigured()) {
            log.warn("GEMINI_API_KEY chưa được cấu hình, trả về kết quả mặc định")
            return FALLBACK
        }

        var prompt = PROMPT
        if (!caption.isNullOrBlank()) {
            prompt += "\nUser provided caption: $caption. Take this into account if the receipt is unclear."
        }

        // Cấu trúc request theo tài liệu Gemini: contents[].parts[] gồm 1 phần text và 1 phần ảnh base64
        val body = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt),
                        mapOf(
                            "inline_data" to mapOf(
                                "mime_type" to mimeType,
                                "data" to Base64.getEncoder().encodeToString(imageBytes)
                            )
                        )
                    )
                )
            )
        )

        return try {
            val response = restTemplate.postForObject(
                props.generateContentUrl(), HttpEntity(body, props.headers()), Map::class.java
            )
            val text = extractText(response)
            // Mô hình đôi khi bọc JSON trong ```json ... ``` -> chỉ lấy phần {...}
            val json = text?.let { JSON_REGEX.find(it)?.value } ?: return FALLBACK
            val node = objectMapper.readTree(json)
            ReceiptAnalysis(
                amount = node.get("amount")?.asLong() ?: 0L,
                category = node.get("category")?.asText()?.takeIf { it.isNotBlank() } ?: "Khác"
            )
        } catch (e: Exception) {
            log.error("Gọi Gemini phân tích hoá đơn thất bại: {}", e.message)
            FALLBACK
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun extractText(response: Map<*, *>?): String? {
        val candidates = response?.get("candidates") as? List<Map<String, Any>>
        val content = candidates?.firstOrNull()?.get("content") as? Map<String, Any>
        val parts = content?.get("parts") as? List<Map<String, Any>>
        return parts?.joinToString("") { it["text"] as? String ?: "" }
    }
}
