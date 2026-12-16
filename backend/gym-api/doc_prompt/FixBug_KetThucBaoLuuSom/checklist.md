# Checklist & Hướng dẫn Fix Bug: Kết thúc bảo lưu sớm & Xung đột khi gia hạn gói tập (`renew`)

Tài liệu này định nghĩa lộ trình xử lý dứt điểm lỗi **`"Số ngày kết thúc bảo lưu sớm không hợp lệ"`** và sai lệch ngày hết hạn gói tập khi kết thúc bảo lưu sớm hoặc đăng ký/gia hạn gói tập. Tài liệu trình bày theo từng bước (**step-by-step**), mỗi bước nêu rõ mục tiêu, phạm vi tác động và định hướng phát triển logic (không chép sẵn toàn bộ mã nguồn).

---

## 0. Bối cảnh lỗi, Kỳ vọng nghiệp vụ (Expect) & Nguyên tắc giải quyết

### 0.1. Phân tích nguyên nhân gốc rễ từ dữ liệu thực tế
1. **Xung đột giữa `MemberSubscription.renew()` và đơn `HoldRequest` cũ**:
   - Hiện tại, khi đăng ký hoặc gia hạn gói tập cho hội viên đã từng có gói (`MemberSubscriptionService.createSubscription` và `PaymentService.processReturn`), hệ thống tái sử dụng lại bản ghi `MemberSubscription` cũ thông qua hàm `renew(...)`.
   - Hàm `renew(...)` ghi đè `startDate`, `endDate` theo gói mới và **reset cứng `frozenDaysTotal = 0`**, nhưng **không chặn thao tác khi gói đang bảo lưu (`ON_HOLD`)** và **không đóng các đơn `HoldRequest` (`PENDING` / `APPROVED`) cũ** đang trỏ vào `subscription_id` đó.
   - Hệ quả: Khi `HoldRequestScheduler` chạy (lúc `00:00` hoặc khi khởi động server), Scheduler thấy đơn `APPROVED` cũ chưa có `endedEarlyAt` và ngày hiện tại vẫn nằm trong `[requestedStartDate, requestedEndDate]`, nên tự động chuyển gói mới vừa gia hạn sang **`ON_HOLD`** trong khi `frozenDaysTotal = 0`.
2. **Bị chặn cứng khi bấm "Kết thúc bảo lưu sớm"**:
   - Khi Admin bấm **Kết thúc bảo lưu sớm** ở ngày `today`, hệ thống tính số ngày bảo lưu chưa dùng `unusedDays = (requestedEndDate - today) + 1` rồi kiểm tra `unusedDays > frozenDaysTotal`.
   - Do `frozenDaysTotal` đã bị `renew()` reset về `0` (nhỏ hơn `unusedDays`), hệ thống ném ngoại lệ `IllegalArgumentException("Số ngày kết thúc bảo lưu sớm không hợp lệ")`, làm tài khoản hội viên bị kẹt cứng ở trạng thái `ON_HOLD`.

### 0.2. Kỳ vọng nghiệp vụ (Expect) cần đạt được
- **Bảo toàn tuyệt đối số ngày tập còn lại khi kết thúc bảo lưu sớm**:
  - Ví dụ chuẩn: Hội viên đăng ký gói 3 tháng (90 ngày) từ `01/11/2026`, đã tập 29 ngày (còn **61 ngày tập**), bắt đầu bảo lưu từ `30/11/2026` đến `30/05/2027`. Lúc duyệt đơn, hạn gói được dời lùi trước theo tổng thời gian xin bảo lưu.
  - Khi Admin kết thúc bảo lưu sớm vào ngày `16/12/2026`: gói tập chuyển ngay về **`ACTIVE`**, hội viên đi tập lại từ ngày `16/12/2026`, và **61 ngày tập còn lại của gói được cộng nối tiếp kể từ ngày `16/12/2026`** (tức tương đương hạn gốc ban đầu chỉ cộng đúng số ngày thực tế đã nghỉ bảo lưu từ `30/11/2026` đến hết `15/12/2026`, rơi vào khoảng giữa tháng `02/2027`).
- **Không cho phép gia hạn đè làm mất ngày của gói đang bảo lưu (`ON_HOLD`)**:
  - Khi hội viên đang trong thời gian bảo lưu (`ON_HOLD`), hệ thống phải chặn thao tác đăng ký/gia hạn đè gói mới (cả từ cổng Admin/Lễ tân lẫn luồng thanh toán VNPay trên App) và yêu cầu thực hiện **Kết thúc bảo lưu sớm** trước để khôi phục đúng số ngày tập còn lại.
- **Đóng sạch các đơn bảo lưu cũ khi thay thế gói hợp lệ**:
  - Khi gói hiện tại không ở trạng thái `ON_HOLD` (ví dụ gói đã `EXPIRED` hoặc gói `ACTIVE` có đơn `PENDING` / đơn `APPROVED` chưa tới ngày bắt đầu) và được phép `renew()` sang gói mới, mọi đơn `HoldRequest` mở gắn với gói cũ phải được đóng tự động để Scheduler không bao giờ khóa nhầm gói mới.
- **Tự phục hồi (Self-healing) cho dữ liệu đã bị lệch sẵn trong DB**:
  - Với các hội viên đã lỡ bị lỗi `renew()` đè trước khi có bản vá (đang kẹt ở `ON_HOLD` với `frozenDaysTotal = 0`), khi Admin bấm **Kết thúc bảo lưu sớm**, hệ thống không báo lỗi nữa mà tự tính bù đúng số ngày gói mới thực tế đã bị khóa `ON_HOLD`, mở lại `ACTIVE` và đóng đơn bảo lưu cũ.

### 0.3. Danh sách các file dự kiến tác động

| Tầng | Đường dẫn file (trong `backend/gym-api`) | Mục đích tác động |
| :--- | :--- | :--- |
| Domain Entity | `src/main/java/com/gymmanagement/api/membership/entity/MemberSubscription.java` | Chốt chặn `renew` khi đang `ON_HOLD`; bổ sung xử lý hoàn tất/phục hồi hạn gói khi kết thúc bảo lưu sớm |
| Domain Entity | `src/main/java/com/gymmanagement/api/membership/entity/HoldRequest.java` | Bổ sung hành vi đóng tự động khi đổi gói; nâng cấp `endEarly` xử lý cả luồng chuẩn và luồng phục hồi dữ liệu lệch |
| Service | `src/main/java/com/gymmanagement/api/membership/service/MemberSubscriptionService.java` | Chặn tạo/gia hạn khi gói đang `ON_HOLD`; tự động đóng các `HoldRequest` mở khi `renew` hợp lệ |
| Service | `src/main/java/com/gymmanagement/api/payment/service/PaymentService.java` | Chặn tạo thanh toán VNPay khi đang `ON_HOLD`; đóng `HoldRequest` mở khi xử lý callback gia hạn |
| Service | `src/main/java/com/gymmanagement/api/membership/service/MemberHoldRequestService.java` | Ưu tiên đúng đơn của gói đang `ON_HOLD` khi kết thúc sớm; xử lý biên quá hạn và đồng bộ `membershipEndDate` |
| Scheduler | `src/main/java/com/gymmanagement/api/membership/scheduler/HoldRequestScheduler.java` | Chặn kích hoạt nhầm các đơn bảo lưu mồ côi có chu kỳ cũ trước ngày bắt đầu của gói mới |
| Giao diện Web | `src/main/resources/templates/members/detail.html` | Ẩn/khóa nút mở modal *"Đăng ký / gia hạn"* khi gói hiện tại đang `ON_HOLD` kèm chỉ dẫn rõ ràng |
| Kiểm thử | `src/test/java/com/gymmanagement/api/membership/HoldRequestLifecycleTest.java` | Bổ sung bộ unit test kiểm chứng công thức ngày còn lại, chặn `renew` khi `ON_HOLD`, đóng đơn cũ và tự phục hồi |

---

## Step 1: Củng cố quy tắc bất biến ở tầng Domain Entity (`MemberSubscription` & `HoldRequest`)

- [x] **1.1. Bổ sung chốt chặn bảo vệ trong `MemberSubscription.renew(...)`**
  - **File:** `src/main/java/com/gymmanagement/api/membership/entity/MemberSubscription.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Kiểm tra trạng thái hiện tại của `MemberSubscription` ngay đầu hàm `renew(...)`: nếu gói đang ở trạng thái `ON_HOLD`, từ chối thao tác bằng `IllegalStateException` với thông điệp rõ ràng yêu cầu kết thúc bảo lưu sớm trước khi đăng ký hoặc gia hạn gói mới.
    - Việc đặt điều kiện chặn ngay trong Domain Entity đảm bảo mọi luồng gọi `renew(...)` (dù từ cổng Admin, cổng Lễ tân hay callback thanh toán) đều tuân thủ chung một quy tắc, không thể vô tình ghi đè làm mất quỹ ngày tập còn lại đang được bảo lưu của hội viên.

- [x] **1.2. Mở rộng logic hoàn tất bảo lưu sớm trên `MemberSubscription` để hỗ trợ cả trường hợp chuẩn và trường hợp phục hồi dữ liệu lệch**
  - **File:** `src/main/java/com/gymmanagement/api/membership/entity/MemberSubscription.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Giữ nguyên nguyên lý cốt lõi cho dữ liệu chuẩn (khi `frozenDaysTotal >= unusedHoldDays`): trừ `unusedHoldDays` khỏi `endDate` và `frozenDaysTotal`, sau đó chuyển `status` sang `ACTIVE`. Phép tính này đảm bảo toàn bộ số ngày tập còn lại của gói trước khi bảo lưu được nối tiếp trọn vẹn từ ngày đi tập lại (`resumeDate`).
    - Bổ sung nhánh/phương thức phục hồi an toàn cho dữ liệu đã bị lệch trong DB (khi gói đang `ON_HOLD` nhưng `frozenDaysTotal < unusedHoldDays`, điển hình `frozenDaysTotal == 0` do từng bị `renew` đè trước đây):
      - Không ném lỗi `"Số ngày kết thúc bảo lưu sớm không hợp lệ"` làm kẹt tài khoản.
      - Nhận vào số ngày gói hiện tại thực tế đã bị khóa đóng băng mà chưa được cộng bù (tính từ mốc `max(subscription.startDate, requestedStartDate)` đến `resumeDate - 1`, trừ đi phần `frozenDaysTotal` đã cộng sẵn nếu có).
      - Cộng bù đúng số ngày bị khóa thực tế đó vào `endDate`, cập nhật lại `frozenDaysTotal` tương ứng với số ngày thực tế đã đóng băng và chuyển `status` về `ACTIVE`.
    - Đối với `cancelUpcomingHold(...)` (hủy đơn bảo lưu chưa tới ngày bắt đầu): nếu gặp dữ liệu cũ bị lệch trạng thái hoặc `frozenDaysTotal` nhỏ hơn tổng ngày trên đơn, chỉ trừ tối đa số ngày thực tế đã cộng trong `frozenDaysTotal` (không để âm và không làm tụt lùi `endDate` gốc) rồi đưa `status` về `ACTIVE`.

- [x] **1.3. Bổ sung hành vi đóng đơn tự động khi đổi gói và nâng cấp `HoldRequest.endEarly(...)`**
  - **File:** `src/main/java/com/gymmanagement/api/membership/entity/HoldRequest.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Thiết kế thêm một phương thức nghiệp vụ trên `HoldRequest` phục vụ việc tự động đóng đơn khi gói tập được thay thế/gia hạn hợp lệ (ví dụ khi gói cũ đã hết hạn hoặc gói đang `ACTIVE` có đơn chờ duyệt / đơn bảo lưu tương lai):
      - Nếu đơn đang `PENDING`: chuyển sang `REJECTED`, ghi nhận thời điểm xử lý và lý do tự động đóng do hội viên đăng ký/gia hạn gói tập mới.
      - Nếu đơn đang `APPROVED` và chưa kết thúc (`endedEarlyAt == null`): gán `endedEarlyAt` bằng thời điểm hiện tại và cập nhật `adminNote` giải thích đơn bảo lưu được đóng tự động do thay thế gói tập mới (để `isActiveOn(today)` luôn trả về `false`).
    - Cập nhật `endEarly(LocalDate resumeDate, Instant instant)`:
      - Khi `requestedStartDate <= resumeDate <= requestedEndDate`, tính `unusedDays = (requestedEndDate - resumeDate) + 1`.
      - Kiểm tra xem `subscription.getFrozenDaysTotal()` có đủ `>= unusedDays` hay không:
        - Nếu đủ (luồng chuẩn): gọi xử lý trừ `unusedDays` như hiện hành để hạn gói rơi đúng vào `hạn gốc + số ngày thực tế đã nghỉ`.
        - Nếu thiếu (luồng tự phục hồi dữ liệu bị `renew` đè): xác định mốc bắt đầu đóng băng thực tế của gói hiện tại là ngày muộn hơn giữa `subscription.getStartDate()` và `requestedStartDate`, tính số ngày thực tế đã bị đóng băng tính đến `resumeDate - 1`, gọi phương thức phục hồi trên `MemberSubscription`, sau đó vẫn chốt `actualEndDate` và `endedEarlyAt = instant` để đóng đơn dứt điểm.

---

## Step 2: Xử lý chặn bảo lưu & đóng đơn cũ trong luồng Đăng ký / Gia hạn gói tập (`MemberSubscriptionService`)

- [x] **2.1. Inject thêm `HoldRequestRepository` vào `MemberSubscriptionService` (giữ tương thích constructor)**
  - **File:** `src/main/java/com/gymmanagement/api/membership/service/MemberSubscriptionService.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Bổ sung dependency `HoldRequestRepository` vào constructor chính có `@Autowired` của `MemberSubscriptionService`.
    - Lưu ý giữ lại constructor rút gọn hiện có (chuyền `null` cho dependency mới hoặc overload hợp lý) để không làm gãy các bài test cũ đang khởi tạo `MemberSubscriptionService` thủ công; kiểm tra null-safe khi gọi repository trong trường hợp test đơn lẻ không truyền vào.

- [x] **2.2. Kiểm tra trạng thái `ON_HOLD` và đóng sạch các `HoldRequest` mở khi tạo/gia hạn gói**
  - **File:** `src/main/java/com/gymmanagement/api/membership/service/MemberSubscriptionService.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Trong `createSubscription(...)`, sau khi lấy danh sách `memberSubscriptions` của hội viên:
      1. Kiểm tra xem hội viên có bất kỳ gói nào đang ở trạng thái `SubscriptionStatus.ON_HOLD` hay không. Nếu có, chặn ngay lập tức bằng `IllegalStateException` thông báo hội viên đang trong thời gian bảo lưu và cần kết thúc bảo lưu sớm trước khi đăng ký/gia hạn.
      2. Trường hợp không có gói `ON_HOLD` và hệ thống tiến hành `subscription.renew(...)` (cũng như chuyển các gói cũ khác sang `CANCELLED`): truy vấn danh sách `HoldRequest` của hội viên, lọc tất cả các đơn đang còn mở (`PENDING`, hoặc `APPROVED` mà `endedEarlyAt == null`) và gọi phương thức đóng tự động đã xây dựng ở Step 1.3, lưu lại qua `HoldRequestRepository`.
    - Đảm bảo `member.setMembershipEndDate(endDate)` tiếp tục được cập nhật đồng bộ với hạn gói mới vừa tạo/gia hạn.

---

## Step 3: Đồng bộ quy tắc bảo vệ sang luồng Thanh toán VNPay (`PaymentService`)

- [x] **3.1. Chặn khởi tạo giao dịch VNPay khi hội viên đang `ON_HOLD`**
  - **File:** `src/main/java/com/gymmanagement/api/payment/service/PaymentService.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Inject bổ sung `HoldRequestRepository` vào `PaymentService`.
    - Tại đầu hàm `createPaymentUrl(...)`: kiểm tra các gói tập hiện có của hội viên. Nếu đang có gói ở trạng thái `ON_HOLD`, chặn ngay không cho sinh URL thanh toán VNPay (ném `IllegalStateException` với thông báo rõ ràng).
    - Lý do bắt buộc phải chặn từ bước tạo URL: Nếu để hội viên quét mã thanh toán trừ tiền ngân hàng xong rồi mới chặn ở bước callback `processReturn`, giao dịch tiền thật/sandbox đã thành công nhưng gói lại không kích hoạt được.

- [x] **3.2. Đóng các `HoldRequest` mở khi `processReturn(...)` thực hiện `renew` và xử lý an toàn trường hợp biên**
  - **File:** `src/main/java/com/gymmanagement/api/payment/service/PaymentService.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Tại `processReturn(...)`, trước khi gọi `activeSubscription.renew(...)`:
      - Xử lý phòng vệ trường hợp race condition (hội viên tạo link thanh toán khi gói còn `ACTIVE`, nhưng đúng thời điểm chuyển giao ngày mới Scheduler vừa bật gói sang `ON_HOLD` trước khi callback VNPay trả về): nếu `activeSubscription` vừa chuyển sang `ON_HOLD`, cần kết thúc sớm trạng thái bảo lưu đó trước rồi mới gọi `renew(...)` để callback thanh toán đã thu tiền không bị lỗi 500.
      - Đóng toàn bộ các `HoldRequest` mở (`PENDING` hoặc `APPROVED` có `endedEarlyAt == null`) gắn với `activeSubscription` thông qua phương thức ở Step 1.3 và lưu lại, đảm bảo gói vừa thanh toán không bao giờ bị Scheduler khóa `ON_HOLD` ngược trở lại.

---

## Step 4: Nâng cấp độ tin cậy cho `MemberHoldRequestService.endHoldEarly` và `HoldRequestScheduler`

- [x] **4.1. Cải tiến cách chọn đơn bảo lưu và gỡ kẹt quá hạn trong `MemberHoldRequestService.endHoldEarly(...)`**
  - **File:** `src/main/java/com/gymmanagement/api/membership/service/MemberHoldRequestService.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Hiện tại `endHoldEarly` chỉ lấy phần tử đầu tiên theo `submittedAt DESC` thỏa `APPROVED`, `!isEndedEarly()`, `!today.isAfter(requestedEndDate)` mà chưa xét trạng thái của `subscription`. Cần tinh chỉnh thứ tự ưu tiên tìm kiếm như sau:
      1. Ưu tiên tìm đơn `APPROVED` chưa `endedEarly` gắn trực tiếp với gói tập đang có `status == ON_HOLD` và `today <= requestedEndDate`, sau đó gọi `request.endEarly(today, Instant.now())`.
      2. Nếu không có gói đang `ON_HOLD`, mới tìm đến đơn bảo lưu sắp tới (`today < requestedStartDate`) trên gói đang `ACTIVE` để hỗ trợ hủy bảo lưu trước ngày bắt đầu.
      3. Trường hợp biên quá hạn (`today > requestedEndDate`) nhưng gói tập vẫn đang kẹt `status == ON_HOLD` do Scheduler chưa kịp chạy: thay vì quăng lỗi *"Hội viên không có gói tập đang trong thời gian bảo lưu"*, cho phép chuyển gói về `ACTIVE` (`finishApprovedHold()`), đồng bộ `member.setMembershipEndDate(subscription.getEndDate())` để Admin gỡ kẹt được ngay trên giao diện.
    - Sau khi xử lý xong, luôn đồng bộ lại `member.setMembershipEndDate(...)` với `endDate` mới nhất của gói tập.

- [x] **4.2. Bổ sung điều kiện bảo vệ chu kỳ gói tập trong `HoldRequestScheduler`**
  - **File:** `src/main/java/com/gymmanagement/api/membership/scheduler/HoldRequestScheduler.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Trong `updateHoldStatuses(LocalDate today)`, khi xét các đơn `HoldRequest` ở trạng thái `APPROVED` chưa kết thúc:
      - Kiểm tra tính khớp chu kỳ giữa đơn bảo lưu và gói tập: một đơn bảo lưu có `requestedStartDate` nằm **trước** `subscription.getStartDate()` (và `subscription.getFrozenDaysTotal() == 0`) chính là đơn mồ côi còn sót lại từ chu kỳ gói cũ trước khi `renew()`.
      - Với các đơn mồ côi thuộc chu kỳ gói cũ này: tự động đóng đơn (đánh dấu kết thúc tự động) thay vì coi `holdActiveToday = true`, tuyệt đối không gọi `beginApprovedHold()` khóa nhầm gói tập mới của hội viên.

---

## Step 5: Tinh chỉnh Giao diện Chi tiết Hội viên để ngăn thao tác nhầm (`members/detail.html`)

- [x] **5.1. Khóa/ẩn nút "Đăng ký / gia hạn" khi gói tập hiện tại đang `ON_HOLD`**
  - **File:** `src/main/resources/templates/members/detail.html`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Tại khu vực tiêu đề mục **Gói tập** (nơi đặt nút mở `addSubscriptionModal`):
      - Kiểm tra điều kiện `member.currentPackageStatus == 'ON_HOLD'`.
      - Nếu hội viên đang bảo lưu: ẩn nút mở modal *"Đăng ký / gia hạn"* (hoặc chuyển sang trạng thái `disabled` kèm dòng ghi chú/tooltip ngắn hướng dẫn Admin/Lễ tân bấm **"Kết thúc bảo lưu sớm"** ở mục Quản lý trạng thái bên dưới trước khi đăng ký gói mới).
      - Nếu hội viên không ở trạng thái `ON_HOLD`: giữ nguyên nút *"Đăng ký / gia hạn"* và modal như hiện tại.
    - Rà soát thêm luồng đăng ký gói nhanh của Lễ tân tại màn hình Danh sách gói tập (`PackageManagementController.registerForMember`): không cần sửa giao diện tìm kiếm, chỉ cần đảm bảo khi `MemberSubscriptionService` ném thông báo chặn `ON_HOLD`, controller bắt qua `MemberClientException` và hiển thị nguyên văn `errorMessage` lên màn hình cho Lễ tân hiểu rõ lý do.

---

## Step 6: Viết Unit Test & Kiểm thử nghiệm thu (`HoldRequestLifecycleTest`)

- [x] **6.1. Bổ sung các kịch bản Unit Test vào `HoldRequestLifecycleTest`**
  - **File:** `src/test/java/com/gymmanagement/api/membership/HoldRequestLifecycleTest.java`
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Bổ sung tối thiểu 4 kịch bản kiểm thử trọng tâm:
      1. **Kịch bản bảo toàn số ngày tập còn lại khi kết thúc sớm (Expect cốt lõi)**: Gói 3 tháng (90 ngày) bắt đầu `01/11/2026`, tập 29 ngày (còn **61 ngày tập**), duyệt bảo lưu từ `30/11/2026` đến `30/05/2027`, chuyển `ON_HOLD`, sau đó Admin kết thúc bảo lưu sớm vào ngày `16/12/2026`. Kiểm chứng: gói chuyển về `ACTIVE`, `endDate` mới bảo toàn đúng 61 ngày tập tính từ ngày `16/12/2026` (`14/02/2027` theo lịch thực 90 ngày; hoặc `17/02/2027` nếu khởi tạo `endDate` gốc là `01/02/2027`), `frozenDaysTotal` còn `16` ngày, `actualEndDate` là `15/12/2026`.
      2. **Kịch bản chặn `renew` khi gói đang `ON_HOLD`**: Gọi `subscription.renew(...)` (và/hoặc `MemberSubscriptionService.createSubscription`) trên gói đang `ON_HOLD` → phải ném `IllegalStateException` và giữ nguyên trạng thái `ON_HOLD` cũng như `endDate` / `frozenDaysTotal` cũ.
      3. **Kịch bản đóng đơn bảo lưu cũ khi `renew` hợp lệ**: Gói đang `ACTIVE` có đơn bảo lưu `APPROVED` ở tương lai (hoặc gói đã `EXPIRED`), thực hiện `createSubscription` đổi sang gói mới → đơn bảo lưu cũ tự động được đóng (`endedEarlyAt != null`), chạy `HoldRequestScheduler.updateHoldStatuses(...)` vào đúng ngày bảo lưu cũ không làm gói mới bị chuyển sang `ON_HOLD`.
      4. **Kịch bản tự phục hồi dữ liệu lệch cũ (case Trần Khách Hàng)**: Dựng trạng thái giống hệt DB lỗi (`sub_start = 01/12/2026`, `sub_end = 30/12/2026`, `frozenDaysTotal = 0`, `status = ON_HOLD`, gắn với đơn `APPROVED` `30/11/2026 → 30/05/2027`), gọi `endEarly` vào ngày `16/12/2026` → không ném ngoại lệ, gói chuyển về `ACTIVE`, `endDate` được cộng bù đúng 15 ngày bị đóng băng (`01/12 → 15/12`) thành `14/01/2027`, đơn cũ được đóng hoàn tất.

- [x] **6.2. Chạy bộ kiểm thử tự động và kiểm tra hồi quy**
  - **Guide (Cần làm gì & Hướng phát triển):**
    - Thực thi `HoldRequestLifecycleTest` cùng các bài test liên quan đến hội viên (`MemberMembershipStatusFilterTest`, `AdminQueryPerformanceTest`) bằng Maven Wrapper để đảm bảo biên dịch sạch và 100% test xanh.
    - Kiểm thử thủ công lại trực tiếp trên trình duyệt với hồ sơ hội viên **Trần Khách Hàng (`0912345678`)**:
      1. Vào trang Chi tiết hội viên → kiểm tra nút *"Đăng ký / gia hạn"* đã được ẩn/khóa khi đang `ON_HOLD`.
      2. Bấm **"Kết thúc bảo lưu sớm"** → xác nhận không còn lỗi đỏ `"Số ngày kết thúc bảo lưu sớm không hợp lệ"`, gói tập kích hoạt lại sang `Đang sử dụng`, ngày kết thúc gói được cập nhật bù đúng số ngày thực tế đã bảo lưu, và nút *"Đăng ký / gia hạn"* hoạt động trở lại bình thường.
