# Báo cáo Kết quả Đạt được: Xử lý Triệt để N+1 Query & Tối ưu Hiệu năng Hệ thống (Web Admin & API)

Tài liệu này tổng hợp các kết quả kỹ thuật và chỉ số định lượng đạt được sau khi hoàn tất tối ưu hóa truy vấn cơ sở dữ liệu và kiến trúc giao tiếp nội bộ của hệ thống **PulseFit (`gym-api`)** theo tài liệu `doc_prompt/N+1Query/checklist.md`.

---

## 1. Tóm tắt Kết quả Cốt lõi

1. **Đưa độ phức tạp truy vấn từ tuyến tính `O(N)` về hằng số `O(1)`:** Toàn bộ các màn hình quản trị từng bị lỗi `N + 1` và `2N + 1` nặng (Quản lý PT, Lịch PT, Lịch sử buổi tập PT, Đánh giá PT, Chi tiết Hội viên, Giám sát Vận hành) nay chỉ thực thi cố định **từ 1 đến 3 câu lệnh SQL**, bất kể dữ liệu trong bảng tăng lên hàng trăm hay hàng chục nghìn bản ghi.
2. **Xóa bỏ hoàn toàn việc kéo toàn bộ bảng lên RAM (Full-Table Scan in Memory) & bổ sung B-Tree Index:** Các bộ lọc tìm kiếm theo từ khóa, PT, trạng thái và khoảng thời gian được đẩy trực tiếp xuống MySQL thông qua `JpaSpecificationExecutor` kết hợp **4 chỉ mục (`@Index`) vật lý mới**, giúp truy vấn theo thời gian đạt tốc độ mili-giây.
3. **Loại bỏ 100% độ trễ vòng lặp HTTP nội bộ (Loopback HTTP):** Chuyển `GymApiMemberClient`, đăng nhập và đăng xuất của cổng Admin từ việc tự bắn `RestClient` vào `http://localhost:8081/api/v1/...` sang **gọi trực tiếp Application `@Service` trong cùng JVM (In-Process)** theo đúng chuẩn **Modular Monolith**. Nhờ đó cắt bỏ 1–5 vòng tuần tự TCP/HTTP + serialize JSON và **1–5 câu SQL kiểm tra lại JWT trùng lặp** trên mỗi lần chuyển trang, đồng thời triệt tiêu nguy cơ nghẽn cứng Tomcat Thread Pool khi nhiều người dùng thao tác cùng lúc.
4. **Thiết lập cơ chế chống tái phát N+1 dài hạn:** Kích hoạt lưới an toàn toàn cục `hibernate.default_batch_fetch_size: 30` và xây dựng bộ kiểm thử tự động `AdminQueryPerformanceTest` dùng **Hibernate `Statistics`** khóa cứng số câu SQL tối đa (**40/40 bài test tự động đạt `BUILD SUCCESS`**).

---

## 2. Bảng Đối chiếu Định lượng: Trước và Sau khi Xử lý

*(Ví dụ quy mô thực tế: Hệ thống có `M = 20` Huấn luyện viên, `N = 100` lịch sử đặt lịch PT, hội viên có `C = 30` lượt check-in & `K = 10` lần đo chỉ số bởi các PT khác nhau, `R = 5` lễ tân trực quầy trong ngày. Với Cloud MySQL như Aiven có độ trễ mạng trung bình ~40–50ms/query):*

| Màn hình / Nghiệp vụ trên Web Admin | Trước khi xử lý (Số câu SQL & HTTP nội bộ) | Sau khi xử lý (Số câu SQL & Giao tiếp) | Mức giảm tải truy vấn | Thời gian chờ DB ước tính (Cloud MySQL RTT ~45ms) |
|---|---|---|---|---|
| **Trang chủ** (`/admin`, `/staff`) | `1` (Guard) + `1` (JWT) + tải toàn bộ bản ghi Check-in cả ngày kèm N+1 lễ tân $\approx$ **9 SQL + 1 HTTP** | `1` (Guard) + `4` câu `COUNT(*)` nhẹ trên Index = **5 SQL, 0 HTTP** (không tải entity lên RAM) | Giảm ~100% dung lượng dữ liệu tải thừa | Từ ~500ms+ $\rightarrow$ **~150–200ms** |
| **Quản lý PT** (`/admin/trainers`) | `1` (Guard) + `1` (JWT) + `(1 + 2M)` = **43 SQL + 1 HTTP** | `1` (Guard) + `2` SQL (`JOIN FETCH` + `GROUP BY`) = **3 SQL, 0 HTTP** | **Giảm 93% số câu SQL** (`43` $\rightarrow$ `3`) | Từ ~1.95 giây $\rightarrow$ **~135ms** |
| **Lịch dạy PT** (`/admin/schedule`) | `1` (Guard) + `2` (JWT) + `(1 + 2M)` (tải dropdown PT) + `1` (Lịch) = **45 SQL + 2 HTTP tuần tự** | `1` (Guard) + `2` (PT) + `1` (Lịch) = **4 SQL, 0 HTTP** | **Giảm 91% số câu SQL** (`45` $\rightarrow$ `4`) | Từ ~2.10 giây $\rightarrow$ **~180ms** |
| **Lịch sử buổi PT** (`/admin/operations/training-history`) | `1` (Guard) + `2` (JWT) + `(1 + 2M)` (PT) + `(1 + 2N)` (quét cả bảng `bookings` + lặp Session & Count) = **245 SQL + 2 HTTP tuần tự** | `1` (Guard) + `2` (PT) + `3` (Booking lọc dưới SQL + Batch Session + Batch Count) = **6 SQL, 0 HTTP** | **Giảm 97.5% số câu SQL** (`245` $\rightarrow$ `6`) | Từ **~11.0 giây** $\rightarrow$ **~270ms** |
| **Đánh giá PT** (`/admin/trainer-reviews`) | `1` (Guard) + `2` (JWT) + `(1 + 2M)` (PT) + `1` (quét cả bảng `reviews` trên RAM) = **45 SQL + 2 HTTP tuần tự** | `1` (Guard) + `2` (PT) + `1` (Review lọc dưới SQL) = **4 SQL, 0 HTTP** | **Giảm 91% số câu SQL** (`45` $\rightarrow$ `4`) | Từ ~2.10 giây $\rightarrow$ **~180ms** |
| **Chi tiết Hội viên** (`/{portal}/members/{id}`) | `1` (Guard) + `5` (JWT) + `2` (Hồ sơ) + `2` (Gói) + `1` (DS gói) + `(1 + G)` (Check-in) + `(1 + 2K)` (Chỉ số cơ thể) $\approx$ **36+ SQL + 5 HTTP tuần tự** | `1` (Guard) + `2` (Hồ sơ) + `1..2` (Gói) + `1` (DS gói) + `1` (Check-in) + `1` (Chỉ số) = **7–8 SQL, 0 HTTP** | **Giảm ~80% số câu SQL & bỏ 5 vòng HTTP nối tiếp** | Từ ~2.00 giây $\rightarrow$ **~300ms** |
| **Giám sát Vận hành** (`/{portal}/operations`) | `1` (Guard) + `1` (JWT) + `2` (Check-in) + `R` (N+1 tên lễ tân) + Transaction ghi (dirty-checking) = **9 SQL + 1 HTTP** | `1` (Guard) + `2` SQL (`JOIN FETCH performedBy.account`, `readOnly = true`) = **3 SQL, 0 HTTP** | **Giảm 67% số câu SQL + tắt Dirty-Checking** | Từ ~450ms $\rightarrow$ **~135ms** |

```mermaid
xychart-beta
    title "So sánh Số lượng Câu lệnh SQL trên 1 lần tải trang (Quy mô 20 PT, 100 Booking)"
    x-axis ["Quản lý PT", "Lịch PT", "Lịch sử PT", "Đánh giá PT", "Chi tiết HV", "Vận hành"]
    y-axis "Số câu lệnh SQL" 0 --> 250
    bar [43, 45, 245, 45, 36, 9]
    bar [3, 4, 6, 4, 7, 3]
```
*(Cột trái: Trước khi tối ưu — tăng tuyến tính theo dữ liệu `O(N)`. Cột phải: Sau khi tối ưu — cố định `O(1)`).*

---

## 3. Chi tiết Kỹ thuật Đã Đạt được theo Từng Lớp Kiến trúc

### 3.1. Tầng JPA Repository & Service — Xóa bỏ hoàn toàn N+1 Query
* **Module Huấn luyện viên (`TrainerRepository`, `ReviewRepository`, `TrainerService`):**
  * Gắn `@EntityGraph(attributePaths = "account")` trên `findAll()`, `findById()`, `findByAccountId()`, `findBySpecializationContainingIgnoreCase()` để gộp bảng `trainers`, `staff` và `app_users` vào 1 lệnh `JOIN`.
  * Thay vòng lặp kéo toàn bộ entity `Review` của từng PT bằng câu truy vấn tổng hợp `summarizeByTrainerIds` (`SELECT trainer.id, AVG(ratingStars), COUNT(r) ... GROUP BY trainer.id`).
* **Module Lịch sử tập PT & Đánh giá PT (`BookingRepository`, `TrainingSessionRepository`, `TrainingHistoryService`, `TrainerReviewService`):**
  * Áp dụng `JpaSpecificationExecutor` kèm `@EntityGraph` để chỉ sinh mệnh đề `WHERE` cho các điều kiện lọc thực tế có truyền vào, giúp bộ lập kế hoạch của MySQL tận dụng tối đa B-Tree Index (thay vì bỏ Index như khi viết điều kiện `OR` tĩnh với tham số `NULL`).
  * Gom toàn bộ `bookingIds` nạp 1 lần qua `findByBookingIdIn(...)` và gom toàn bộ `subscriptionIds` đếm 1 lần qua `countBySubscriptionIdsAndStatuses(...)`.
* **Module Hội viên, Check-in, Chỉ số cơ thể & Lễ tân:**
  * Bổ sung `@EntityGraph` nạp sẵn `subscription.membershipPackage` cho lịch sử check-in hội viên và `performedBy.account` cho bảng giám sát vận hành (`CheckInRecordRepository`).
  * Bổ sung `@EntityGraph(attributePaths = {"enteredBy", "enteredBy.account"})` cho `BodyMeasurementRepository` (xóa bỏ `2K + 1` câu SQL mỗi khi xem biểu đồ/lịch sử chỉ số cơ thể trên cả Web Admin và Mobile App).
  * Bổ sung `@EntityGraph` cho `MemberSubscriptionRepository.findByMemberIdOrderByStartDateDesc` và `ReceptionistRepository.findById` / `findByAccountId`.
  * Sửa `MemberService.accountStatusSpecification` gộp chung biến `var account = root.join("account")`, loại bỏ câu lệnh `INNER JOIN app_users` bị sinh đúp khi lọc trạng thái tài khoản hội viên.

### 3.2. Tối ưu Lưu trữ Vật lý (Database Indexes) & Read-Only Transaction
* Bổ sung **4 chỉ mục vật lý (`@Index`)** mới cho các truy vấn lọc khoảng thời gian và lịch sử cá nhân thường xuyên nhất:
  1. `bookings`: `idx_bookings_scheduled_start (scheduled_start_at)`
  2. `check_in_records`: `idx_check_in_records_time (check_in_time)`
  3. `check_in_records`: `idx_check_in_records_member_time (member_id, check_in_time)`
  4. `body_measurements`: `idx_body_measurements_member_time (member_id, measured_at)`
* Chuyển `CheckInService.getOperationsDashboard(...)` sang `@Transactional(readOnly = true)` để giải phóng RAM và CPU khỏi bước quét dirty-checking của Hibernate trên toàn bộ danh sách check-in.
* Bổ sung `CheckInService.getTodaySummaryStats(...)` dùng câu lệnh `COUNT(*)` trực tiếp dưới SQL phục vụ riêng cho Trang chủ (`HomeController`), không còn tải thừa toàn bộ dữ liệu vận hành chi tiết khi Admin vừa mở trang tổng quan.

### 3.3. Chuẩn hóa Giao tiếp In-Process cho Modular Monolith
* Tái cấu trúc `GymApiMemberClient`, `GymApiAuthenticationProvider`, `AdminTokenRevocationHandler` và `GymApiClientConfig`:
  * Xóa bỏ hoàn toàn việc khởi tạo và gọi `RestClient` vòng ngược lại `localhost:8081`.
  * Vẫn giữ nguyên **100% chữ ký hàm và View/Payload records** của `GymApiMemberClient` cùng kiểm tra `jakarta.validation.Validator` đầu vào, đồng thời chỉ gọi qua các Application `@Service` (tuân thủ nghiêm ngặt ranh giới module tại `docs/architecture/module-boundaries.md`).
  * Lợi ích kép: Tăng tốc phản hồi tức thì trên mọi trang Web Admin, không còn phụ thuộc cứng vào biến cấu hình `GYM_API_BASE_URL` khi đổi cổng chạy ứng dụng, và không còn nguy cơ cạn kiệt luồng xử lý của Tomcat dưới tải đồng thời.

### 3.4. Lưới An toàn Cấu hình & Bảo vệ Tự động Dài hạn
* **Cấu hình `hibernate.default_batch_fetch_size: 30` (`application.yml`):** Đóng vai trò "lưới an toàn" toàn hệ thống — nếu tương lai có phát sinh quan hệ `LAZY` mới chưa kịp gắn `@EntityGraph`, Hibernate vẫn tự động gom truy vấn theo lô `WHERE id IN (?, ..., ?)` 30 bản ghi/lần thay vì bắn lẻ từng câu SQL.
* **Cấu hình `spring.thymeleaf.cache: ${THYMELEAF_CACHE:true}`:** Tự động bật bộ nhớ đệm template HTML khi triển khai thực tế để giảm tải đọc đĩa và phân tích cú pháp HTML, đồng thời giữ `cache: false` trong `application-dev.yml` và `application-local.yml` để thuận tiện khi phát triển giao diện.

---

## 4. Kết quả Kiểm thử Xác nhận (`AdminQueryPerformanceTest` & Regression Tests)

Bộ kiểm thử tích hợp `src/test/java/com/gymmanagement/api/admin/AdminQueryPerformanceTest.java` đã được xây dựng trên cơ chế đo đếm câu lệnh chuẩn bị JDBC thực tế của Hibernate (`SessionFactory.getStatistics().getPrepareStatementCount()`) sau khi xóa sạch bộ đệm L1 (`entityManager.clear()`), với tập dữ liệu mẫu gồm **8 PT, 8 Hội viên, 3 Lễ tân, 12 Booking (kèm Session & Review), 14 lượt Check-in và 6 bản ghi Chỉ số cơ thể**:

| Bài kiểm thử (`AdminQueryPerformanceTest`) | Trần câu SQL cho phép | Kết quả thực tế | Trạng thái |
|---|---|---|---|
| `trainerListExecutesConstantQueriesRegardlessOfTrainerCount` (8 PT) | $\le 2$ SQL | **2 SQL** (trước đây: 17 SQL) | **PASS** |
| `trainingHistoryExecutesConstantQueriesAndSupportsFiltering` (12 Booking + lọc từ khóa) | $\le 3$ SQL | **3 SQL** (trước đây: 25 SQL) | **PASS** |
| `memberDetailCheckInsAndMeasurementsAvoidNPlusOne` (Check-in & 6 lần đo bởi 6 PT) | $= 1$ SQL / danh sách | **1 SQL** (trước đây: 13 SQL) | **PASS** |
| `operationsDashboardAndHomeSummaryAvoidNPlusOne` (10 lượt check-in nhiều lễ tân) | $\le 2$ SQL (Dashboard) | **2 SQL** | **PASS** |
| `trainerReviewsAndMemberListAvoidNPlusOne` (8 Review & phân trang Hội viên) | $= 1$ SQL (Review), $\le 3$ SQL (Member) | **1 SQL & 2 SQL** | **PASS** |
| `adminInProcessFacadeWorksWithoutHttpLoopback` (Gọi chuỗi qua `GymApiMemberClient`) | $\le 9$ SQL tổng hợp, 0 HTTP | **Đạt (0 truy vấn JWT thừa)** | **PASS** |

* **Tổng hợp chạy bộ test hồi quy toàn hệ thống** (`AdminQueryPerformanceTest`, `ScheduleManagementTest`, `ReportsManagementControllerTest`, `BookingRulesTest`, `ScheduleServiceTest`, `ChatServiceTest`, `HoldRequestLifecycleTest`, `RealtimeNotificationTest`, `WebSocketRealtimeIntegrationTest`, `RevenueReportServiceTest`, `ReceptionistAuthenticationTest`):
  * **Kết quả:** `Tests run: 40, Failures: 0, Errors: 0, Skipped: 0` — **`BUILD SUCCESS`**.
  * **Lệnh kiểm chứng lại bất kỳ lúc nào:**
    ```powershell
    .\mvnw.cmd -f backend/gym-api/pom.xml test -Dtest=AdminQueryPerformanceTest
    ```

---

## 5. Danh sách Toàn bộ File Đã Cập nhật / Bổ sung

1. `src/main/java/com/gymmanagement/api/trainer/repository/TrainerRepository.java` *(Cập nhật `@EntityGraph`)*
2. `src/main/java/com/gymmanagement/api/booking/repository/ReviewRepository.java` *(Thêm `summarizeByTrainerIds` & `JpaSpecificationExecutor`)*
3. `src/main/java/com/gymmanagement/api/trainer/service/TrainerService.java` *(Gom nhóm điểm sao `O(1)`)*
4. `src/main/java/com/gymmanagement/api/booking/entity/Booking.java` *(Thêm `idx_bookings_scheduled_start`)*
5. `src/main/java/com/gymmanagement/api/booking/repository/BookingRepository.java` *(Thêm `JpaSpecificationExecutor` + `@EntityGraph`)*
6. `src/main/java/com/gymmanagement/api/booking/repository/TrainingSessionRepository.java` *(Thêm `findByBookingIdIn`)*
7. `src/main/java/com/gymmanagement/api/booking/service/TrainingHistoryService.java` *(Lọc SQL động + nạp batch `O(1)`)*
8. `src/main/java/com/gymmanagement/api/booking/service/TrainerReviewService.java` *(Lọc SQL động bằng `Specification`)*
9. `src/main/java/com/gymmanagement/api/attendance/repository/CheckInRecordRepository.java` *(Bổ sung `@EntityGraph` gói tập & `performedBy.account`)*
10. `src/main/java/com/gymmanagement/api/attendance/repository/TrainerCheckInRecordRepository.java` *(Thêm hàm `countByCheckInTimeBetween...`)*
11. `src/main/java/com/gymmanagement/api/attendance/service/CheckInService.java` *(Thêm `getTodaySummaryStats` & bật `readOnly = true`)*
12. `src/main/java/com/gymmanagement/api/attendance/entity/CheckInRecord.java` *(Thêm 2 `@Index` thời gian & hội viên)*
13. `src/main/java/com/gymmanagement/api/measurement/entity/BodyMeasurement.java` *(Thêm `@Index` hội viên & thời gian đo)*
14. `src/main/java/com/gymmanagement/api/measurement/repository/BodyMeasurementRepository.java` *(Thêm `@EntityGraph` cho `enteredBy.account`)*
15. `src/main/java/com/gymmanagement/api/membership/repository/MemberSubscriptionRepository.java` *(Thêm `@EntityGraph` gói tập)*
16. `src/main/java/com/gymmanagement/api/membership/service/MemberSubscriptionService.java` *(Hỗ trợ tạo gói theo `UUID` nhân viên thực hiện)*
17. `src/main/java/com/gymmanagement/api/member/service/MemberService.java` *(Loại bỏ `JOIN` lặp trên `account`)*
18. `src/main/java/com/gymmanagement/api/staff/repository/ReceptionistRepository.java` *(Thêm `@EntityGraph` cho `findById` & `findByAccountId`)*
19. `src/main/java/com/gymmanagement/api/admin/member/GymApiMemberClient.java` *(Chuyển sang In-Process Application Service Facade)*
20. `src/main/java/com/gymmanagement/api/admin/security/GymApiAuthenticationProvider.java` *(Xác thực đăng nhập Admin trực tiếp qua `AuthService`)*
21. `src/main/java/com/gymmanagement/api/admin/security/AdminTokenRevocationHandler.java` *(Thu hồi token đăng xuất trực tiếp qua `AuthService`)*
22. `src/main/java/com/gymmanagement/api/admin/security/GymApiClientConfig.java` *(Loại bỏ `RestClient` loopback)*
23. `src/main/java/com/gymmanagement/api/admin/controller/HomeController.java` *(Dùng thống kê `COUNT` nhẹ cho Trang chủ)*
24. `src/main/resources/application.yml`, `application-dev.yml`, `application-local.yml` *(Cấu hình `default_batch_fetch_size: 30` & `thymeleaf.cache`)*
25. `src/test/java/com/gymmanagement/api/admin/AdminQueryPerformanceTest.java` *(Bộ kiểm thử tự động khóa trần số câu SQL)*
