package com.smartexpense.android.presentation.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.smartexpense.android.data.model.NotificationItem
import com.smartexpense.android.data.remote.RetrofitClient
import com.smartexpense.android.data.remote.api.CreateNotificationRequestDto
import com.smartexpense.android.data.remote.api.ExpenseApi
import com.smartexpense.android.data.remote.api.NotificationApi
import com.smartexpense.android.presentation.util.UserManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        var hasTransactionToday = UserManager.hasExpenseToday(context)

        // Nếu user đã đăng nhập, kiểm tra danh sách chi tiêu từ API để đảm bảo chính xác tuyệt đối
        val token = UserManager.getToken(context)
        if (!token.isNullOrBlank()) {
            try {
                val expenseApi = RetrofitClient.getClient().create(ExpenseApi::class.java)
                val expenses = expenseApi.getExpenses()
                hasTransactionToday = expenses.any { it.expenseDate.startsWith(todayStr) }
                if (hasTransactionToday) {
                    UserManager.setLastExpenseDate(context, todayStr)
                }
            } catch (_: Exception) {
                // Fallback dùng dữ liệu local trong UserManager nếu mất mạng
            }
        }

        if (!hasTransactionToday) {
            val title = "Nhắc nhở chuỗi Streak 🔥"
            val message = "Bạn chưa ghi chép chi tiêu hôm nay! Hãy dành 1 phút để cập nhật nhé để không mất Streak 🔥"

            LocalNotificationHelper.showNotification(
                context = context,
                notificationId = LocalNotificationHelper.NOTIFICATION_ID_DAILY_REMINDER,
                title = title,
                message = message,
                targetTab = 2
            )

            NotificationManager.getInstance().addNotification(
                NotificationItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    message = message,
                    timeAgo = "Hôm nay 20:00",
                    type = NotificationItem.Type.REMINDER,
                    isRead = false,
                    targetTab = 2
                )
            )

            if (!token.isNullOrBlank()) {
                try {
                    val notificationApi = RetrofitClient.getClient().create(NotificationApi::class.java)
                    notificationApi.createNotification(
                        CreateNotificationRequestDto(
                            type = "REMINDER",
                            content = message
                        )
                    )
                } catch (_: Exception) {
                    // Ignore network error when offline
                }
            }
        }

        return Result.success()
    }
}
