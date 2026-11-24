package com.smartexpense.api.application.usecase.expense

import com.fasterxml.jackson.databind.ObjectMapper
import com.smartexpense.api.application.dto.request.ExpenseRequestDto
import com.smartexpense.api.application.dto.response.*
import com.smartexpense.api.application.port.`in`.ExpenseUseCase
import com.smartexpense.api.application.port.`in`.FileUseCase
import com.smartexpense.api.domain.model.Expense
import com.smartexpense.api.domain.model.Notification
import com.smartexpense.api.domain.model.User
import com.smartexpense.api.domain.repository.ExpenseRepository
import com.smartexpense.api.domain.repository.NotificationRepository
import com.smartexpense.api.domain.repository.UserRepository
import com.smartexpense.api.infrastructure.ai.GeminiClient
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.Locale

@Service
class ExpenseUseCaseImpl(
    private val expenseRepository: ExpenseRepository,
    private val userRepository: UserRepository,
    private val notificationRepository: NotificationRepository,
    private val fileUseCase: FileUseCase,
    private val geminiClient: GeminiClient,
    private val objectMapper: ObjectMapper
) : ExpenseUseCase {

    override fun getExpenses(email: String): List<ExpenseResponseDto> {
        val user = getUserByEmail(email)
        return expenseRepository.findAllByUserIdOrderByExpenseDateDesc(user.id!!)
            .map { mapToDto(it) }
    }

    override fun createExpense(email: String, request: ExpenseRequestDto): ExpenseResponseDto {
        val user = getUserByEmail(email)
        val existingExpenses = expenseRepository.findAllByUserIdOrderByExpenseDateDesc(user.id!!)

        // 1. Tính toán Chuỗi ngày (Streak Days) tự động dựa trên khoản chi tiêu gần nhất
        val currentExpenseDate = request.expenseDate.toLocalDate()
        val lastExpenseDate = existingExpenses.maxByOrNull { it.expenseDate }?.expenseDate?.toLocalDate()
        val currentStreak = user.streakDays ?: 0

        val updatedStreak = when {
            lastExpenseDate == null -> 1
            lastExpenseDate.isEqual(currentExpenseDate.minusDays(1)) -> currentStreak + 1
            lastExpenseDate.isEqual(currentExpenseDate) -> if (currentStreak <= 0) 1 else currentStreak
            lastExpenseDate.isBefore(currentExpenseDate.minusDays(1)) -> 1
            else -> if (currentStreak <= 0) 1 else currentStreak
        }

        if (updatedStreak != user.streakDays) {
            userRepository.save(
                user.copy(
                    streakDays = updatedStreak,
                    updatedAt = LocalDateTime.now()
                )
            )
        }

        // 2. Lưu khoản chi tiêu mới
        val newExpense = Expense(
            userId = user.id,
            amount = request.amount,
            category = request.category,
            photoUrl = request.photoUrl,
            caption = request.caption,
            expenseDate = request.expenseDate,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
        val savedExpense = expenseRepository.save(newExpense)

        // 3. Kiểm tra Hạn mức ngày & Hạn mức 80% tháng để lưu thông báo cảnh báo
        val budgetDecimal = user.monthlyBudget ?: BigDecimal.ZERO
        if (budgetDecimal > BigDecimal.ZERO) {
            val monthlyBudget = budgetDecimal.toDouble()
            val yearMonth = YearMonth.from(currentExpenseDate)
            val daysInMonth = yearMonth.lengthOfMonth()
            val dailyBudget = monthlyBudget / daysInMonth

            val allExpenses = existingExpenses + savedExpense

            // Loại 2: Daily Budget Alert (Tổng chi trong ngày > Hạn mức mỗi ngày)
            val todayTotal = allExpenses
                .filter { it.expenseDate.toLocalDate().isEqual(currentExpenseDate) }
                .sumOf { it.amount }
                .toDouble()

            if (todayTotal > dailyBudget) {
                notificationRepository.save(
                    Notification(
                        userId = user.id,
                        type = "BUDGET_ALERT",
                        content = "Cảnh báo vượt hạn mức ngày ⚠️: Hôm nay bạn đã chi ${formatVnd(todayTotal.toLong())}, vượt hạn mức mỗi ngày (${formatVnd(dailyBudget.toLong())}/ngày).",
                        isRead = false,
                        createdAt = LocalDateTime.now()
                    )
                )
            }

            // Loại 3: Monthly 80% Budget Alert
            // Điều kiện: Tổng chi tháng > 80% hạn mức tháng VÀ (Số tiền còn lại / Số ngày còn lại) < Hạn mức mỗi ngày
            val monthlyTotal = allExpenses
                .filter {
                    val d = it.expenseDate.toLocalDate()
                    d.year == currentExpenseDate.year && d.month == currentExpenseDate.month
                }
                .sumOf { it.amount }
                .toDouble()

            if (monthlyTotal > 0.8 * monthlyBudget) {
                val remainingBudget = monthlyBudget - monthlyTotal
                val remainingDays = daysInMonth - currentExpenseDate.dayOfMonth
                val isUnsafePace = if (remainingDays <= 0) {
                    remainingBudget < dailyBudget
                } else {
                    (remainingBudget / remainingDays) < dailyBudget
                }

                if (isUnsafePace) {
                    val safeDaily = if (remainingDays <= 0) remainingBudget else (remainingBudget / remainingDays)
                    notificationRepository.save(
                        Notification(
                            userId = user.id,
                            type = "BUDGET_WARNING",
                            content = "Cảnh báo ngân sách tháng (80%) 🚨: Tổng chi tháng đã đạt ${formatVnd(monthlyTotal.toLong())} / ${formatVnd(monthlyBudget.toLong())}. Ngân sách an toàn mỗi ngày còn lại (${formatVnd(safeDaily.coerceAtLeast(0.0).toLong())}/ngày) thấp hơn hạn mức ngày (${formatVnd(dailyBudget.toLong())}/ngày)!",
                            isRead = false,
                            createdAt = LocalDateTime.now()
                        )
                    )
                }
            }
        }

        return mapToDto(savedExpense)
    }

    private fun formatVnd(amount: Long): String {
        val symbols = DecimalFormatSymbols(Locale("vi", "VN")).apply { groupingSeparator = '.' }
        return "${DecimalFormat("#,###", symbols).format(amount)} ₫"
    }

    override fun analyzeExpense(email: String, file: MultipartFile, caption: String?): AnalyzeExpenseResponseDto {
        val user = getUserByEmail(email)
        val photoUrl = fileUseCase.uploadFile(file)
        
        val jsonString = geminiClient.analyzeReceipt(file.bytes, file.contentType ?: "image/jpeg", caption)
        
        var amount = 0L
        var category = "Khác"
        
        try {
            val node = objectMapper.readTree(jsonString)
            amount = node.get("amount")?.asLong() ?: 0L
            category = node.get("category")?.asText() ?: "Khác"
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return AnalyzeExpenseResponseDto(amount, category, photoUrl)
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
                        val from = LocalDateTime.parse(fromDate).toLocalDate().atStartOfDay()
                        val toParsed = LocalDateTime.parse(toDate)
                        val to = if (toParsed.hour == 0 && toParsed.minute == 0 && toParsed.second == 0) {
                            toParsed.toLocalDate().atTime(23, 59, 59, 999_999_999)
                        } else {
                            toParsed
                        }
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
            "CUSTOM" -> {
                val byDate = filtered
                    .groupBy { it.expenseDate.toLocalDate() }
                    .toSortedMap()
                for ((date, list) in byDate) {
                    val label = "${date.dayOfMonth}/${date.monthValue}"
                    bars.add(BarEntryDto(label, list.sumOf { it.amount }.toDouble()))
                }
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
