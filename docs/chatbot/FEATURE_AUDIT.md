# Feature audit cho trợ lý sử dụng ứng dụng

Đối chiếu source tại 01/12/2026. `TLCN_Nhom02.docx` không có trong repository; UC tham chiếu theo kế hoạch người dùng cung cấp. Route Flutter thực tế dùng `Navigator.push` và các widget, không có named routes.

| Feature | UC | Màn hình Flutter | Route thực tế | Backend | Trạng thái | Quy định xác minh | Bật chatbot |
|---|---|---|---|---|---|---|---|
| Gói công khai | HV-01 | PublicPackagesPage | push từ chatbot trên LoginPage | GET `/api/v1/packages/public` | DONE | Giá lấy từ API, không ghi cứng | Có |
| Đăng ký | LT-03 | LoginPage | Trang đầu | Tạo tài khoản do nhân viên quản lý | DONE | Khách đến lễ tân | Hướng dẫn khách, không tự tạo tài khoản |
| Đăng nhập | HV-04 | LoginPage | Trang đầu | `/api/v1/auth/login` | DONE | Số điện thoại và mật khẩu | Hướng dẫn khách, không nhận mật khẩu qua chat |
| Hồ sơ/gói | HV-11 | ProfilePage, MembershipPackagesPage | tab Tài khoản / push | member/profile, subscriptions | DONE | Chỉ hội viên đăng nhập | Có |
| PT | HV-13 | MemberTrainersPage | push từ HomePage | trainer API | DONE | Chỉ hội viên | Có |
| Lịch khả dụng | HV-14 | TrainerAvailabilityPage | push từ danh sách PT | booking API | DONE | Chỉ giờ hiện tại từ API | Có |
| Đặt/hủy lịch | HV-02/03 | MemberAppointmentsPage | tab Lịch hẹn | BookingService | DONE | Hủy trước ít nhất 60 phút; PT xác nhận | Có |
| QR vào/ra | HV-05/08 | CheckInQRDialog | dialog từ HomePage | QRCodeService | DONE | QR 30 giây; quét lúc vào và ra | Có |
| Bảo lưu | HV-06 | MembershipHoldRequestPage | push từ HomePage | MemberHoldRequestService, AdminHoldRequestService | DONE | Cần quản trị viên duyệt | Có |
| Thông báo | HV-10 | NotificationsPage | push từ HomePage | notification API | DONE | Dữ liệu cá nhân không đưa vào prompt | Có |
| Lịch sử tập | HV-16 | WorkoutHistoryPage | push từ HomePage | training history API | DONE | Chỉ hướng dẫn màn hình | Có |
| InBody | HV-16 | InBodyHistoryPage | Trang chủ → Tiện ích → Lịch sử Body | measurement API | PARTIAL | Phụ thuộc dữ liệu PT nhập | Hướng dẫn đúng màn hình |
| Thanh toán | LT-02 | Payment UI trong app | Luồng gói | payment API | PARTIAL | Không khẳng định mọi gói thanh toán online | Chỉ hướng dẫn liên hệ lễ tân |

Endpoint chatbot tư vấn gói cũ `/api/v1/chat` đã được gỡ. Trợ lý mới dùng `/api/v1/chatbot/messages`, không nhận `memberId`, không có tool ghi hoặc truy vấn dữ liệu cá nhân. Khách chưa đăng nhập có thể hỏi về gói tập công khai, cách có tài khoản, thanh toán và chức năng chung của ứng dụng; câu hỏi về dữ liệu cá nhân hoặc thao tác hội viên yêu cầu đăng nhập. FAQ được quản lý tại `backend/gym-api/src/main/resources/chatbot/app-guide.json`. Flutter chỉ mở các widget nằm trong allowlist, không mở URL do mô hình đưa ra. Nút chat trên LoginPage nằm trong luồng trang, còn hội viên mở trợ lý từ Tiện ích trên Trang chủ.
