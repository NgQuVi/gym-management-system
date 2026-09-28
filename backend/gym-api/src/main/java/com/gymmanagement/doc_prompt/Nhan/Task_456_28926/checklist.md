# Checklist – Quản lý Hội viên: Sửa thông tin, Trạng thái tài khoản, Xem gói tập & Chỉ số

> **Phạm vi**: Backend API (`/api/v1/members/**`) + Admin Web Panel (Thymeleaf – `/{admin|staff}/members/**`)

---

## Tổng quan hiện trạng

| Chức năng | Trạng thái | Ghi chú |
|---|---|---|
| Sửa thông tin cá nhân (họ tên, ngày sinh, giới tính, CCCD) | ✅ **ĐÃ HOÀN THÀNH** | `PUT /api/v1/members/{id}` – `MemberService.updateMember()` + Admin Web |
| Sửa thông tin liên hệ (phone, email, address) | ✅ **ĐÃ HOÀN THÀNH** | Nằm trong `UpdateMemberRequest` |
| Sửa ảnh hồ sơ (avatar) | ✅ **ĐÃ HOÀN THÀNH** | `avatarUrl` trong DTO + `AvatarStorage` |
| **Ghi chú hội viên (notes)** | ✅ **ĐÃ HOÀN THÀNH** | Field `notes` đã thêm vào Entity, DTO, Service, Admin Web |
| **Thay đổi trạng thái tài khoản (Đang hoạt động / Bảo lưu)** | ✅ **ĐÃ HOÀN THÀNH** | Trạng thái gồm 2 kiểu: `ACTIVE` ("Đang hoạt động") & `ON_HOLD` ("Đang bảo lưu"). `PATCH /api/v1/members/{id}/active-status` toggle active |
| **Xem gói tập đang dùng + thời hạn** | ✅ **ĐÃ HOÀN THÀNH** | `GET /api/v1/members/{id}/subscriptions` + Admin Web hiển thị |
| **Xem lịch sử tập (check-in)** | ✅ **ĐÃ HOÀN THÀNH** | `GET /api/v1/members/{id}/check-ins` + Admin Web hiển thị |
| **Xem chỉ số cơ thể (body measurement)** | ✅ **ĐÃ HOÀN THÀNH** | `GET /api/v1/members/{id}/measurements` + Admin Web hiển thị |

**Kết luận**: Đã hoàn thành toàn bộ các chức năng yêu cầu!

---

## PHẦN A – Thêm ghi chú hội viên (Notes)

### ✅ Step A1 – Thêm field `notes` vào Entity `Member`

**Mục tiêu**: Mở rộng entity `Member` để lưu ghi chú nội bộ (nhân viên ghi cho hội viên).

**Hướng dẫn thực hiện**:

1. **Mở file** `member/entity/Member.java`
2. **Thêm field** sau field `avatarUrl`:
   ```java
   @Column(columnDefinition = "TEXT")
   private String notes;
   ```
3. **Thêm getter**:
   ```java
   public String getNotes() { return notes; }
   ```
4. **Cập nhật method `updateProfile()`** – thêm tham số `String notes`:
   ```java
   public void updateProfile(
           String fullName, String phone, String email,
           LocalDate birthDate, Gender gender,
           String citizenId, String address,
           String avatarUrl, String notes) {
       // ... giữ nguyên các dòng cũ ...
       this.notes = notes;
   }
   ```
5. **Cập nhật constructor** nếu cần (tùy chọn – notes có thể null khi tạo mới).

> **Lưu ý**: Khi thêm column mới, Hibernate auto DDL sẽ tạo cột `notes` kiểu `TEXT`. Nếu dùng migration (Flyway/Liquibase), cần tạo migration script:
> ```sql
> ALTER TABLE members ADD COLUMN notes TEXT;
> ```

---

### ✅ Step A2 – Cập nhật DTO `UpdateMemberRequest` để nhận `notes`

**Mục tiêu**: Cho phép API nhận field `notes` khi cập nhật hội viên.

**Hướng dẫn thực hiện**:

1. **Mở file** `member/dto/UpdateMemberRequest.java`
2. **Thêm field** vào cuối record:
   ```java
   @Size(max = 2000, message = "Ghi chú không được vượt quá 2000 ký tự")
   String notes
   ```
   Record hoàn chỉnh sẽ là:
   ```java
   public record UpdateMemberRequest(
           // ... các field cũ giữ nguyên ...
           @Size(max = 500, message = "Đường dẫn ảnh đại diện không hợp lệ")
           String avatarUrl,
           
           @Size(max = 2000, message = "Ghi chú không được vượt quá 2000 ký tự")
           String notes) {
   }
   ```

---

### ✅ Step A3 – Cập nhật `MemberResponse` để trả về `notes`

**Mục tiêu**: API trả thêm field `notes` trong response.

**Hướng dẫn thực hiện**:

1. **Mở file** `member/dto/MemberResponse.java`
2. **Thêm field `String notes`** vào record (sau `avatarUrl`):
   ```java
   public record MemberResponse(
           // ... các field cũ ...
           String avatarUrl,
           String notes,        // ← thêm
           UserRole role,
           // ... tiếp tục ...
   ```
3. **Cập nhật method `from(Member member)`** – thêm `member.getNotes()` vào đúng vị trí tương ứng.

---

### ✅ Step A4 – Cập nhật `MemberService.updateMember()` truyền `notes`

**Mục tiêu**: Service truyền giá trị `notes` xuống entity khi update.

**Hướng dẫn thực hiện**:

1. **Mở file** `member/service/MemberService.java`
2. **Tìm đến method `updateMember()`**, cập nhật lời gọi `member.updateProfile()`:
   ```java
   member.updateProfile(
           request.fullName().trim(),
           phone,
           email,
           request.birthDate(),
           request.gender(),
           citizenId,
           cleanOptional(request.address()),
           cleanOptional(request.avatarUrl()),
           cleanOptional(request.notes()));    // ← thêm
   ```

---

### ✅ Step A5 – Cập nhật Admin Web (MemberForm, MemberView, MemberPayload, template)

**Mục tiêu**: Admin panel hiển thị và cho phép sửa ghi chú hội viên.

**Hướng dẫn thực hiện**:

1. **Cập nhật `GymApiMemberClient.MemberView`** – thêm field `String notes`
2. **Cập nhật `GymApiMemberClient.MemberPayload`** – thêm field `String notes`
3. **Cập nhật `MemberForm`**:
   - Thêm field:
     ```java
     @Size(max = 2000, message = "Ghi chú không được vượt quá 2000 ký tự")
     private String notes;
     ```
   - Thêm getter/setter
   - Cập nhật `from(MemberView)`: `form.notes = member.notes();`
   - Cập nhật `toPayload()`: truyền thêm `notes`
4. **Cập nhật template** `members/form.html`:
   - Thêm `<textarea>` cho field notes:
     ```html
     <div class="mb-3">
         <label for="notes" class="form-label">Ghi chú</label>
         <textarea id="notes" th:field="*{notes}" class="form-control" 
                   rows="3" maxlength="2000" placeholder="Ghi chú nội bộ về hội viên"></textarea>
     </div>
     ```
5. **Cập nhật template** `members/detail.html`:
   - Hiển thị ghi chú (nếu có):
     ```html
     <dt>Ghi chú</dt>
     <dd th:text="${member.notes() ?: 'Không có'}">Không có</dd>
     ```

---

## PHẦN B – Xem gói tập đang dùng + thời hạn

### Step B1 – Tạo DTO `MemberSubscriptionResponse`

**Mục tiêu**: Tạo DTO để trả về thông tin gói tập cho frontend.

**Hướng dẫn thực hiện**:

1. **Tạo file** `membership/dto/MemberSubscriptionResponse.java`:
   ```java
   package com.gymmanagement.api.membership.dto;

   import com.gymmanagement.api.membership.entity.MemberSubscription;
   import com.gymmanagement.api.membership.entity.SubscriptionStatus;
   import java.time.Instant;
   import java.time.LocalDate;
   import java.util.UUID;

   public record MemberSubscriptionResponse(
           UUID id,
           String packageName,
           int durationMonths,
           LocalDate startDate,
           LocalDate endDate,
           int remainingPtSessions,
           int frozenDaysTotal,
           SubscriptionStatus status,
           Instant purchasedAt) {

       public static MemberSubscriptionResponse from(MemberSubscription sub) {
           return new MemberSubscriptionResponse(
                   sub.getId(),
                   sub.getMembershipPackage().getName(),
                   sub.getMembershipPackage().getDurationMonths(),
                   sub.getStartDate(),
                   sub.getEndDate(),
                   sub.getRemainingPtSessions(),
                   sub.getFrozenDaysTotal(),
                   sub.getStatus(),
                   sub.getPurchasedAt());
       }
   }
   ```

> **Lưu ý**: Kiểm tra `MembershipPackage` entity có method `getName()` và `getDurationMonths()` trước. Nếu tên method khác, điều chỉnh cho phù hợp.

---

### Step B2 – Tạo `MemberSubscriptionService`

**Mục tiêu**: Service lấy danh sách gói tập và gói tập đang active của hội viên.

**Hướng dẫn thực hiện**:

1. **Tạo file** `membership/service/MemberSubscriptionService.java`:
   ```java
   package com.gymmanagement.api.membership.service;

   import com.gymmanagement.api.membership.dto.MemberSubscriptionResponse;
   import com.gymmanagement.api.membership.entity.SubscriptionStatus;
   import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
   import java.util.List;
   import java.util.Optional;
   import java.util.UUID;
   import org.springframework.stereotype.Service;
   import org.springframework.transaction.annotation.Transactional;

   @Service
   public class MemberSubscriptionService {
       private final MemberSubscriptionRepository subscriptionRepository;

       public MemberSubscriptionService(MemberSubscriptionRepository subscriptionRepository) {
           this.subscriptionRepository = subscriptionRepository;
       }

       @Transactional(readOnly = true)
       public List<MemberSubscriptionResponse> findAllByMember(UUID memberId) {
           return subscriptionRepository
                   .findByMemberIdOrderByStartDateDesc(memberId)
                   .stream()
                   .map(MemberSubscriptionResponse::from)
                   .toList();
       }

       @Transactional(readOnly = true)
       public Optional<MemberSubscriptionResponse> findActiveByMember(UUID memberId) {
           return subscriptionRepository
                   .findFirstByMemberIdAndStatusOrderByEndDateDesc(memberId, SubscriptionStatus.ACTIVE)
                   .map(MemberSubscriptionResponse::from);
       }
   }
   ```

---

### Step B3 – Thêm endpoint API xem gói tập theo hội viên

**Mục tiêu**: Tạo REST endpoint để lấy danh sách gói tập + gói đang active.

**Hướng dẫn thực hiện**:

1. **Cập nhật `MembershipController.java`** hoặc tạo endpoint mới trong `MemberController`:

   **Phương án khuyến nghị** – Thêm vào `MemberController` (vì data gắn theo member):
   ```java
   // Inject thêm MemberSubscriptionService
   private final MemberSubscriptionService subscriptionService;

   @GetMapping("/{memberId}/subscriptions")
   @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
   @SecurityRequirement(name = "bearerAuth")
   @Operation(summary = "Danh sách gói tập của hội viên")
   public List<MemberSubscriptionResponse> findSubscriptions(@PathVariable UUID memberId) {
       return subscriptionService.findAllByMember(memberId);
   }

   @GetMapping("/{memberId}/subscriptions/active")
   @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
   @SecurityRequirement(name = "bearerAuth")
   @Operation(summary = "Gói tập đang sử dụng của hội viên")
   public ResponseEntity<MemberSubscriptionResponse> findActiveSubscription(@PathVariable UUID memberId) {
       return subscriptionService.findActiveByMember(memberId)
               .map(ResponseEntity::ok)
               .orElse(ResponseEntity.noContent().build());
   }
   ```

2. **Cập nhật constructor** `MemberController` để inject thêm `MemberSubscriptionService`.

---

### Step B4 – Tích hợp gói tập vào Admin Web (trang chi tiết hội viên)

**Mục tiêu**: Trang chi tiết hội viên hiển thị thông tin gói tập đang dùng + lịch sử mua gói.

**Hướng dẫn thực hiện**:

1. **Cập nhật `GymApiMemberClient`** – thêm method gọi API lấy subscription:
   ```java
   public List<SubscriptionView> findSubscriptions(GymApiPrincipal principal, String memberId) {
       return authorized(principal, token -> restClient.get()
               .uri("/api/v1/members/{memberId}/subscriptions", memberId)
               .header(HttpHeaders.AUTHORIZATION, bearer(token))
               .retrieve()
               .body(new ParameterizedTypeReference<List<SubscriptionView>>() {}));
   }
   ```
   Thêm record `SubscriptionView` bên trong class:
   ```java
   public record SubscriptionView(
           String id, String packageName, int durationMonths,
           LocalDate startDate, LocalDate endDate,
           int remainingPtSessions, int frozenDaysTotal,
           String status, Instant purchasedAt) {}
   ```

2. **Cập nhật `MemberManagementController.detail()`** – truyền thêm subscriptions vào model:
   ```java
   model.addAttribute("subscriptions", memberClient.findSubscriptions(principal, memberId));
   ```

3. **Cập nhật template `members/detail.html`** – thêm section hiển thị gói tập:
   ```html
   <h5>Gói tập</h5>
   <table class="table">
       <thead>
           <tr>
               <th>Tên gói</th>
               <th>Thời hạn</th>
               <th>Ngày bắt đầu</th>
               <th>Ngày kết thúc</th>
               <th>Buổi PT còn lại</th>
               <th>Trạng thái</th>
           </tr>
       </thead>
       <tbody>
           <tr th:each="sub : ${subscriptions}">
               <td th:text="${sub.packageName()}">Basic</td>
               <td th:text="${sub.durationMonths()} + ' tháng'">3 tháng</td>
               <td th:text="${sub.startDate()}">2025-01-01</td>
               <td th:text="${sub.endDate()}">2025-04-01</td>
               <td th:text="${sub.remainingPtSessions()}">5</td>
               <td th:text="${sub.status()}">ACTIVE</td>
           </tr>
       </tbody>
   </table>
   ```

---

## PHẦN C – Xem lịch sử tập (Check-in History)

### Step C1 – Tạo DTO `CheckInRecordResponse`

**Mục tiêu**: Tạo DTO trả về lịch sử check-in của hội viên.

**Hướng dẫn thực hiện**:

1. **Tạo file** `attendance/dto/CheckInRecordResponse.java`:
   ```java
   package com.gymmanagement.api.attendance.dto;

   import com.gymmanagement.api.attendance.entity.CheckInMethod;
   import com.gymmanagement.api.attendance.entity.CheckInRecord;
   import java.time.Instant;
   import java.util.UUID;

   public record CheckInRecordResponse(
           UUID id,
           Instant checkInTime,
           Instant checkOutTime,
           CheckInMethod method,
           String manualReason,
           String packageName) {

       public static CheckInRecordResponse from(CheckInRecord record) {
           return new CheckInRecordResponse(
                   record.getId(),
                   record.getCheckInTime(),
                   record.getCheckOutTime(),
                   record.getMethod(),
                   record.getManualReason(),
                   record.getSubscription().getMembershipPackage().getName());
       }
   }
   ```

> **Lưu ý**: `record.getSubscription().getMembershipPackage()` cần fetch LAZY → cần `@Transactional(readOnly = true)` ở Service hoặc dùng `@EntityGraph` / JOIN FETCH.

---

### Step C2 – Tạo `CheckInService`

**Mục tiêu**: Service lấy lịch sử check-in của hội viên.

**Hướng dẫn thực hiện**:

1. **Tạo package** `attendance/service/` (nếu chưa có)
2. **Tạo file** `attendance/service/CheckInService.java`:
   ```java
   package com.gymmanagement.api.attendance.service;

   import com.gymmanagement.api.attendance.dto.CheckInRecordResponse;
   import com.gymmanagement.api.attendance.repository.CheckInRecordRepository;
   import java.util.List;
   import java.util.UUID;
   import org.springframework.stereotype.Service;
   import org.springframework.transaction.annotation.Transactional;

   @Service
   public class CheckInService {
       private final CheckInRecordRepository checkInRecordRepository;

       public CheckInService(CheckInRecordRepository checkInRecordRepository) {
           this.checkInRecordRepository = checkInRecordRepository;
       }

       @Transactional(readOnly = true)
       public List<CheckInRecordResponse> findByMember(UUID memberId) {
           return checkInRecordRepository
                   .findByMemberIdOrderByCheckInTimeDesc(memberId)
                   .stream()
                   .map(CheckInRecordResponse::from)
                   .toList();
       }
   }
   ```

---

### Step C3 – Thêm endpoint API xem lịch sử tập

**Mục tiêu**: REST endpoint lấy lịch sử check-in theo hội viên.

**Hướng dẫn thực hiện**:

1. **Thêm vào `MemberController`** (hoặc tạo `AttendanceController` riêng):
   ```java
   // Inject CheckInService
   private final CheckInService checkInService;

   @GetMapping("/{memberId}/check-ins")
   @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
   @SecurityRequirement(name = "bearerAuth")
   @Operation(summary = "Lịch sử check-in của hội viên")
   public List<CheckInRecordResponse> findCheckIns(@PathVariable UUID memberId) {
       return checkInService.findByMember(memberId);
   }
   ```

2. **Tùy chọn**: Thêm phân trang với `Pageable` nếu lịch sử lớn:
   ```java
   public Page<CheckInRecordResponse> findCheckIns(
           @PathVariable UUID memberId,
           @RequestParam(defaultValue = "0") int page,
           @RequestParam(defaultValue = "20") int size) {
       // Cần thêm method phân trang trong Repository
   }
   ```

---

### Step C4 – Tích hợp lịch sử tập vào Admin Web

**Mục tiêu**: Trang chi tiết hội viên hiển thị lịch sử check-in.

**Hướng dẫn thực hiện**:

1. **Cập nhật `GymApiMemberClient`** – thêm method + record:
   ```java
   public record CheckInView(
           String id, Instant checkInTime, Instant checkOutTime,
           String method, String manualReason, String packageName) {}

   public List<CheckInView> findCheckIns(GymApiPrincipal principal, String memberId) {
       return authorized(principal, token -> restClient.get()
               .uri("/api/v1/members/{memberId}/check-ins", memberId)
               .header(HttpHeaders.AUTHORIZATION, bearer(token))
               .retrieve()
               .body(new ParameterizedTypeReference<List<CheckInView>>() {}));
   }
   ```

2. **Cập nhật `MemberManagementController.detail()`**:
   ```java
   model.addAttribute("checkIns", memberClient.findCheckIns(principal, memberId));
   ```

3. **Cập nhật template `members/detail.html`**:
   ```html
   <h5>Lịch sử tập</h5>
   <table class="table">
       <thead>
           <tr>
               <th>Thời gian vào</th>
               <th>Thời gian ra</th>
               <th>Phương thức</th>
               <th>Gói tập</th>
               <th>Ghi chú</th>
           </tr>
       </thead>
       <tbody>
           <tr th:each="ci : ${checkIns}">
               <td th:text="${#temporals.format(ci.checkInTime(), 'dd/MM/yyyy HH:mm')}"></td>
               <td th:text="${ci.checkOutTime() != null ? #temporals.format(ci.checkOutTime(), 'dd/MM/yyyy HH:mm') : 'Đang tập'}"></td>
               <td th:text="${ci.method()}">QR</td>
               <td th:text="${ci.packageName()}">Basic</td>
               <td th:text="${ci.manualReason() ?: '-'}">-</td>
           </tr>
       </tbody>
   </table>
   ```

---

## PHẦN D – Xem chỉ số cơ thể (Body Measurements)

### Step D1 – Tạo DTO `BodyMeasurementResponse`

**Mục tiêu**: Tạo DTO trả về chỉ số cơ thể cho frontend.

**Hướng dẫn thực hiện**:

1. **Tạo package** `measurement/dto/` (nếu chưa có)
2. **Tạo file** `measurement/dto/BodyMeasurementResponse.java`:
   ```java
   package com.gymmanagement.api.measurement.dto;

   import com.gymmanagement.api.measurement.entity.BodyMeasurement;
   import java.math.BigDecimal;
   import java.time.Instant;
   import java.util.UUID;

   public record BodyMeasurementResponse(
           UUID id,
           Instant measuredAt,
           BigDecimal weightKg,
           BigDecimal bodyFatPercent,
           BigDecimal muscleMassKg,
           BigDecimal bodyWaterPercent,
           BigDecimal proteinPercent,
           String note,
           String trainerName) {

       public static BodyMeasurementResponse from(BodyMeasurement m) {
           return new BodyMeasurementResponse(
                   m.getId(),
                   m.getMeasuredAt(),
                   m.getWeightKg(),
                   m.getBodyFatPercent(),
                   m.getMuscleMassKg(),
                   m.getBodyWaterPercent(),
                   m.getProteinPercent(),
                   m.getNote(),
                   m.getEnteredBy().getFullName());
       }
   }
   ```

> **Lưu ý**: Kiểm tra `Trainer` entity có method `getFullName()` hay không. Nếu không có, dùng getter phù hợp (ví dụ `getName()`).

---

### Step D2 – Tạo `BodyMeasurementService`

**Mục tiêu**: Service lấy danh sách chỉ số cơ thể của hội viên.

**Hướng dẫn thực hiện**:

1. **Tạo package** `measurement/service/` (nếu chưa có)
2. **Tạo file** `measurement/service/BodyMeasurementService.java`:
   ```java
   package com.gymmanagement.api.measurement.service;

   import com.gymmanagement.api.measurement.dto.BodyMeasurementResponse;
   import com.gymmanagement.api.measurement.repository.BodyMeasurementRepository;
   import java.util.List;
   import java.util.UUID;
   import org.springframework.stereotype.Service;
   import org.springframework.transaction.annotation.Transactional;

   @Service
   public class BodyMeasurementService {
       private final BodyMeasurementRepository measurementRepository;

       public BodyMeasurementService(BodyMeasurementRepository measurementRepository) {
           this.measurementRepository = measurementRepository;
       }

       @Transactional(readOnly = true)
       public List<BodyMeasurementResponse> findByMember(UUID memberId) {
           return measurementRepository
                   .findByMemberIdOrderByMeasuredAtDesc(memberId)
                   .stream()
                   .map(BodyMeasurementResponse::from)
                   .toList();
       }
   }
   ```

---

### Step D3 – Thêm endpoint API xem chỉ số cơ thể

**Mục tiêu**: REST endpoint lấy chỉ số cơ thể theo hội viên.

**Hướng dẫn thực hiện**:

1. **Thêm vào `MemberController`**:
   ```java
   // Inject BodyMeasurementService
   private final BodyMeasurementService measurementService;

   @GetMapping("/{memberId}/measurements")
   @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
   @SecurityRequirement(name = "bearerAuth")
   @Operation(summary = "Chỉ số cơ thể của hội viên")
   public List<BodyMeasurementResponse> findMeasurements(@PathVariable UUID memberId) {
       return measurementService.findByMember(memberId);
   }
   ```

2. **Cập nhật constructor** `MemberController` để inject `BodyMeasurementService`.

---

### Step D4 – Tích hợp chỉ số cơ thể vào Admin Web

**Mục tiêu**: Trang chi tiết hội viên hiển thị lịch sử chỉ số cơ thể.

**Hướng dẫn thực hiện**:

1. **Cập nhật `GymApiMemberClient`** – thêm method + record:
   ```java
   public record MeasurementView(
           String id, Instant measuredAt,
           BigDecimal weightKg, BigDecimal bodyFatPercent,
           BigDecimal muscleMassKg, BigDecimal bodyWaterPercent,
           BigDecimal proteinPercent,
           String note, String trainerName) {}

   public List<MeasurementView> findMeasurements(GymApiPrincipal principal, String memberId) {
       return authorized(principal, token -> restClient.get()
               .uri("/api/v1/members/{memberId}/measurements", memberId)
               .header(HttpHeaders.AUTHORIZATION, bearer(token))
               .retrieve()
               .body(new ParameterizedTypeReference<List<MeasurementView>>() {}));
   }
   ```

2. **Cập nhật `MemberManagementController.detail()`**:
   ```java
   model.addAttribute("measurements", memberClient.findMeasurements(principal, memberId));
   ```

3. **Cập nhật template `members/detail.html`**:
   ```html
   <h5>Chỉ số cơ thể</h5>
   <table class="table">
       <thead>
           <tr>
               <th>Ngày đo</th>
               <th>Cân nặng (kg)</th>
               <th>% Mỡ</th>
               <th>Cơ (kg)</th>
               <th>% Nước</th>
               <th>% Protein</th>
               <th>Người đo</th>
               <th>Ghi chú</th>
           </tr>
       </thead>
       <tbody>
           <tr th:each="m : ${measurements}">
               <td th:text="${#temporals.format(m.measuredAt(), 'dd/MM/yyyy')}"></td>
               <td th:text="${m.weightKg()}">70.5</td>
               <td th:text="${m.bodyFatPercent()}">15.2</td>
               <td th:text="${m.muscleMassKg()}">55.0</td>
               <td th:text="${m.bodyWaterPercent()}">60.1</td>
               <td th:text="${m.proteinPercent()}">18.5</td>
               <td th:text="${m.trainerName()}">Trainer A</td>
               <td th:text="${m.note() ?: '-'}">-</td>
           </tr>
       </tbody>
   </table>
   ```

---

## Thứ tự thực hiện khuyến nghị

```
PHẦN A: Thêm ghi chú hội viên (Notes)
  Step A1 → A2 → A3 → A4 → A5
      ↓
PHẦN B: Xem gói tập đang dùng + thời hạn
  Step B1 → B2 → B3 → B4
      ↓
PHẦN C: Xem lịch sử tập (Check-in History)
  Step C1 → C2 → C3 → C4
      ↓
PHẦN D: Xem chỉ số cơ thể (Body Measurements)
  Step D1 → D2 → D3 → D4
```

> **Gợi ý**: Phần B, C, D có thể làm song song vì không phụ thuộc lẫn nhau. Phần A nên làm trước vì liên quan đến thay đổi entity `Member`.

---

## Tham chiếu file hiện có

| File | Vai trò |
|---|---|
| `member/entity/Member.java` | Entity – cần thêm field `notes` |
| `member/dto/UpdateMemberRequest.java` | DTO input – cần thêm field `notes` |
| `member/dto/MemberResponse.java` | DTO output – cần thêm field `notes` |
| `member/service/MemberService.java` | Business logic – cần cập nhật `updateMember()` |
| `member/controller/MemberController.java` | REST controller – cần thêm endpoints subscriptions, check-ins, measurements |
| `membership/entity/MemberSubscription.java` | Entity gói tập – đã có, chưa có Service/Controller |
| `membership/repository/MemberSubscriptionRepository.java` | Repository – đã có `findByMemberIdOrderByStartDateDesc()` |
| `attendance/entity/CheckInRecord.java` | Entity check-in – đã có, chưa có Service/Controller |
| `attendance/repository/CheckInRecordRepository.java` | Repository – đã có `findByMemberIdOrderByCheckInTimeDesc()` |
| `measurement/entity/BodyMeasurement.java` | Entity chỉ số cơ thể – đã có, chưa có Service/Controller |
| `measurement/repository/BodyMeasurementRepository.java` | Repository – đã có `findByMemberIdOrderByMeasuredAtDesc()` |
| `admin/member/GymApiMemberClient.java` | Client gọi REST API từ Admin Web – cần thêm methods |
| `admin/member/MemberForm.java` | Form binding Admin Web – cần thêm field `notes` |
| `admin/controller/MemberManagementController.java` | Controller Admin Web – cần cập nhật `detail()` |
