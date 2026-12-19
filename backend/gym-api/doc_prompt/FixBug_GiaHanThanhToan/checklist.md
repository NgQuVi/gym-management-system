# Checklist Fix Bug: Chặn tự gia hạn / mua lại đối với gói tập đang tạm ngưng kinh doanh

Tài liệu này mô tả lộ trình khắc phục lỗi hội viên vẫn có thể tự mua hoặc tự gia hạn gói tập đã bị Admin tạm ngưng kinh doanh trên Mobile App (qua cổng VNPay), đồng thời đồng bộ giao diện gia hạn trên Web Portal và đảm bảo không làm gián đoạn quyền lợi sử dụng (mã QR ra vào, đặt lịch PT, bảo lưu) của các hội viên đang còn thời hạn tập luyện ở gói đó.

---

## 0. Bối cảnh lỗi, Quy tắc nghiệp vụ & Phạm vi tác động

### So sánh hành vi hiện tại và hành vi mong muốn

| Tình huống nghiệp vụ | Hành vi hiện tại của hệ thống | Hành vi mong muốn (Chuẩn nghiệp vụ) |
|---|---|---|
| Hội viên A đang sử dụng gói tập 1 tháng (ví dụ đã tập 20 ngày, còn 10 ngày), Admin bấm **Tạm ngưng** kinh doanh gói đó | Hội viên A vẫn lấy được mã QR, quét ra/vào cổng, đặt lịch PT và gửi bảo lưu bình thường cho tới ngày hết hạn | **Giữ nguyên** — Bắt buộc đảm bảo hội viên hoàn thành trọn vẹn gói tập đã mua |
| Gói tập của Hội viên A đến hạn kết thúc (hoặc hội viên khác chưa mua gói này) trong lúc gói vẫn đang **Ngừng kinh doanh** — Hội viên mở Mobile App để tự mua / gia hạn | **SAI:** API vẫn trả gói ngừng kinh doanh về cho Mobile App; màn hình chi tiết gói bật nút thanh toán VNPay và Backend vẫn tạo đơn chờ thanh toán, mở cổng VNPay, kích hoạt gia hạn thành công | **CHẶN HOÀN TOÀN:** Hội viên không nhìn thấy gói đang tạm ngưng trong danh mục mua gói; mọi yêu cầu tạo liên kết thanh toán VNPay cho gói ngừng kinh doanh đều bị Backend từ chối ngay lập tức |
| Hội viên đang mở sẵn màn hình chi tiết gói trên điện thoại từ trước, đúng lúc Admin vừa bấm **Tạm ngưng**, sau đó hội viên bấm thanh toán | **SAI:** Hệ thống vẫn cho tạo giao dịch VNPay; hoặc nếu gặp lỗi API thì App hiển thị chuỗi lỗi kỹ thuật thô của thư viện mạng | Backend từ chối tạo giao dịch với thông báo tiếng Việt rõ ràng; Mobile App hiển thị đúng thông báo nghiệp vụ và tự làm mới lại danh sách gói tập |
| Admin hoặc Lễ tân thực hiện đăng ký / gia hạn cho hội viên trên Web Portal khi gói đang **Ngừng kinh doanh** | Backend đã chặn đúng và màn danh sách gói của Lễ tân đã ẩn gói ngừng kinh doanh, **nhưng** hộp thoại gia hạn trong trang Chi tiết hội viên vẫn hiển thị gói ngừng kinh doanh trong danh sách chọn | **ĐỒNG BỘ:** Ẩn gói ngừng kinh doanh khỏi danh sách chọn gói ở cả trang Chi tiết hội viên (cổng Admin và cổng Lễ tân), giữ nguyên chốt chặn ở Backend |
| Admin bấm **Mở bán** lại gói tập | Gói hoạt động trở lại | Gói xuất hiện lại trên danh mục Mobile App và hộp thoại gia hạn Web Portal; Hội viên, Admin và Lễ tân đều đăng ký / gia hạn lại bình thường |

### Nguyên tắc thiết kế giải pháp

1. **Tách biệt vòng đời Gói danh mục và Gói hội viên đã đăng ký:** Trạng thái ngừng kinh doanh của danh mục gói tập chỉ khóa chiều **bán mới và gia hạn**, tuyệt đối không khóa quyền sử dụng của các bản ghi đăng ký gói đang còn hiệu lực.
2. **Phòng thủ nhiều lớp (Defense in Depth):** Chặn cứng ở tầng dịch vụ Backend (chốt chặn quyết định), lọc đúng dữ liệu theo vai trò ở tầng REST API, và ẩn/khóa thao tác kèm thông báo thân thiện ở tầng giao diện Mobile App & Web Portal.
3. **Đồng nhất thông điệp và mã lỗi nghiệp vụ:** Luồng thanh toán trực tuyến của Hội viên và luồng đăng ký tại quầy của Admin/Lễ tân phải áp dụng cùng một quy tắc kiểm tra trạng thái gói đang kinh doanh.

### Danh sách các file tác động

| Tầng | Đường dẫn file | Mục đích tác động |
|---|---|---|
| Backend — Payment Service | `backend/gym-api/src/main/java/com/gymmanagement/api/payment/service/PaymentService.java` | Bổ sung chốt chặn kiểm tra gói tập phải đang kinh doanh trước khi tạo đơn chờ và liên kết thanh toán VNPay |
| Backend — Package REST API | `backend/gym-api/src/main/java/com/gymmanagement/api/membership/controller/MembershipPackageController.java` | Phân nhánh dữ liệu danh sách gói tập theo vai trò: Hội viên chỉ nhận các gói đang kinh doanh |
| Mobile App — Package UI | `mobile-app/lib/features/membership/presentation/pages/membership_packages_page.dart` | Lọc chỉ hiển thị gói đang kinh doanh trong danh mục mua gói trên ứng dụng |
| Mobile App — Package Detail UI | `mobile-app/lib/features/membership/presentation/pages/membership_package_detail_page.dart` | Khóa nút mua nếu gói ngừng kinh doanh và tự làm mới danh sách gói khi giao dịch bị từ chối |
| Mobile App — Payment State | `mobile-app/lib/features/payment/presentation/providers/payment_provider.dart` | Chuẩn hóa thông báo lỗi trả về từ Backend sang tiếng Việt thân thiện thay vì chuỗi lỗi kỹ thuật |
| Web Portal — Member Detail UI | `backend/gym-api/src/main/resources/templates/members/detail.html` | Lọc bỏ các gói đang ngừng kinh doanh khỏi danh sách chọn trong hộp thoại Đăng ký / Gia hạn |
| Backend — Automated Tests | `backend/gym-api/src/test/java/com/gymmanagement/api/...` | Bổ sung kịch bản kiểm thử tự động cho thanh toán, phân quyền danh mục gói và bảo toàn luồng QR |

---

## Step 1: Chặn tạo giao dịch thanh toán VNPay đối với gói tập ngừng kinh doanh tại Backend

- [ ] **1.1 Bổ sung kiểm tra trạng thái kinh doanh của gói tập trong luồng tạo liên kết thanh toán của `PaymentService`**
- [ ] **1.2 Đảm bảo không phát sinh hay xóa nhầm dữ liệu đơn chờ khi yêu cầu bị từ chối**

### Guide thực hiện Step 1

- **Hướng làm:**
  - Hiện tại, luồng đăng ký/gia hạn nội bộ tại `MemberSubscriptionService` đã có bước kiểm tra trạng thái gói tập phải là đang hoạt động mới cho phép tạo gói, nhưng luồng hội viên tự thanh toán qua VNPay tại `PaymentService` lại bỏ sót bước này. Vì vậy, cần đặt chốt chặn nghiệp vụ ngay đầu luồng tạo liên kết thanh toán trong `PaymentService` để mọi yêu cầu mua mới hoặc tự gia hạn gói đang tạm ngưng đều bị chặn đứng từ phía máy chủ, bất kể yêu cầu được gửi từ phiên bản ứng dụng cũ hay gọi trực tiếp qua API.
  - Về thời điểm chặn trong vòng đời thanh toán VNPay: Chốt chặn bắt buộc phải đặt ở bước khởi tạo liên kết thanh toán (trước khi mở cổng VNPay). Đối với bước xử lý kết quả trả về từ VNPay sau khi khách đã thanh toán thành công trong khung thời gian hiệu lực 15 phút của phiên giao dịch hợp lệ đã mở trước thời điểm Admin bấm tạm ngưng, không nên hủy ngang kết quả đã trừ tiền của khách để tránh sai lệch đối soát tài chính. Việc khóa chặt ngay ở khâu tạo liên kết thanh toán sẽ ngăn chặn triệt để 100% giao dịch mới phát sinh kể từ giây phút gói chuyển sang ngừng kinh doanh.

- **Cách làm:**
  1. Mở file `PaymentService.java` và định vị phương thức tạo liên kết thanh toán VNPay.
  2. Ngay sau bước truy vấn thông tin gói tập từ cơ sở dữ liệu theo mã định danh gói (và trước khi thực hiện kiểm tra bảo lưu, xóa các bản ghi đăng ký đang chờ thanh toán cũ hoặc lưu bản ghi chờ thanh toán mới), bổ sung bước kiểm tra trạng thái kinh doanh của gói tập đó.
  3. Nếu trạng thái của gói tập khác trạng thái đang hoạt động, lập tức ném ra ngoại lệ vi phạm trạng thái nghiệp vụ (sử dụng cùng loại ngoại lệ trạng thái bất hợp lệ như đang dùng ở `MemberSubscriptionService`) kèm thông báo tiếng Việt rõ ràng, ví dụ thông báo gói tập hiện đang tạm ngưng kinh doanh nên không thể đăng ký hoặc gia hạn.
  4. Kiểm tra lại bộ xử lý ngoại lệ toàn cục `GlobalExceptionHandler` để xác nhận ngoại lệ này đã được ánh xạ sẵn sang phản hồi lỗi HTTP xung đột quy tắc nghiệp vụ kèm thông điệp tiếng Việt trả về cho phía Mobile App.

---

## Step 2: Phân quyền dữ liệu danh sách gói tập trả về theo vai trò trên REST API

- [ ] **2.1 Điều chỉnh API lấy danh sách gói tập tại `MembershipPackageController` theo vai trò người dùng**
- [ ] **2.2 Rà soát API xem chi tiết từng gói tập để đảm bảo tính nhất quán**

### Guide thực hiện Step 2

- **Hướng làm:**
  - Hiện tại, API lấy danh sách gói tập dành cho người dùng đã đăng nhập đang cho phép cả 3 vai trò (Admin, Lễ tân, Hội viên) nhưng luôn gọi hàm lấy toàn bộ gói tập trong hệ thống (bao gồm cả gói đang kinh doanh lẫn gói đã ngừng kinh doanh). Trong khi đó, Admin và Lễ tân cần thấy toàn bộ danh sách để quản lý và theo dõi trạng thái, còn Hội viên chỉ đóng vai trò khách mua hàng trên Mobile App — tương tự như khách vãng lai ở API công khai vốn chỉ được xem các gói đang mở bán.
  - Hướng giải quyết là phân nhánh ngay tại tầng Controller dựa trên vai trò của tài khoản đang đăng nhập mà không làm ảnh hưởng đến Web Portal quản trị (vốn đang gọi trực tiếp qua tầng dịch vụ cho Admin và Lễ tân).

- **Cách làm:**
  1. Mở file `MembershipPackageController.java` tại điểm cuối API lấy danh sách gói tập.
  2. Nhận thêm đối tượng thông tin xác thực của người dùng hiện tại vào phương thức xử lý yêu cầu.
  3. Kiểm tra quyền hạn/vai trò của người gọi từ thông tin xác thực:
     - Nếu người gọi có vai trò là Hội viên: điều hướng sang gọi phương thức lấy danh sách các gói đang hoạt động (phương thức này đã có sẵn trong `MembershipPackageService` và đang phục vụ cho API công khai).
     - Nếu người gọi có vai trò là Admin hoặc Lễ tân: giữ nguyên việc gọi phương thức lấy toàn bộ danh sách gói tập như hiện tại.
  4. Kiểm tra đối chiếu với API lấy thông tin hồ sơ cá nhân hội viên: xác nhận rằng thông tin gói tập hiện tại của Hội viên A (tên gói, ngày hết hạn, trạng thái đang hoạt động/bảo lưu) được trích xuất trực tiếp từ bản ghi đăng ký gói của hội viên ở `MemberService`, hoàn toàn độc lập với API danh mục gói tập này. Nhờ đó, khi ẩn gói tạm ngưng khỏi API danh mục mua sắm, Hội viên A vẫn xem được đầy đủ thông tin gói đang tập dở ở mục Tài khoản cá nhân.

---

## Step 3: Ẩn gói ngừng kinh doanh, khóa nút mua và chuẩn hóa thông báo lỗi trên Mobile App

- [ ] **3.1 Lọc chỉ hiển thị gói đang kinh doanh trên màn hình danh sách gói tập (`MembershipPackagesPage`)**
- [ ] **3.2 Bổ sung trạng thái khóa nút thanh toán và làm mới dữ liệu trên màn hình chi tiết gói (`MembershipPackageDetailPage`)**
- [ ] **3.3 Chuẩn hóa việc trích xuất thông báo lỗi nghiệp vụ từ máy chủ tại `PaymentNotifier`**

### Guide thực hiện Step 3

- **Hướng làm:**
  - Mặc dù Step 1 và Step 2 đã khóa ở phía Backend, trên Mobile App vẫn cần xử lý phòng thủ ở tầng giao diện vì dữ liệu danh sách gói tập có thể đang được lưu tạm trong bộ nhớ ứng dụng từ trước thời điểm Admin bấm tạm ngưng.
  - Đồng thời, hiện tại bộ quản lý trạng thái thanh toán `PaymentNotifier` đang chuyển đổi lỗi sang chuỗi văn bản thô trực tiếp từ đối tượng ngoại lệ mạng, khiến khi Backend trả lỗi từ chối gia hạn gói tạm ngưng thì người dùng lại thấy thông báo lỗi kỹ thuật khó hiểu thay vì câu thông báo tiếng Việt từ máy chủ. Cần tận dụng hàm tiện ích trích xuất lỗi thân thiện đã có sẵn trong dự án để hiển thị đúng thông báo cho hội viên.

- **Cách làm:**
  1. **Tại màn hình danh sách gói tập (`membership_packages_page.dart`):**
     - Trong bước lọc danh sách dữ liệu gói tập trước khi hiển thị ra giao diện, bổ sung điều kiện chỉ giữ lại các gói tập có trạng thái đang kinh doanh.
     - Việc này đảm bảo kể cả khi bộ đệm ứng dụng còn giữ dữ liệu cũ hoặc dữ liệu chưa kịp tải lại, các gói có trạng thái ngừng kinh doanh cũng không được bày bán trong danh mục (cả ở bộ lọc Tất cả, Đã mua và Chưa mua).
  2. **Tại màn hình chi tiết gói tập (`membership_package_detail_page.dart`):**
     - Ở khu vực hiển thị nút hành động phía cuối trang (dành cho hội viên đã đăng nhập), giữ nguyên kiểm tra gói đang sử dụng hiện tại ở ưu tiên cao nhất (hiển thị nút vô hiệu hóa báo gói tập đang sử dụng khi hội viên vẫn còn hạn).
     - Ngay sau đó, bổ sung nhánh kiểm tra nếu gói tập có trạng thái khác trạng thái đang kinh doanh (ví dụ vừa hết hạn gói nhưng người dùng vẫn đang đứng ở màn hình này hoặc mở từ dữ liệu cũ): hiển thị nút ở trạng thái vô hiệu hóa (không cho bấm) với nhãn thông báo rõ rằng gói tập hiện đang tạm ngưng kinh doanh, thay vì hiển thị nút mua qua VNPay.
     - Trong nhánh xử lý khi bấm nút thanh toán VNPay mà kết quả trả về rỗng (giao dịch khởi tạo thất bại do Admin vừa bấm tạm ngưng ngay trước đó): ngoài việc hiển thị thanh thông báo lỗi cho người dùng, gọi làm mới lại nguồn dữ liệu danh sách gói tập để khi người dùng quay ra màn hình danh sách, gói vừa tạm ngưng sẽ biến mất ngay lập tức.
  3. **Tại bộ quản lý trạng thái thanh toán (`payment_provider.dart`):**
     - Trong khối bắt lỗi của thao tác tạo liên kết thanh toán VNPay, thay thế việc ép chuỗi trực tiếp từ đối tượng lỗi bằng việc gọi hàm tiện ích chuyển đổi thông báo lỗi thân thiện sẵn có của ứng dụng (trong tiện ích dùng chung của phân hệ phòng tập) để bóc tách chính xác trường thông điệp tiếng Việt từ phản hồi lỗi của Backend.

---

## Step 4: Đồng bộ ẩn gói tập ngừng kinh doanh trên giao diện gia hạn của Admin và Lễ tân

- [ ] **4.1 Lọc danh sách gói tập trong hộp thoại Đăng ký / Gia hạn tại trang Chi tiết hội viên (`members/detail.html`)**

### Guide thực hiện Step 4

- **Hướng làm:**
  - Tại cổng Lễ tân, trang Danh sách gói tập đã lọc chỉ đưa các gói đang kinh doanh vào hộp thoại đăng ký nhanh cho hội viên. Tuy nhiên, tại trang Chi tiết hội viên (dùng chung cho cả Admin và Lễ tân), hộp thoại Đăng ký / Gia hạn gói tập lại đang liệt kê toàn bộ gói tập của hệ thống (kể cả gói đã ngừng kinh doanh), dẫn tới việc nhân sự vẫn chọn được gói tạm ngưng trên giao diện rồi mới bị Backend báo lỗi sau khi bấm xác nhận.
  - Cần đồng bộ bộ lọc hiển thị ngay trên hộp thoại này để ngăn thao tác thừa và đảm bảo tính nhất quán trên toàn bộ giao diện Web Portal.

- **Cách làm:**
  1. Mở file giao diện `backend/gym-api/src/main/resources/templates/members/detail.html` và tìm đến phần tử hộp thoại Đăng ký / Gia hạn gói tập ở cuối trang.
  2. Tại vòng lặp sinh danh sách các tùy chọn gói tập trong ô chọn gói, bổ sung điều kiện chỉ kết xuất các gói có trạng thái là đang kinh doanh (áp dụng đúng quy ước kiểm tra trạng thái gói như đang dùng ở hộp thoại đăng ký trong file `templates/packages/list.html`).
  3. Giữ nguyên hoàn toàn phần hiển thị bảng thông tin gói tập hiện tại và lịch sử check-in ở phía trên của trang chi tiết hội viên, nhằm đảm bảo khi Hội viên A đang trong 10 ngày cuối của gói đã tạm ngưng, Admin và Lễ tân vẫn nhìn thấy rõ tên gói và thời hạn còn lại của hội viên.

---

## Step 5: Rà soát bảo toàn luồng cấp QR và quyền lợi hoàn thành gói tập của hội viên đang còn hạn

- [ ] **5.1 Đối chiếu không hồi quy trên luồng lấy mã QR động và quét mã QR ra/vào cổng**
- [ ] **5.2 Đối chiếu không hồi quy trên luồng đặt lịch PT, bảo lưu và tiến trình hết hạn tự động**

### Guide thực hiện Step 5

- **Hướng làm:**
  - Theo yêu cầu nghiệp vụ cốt lõi: khi Hội viên A đang tập được 20 ngày của gói 1 tháng mà Admin tạm ngưng gói đó, hệ thống bắt buộc phải tiếp tục cấp mã QR và cho phép hội viên hoàn thành nốt 10 ngày còn lại. Vì vậy, sau khi hoàn thành các bước chặn gia hạn ở Step 1–4, cần rà soát chéo toàn bộ các dịch vụ vận hành hằng ngày để chắc chắn không có bất kỳ điều kiện lọc trạng thái danh mục gói nào bị thêm nhầm vào luồng sử dụng gói đã mua.

- **Cách làm:**
  1. **Kiểm tra luồng mã QR ra vào (`QRCodeService` và `HomePage` trên Mobile App):**
     - Xác nhận điều kiện bật nút Mã vào cổng trên Trang chủ Mobile App chỉ dựa trên trạng thái bản ghi đăng ký gói đang hoạt động của hội viên.
     - Xác nhận cả hai bước sinh mã QR động 30 giây và quét xác thực mã QR tại cổng/lễ tân (cũng như check-in thủ công tại `CheckInService`) chỉ kiểm tra trạng thái tài khoản hội viên, trạng thái bản ghi đăng ký đang hoạt động và ngày hiện tại nằm trong khoảng ngày bắt đầu – ngày kết thúc của bản ghi đăng ký, tuyệt đối không kiểm tra trạng thái kinh doanh của danh mục gói tập.
  2. **Kiểm tra các quyền lợi đi kèm và mốc hết hạn (`BookingService`, `MemberHoldRequestService`, `HoldRequestScheduler`):**
     - Xác nhận hội viên còn lượt PT và còn hạn gói vẫn đặt được lịch tập với PT và gửi được yêu cầu bảo lưu bình thường dù gói danh mục đang tạm ngưng.
     - Xác nhận khi bước sang ngày sau ngày kết thúc gói: tiến trình định kỳ `HoldRequestScheduler` chuyển trạng thái bản ghi đăng ký sang hết hạn (và bản thân `QRCodeService` cũng chặn ngay theo ngày kết thúc), từ thời điểm đó hội viên chấm dứt quyền lấy QR của gói cũ và đồng thời bị các chốt chặn ở Step 1–4 ngăn không cho gia hạn lại gói đang tạm ngưng.

---

## Step 6: Bổ sung kiểm thử tự động (Unit Test / Integration Test)

- [ ] **6.1 Viết kiểm thử cho `PaymentService` với kịch bản gói đang kinh doanh và gói ngừng kinh doanh**
- [ ] **6.2 Viết kiểm thử cho phân quyền danh sách gói tập và kịch bản bảo toàn cấp mã QR khi gói tạm ngưng**

### Guide thực hiện Step 6

- **Hướng làm:**
  - Hiện tại dự án chưa có bài kiểm thử tự động nào kiểm tra ràng buộc trạng thái gói tập ở luồng thanh toán VNPay và luồng lấy danh sách gói theo vai trò. Cần bổ sung các bài kiểm thử đơn vị (sử dụng JUnit 5 và Mockito theo quy ước sẵn có của dự án) để khóa chặt quy tắc nghiệp vụ và ngăn lỗi tái phát khi nâng cấp sau này.

- **Cách làm:**
  1. **Nhóm kịch bản kiểm thử thanh toán (`PaymentServiceTest`):**
     - *Kịch bản 1 (Chặn gói ngừng kinh doanh):* Khởi tạo một hội viên hợp lệ và một gói tập đã được chuyển sang trạng thái ngừng kinh doanh; khi gọi tạo liên kết thanh toán VNPay cho gói này, kỳ vọng hệ thống ném ngoại lệ vi phạm trạng thái nghiệp vụ với đúng thông điệp tiếng Việt và xác nhận kho lưu trữ không thực hiện lưu bất kỳ bản ghi đăng ký chờ thanh toán nào.
     - *Kịch bản 2 (Cho phép gói đang kinh doanh):* Với cùng hội viên đó nhưng gói tập ở trạng thái đang kinh doanh, kỳ vọng hệ thống lưu bản ghi chờ thanh toán và sinh ra đường dẫn thanh toán VNPay hợp lệ.
  2. **Nhóm kịch bản kiểm thử danh mục gói & bảo toàn QR:**
     - *Kịch bản 3 (Phân quyền danh sách gói):* Xác nhận khi tài khoản có vai trò Hội viên gọi lấy danh sách gói tập từ `MembershipPackageController` thì kết quả chỉ chứa các gói đang kinh doanh; ngược lại khi tài khoản Admin hoặc Lễ tân gọi thì nhận đầy đủ cả gói đang kinh doanh lẫn gói ngừng kinh doanh.
     - *Kịch bản 4 (Bảo toàn QR cho hội viên đang tập dở):* Thiết lập Hội viên A có bản ghi đăng ký đang hoạt động và còn 10 ngày sử dụng, sau đó đổi trạng thái gói tập gốc sang ngừng kinh doanh; xác nhận `QRCodeService` vẫn cấp mã QR mới và cho phép quét check-in thành công, nhưng khi ngày hiện tại vượt quá ngày kết thúc gói thì từ chối cấp mã QR.
     - *Kịch bản 5 (Chặn Admin/Lễ tân gia hạn gói ngừng kinh doanh):* Xác nhận `MemberSubscriptionService` ném ngoại lệ khi Admin hoặc Lễ tân cố tình tạo đăng ký/gia hạn với gói tập đang ở trạng thái ngừng kinh doanh.
  3. Thực thi bộ kiểm thử của dự án Backend để đảm bảo toàn bộ bài kiểm thử mới và các bài kiểm thử hiện hữu đều vượt qua.

---

## Step 7: Kiểm thử nghiệm thu thực tế toàn luồng (End-to-End)

- [ ] **7.1 Kiểm chứng giai đoạn hội viên đang còn hạn sử dụng khi gói bị tạm ngưng**
- [ ] **7.2 Kiểm chứng giai đoạn gói đã hết hạn và vẫn đang tạm ngưng (trên Mobile App và Web Portal)**
- [ ] **7.3 Kiểm chứng giai đoạn mở bán trở lại**

### Guide thực hiện Step 7

- **Hướng làm:**
  - Thực hiện kiểm thử xuyên suốt theo đúng kịch bản thực tế của Hội viên A từ lúc đang tập dở, lúc Admin bấm tạm ngưng, lúc gói hết hạn cho đến khi Admin mở bán lại trên cả 3 giao diện (Mobile App Hội viên, Web Admin, Web Lễ tân).

- **Cách làm:**
  1. **Giai đoạn 1 — Đang tập dở (còn hạn) khi Admin tạm ngưng gói:**
     - Chuẩn bị tài khoản Hội viên A đang sử dụng gói tập 1 tháng còn hạn (ví dụ đã tập 20 ngày, còn 10 ngày).
     - Đăng nhập Web Admin, vào chi tiết gói tập đó và bấm nút **Tạm ngưng** để chuyển sang trạng thái Ngừng kinh doanh.
     - Mở Mobile App bằng tài khoản Hội viên A: kiểm tra Trang chủ vẫn hiện nút **Mã vào cổng**, bấm mở vẫn sinh mã QR đếm ngược 30 giây bình thường; dùng cổng quét QR của Lễ tân quét mã xác nhận check-in / check-out thành công; kiểm tra mục Tài khoản vẫn hiển thị đúng tên gói và hạn sử dụng còn lại.
  2. **Giai đoạn 2 — Gói tập đến hạn kết thúc và vẫn chưa mở bán lại:**
     - Cập nhật ngày kết thúc bản ghi đăng ký của Hội viên A về ngày hôm qua và khởi động lại Backend (hoặc chờ tiến trình tự động chuyển trạng thái gói sang hết hạn).
     - Trên Mobile App của Hội viên A: xác nhận nút **Mã vào cổng** không còn hiển thị; mở mục **Gói tập** xác nhận gói đang tạm ngưng không xuất hiện trong danh sách mua gói; thử nghiệm tình huống mở sẵn màn hình chi tiết gói trước khi Admin tạm ngưng rồi bấm thanh toán để xác nhận ứng dụng chặn lại, báo lỗi tiếng Việt rõ ràng và tự làm mới danh sách.
     - Trên Web Admin và Web Lễ tân: vào trang **Chi tiết hội viên** của Hội viên A (và màn **Đăng ký cho hội viên** của Lễ tân), mở hộp thoại **Đăng ký / gia hạn gói tập** để xác nhận gói đang tạm ngưng không xuất hiện trong danh sách chọn gói.
  3. **Giai đoạn 3 — Mở bán trở lại:**
     - Đăng nhập Web Admin, vào chi tiết gói tập đó và bấm **Mở bán**.
     - Làm mới lại Mobile App và Web Portal: xác nhận gói tập xuất hiện trở lại trong danh sách gói tập và cả Hội viên A (qua VNPay) lẫn Admin/Lễ tân (tại quầy) đều có thể đăng ký / gia hạn lại bình thường.
