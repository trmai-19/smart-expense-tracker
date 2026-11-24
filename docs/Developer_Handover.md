# Bàn giao dự án (Developer Handover)

> Tài liệu này mô tả thực trạng hệ thống ở thời điểm hiện tại và các công việc đã hoàn thành.

## 1. Các công việc ĐÃ HOÀN THÀNH

1. **Sửa lỗi AI Chat bị cắt ngang (Gemini Output Tokens)**
   - **Tình trạng:** Tiếng Việt tốn rất nhiều tokens. Các câu trả lời dài thường bị cắt ngang nửa chừng.
   - **Cách giải quyết:** Đã cập nhật `maxOutputTokens` trong `GeminiAiAdapter.kt` từ `1024` lên `4096`. 
   - **Data truyền vào AI:** Giữ nguyên việc gửi toàn bộ danh sách chi tiêu chi tiết (không group by) để đảm bảo AI có thể trả lời các câu hỏi cực kỳ chi tiết cho mục đích báo cáo đồ án.

2. **Triển khai Refresh Token (Fix lỗi Login ảo 403)**
   - **Tình trạng:** Khi Access Token hết hạn sau 24h, người dùng mở app vẫn thấy giao diện nhưng gọi API bị báo lỗi HTTP 403.
   - **Cách giải quyết:** Đã viết API `/api/auth/refresh` ở Backend. Trên Android (Ktor/OkHttp), đã sử dụng `TokenAuthenticator` để tự động chặn các request lỗi 401/403, gọi API refresh token lấy token mới, sau đó tự động gửi lại request bị lỗi. Trải nghiệm người dùng nay đã liền mạch.

3. **Đồng bộ Hạn mức chi tiêu (Monthly Budget)**
   - **Frontend (`EditProfileSheet.kt`, `ProfileScreen.kt`, `ProfileViewModel.kt`):** Khi nhấn nút Lưu trong `EditProfileSheet`, hệ thống vừa lưu vào `UserManager` local vừa gọi API `profileViewModel.updateProfile(...)` (`PUT /api/users/me`) để đồng bộ `monthlyBudget` và `displayName` trực tiếp lên Server.
   - **Backend (`ProfileUseCaseImpl.kt`):** Đảm bảo lưu và trả về `monthlyBudget` chính xác xuống bảng `users`.

4. **Tính toán Chuỗi ngày (Streak Days) tự động**
   - **Backend (`ExpenseUseCaseImpl.createExpense`):** Khi user thêm 1 khoản chi tiêu mới, Backend truy vấn khoản chi tiêu gần nhất trước đó của user:
     - Nếu chưa có chi tiêu nào hoặc khoản gần nhất là *trước hôm qua* -> `user.streakDays = 1`.
     - Nếu khoản gần nhất là *hôm qua* -> `user.streakDays += 1`.
     - Nếu khoản gần nhất là *hôm nay* -> Giữ nguyên.
     - Tự động lưu cập nhật vào `UserEntity`.

5. **Hệ thống Local Notification bằng WorkManager & Đồng bộ Thông báo**
   - **Android (`LocalNotificationHelper.kt`, `DailyReminderWorker.kt`, `BudgetAlertWorker.kt`, `NotificationManager.kt`):**
     - **Loại 1 — Daily Reminder (20:00 hằng ngày):** Lên lịch qua `PeriodicWorkRequest` (`DailyReminderWorker`). Tới 20:00 sẽ kiểm tra qua API / `UserManager` xem hôm nay có giao dịch nào chưa. Nếu chưa có -> Bắn Local Notification nhắc nhở giữ Streak và đồng bộ lên danh sách thông báo.
     - **Loại 2 — Daily Budget Alert:** Tự động tính `Hạn mức mỗi ngày = Hạn mức tháng / Số ngày trong tháng`. Khi thêm chi tiêu mới làm tổng chi trong ngày vượt hạn mức này -> Kích hoạt `BudgetAlertWorker` bắn Local Notification và lưu thông báo cảnh báo.
     - **Loại 3 — Monthly 80% Budget Alert:** Khi thêm chi tiêu mới làm tổng chi tháng vượt 80% hạn mức tháng VÀ thỏa điều kiện `(Số tiền còn lại / Số ngày còn lại) < Hạn mức mỗi ngày` -> Kích hoạt `BudgetAlertWorker` bắn Local Notification và lưu thông báo cảnh báo.
   - **UI Thông báo (`MainScreen.kt`, `NotificationSheet.kt`):** Hiển thị chấm đỏ (Red Dot Badge) trên icon Chuông khi có thông báo chưa đọc, phân loại màu sắc theo loại thông báo và tự động điều hướng tới Tab tương ứng khi người dùng chạm vào thông báo.

---

## 2. Định hướng nâng cấp trong tương lai (Tùy chọn)

- **Lưu trữ Hình ảnh trên Cloud Storage:** Hiện tại hệ thống đang lưu trữ file ảnh trực tiếp qua `FileUseCaseImpl` trên ổ đĩa Server (`uploads/`). Trong tương lai khi triển khai thực tế quy mô lớn có thể nâng cấp lên AWS S3 hoặc Firebase Storage.

## Chúc bạn code vui vẻ! 🚀
