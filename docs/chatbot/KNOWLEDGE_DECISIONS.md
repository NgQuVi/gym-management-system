# Quyết định tri thức chatbot

| ID | Trạng thái | Bằng chứng / quyết định |
|---|---|---|
| CONFLICT-01 | RESOLVED | `QRCodeService.QR_VALID_SECONDS = 30`; QR động 30 giây. |
| CONFLICT-02 | RESOLVED | Quét QR tại quầy bởi nhân viên; không hướng dẫn cổng xoay tự động. |
| CONFLICT-03 | RESOLVED | QRCodeService xử lý phiên đang mở; hội viên cần quét khi ra. |
| CONFLICT-04 | RESOLVED | `Booking.MEMBER_CANCELLATION_CUTOFF = Duration.ofMinutes(60)`. |
| CONFLICT-05 | PARTIAL | MemberHoldRequestService tạo đơn; AdminHoldRequestService duyệt/từ chối. FAQ không công bố giới hạn tháng. |
| CONFLICT-06 | PARTIAL | Có payment API nhưng không bảo đảm mọi trường hợp thanh toán online; FAQ hướng liên hệ lễ tân. |
| CONFLICT-07 | RESOLVED | Chỉ các màn hình được kiểm tra trong FEATURE_AUDIT mới có action. |
| CONFLICT-08 | OPEN | Thiếu `TLCN_Nhom02.docx` để đối chiếu toàn bộ 44 UC. FAQ ưu tiên hành vi code hiện tại. |

## Cấu hình và vận hành

`chatbot.enabled` và `chatbot.ai.enabled` mặc định `true`. Gemini SDK dùng cấu hình `gemini.api.key`/`gemini.api.model` sẵn có trên backend. Không đặt key trong Flutter. Trợ lý chọn các phần nghiệp vụ liên quan từ `business-guide.md`, kết hợp lịch sử hội thoại ngắn và dữ liệu gói ACTIVE rồi để mô hình diễn đạt câu trả lời. Khi không có key hoặc AI lỗi, endpoint trả FAQ đã duyệt nếu khớp; nếu không có đủ thông tin, hướng dẫn liên hệ lễ tân. Tắt AI riêng bằng `chatbot.ai.enabled=false`; tắt toàn bộ trợ lý bằng `chatbot.enabled=false`. Không lưu lịch sử hoặc nội dung câu hỏi trên backend. Giới hạn hiện tại: 10 yêu cầu/phút mỗi IP khách và 30 yêu cầu/phút mỗi tài khoản hội viên, lưu trong bộ nhớ tiến trình. Nếu chạy nhiều instance cần chuyển giới hạn sang kho dùng chung.

Chỉnh tri thức: cập nhật `business-guide.md` theo tài liệu Word và code đang chạy, giữ nguồn ở tiêu đề mỗi phần; cập nhật FAQ fallback trong `app-guide.json` khi cần. UI chat đang nằm ở màn hình đăng nhập và trang chủ hội viên. Các action được backend và Flutter kiểm tra theo danh sách cố định.
