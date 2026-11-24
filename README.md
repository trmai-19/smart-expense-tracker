# 📸 SET — Smart Expense Tracker

> **Ứng dụng di động quản lý chi tiêu cá nhân thông minh theo phong cách Locket Widget** — Chụp ảnh khoảnh khắc chi tiêu, viết caption tự nhiên, AI tự động bóc tách số tiền & phân loại danh mục.

---

## 💡 Ý tưởng cốt lõi (Locket-Inspired Expense Tracking)

Các ứng dụng quản lý chi tiêu truyền thống thường khiến người dùng dễ bỏ cuộc vì thao tác nhập liệu rườm rà: phải mở app, bấm tạo giao dịch, chọn từng danh mục, gõ chính xác từng con số rồi mới lưu.

**SET (Smart Expense Tracker)** giải quyết bài toán này bằng cách **mô phỏng trọn vẹn trải nghiệm của Locket Widget** nhưng dành riêng cho **quản lý tài chính cá nhân**:

1. **Mở App là thấy ngay Camera (Camera-First Experience):**
   - Giao diện khởi động mặc định tại màn hình Camera với khung ngắm tỷ lệ **3:4 bo góc lớn** trên nền **Pure Dark Mode** kết hợp hiệu ứng màu **Neon/Gradient** cá nhân hóa.
2. **Chụp ảnh & Viết Caption đè lên ảnh:**
   - Người dùng chỉ cần chụp nhanh hóa đơn, bát phở, ly cà phê hoặc món đồ vừa mua (hoặc chọn ảnh từ thư viện), sau đó gõ một dòng caption ngắn đè trực tiếp lên ảnh như đang đăng Locket (ví dụ: *"Ăn phở bò 50k"*, *"Mua son tặng mẹ 1 củ rưỡi"*, *"Đổ xăng 5 chục"*).
3. **AI Tự động Hóa Nhập liệu (Gemini Vision + Vietnamese Slang NLP):**
   - Không cần tự chọn danh mục hay gõ số tiền chuẩn chỉnh. **Gemini AI** tự động phân tích đồng thời **hình ảnh** và **caption tiếng Việt** (hiểu cả từ lóng, viết tắt như `k`, `cành`, `cá`, `chục`, `lít`, `loét`, `củ`, `trịu`, `rưỡi`...) để trích xuất ra **Số tiền (VNĐ)** và **Danh mục chi tiêu** phù hợp.
4. **Cuộn dọc xem Lịch sử & Lưới Widget Album:**
   - Từ màn hình Camera, vuốt dọc để lướt xem lại từng kỷ niệm chi tiêu toàn màn hình theo dòng thời gian (Vertical Timeline), hoặc vuốt ngang sang Lưới Widget 3 cột để nhìn tổng quan bộ sưu tập chi tiêu của mình.
5. **Giữ lửa thói quen với Chuỗi Streak 🔥 & Cảnh báo Ngân sách Toán học:**
   - Biến việc ghi chép chi tiêu mỗi ngày thành thói quen thú vị nhờ cơ chế tính **Chuỗi ngày liên tiếp (Streak)**, **Trợ lý chat SET AI** nắm rõ từng hóa đơn và hệ thống **Local Notification thông minh**.

---

## 🔄 Các luồng nghiệp vụ chính (Core Business Flows)

### 1. Luồng Chụp & Ghi nhận Chi tiêu Phong cách Locket (`Camera & AI Analyze Flow`)
1. **Chụp hoặc Chọn ảnh:** Người dùng tại **Tab 2 (Camera)** chụp ảnh trực tiếp qua `CameraX` (hỗ trợ đổi camera trước/sau) hoặc chọn ảnh từ Thư viện (`Gallery`).
2. **Viết Caption Locket:** Ảnh vừa chụp hiển thị toàn khung 3:4 kèm thanh nhập caption bán trong suốt đè lên phần dưới bức ảnh.
3. **AI Bóc tách Hóa đơn (`/api/expenses/analyze`):**
   - Khi nhấn nút **Gửi**, ảnh và caption được tải lên Server.
   - Server lưu file ảnh và gửi dữ liệu sang **Gemini AI** để trích xuất JSON `{ "amount": ..., "category": "..." }`.
   - AI ưu tiên số tiền trong caption (nếu có) hoặc đọc tổng tiền trên ảnh hóa đơn, đồng thời tự động xếp vào danh mục tổng quát bằng tiếng Việt (*Ăn uống, Di chuyển, Mua sắm, Giải trí, Hóa đơn, Sức khỏe, Mỹ phẩm, Giáo dục...*).
4. **Xác nhận & Đăng (`/api/expenses`):**
   - Kết quả Số tiền và Danh mục do AI điền sẵn xuất hiện ngay bên dưới ảnh để người dùng kiểm tra hoặc chỉnh sửa nhanh.
   - Nhấn nút **Lưu (✓)** để hoàn tất đăng bài chi tiêu, đồng thời tự động kích hoạt tính toán **Streak** và kiểm tra **Hạn mức ngân sách**.

### 2. Luồng Duyệt Dòng thời gian Dọc & Lưới Album (`Vertical Timeline & Widget Grid Flow`)
- **Dòng thời gian dọc (Vertical Timeline — Tab 2):**
  - Sử dụng `VerticalPager`: **Trang 0** là Camera Preview; **Trang 1 → N** là các bài đăng chi tiêu sắp xếp từ mới nhất đến cũ nhất.
  - Mỗi trang hiển thị ảnh 3:4 bo góc, viên thuốc caption đè trên ảnh, avatar viền màu chủ đạo, tên người dùng và dòng thông tin `Danh mục · Thời gian · Số tiền`.
- **Lưới Widget Locket (Widget Grid — Tab 0):**
  - Hiển thị toàn bộ ảnh chi tiêu dưới dạng lưới 3 cột tỷ lệ 3:4, đính kèm nhãn số tiền ở góc phải trên và caption ở cạnh dưới.
  - Thanh Top Bar hỗ trợ **Bộ lọc Danh mục** (*Tất cả, Ăn uống, Mua sắm...*) đồng bộ cho cả Lưới Widget và Timeline dọc.
  - Chạm vào một ô ảnh bất kỳ trên lưới sẽ tự động chuyển sang Tab Camera và cuộn mượt tới đúng trang chi tiết của hóa đơn đó.

### 3. Luồng Thống kê & Phân tích Chi tiêu (`Analytics Dashboard & Custom Date Range Flow`)
- Tại **Tab 1 (Thống kê / Dashboard)**, hệ thống tổng hợp dữ liệu trực quan từ API `/api/expenses/statistics`:
  - **Thẻ Tổng chi tiêu:** Hiển thị tổng số tiền đã chi trong kỳ đang chọn.
  - **Biểu đồ cột (Bar Chart):** Biểu diễn xu hướng chi tiêu theo thời gian.
  - **Phân bổ Danh mục (Category Breakdown):** Xếp hạng các danh mục chi nhiều nhất kèm tỷ lệ phần trăm (`%`), số tiền cụ thể và thanh tiến độ (progress bar).
- **4 Chế độ lọc kỳ hạn linh hoạt:**
  - `Tuần (WEEK)`: 7 ngày gần nhất.
  - `Tháng (MONTH)`: 4 tuần gần nhất.
  - `Năm (YEAR)`: 12 tháng trong năm hiện tại (`T1` → `T12`).
  - `Tùy chọn (CUSTOM)`: Hộp thoại chọn khoảng ngày (`Từ ngày → Đến ngày`) thiết kế phân tầng gọn nhẹ (`Năm › Tháng › Ngày`), tự động gom nhóm biểu đồ cột theo từng ngày phát sinh giao dịch trong khoảng đã chọn.
- Dữ liệu Dashboard tự động cập nhật ngay mỗi khi người dùng tạo thêm khoản chi tiêu mới.

### 4. Luồng Trợ lý Tài chính Cá nhân SET AI (`AI Financial Assistant Flow`)
- Tại **Tab 3 (Trợ lý SET AI)**, người dùng trò chuyện trực tiếp với AI để hỏi đáp về tình hình chi tiêu và nhận tư vấn tài chính (`/api/chat/send`, `/api/chat/history`):
  - Hỗ trợ các nút gợi ý hỏi nhanh (*"Tổng chi tuần này?"*, *"Gợi ý tiết kiệm"*, *"Chi nhiều nhất cho gì?"*).
  - **Ngữ cảnh Cá nhân hóa Toàn diện:** Khi gửi câu hỏi, Backend tự động đính kèm vào prompt hệ thống:
    1. Thông tin hồ sơ: Tên hiển thị, **Hạn mức ngân sách tháng (`monthlyBudget`)**, **Chuỗi ngày (`streakDays`)**.
    2. Toàn bộ lịch sử chi tiêu chi tiết theo từng tháng (ngày, danh mục, số tiền và ghi chú `caption` của từng hóa đơn).
    3. Lịch sử 10 tin nhắn hội thoại gần nhất để duy trì mạch trò chuyện.
  - **Cơ chế Guardrail (Kiểm soát phạm vi):** Nếu người dùng hỏi các chủ đề ngoài tài chính, chi tiêu, ngân sách hoặc cách dùng ứng dụng, AI tự động từ chối lịch sự đúng vai trò trợ lý tài chính.

### 5. Luồng Chuỗi ngày Streak, Hồ sơ & Đồng bộ Hạn mức (`Streak, Profile & Budget Sync Flow`)
- **Thuật toán tính Chuỗi ngày (Streak Days) tự động:**
  - Không dùng Cron Job gây tốn tài nguyên; Streak được tính toán tức thì ngay trong `ExpenseUseCaseImpl.createExpense` mỗi khi người dùng thêm khoản chi tiêu mới dựa trên ngày của khoản chi gần nhất trước đó:
    - Nếu khoản chi gần nhất là **hôm qua** → `streakDays += 1` (Tăng chuỗi).
    - Nếu khoản chi gần nhất là **hôm nay** → Giữ nguyên `streakDays`.
    - Nếu khoản chi gần nhất là **trước hôm qua** (hoặc chưa từng có khoản chi nào) → Reset `streakDays = 1`.
- **Quản lý Hồ sơ & Đồng bộ Hạn mức tháng (`/api/users/me`):**
  - Nhấn vào biểu tượng Hồ sơ ở góc trái Top Bar để mở `ProfileScreen`, theo dõi thẻ thống kê **Streak (ngày)** và **Ngân sách tháng (VNĐ)**.
  - Mở `EditProfileSheet` để cập nhật Tên hiển thị, Emoji đại diện, Thông tin liên hệ và **Ngân sách tháng (VNĐ)**. Khi bấm **Lưu**, dữ liệu được lưu đồng thời vào `UserManager` (Local) và đồng bộ trực tiếp lên PostgreSQL qua API `PUT /api/users/me`.
- **Cá nhân hóa Màu sắc Giao diện (`Dynamic Theme Picker`):**
  - Hỗ trợ 12 chủ đề màu Gradient/Neon nổi bật (*Bình Minh, Hoàng Hôn, Mâm Xôi, Đại Dương, Rừng Xanh, Chanh Tươi, Hồng Hạc, Thạch Anh, Lửa Đỏ, Nhiệt Đới, Cực Quang, Đêm Neon*), áp dụng tức thì cho toàn bộ giao diện mà không cần khởi động lại ứng dụng.

### 6. Luồng Thông báo Tự động & Cảnh báo Ngân sách (`WorkManager Notifications & Smart Alerts Flow`)
Hệ thống kết hợp **Android `WorkManager`** (`DailyReminderWorker`, `BudgetAlertWorker`, `LocalNotificationHelper`) và **Backend Database (`notifications`)** để vận hành 3 loại thông báo tự động mà không phụ thuộc vào dịch vụ bên thứ ba:

1. **Loại 1 — Nhắc nhở giữ Streak hằng ngày (`Daily Reminder` lúc 20:00):**
   - Được lập lịch định kỳ vào **20:00 mỗi tối** bằng `PeriodicWorkRequest`.
   - Tự động kiểm tra qua API và bộ nhớ cục bộ xem trong ngày hôm nay người dùng đã thêm giao dịch nào chưa. Nếu chưa có, hệ thống đẩy Local Notification: *"Bạn chưa ghi chép chi tiêu hôm nay! Hãy dành 1 phút để cập nhật nhé để không mất Streak 🔥"* và đồng bộ vào danh sách thông báo trong ứng dụng.
2. **Loại 2 — Cảnh báo vượt hạn mức ngày (`Daily Budget Alert`):**
   - Hệ thống tự động quy đổi:
     $$\text{Hạn mức mỗi ngày} = \frac{\text{Ngân sách tháng}}{\text{Số ngày trong tháng}}$$
   - Ngay khi người dùng thêm khoản chi tiêu mới làm **Tổng chi tiêu trong ngày > Hạn mức mỗi ngày**, hệ thống lập tức bắn Local Notification cảnh báo và lưu thông báo `BUDGET_ALERT`.
3. **Loại 3 — Cảnh báo chạm 80% ngân sách tháng (`Monthly 80% Budget Alert`):**
   - Khi tổng chi tiêu trong tháng vượt ngưỡng **80% Ngân sách tháng**, hệ thống **chỉ** phát cảnh báo nếu thỏa mãn điều kiện toán học:
     $$\frac{\text{Số tiền còn lại trong tháng}}{\text{Số ngày còn lại trong tháng}} < \text{Hạn mức mỗi ngày}$$
   - Điều kiện này giúp cảnh báo chính xác khi tốc độ chi tiêu đang vượt tầm kiểm soát, đồng thời tránh spam thông báo vào những ngày cuối tháng nếu số tiền còn lại chia cho các ngày cuối tháng vẫn lớn hơn hoặc bằng hạn mức ngày.
4. **Huy hiệu Chấm đỏ & Điều hướng Tab Thông minh:**
   - Khi có thông báo chưa đọc, biểu tượng Chuông ở Top Bar hiển thị **Chấm đỏ (Red Dot Badge)**.
   - Mở `NotificationSheet` để xem danh sách thông báo được phân loại màu sắc theo mức độ ưu tiên, bấm *"Đánh dấu đã đọc"* hoặc chạm vào từng thông báo để ứng dụng tự động chuyển ngay tới Tab liên quan:
     - *Cảnh báo hạn mức ngày / tháng* → Chuyển tới **Tab 1 (Dashboard Thống kê)**.
     - *Nhắc nhở chuỗi Streak* → Chuyển tới **Tab 2 (Camera)**.
     - *Gợi ý từ AI* → Chuyển tới **Tab 3 (Trợ lý SET AI)**.

### 7. Luồng Xác thực & Tự động Gia hạn Phiên (`Auth & Silent Token Refresh Flow`)
- Người dùng đăng ký (`/api/auth/register`) hoặc đăng nhập (`/api/auth/login`) để nhận cặp **Access Token** (hiệu lực 24 giờ) và **Refresh Token** (hiệu lực 30 ngày).
- Khi Access Token hết hạn, Backend trả về mã chuẩn `HTTP 401 Unauthorized`. Trên Android, `TokenAuthenticator` của OkHttp tự động chặn phản hồi `401`, gọi ngầm API `/api/auth/refresh` để lấy cặp token mới và tự động thực hiện lại request vừa bị gián đoạn, giúp trải nghiệm người dùng liền mạch tuyệt đối.

---

## 🛠️ Công nghệ & Kiến trúc Hệ thống

| Thành phần | Công nghệ sử dụng |
|---|---|
| **Backend Server** | Kotlin, Spring Boot 3.4.0, Spring Security, Spring Data JPA (Hibernate), JWT (`jjwt 0.12.5`), Gradle (JDK 21) |
| **Android Client** | Kotlin, Jetpack Compose (Material 3), Navigation Compose, CameraX, Retrofit2 + OkHttp3, Coil, WorkManager, Coroutines & LiveData/StateFlow |
| **Cơ sở dữ liệu** | PostgreSQL 15 (`users`, `expenses`, `chat_messages`, `notifications`) |
| **Trí tuệ nhân tạo (AI)** | Google Gemini API (Phân tích ảnh hóa đơn + hiểu caption tiếng Việt + tư vấn tài chính đa lượt) |

### Kiến trúc Clean Architecture
Cả **Server** và **Android** đều tuân thủ nghiêm ngặt kiến trúc phân tầng **Clean Architecture**:
- **`domain/`**: Chứa Domain Models thuần Kotlin, Repository Interfaces và Domain Exceptions (độc lập hoàn toàn với framework).
- **`application/` (Server) / `domain/usecase/` (Android)**: Chứa toàn bộ nghiệp vụ cốt lõi (Use Cases), Input/Output Ports và DTOs.
- **`infrastructure/` (Server) / `data/` (Android)**: Triển khai Persistence (JPA Entities/Repositories, Mappers), Retrofit API Clients, JWT Security, Token Authenticator và Gemini AI Adapters.
- **`presentation/`**: REST Controllers (trên Server) và Jetpack Compose Screens, BottomSheets, ViewModels, WorkManager Workers (trên Android).

```text
mobile-app/
├── docs/                   ← Tài liệu chi tiết toàn hệ thống
│   ├── API_Documentation.md
│   ├── Database_Schema.md
│   ├── Developer_Handover.md
│   ├── Navigation_Flow.md
│   ├── System_Architecture.md
│   ├── UI_Documentation.md
│   └── Use_Cases.md
├── server/                 ← Spring Boot REST API (Kotlin, Gradle)
│   ├── docker-compose.yml  ← Cấu hình container PostgreSQL
│   └── src/
│       ├── main/kotlin/com/smartexpense/api/
│       │   ├── domain/
│       │   ├── application/
│       │   ├── infrastructure/
│       │   └── presentation/
│       └── test/kotlin/com/smartexpense/api/
├── android/                ← Ứng dụng Android Native (Jetpack Compose)
│   └── app/src/main/kotlin/com/smartexpense/android/
│       ├── domain/
│       ├── data/
│       ├── di/
│       ├── presentation/
│       └── ui/theme/
└── README.md
```

---

## 📡 Tổng hợp REST API Endpoints

| Nhóm | Phương thức & Đường dẫn | Mô tả chức năng |
|---|---|---|
| **Auth** | `POST /api/auth/register` | Đăng ký tài khoản mới, khởi tạo hồ sơ & trả về cặp JWT Token |
| **Auth** | `POST /api/auth/login` | Đăng nhập và nhận Access Token + Refresh Token |
| **Auth** | `POST /api/auth/refresh` | Làm mới Access Token bằng Refresh Token khi hết hạn |
| **User** | `GET /api/users/me` | Lấy thông tin hồ sơ, hạn mức ngân sách tháng (`monthlyBudget`) & chuỗi `streakDays` |
| **User** | `PUT /api/users/me` | Cập nhật tên hiển thị, ảnh đại diện, màu chủ đạo và đồng bộ hạn mức ngân sách tháng |
| **Expense** | `POST /api/expenses/analyze` | Upload ảnh (`MultipartFile`) + caption để Gemini AI tự động bóc tách số tiền & danh mục |
| **Expense** | `POST /api/expenses` | Lưu khoản chi tiêu mới, tự động tính toán lại `streakDays` & kiểm tra cảnh báo ngân sách |
| **Expense** | `GET /api/expenses` | Lấy danh sách lịch sử chi tiêu sắp xếp từ mới nhất đến cũ nhất |
| **Expense** | `GET /api/expenses/statistics` | Thống kê tổng chi, biểu đồ cột & cơ cấu danh mục theo `WEEK`, `MONTH`, `YEAR`, `CUSTOM` |
| **Chat AI** | `POST /api/chat/send` | Gửi tin nhắn tư vấn tài chính tới SET AI kèm ngữ cảnh chi tiêu & ngân sách cá nhân |
| **Chat AI** | `GET /api/chat/history` | Lấy lịch sử hội thoại giữa người dùng và SET AI |
| **Notification** | `GET /api/notifications` | Lấy danh sách thông báo & cảnh báo của người dùng |
| **Notification** | `POST /api/notifications` | Tạo bản ghi thông báo mới (đồng bộ từ Daily Reminder Worker) |
| **Notification** | `PATCH /api/notifications/{id}/read` | Đánh dấu một thông báo là đã đọc |
| **Notification** | `PATCH /api/notifications/read-all` | Đánh dấu toàn bộ thông báo của người dùng là đã đọc |
| **File** | `POST /api/files/upload` / `DELETE /api/files/delete` | Tải lên và xóa file ảnh hóa đơn trên Server |

---

## 🚀 Hướng dẫn Khởi chạy Dự án

### 1. Khởi chạy Database & Backend Server
1. Đảm bảo máy đã cài đặt **JDK 21** và **Docker** (hoặc PostgreSQL chạy ở cổng `5432`).
2. Khởi động PostgreSQL bằng Docker Compose:
   ```powershell
   cd server
   docker compose up -d
   ```
3. Cấu hình `GEMINI_API_KEY` trong biến môi trường hoặc trong `server/src/main/resources/application.yml`.
4. Chạy ứng dụng Spring Boot:
   ```powershell
   .\gradlew.bat bootRun
   ```
   *(Khi khởi động lần đầu, `DataSeeder` sẽ tự động tạo tài khoản mẫu `test@gmail.com` / mật khẩu `123456` cùng dữ liệu chi tiêu và thông báo mẫu để trải nghiệm ngay).*

### 2. Khởi chạy Ứng dụng Android
1. Mở thư mục `android/` bằng **Android Studio**.
2. Nếu chạy trên thiết bị thật hoặc máy ảo qua cáp ADB, chạy lệnh ánh xạ cổng để kết nối với Backend `127.0.0.1:8080`:
   ```powershell
   adb reverse tcp:8080 tcp:8080
   ```
3. Nhấn **Run (`Shift + F10`)** để cài đặt và trải nghiệm ứng dụng trên thiết bị Android.

---

## 📚 Tài liệu Chi tiết (`docs/`)

Toàn bộ thiết kế kỹ thuật của hệ thống được tài liệu hóa chi tiết trong thư mục `docs/`:
- [**Use_Cases.md**](file:///d:/mobile-app/docs/Use_Cases.md) — Đặc tả chi tiết 9 Use Cases từ xác thực, chụp Locket, thống kê, chat AI đến thông báo và hồ sơ.
- [**System_Architecture.md**](file:///d:/mobile-app/docs/System_Architecture.md) — Kiến trúc Clean Architecture, cấu trúc package của Server và Android.
- [**API_Documentation.md**](file:///d:/mobile-app/docs/API_Documentation.md) — Danh mục các REST API endpoints và quy ước DTO.
- [**Database_Schema.md**](file:///d:/mobile-app/docs/Database_Schema.md) — Thiết kế bảng, khóa ngoại và chỉ mục PostgreSQL.
- [**Navigation_Flow.md**](file:///d:/mobile-app/docs/Navigation_Flow.md) — Sơ đồ luồng điều hướng màn hình, Horizontal/Vertical Pager và Bottom Sheet.
- [**UI_Documentation.md**](file:///d:/mobile-app/docs/UI_Documentation.md) — Nguyên tắc thiết kế giao diện Locket Dark Mode, bảng màu Neon và chiến lược tương thích đa thiết bị.
- [**Developer_Handover.md**](file:///d:/mobile-app/docs/Developer_Handover.md) — Nhật ký bàn giao và trạng thái hoàn thiện toàn bộ các tính năng của dự án.
