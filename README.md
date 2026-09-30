# PulseFit Gym Management System

PulseFit là hệ thống quản lý phòng gym gồm một ứng dụng Flutter cho hội viên/PT và một ứng dụng Spring Boot duy nhất cung cấp API, Web Admin Thymeleaf và kết nối MySQL.

## Thành phần đang sử dụng

```text
mobile-app/                 Flutter App cho Member và PT
backend/gym-api/            REST API + Web Admin + nghiệp vụ + truy cập MySQL
docs/                       Tài liệu kiến trúc/API/database
```

Web Admin không phải một service riêng. Giao diện, controller và tài nguyên của Web Admin nằm trong `backend/gym-api/src/main/resources/templates`, `static` và package `api.admin`.

## Chức năng chính

- Xác thực JWT cho Mobile/API và session cho Web Admin.
- Phân quyền `ADMIN`, `RECEPTIONIST`, `TRAINER`, `MEMBER`.
- Admin quản lý hội viên, gói tập và tài khoản PT.
- Member xem PT/lịch khả dụng, đặt/hủy lịch, xem lịch hẹn và đánh giá sau buổi tập.
- PT quản lý lịch khả dụng, xử lý yêu cầu, hủy/hoàn thành buổi tập và xem thông báo.
- Trừ lượt PT khi hoàn thành, giữ slot khi đặt và kiểm soát xung đột lịch.
- Thông báo trong ứng dụng cho các thay đổi liên quan đến lịch tập.

## Chạy trực tiếp

Backend cần JDK 21 và MySQL 8-compatible (MySQL local hoặc Aiven). Cấu hình kết nối bằng biến môi trường:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/gym_db?serverTimezone=UTC"
$env:SPRING_DATASOURCE_USERNAME = "gym_user"
$env:SPRING_DATASOURCE_PASSWORD = "your_password"
$env:AUTH_JWT_SECRET = "replace_with_a_long_random_secret"
```

Sau đó chạy backend từ thư mục gốc:

```powershell
.\mvnw.cmd -pl backend/gym-api spring-boot:run
```

Web Admin và REST API dùng chung backend:

| Thành phần | Địa chỉ |
|---|---|
| Web Admin | http://localhost:8080/login |
| REST API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

Ứng dụng Flutter:

```powershell
cd mobile-app
flutter pub get
flutter run
```

API mặc định là `http://10.0.2.2:8080` trên Android Emulator và `http://localhost:8080` trên Web/desktop. Có thể thay đổi khi chạy:

```powershell
flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8080
```

## Tài khoản demo

Seeder chỉ chạy với profile `local`/`dev` khi `AUTH_DEMO_SEED_ENABLED=true`.

| Vai trò | Tài khoản | Mật khẩu |
|---|---|---|
| Member | `0900000001` | `Temp@12345` |
| PT | `0900000002` | `Temp@12345` |
| Lễ tân | `0900000003` | `Temp@12345` |
| Admin | `admin` | `admin` |

Chỉ dùng các tài khoản trên cho phát triển và kiểm thử.

## Build và kiểm tra

```powershell
.\mvnw.cmd -B -pl backend/gym-api test

cd mobile-app
flutter analyze
flutter test
```

## Cấu hình và bảo mật

- Không commit `.env` hoặc thông tin kết nối MySQL/Aiven lên Git.
- File `application-local-secrets.yml` chỉ dùng trên máy phát triển và bị Git bỏ qua.
- Tắt demo seeder, thay toàn bộ mật khẩu mặc định và cấu hình JWT/SMTP riêng trước khi triển khai thật.
- Dùng `MAIL_DELIVERY=console` nếu không cần gửi email SMTP thật.
