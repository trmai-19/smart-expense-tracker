package com.smartexpense.android.presentation.notification

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.smartexpense.android.data.model.NotificationItem
import com.smartexpense.android.data.remote.dto.response.ExpenseResponseDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class NotificationManager private constructor() {

    private val notifications = mutableListOf<NotificationItem>()

    init {
        initDefaultNotifications()
    }

    companion object {
        private const val WORK_DAILY_REMINDER = "set_daily_streak_reminder"
        private const val WORK_BUDGET_ALERT = "set_budget_alert_check"

        @Volatile
        private var instance: NotificationManager? = null

        fun getInstance(): NotificationManager {
            return instance ?: synchronized(this) {
                instance ?: NotificationManager().also { instance = it }
            }
        }

        /**
         * Lên lịch Daily Reminder vào 20:00 hằng ngày bằng WorkManager.
         */
        fun scheduleDailyReminder(context: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 20)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }

            val initialDelayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)

            val dailyRequest = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .addTag(WORK_DAILY_REMINDER)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_DAILY_REMINDER,
                ExistingPeriodicWorkPolicy.UPDATE,
                dailyRequest
            )
        }

        /**
         * Kiểm tra điều kiện Daily Budget Alert và Monthly 80% Budget Alert qua WorkManager
         * mỗi khi người dùng thêm mới một khoản chi tiêu thành công.
         */
        fun checkAndTriggerBudgetAlerts(
            context: Context,
            expenses: List<ExpenseResponseDto>,
            monthlyBudget: Long
        ) {
            if (monthlyBudget <= 0L) return

            val now = Date()
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now)
            val yearMonthStr = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(now)

            val calendar = Calendar.getInstance()
            val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

            val todayTotal = expenses
                .filter { it.expenseDate.startsWith(todayStr) }
                .sumOf { it.amount }

            val monthlyTotal = expenses
                .filter { it.expenseDate.startsWith(yearMonthStr) }
                .sumOf { it.amount }

            val inputData = workDataOf(
                BudgetAlertWorker.KEY_TODAY_TOTAL to todayTotal,
                BudgetAlertWorker.KEY_MONTHLY_TOTAL to monthlyTotal,
                BudgetAlertWorker.KEY_MONTHLY_BUDGET to monthlyBudget,
                BudgetAlertWorker.KEY_DAYS_IN_MONTH to daysInMonth,
                BudgetAlertWorker.KEY_CURRENT_DAY to currentDay
            )

            val budgetWorkRequest = OneTimeWorkRequestBuilder<BudgetAlertWorker>()
                .setInputData(inputData)
                .addTag(WORK_BUDGET_ALERT)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_BUDGET_ALERT,
                ExistingWorkPolicy.REPLACE,
                budgetWorkRequest
            )
        }
    }

    private fun initDefaultNotifications() {
        notifications.clear()

        notifications.add(
            NotificationItem(
                "notif_1",
                "Cảnh báo hạn mức chi tiêu ⚠️",
                "Chi tiêu 'Ăn uống' tháng này đã đạt 85% hạn mức (1.700.000 ₫ / 2.000.000 ₫). Hãy cân nhắc phân bổ ngân sách nhé!",
                "10 phút trước",
                NotificationItem.Type.BUDGET_ALERT,
                false,
                1
            )
        )

        notifications.add(
            NotificationItem(
                "notif_2",
                "Lời khuyên tài chính từ AI 💡",
                "Tuần này bạn đã tiết kiệm được 250.000 ₫ so với tuần trước nhờ hạn chế mua sắm ngẫu hứng. Tiếp tục phát huy nhé!",
                "1 giờ trước",
                NotificationItem.Type.AI_INSIGHT,
                false,
                3
            )
        )

        notifications.add(
            NotificationItem(
                "notif_3",
                "Nhắc nhở ghi chép chi tiêu 📸",
                "Bạn chưa ghi nhận chi tiêu tối nay. Chụp ngay một bức ảnh để duy trì chuỗi Streak 5 ngày liên tiếp!",
                "Hôm nay 19:30",
                NotificationItem.Type.REMINDER,
                false,
                2
            )
        )

        notifications.add(
            NotificationItem(
                "notif_4",
                "Tổng kết tài chính tuần qua 📊",
                "Tổng chi tiêu tuần này là 1.450.000 ₫ qua 12 giao dịch. Danh mục ăn uống chiếm tỷ trọng cao nhất (60%).",
                "Hôm qua",
                NotificationItem.Type.WEEKLY_REPORT,
                true,
                1
            )
        )

        notifications.add(
            NotificationItem(
                "notif_5",
                "Tính năng mới đã sẵn sàng ✨",
                "Đã kích hoạt bộ lọc theo khoảng ngày (Từ ngày → Đến ngày) và tùy chỉnh màu sắc cá nhân hóa cho bạn.",
                "3 ngày trước",
                NotificationItem.Type.SYSTEM,
                true,
                0
            )
        )
    }

    fun getNotifications(): List<NotificationItem> {
        return ArrayList(notifications)
    }

    fun addNotification(item: NotificationItem) {
        notifications.add(0, item)
    }

    fun getUnreadCount(): Int {
        return notifications.count { !it.isRead }
    }

    fun markAsRead(id: String) {
        for (item in notifications) {
            if (item.id == id) {
                item.isRead = true
                break
            }
        }
    }

    fun markAllAsRead() {
        for (item in notifications) {
            item.isRead = true
        }
    }
}
