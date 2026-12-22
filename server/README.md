# SET Server (Backend API)

Spring Boot 3.x REST API server cho ứng dụng SET (Smart Expense Tracker), quản lý bằng **Gradle** và kiến trúc **Clean Architecture**.

## 1. Công nghệ sử dụng
- **Framework**: Spring Boot 3.4.0 (Java 21 LTS)
- **Quản lý dự án**: Gradle 8.7
- **Database**: PostgreSQL (JPA / Hibernate)
- **Security**: Spring Security & JWT (JSON Web Token)
- **AI Service**: Google Gemini API

## 2. Cấu trúc Clean Architecture

```
com.smartexpense.api/
├── domain/          ← Entity, Repository Interface, Business Exceptions
├── application/     ← Use Cases, DTOs, Input/Output Ports
├── infrastructure/  ← JPA Repository Impl, Security/JWT Filters, Gemini AI Adapter, Database Config
├── presentation/    ← REST Controllers, Global Exception Handler
└── ServerApplication.java ← Main Spring Boot entrypoint
```

## 3. Cấu hình khoá bí mật (bắt buộc trước khi chạy)

Server **không** chứa khoá bí mật nào trong code. Các giá trị dưới đây được đọc từ biến môi trường,
hoặc từ file `server/secrets.properties` (đã nằm trong `.gitignore`, không bị đẩy lên GitHub).

```bash
cd server
cp secrets.example.properties secrets.properties
# mở secrets.properties và điền:
#   JWT_SECRET      -> tạo bằng: openssl rand -base64 48
#   GEMINI_API_KEY  -> lấy tại https://aistudio.google.com/apikey
#   ADMIN_PASSWORD  -> mật khẩu tài khoản web admin
```

| Biến | Bắt buộc | Ý nghĩa |
|---|---|---|
| `JWT_SECRET` | Có | Khoá ký JWT (Base64, tối thiểu 32 byte) |
| `GEMINI_API_KEY` | Có | API key gọi Gemini (chỉ nằm ở server, app Android không giữ key) |
| `GEMINI_MODEL` | Không | Đổi model Gemini, mặc định `gemini-3.6-flash` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Không | Tài khoản web admin, tự tạo khi server khởi động lần đầu |

## 4. Chạy server với Gradle

### Biên dịch dự án:
```bash
gradle build
```

### Chạy ứng dụng:
```bash
gradle bootRun
```
Server sẽ khởi chạy tại cổng mặc định `http://localhost:8080`.

## 5. Trang web quản trị (Admin)

Sau khi server chạy, mở trình duyệt tại **http://localhost:8080/admin** và đăng nhập bằng `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

- Xem số liệu tổng quan: số người dùng, số khoản chi, tổng tiền, chi tiêu theo danh mục.
- Quản lý người dùng: tìm kiếm, lọc theo trạng thái, khoá / mở khoá tài khoản.
- Xem toàn bộ khoản chi (ảnh, caption, danh mục, số tiền) của từng người dùng.

Các API phía sau nằm dưới `/api/admin/**` và chỉ token có quyền `ROLE_ADMIN` mới gọi được.
