package com.smartexpense.api.application.port.out

/** Kết quả AI trích xuất từ ảnh hoá đơn + caption. */
data class ReceiptAnalysis(
    val amount: Long,
    val category: String
)

/**
 * Cổng (port) phân tích hoá đơn bằng AI.
 * Tầng Application chỉ biết interface này; lớp hiện thực cụ thể (GeminiReceiptAdapter)
 * nằm ở tầng Infrastructure, đúng nguyên tắc Clean Architecture.
 */
interface AiReceiptPort {
    fun analyzeReceipt(imageBytes: ByteArray, mimeType: String, caption: String?): ReceiptAnalysis
}
