package com.smartexpense.api.application.usecase.expense

import com.smartexpense.api.application.dto.request.ExpenseRequestDto
import com.smartexpense.api.application.dto.response.*
import com.smartexpense.api.application.port.`in`.ExpenseUseCase
import com.smartexpense.api.application.port.`in`.FileUseCase
import com.smartexpense.api.domain.model.Expense
import com.smartexpense.api.domain.model.User
import com.smartexpense.api.domain.repository.ExpenseRepository
import com.smartexpense.api.domain.repository.UserRepository
import com.smartexpense.api.application.port.out.AiReceiptPort
import com.smartexpense.api.domain.model.Notification
import com.smartexpense.api.domain.repository.NotificationRepository
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.DayOfWeek

@Service
class ExpenseUseCaseImpl(
    private val expenseRepository: ExpenseRepository,
    private val userRepository: UserRepository,
    private val notificationRepository: NotificationRepository,
    private val fileUseCase: FileUseCase,
    private val aiReceiptPort: AiReceiptPort
) : ExpenseUseCase {

    companion object {
        private val BUDGET_WARNING_RATIO = BigDecimal("0.8")
        const val NOTIFICATION_TYPE_BUDGET = "BUDGET_WARNING"
    }

    override fun getExpenses(email: String): List<ExpenseResponseDto> {
        val user = getUserByEmail(email)
        return expenseRepository.findAllByUserIdOrderByExpenseDateDesc(user.id!!)
            .map { mapToDto(it) }
    }

    @org.springframework.transaction.annotation.Transactional
    override fun createExpense(email: String, request: ExpenseRequestDto): ExpenseResponseDto {
        val user = getUserByEmail(email)

        // Phải tính streak TRƯỚC khi lưu, vì cần biết lần ghi chép gần nhất trước khoản chi này
        val newStreak = calculateStreak(user)

        val newExpense = Expense(
            userId = user.id!!,
            amount = request.amount,
            category = request.category,
            photoUrl = request.photoUrl,
            caption = request.caption,
            expenseDate = request.expenseDate
        )
        val saved = expenseRepository.save(newExpense)

        if (newStreak != user.streakDays) {
            userRepository.save(user.copy(streakDays = newStreak, updatedAt = LocalDateTime.now()))
        }
        checkBudgetAndNotify(user, saved)

        return mapToDto(saved)
    }

    /**
     * Streak = số ngày liên tiếp người dùng có ghi chép chi tiêu.
     * - Lần ghi gần nhất là HÔM NAY      -> giữ nguyên (ghi nhiều lần trong ngày vẫn tính 1 ngày)
     * - Lần ghi gần nhất là HÔM QUA      -> cộng 1
     * - Chưa từng ghi hoặc cách >= 2 ngày -> bắt đầu lại từ 1
     */
    private fun calculateStreak(user: User): Int {
        val today = LocalDate.now()
        val lastLogDate = expenseRepository.findLatestCreatedAtByUserId(user.id!!)?.toLocalDate()
        val current = user.streakDays ?: 0
        return when (lastLogDate) {
            today -> maxOf(current, 1)
            today.minusDays(1) -> current + 1
            else -> 1
        }
    }

    /**
     * Tự tạo thông báo khi tổng chi trong THÁNG HIỆN TẠI vượt mốc 80% hoặc 100% ngân sách.
     * Chỉ tạo đúng 1 lần tại thời điểm "vượt mốc" (trước khoản chi này < mốc, sau khoản chi >= mốc),
     * nên người dùng không bị spam thông báo mỗi lần lưu.
     */
    private fun checkBudgetAndNotify(user: User, saved: Expense) {
        val budget = user.monthlyBudget ?: return
        if (budget <= BigDecimal.ZERO) return

        val monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay()
        val nextMonthStart = monthStart.plusMonths(1)
        if (saved.expenseDate.isBefore(monthStart) || !saved.expenseDate.isBefore(nextMonthStart)) return

        val after = expenseRepository.sumAmountByUserIdBetween(user.id!!, monthStart, nextMonthStart)
        val before = after - saved.amount
        val warningLevel = budget * BUDGET_WARNING_RATIO

        val content = when {
            before < budget && after >= budget ->
                "Bạn đã chi ${formatVnd(after)} trong tháng này, vượt ngân sách ${formatVnd(budget)}. Hãy hạn chế các khoản chi không cần thiết nhé!"
            before < warningLevel && after >= warningLevel ->
                "Bạn đã dùng ${after.multiply(BigDecimal(100)).divide(budget, 0, java.math.RoundingMode.DOWN)}% ngân sách tháng (${formatVnd(after)} / ${formatVnd(budget)}). Cân nhắc các khoản chi tiếp theo nhé!"
            else -> return
        }

        notificationRepository.save(
            Notification(
                userId = user.id!!,
                type = NOTIFICATION_TYPE_BUDGET,
                content = content,
                isRead = false,
                createdAt = LocalDateTime.now()
            )
        )
    }

    private fun formatVnd(amount: BigDecimal): String {
        val symbols = DecimalFormatSymbols().apply { groupingSeparator = '.' }
        return DecimalFormat("#,###", symbols).format(amount) + " đ"
    }

    override fun analyzeExpense(email: String, file: MultipartFile, caption: String?): AnalyzeExpenseResponseDto {
        val user = getUserByEmail(email)
        val photoUrl = fileUseCase.uploadFile(file)
        
        val result = aiReceiptPort.analyzeReceipt(file.bytes, file.contentType ?: "image/jpeg", caption)
        return AnalyzeExpenseResponseDto(result.amount, result.category, photoUrl)
    }

    override fun getStatistics(email: String, period: String, fromDate: String?, toDate: String?): StatisticsResponseDto {
        val user = getUserByEmail(email)
        val expenses = expenseRepository.findAllByUserIdOrderByExpenseDateDesc(user.id!!)
        
        val filtered = expenses.filter { 
            when (period.uppercase()) {
                "WEEK" -> {
                    val cutoff = LocalDateTime.now().minusDays(7)
                    it.expenseDate.isAfter(cutoff)
                }
                "MONTH" -> {
                    val cutoff = LocalDateTime.now().minusDays(30)
                    it.expenseDate.isAfter(cutoff)
                }
                "YEAR" -> {
                    val currentYear = LocalDateTime.now().year
                    it.expenseDate.year == currentYear
                }
                "CUSTOM" -> {
                    if (fromDate != null && toDate != null) {
                        val from = LocalDateTime.parse(fromDate)
                        val parsedTo = LocalDateTime.parse(toDate)
                        val to = if (parsedTo.toLocalTime() == java.time.LocalTime.MIDNIGHT) {
                            parsedTo.toLocalDate().plusDays(1).atStartOfDay().minusNanos(1)
                        } else parsedTo
                        val d = it.expenseDate
                        d in from..to
                    } else true
                }
                else -> true
            }
        }

        val totalAmount = filtered.sumOf { it.amount }.toDouble()
        
        val categories = filtered.groupBy { it.category }
            .map { (cat, list) -> CategoryBreakdownDto(cat, list.sumOf { it.amount }.toDouble()) }
            .sortedByDescending { it.amount }

        // Simplify bars: 7 days for WEEK, 4 weeks for MONTH, 12 months for YEAR
        val bars = mutableListOf<BarEntryDto>()
        val now = LocalDateTime.now()
        when (period.uppercase()) {
            "WEEK" -> {
                for (i in 6 downTo 0) {
                    val d = now.minusDays(i.toLong())
                    val sum = filtered.filter { it.expenseDate.toLocalDate() == d.toLocalDate() }.sumOf { it.amount }.toDouble()
                    bars.add(BarEntryDto(d.dayOfWeek.name.take(3), sum))
                }
            }
            "MONTH" -> {
                for (i in 3 downTo 0) {
                    val start = now.minusDays((i * 7 + 7).toLong())
                    val end = now.minusDays((i * 7).toLong())
                    val sum = filtered.filter { 
                        val d = it.expenseDate
                        d.isAfter(start) && !d.isAfter(end)
                    }.sumOf { it.amount }.toDouble()
                    bars.add(BarEntryDto("W${4-i}", sum))
                }
            }
            "YEAR" -> {
                for (i in 1..12) {
                    val sum = filtered.filter { it.expenseDate.monthValue == i }.sumOf { it.amount }.toDouble()
                    bars.add(BarEntryDto("T$i", sum))
                }
            }
        }

        if (period.equals("CUSTOM", ignoreCase = true)) {
            filtered.groupBy { it.expenseDate.toLocalDate() }.toSortedMap().forEach { (date, entries) ->
                bars.add(BarEntryDto("${date.dayOfMonth}/${date.monthValue}", entries.sumOf { it.amount }.toDouble()))
            }
        }

        return StatisticsResponseDto(totalAmount, categories, bars)
    }


    private fun getUserByEmail(email: String): User {
        return userRepository.findByEmail(email)
            ?: throw RuntimeException("User not found")
    }

    private fun mapToDto(expense: Expense) = ExpenseResponseDto(
        id = expense.id!!,
        amount = expense.amount,
        category = expense.category,
        photoUrl = expense.photoUrl,
        caption = expense.caption,
        expenseDate = expense.expenseDate
    )
}
