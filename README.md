# PulseFit Gym Management System

Hệ thống quản lý phòng gym trên Web và Mobile, phục vụ quản trị viên, lễ tân, huấn luyện viên và hội viên. Repository được tổ chức theo mô hình monorepo với một Backend modular monolith, một trang quản trị Web và một ứng dụng Flutter.

## Chức năng hiện có

- Đăng nhập bằng số điện thoại và mật khẩu.
- Xác thực JWT cho Mobile/API và session cho Admin Web.
- Phân quyền `ADMIN`, `RECEPTIONIST`, `TRAINER`, `MEMBER`.
- Đổi mật khẩu ở lần đăng nhập đầu tiên.
- Trang chủ Mobile theo thông tin người dùng đăng nhập.
- Trang quản trị Web riêng cho Admin và Lễ tân.
- Quản lý hội viên: tìm kiếm, lọc, xem chi tiết, tạo và cập nhật hồ sơ.
- Quản lý trạng thái hoạt động và trạng thái khóa tài khoản hội viên.
- Tự sinh mật khẩu ban đầu khi tạo hội viên và gửi qua email SMTP.
- Lưu ảnh đại diện hội viên trong Docker volume.
- Swagger/OpenAPI và health check cho Backend.

Các phân hệ gói tập, thanh toán, lịch tập, đặt lịch, thông báo và báo cáo đang được phát triển tiếp.

## Công nghệ sử dụng

| Thành phần | Công nghệ |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA |
| Admin Web | Spring MVC, Thymeleaf, HTML, CSS, JavaScript |
| Mobile App | Flutter, Dart, Riverpod, Dio, GoRouter, Secure Storage |
| Database | MySQL 8.4 |
| Hạ tầng local | Docker Desktop, Docker Compose |
| CI | GitHub Actions |

## Kiến trúc

Flutter App và Admin Web cùng sử dụng API từ `gym-api`. Backend là một ứng dụng modular monolith; các nghiệp vụ được tách thành module nhưng cùng chạy trong một tiến trình và dùng chung database `gym_db`.

```text
Flutter App ───────────────┐
                           ├──> gym-api ───> MySQL
Admin Web (Thymeleaf) ─────┘
```

Các module chính trong Backend:

- `auth`: tài khoản, đăng nhập, JWT và đổi mật khẩu.
- `member`: hồ sơ và trạng thái hội viên.
- `membership`: gói tập của hội viên.
- `trainer`, `booking`, `notification`, `reporting`: khung cho các nghiệp vụ tiếp theo.
- `shared`: security, exception handling và cấu hình dùng chung.

## Cấu trúc repository

```text
admin-web/          Trang quản trị dành cho Admin và Lễ tân
backend/gym-api/    Backend Spring Boot chính
mobile-app/         Ứng dụng Flutter
infrastructure/     Cấu hình Docker và database
docs/               Tài liệu kiến trúc, API, database và triển khai
.github/workflows/  GitHub Actions CI
```

## Tài khoản test

Docker Compose tự tạo các tài khoản sau khi database được khởi tạo lần đầu. Cơ chế này chỉ hoạt động với profile `local` hoặc `dev` và có thể tắt bằng `AUTH_DEMO_SEED_ENABLED=false`.

| Vai trò | Số điện thoại | Email | Mật khẩu | Nơi đăng nhập |
|---|---|---|---|---|
| Hội viên | `0900000001` | `member.demo@gym.local` | `Temp@12345` | Mobile App |
| Huấn luyện viên | `0900000002` | `trainer.demo@gym.local` | `Temp@12345` | Mobile App |
| Lễ tân | `0900000003` | `reception.demo@gym.local` | `Temp@12345` | Admin Web |
| Quản trị viên | `0900000004` | `admin.demo@gym.local` | `Temp@12345` | Admin Web |

> Tài khoản demo chỉ được tạo nếu số điện thoại và email chưa tồn tại. Seeder không ghi đè mật khẩu đã được người dùng thay đổi trong database hiện có.

Nếu đang dùng Docker volume cũ và tài khoản đã đổi mật khẩu, có thể dùng thông tin hiện tại hoặc chủ động xóa volume để tạo lại dữ liệu demo từ đầu. Lệnh `docker compose down -v` sẽ xóa toàn bộ dữ liệu MySQL và ảnh hội viên đang lưu trong volume.

## Yêu cầu môi trường

- Docker Desktop có Docker Compose.
- Flutter SDK nếu chạy Mobile App.
- JDK 21 nếu chạy các ứng dụng Java ngoài Docker.
- Git.

Không cần cài MySQL hoặc Maven riêng khi chạy theo hướng dẫn Docker. Repository đã có Maven Wrapper.

## Chạy nhanh bằng Docker

### 1. Tạo file cấu hình local

```powershell
git clone https://github.com/NgQuVi/gym-management-system.git
cd gym-management-system
Copy-Item .env.example .env
```

Không commit file `.env` vì file này có thể chứa mật khẩu database, JWT secret và thông tin SMTP.

### 2. Build và khởi động hệ thống

```powershell
docker compose up -d --build
docker compose ps
```

Các container cần ở trạng thái chạy: `mysql`, `gym-api` và `admin-web`.

### 3. Truy cập hệ thống

| Dịch vụ | Địa chỉ |
|---|---|
| Admin Web | http://localhost:8090/login |
| Gym API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Backend health | http://localhost:8080/actuator/health |
| Danh sách module | http://localhost:8080/api/v1/system/modules |
| MySQL từ máy host | `localhost:3307` |

MySQL dùng cổng `3307` trên máy host để tránh trùng với MySQL local. Các container kết nối nội bộ tới `mysql:3306`.

### 4. Xem log hoặc dừng hệ thống

```powershell
docker compose logs -f
docker compose logs -f gym-api
docker compose logs -f admin-web
docker compose down
```

Sau khi sửa Backend hoặc Admin Web:

```powershell
docker compose up -d --build gym-api admin-web
```

## Chạy Mobile App

Khởi động Docker trước để Backend hoạt động, sau đó:

```powershell
cd mobile-app
flutter pub get
flutter run
```

API URL mặc định:

- Android Emulator: `http://10.0.2.2:8080`
- Flutter Web, Windows và các nền tảng local khác: `http://localhost:8080`

Có thể ghi đè địa chỉ API:

```powershell
flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8080
```

Khi chạy trên điện thoại thật, dùng IP LAN của máy đang chạy Docker và bảo đảm điện thoại cùng mạng Wi-Fi.

## Cấu hình email gửi mật khẩu hội viên

Mặc định `MAIL_DELIVERY=console`, hệ thống chỉ mô phỏng việc gửi email. Để gửi email thật bằng Gmail, cập nhật `.env`:

```dotenv
MAIL_DELIVERY=smtp
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your_email@gmail.com
SMTP_PASSWORD=your_google_app_password
SMTP_AUTH=true
SMTP_STARTTLS=true
```

`SMTP_PASSWORD` phải là Google App Password, không phải mật khẩu Gmail thông thường. Không đưa thông tin SMTP thật vào Git.

## Các biến môi trường chính

| Biến | Ý nghĩa |
|---|---|
| `MYSQL_ROOT_PASSWORD` | Mật khẩu root của MySQL container |
| `MYSQL_USER`, `MYSQL_PASSWORD` | Tài khoản ứng dụng truy cập MySQL |
| `JWT_SECRET` | Khóa ký JWT, tối thiểu 32 byte |
| `JWT_ACCESS_EXPIRATION` | Thời hạn access token, đơn vị mili giây |
| `JWT_REFRESH_EXPIRATION` | Thời hạn refresh token, đơn vị mili giây |
| `AUTH_DEMO_SEED_ENABLED` | Bật/tắt việc tạo tài khoản demo local |
| `DEMO_ACCOUNT_PASSWORD` | Mật khẩu chung khi tạo mới tài khoản demo |
| `AUTH_BOOTSTRAP_ADMIN_ENABLED` | Bật/tắt tạo tài khoản Admin tùy chỉnh |
| `BOOTSTRAP_ADMIN_PHONE` | Số điện thoại Admin tùy chỉnh |
| `BOOTSTRAP_ADMIN_EMAIL` | Email Admin tùy chỉnh |
| `BOOTSTRAP_ADMIN_PASSWORD` | Mật khẩu tạm của Admin tùy chỉnh |
| `MAIL_DELIVERY` | `console` hoặc `smtp` |
| `API_BASE_URL` | Địa chỉ Backend mà Admin Web sử dụng |

## Authentication API

```text
POST /api/v1/auth/login
POST /api/v1/auth/refresh
POST /api/v1/auth/change-password
GET  /api/v1/auth/me
```

Ví dụ đăng nhập:

```powershell
$body = @{
  phone = '0900000001'
  password = 'Temp@12345'
} | ConvertTo-Json

Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8080/api/v1/auth/login `
  -ContentType 'application/json' `
  -Body $body
```

Access token được gửi qua header `Authorization: Bearer <access-token>`.

## API quản lý hội viên

Các endpoint dưới đây yêu cầu `ADMIN` hoặc `RECEPTIONIST`, riêng khóa/mở khóa tài khoản chỉ dành cho `ADMIN`.

```text
GET   /api/v1/members
GET   /api/v1/members/{memberId}
POST  /api/v1/members
PUT   /api/v1/members/{memberId}
PATCH /api/v1/members/{memberId}/active-status
PATCH /api/v1/members/{memberId}/lock-status
```

Hệ thống không có API đăng ký công khai. Hội viên phải được Admin hoặc Lễ tân tạo hồ sơ; mật khẩu ban đầu được hệ thống tự sinh và gửi về email.

## Chạy Java ngoài Docker

Có thể chỉ chạy MySQL bằng Docker:

```powershell
docker compose up -d mysql
```

Sau đó cấu hình MySQL host port là `3307` và chạy mỗi ứng dụng trong một terminal riêng:

```powershell
.\mvnw.cmd -pl backend/gym-api spring-boot:run
.\mvnw.cmd -pl admin-web spring-boot:run
```

## Build và kiểm tra mã nguồn

```powershell
.\mvnw.cmd -B -pl backend/gym-api test
.\mvnw.cmd -B -pl admin-web -am test

cd mobile-app
flutter pub get
flutter analyze
```

GitHub Actions tự chạy Backend CI, Admin Web CI và Mobile CI khi có thay đổi phù hợp trên pull request hoặc các nhánh chính.

## Git workflow

- Tạo nhánh chức năng từ `develop`.
- Đặt tên nhánh theo dạng `feat/...`, `fix/...` hoặc `docs/...`.
- Commit theo Conventional Commits: `feat:`, `fix:`, `docs:`, `ci:`, `chore:`.
- Đồng bộ `develop` trước khi merge để hạn chế conflict.
- Chỉ đưa code đã ổn định từ `develop` lên `main`.

## Lưu ý bảo mật

- Không commit `.env`, JWT secret, SMTP password hoặc access token.
- Không sử dụng tài khoản demo ở môi trường production.
- Tắt `AUTH_DEMO_SEED_ENABLED` khi triển khai thật.
- Thay toàn bộ mật khẩu mặc định trước khi public hệ thống.
- Chỉ mở các endpoint cần thiết ra Internet.

## Trạng thái dự án

Dự án đã có nền tảng xác thực, Admin Web, Mobile App và quản lý hồ sơ hội viên. Các nghiệp vụ gói tập, thanh toán, PT, lịch tập và báo cáo sẽ được hoàn thiện ở các giai đoạn tiếp theo.
