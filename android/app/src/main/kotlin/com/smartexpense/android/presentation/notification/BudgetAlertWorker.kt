package com.smartexpense.android.presentation.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.smartexpense.android.data.model.NotificationItem
import com.smartexpense.android.presentation.util.UserManager
import java.util.Calendar
import java.util.UUID

class BudgetAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext

        val monthlyBudget = inputData.getLong(KEY_MONTHLY_BUDGET, UserManager.getMonthlyBudget(context))
        if (monthlyBudget <= 0L) return Result.success()

        val calendar = Calendar.getInstance()
        val daysInMonth = inputData.getInt(
            KEY_DAYS_IN_MONTH,
            calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        ).coerceAtLeast(1)
        val currentDay = inputData.getInt(
            KEY_CURRENT_DAY,
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        val todayTotal = inputData.getDouble(KEY_TODAY_TOTAL, 0.0)
        val monthlyTotal = inputData.getDouble(KEY_MONTHLY_TOTAL, 0.0)

        // Hạn mức mỗi ngày = Hạn mức tháng / Số ngày trong tháng
        val dailyBudget = monthlyBudget.toDouble() / daysInMonth

        // Loại 2: Daily Budget Alert (Tổng chi trong ngày vượt quá hạn mức mỗi ngày)
        if (todayTotal > dailyBudget) {
            val title = "Cảnh báo vượt hạn mức ngày ⚠️"
            val message = "Hôm nay bạn đã chi ${UserManager.formatCurrency(todayTotal.toLong())}, vượt quá hạn mức mỗi ngày (${UserManager.formatCurrency(dailyBudget.toLong())}/ngày). Hãy cân nhắc chi tiêu hợp lý nhé!"

            LocalNotificationHelper.showNotification(
                context = context,
                notificationId = LocalNotificationHelper.NOTIFICATION_ID_DAILY_BUDGET,
                title = title,
                message = message,
                targetTab = 1
            )

            NotificationManager.getInstance().addNotification(
                NotificationItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    message = message,
                    timeAgo = "Vừa xong",
                    type = NotificationItem.Type.BUDGET_ALERT,
                    isRead = false,
                    targetTab = 1
                )
            )
        }

        // Loại 3: Monthly 80% Budget Alert
        // Nếu tổng chi tháng > 80% hạn mức tháng, CHỈ gửi thông báo nếu:
        // (Số tiền còn lại / Số ngày còn lại) < Hạn mức mỗi ngày
        if (monthlyTotal > 0.8 * monthlyBudget) {
            val remainingBudget = monthlyBudget.toDouble() - monthlyTotal
            val remainingDays = daysInMonth - currentDay
            val isUnsafePace = if (remainingDays <= 0) {
                remainingBudget < dailyBudget
            } else {
                (remainingBudget / remainingDays) < dailyBudget
            }

            if (isUnsafePace) {
                val safeDailyAllowance = if (remainingDays <= 0) remainingBudget else (remainingBudget / remainingDays)
                val title = "Cảnh báo vượt 80% ngân sách tháng 🚨"
                val message = "Tổng chi tháng này đã đạt ${UserManager.formatCurrency(monthlyTotal.toLong())} / ${UserManager.formatCurrency(monthlyBudget)}. Ngân sách an toàn cho những ngày còn lại (${UserManager.formatCurrency(safeDailyAllowance.coerceAtLeast(0.0).toLong())}/ngày) đang thấp hơn hạn mức mỗi ngày (${UserManager.formatCurrency(dailyBudget.toLong())}/ngày)!"

                LocalNotificationHelper.showNotification(
                    context = context,
                    notificationId = LocalNotificationHelper.NOTIFICATION_ID_MONTHLY_BUDGET,
                    title = title,
                    message = message,
                    targetTab = 1
                )

                NotificationManager.getInstance().addNotification(
                    NotificationItem(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        message = message,
                        timeAgo = "Vừa xong",
                        type = NotificationItem.Type.BUDGET_ALERT,
                        isRead = false,
                        targetTab = 1
                    )
                )
            }
        }

        return Result.success()
    }

    companion object {
        const val KEY_TODAY_TOTAL = "key_today_total"
        const val KEY_MONTHLY_TOTAL = "key_monthly_total"
        const val KEY_MONTHLY_BUDGET = "key_monthly_budget"
        const val KEY_DAYS_IN_MONTH = "key_days_in_month"
        const val KEY_CURRENT_DAY = "key_current_day"
    }
}
