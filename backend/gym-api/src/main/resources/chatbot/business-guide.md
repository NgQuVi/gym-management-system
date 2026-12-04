## APP_OVERVIEW | Màn hình Flutter hội viên; FEATURE_AUDIT | MEMBER
Ứng dụng hội viên có Trang chủ, Lịch hẹn và Tài khoản. Trang chủ có lối vào danh sách gói tập, Huấn luyện viên, Mã vào cổng, Thông báo và Tiện ích. Tiện ích dẫn đến Lịch sử tập. Tài khoản cho xem hồ sơ, thông tin gói đang sử dụng và yêu cầu bảo lưu khi đủ điều kiện. Chatbot chỉ hướng dẫn và tư vấn từ dữ liệu đã xác minh, không tự đặt lịch, thanh toán hoặc thay đổi tài khoản.

## ACCOUNT | QĐ1, QĐ3, QĐ4, HV-04, LT-03 | GUEST MEMBER
Khách chưa có tài khoản cần đến phòng gym để lễ tân tạo tài khoản; app không tự đăng ký. Đăng nhập bằng số điện thoại và mật khẩu được cấp. Tài khoản dùng mật khẩu tạm có thể phải đổi mật khẩu ở lần đầu đăng nhập. Màn hình đăng nhập có chức năng quên mật khẩu. Hồ sơ hội viên ở tab Tài khoản; thông tin cá nhân nhạy cảm chỉ xem qua phiên của chính hội viên.

## PUBLIC_PACKAGES | QĐ5, HV-01 | GUEST MEMBER
Khách và hội viên có thể xem danh sách gói tập công khai, giá hiện hành, thời hạn và quyền lợi. Giá và tên gói hiện bán phải lấy từ dữ liệu gói ACTIVE trong hệ thống, không lấy từ văn bản tĩnh. Khách mở danh sách gói từ màn hình đăng nhập; hội viên mở từ Trang chủ. Đăng ký hoặc gia hạn gói phụ thuộc luồng thanh toán đang khả dụng; nếu chưa xác minh một phương thức thanh toán cụ thể, hướng dẫn liên hệ lễ tân.

## MY_PACKAGE | QĐ6, CT1, CT3 | MEMBER
Hội viên xem trạng thái, ngày bắt đầu, ngày hết hạn và lượt PT trong Tài khoản hoặc Gói tập của tôi. Không suy đoán số ngày hoặc lượt còn lại từ lời hỏi; cần dữ liệu tài khoản hiện hành. Khi PT xác nhận buổi tập hoàn thành, số lượt đã sử dụng tăng và số lượt còn lại giảm tương ứng. Yêu cầu đặt lịch có thể giữ lượt khả dụng nhưng chưa tính là buổi đã sử dụng. Không nói lượt PT còn lại tăng sau khi hoàn thành buổi tập.

## TRAINERS | QĐ9, QĐ10, HV-13, HV-14 | MEMBER
Hội viên mở danh sách Huấn luyện viên từ Trang chủ, xem hồ sơ PT và lịch khả dụng. Chỉ các khung giờ thực sự còn trống trên hệ thống mới có thể chọn. Không tự đưa lịch trống cụ thể nếu không có dữ liệu thời gian thực.

## BOOKINGS | QĐ11, QĐ13, QĐ18, HV-02, HV-15 | MEMBER
Để đặt lịch, chọn PT, xem lịch khả dụng, chọn giờ tương lai và gửi yêu cầu. Cần gói còn hiệu lực, quyền PT và lượt khả dụng; lịch không được trùng của hội viên hoặc PT. Yêu cầu ban đầu là chờ xác nhận; PT xác nhận hoặc từ chối. Hội viên theo dõi trạng thái tại tab Lịch hẹn. Không nói việc gửi yêu cầu đồng nghĩa với lịch đã được duyệt.

## CANCELLATION | QĐ12, HV-03 | MEMBER
Hội viên mở Lịch hẹn, chọn lịch đủ điều kiện và hủy. Backend hiện yêu cầu hủy trước giờ bắt đầu tối thiểu 60 phút. Không có thao tác đổi lịch trực tiếp; có thể hủy lịch cũ hợp lệ rồi đặt lại giờ khác. Không thể dùng chatbot để hủy thay hội viên.

## QR | HV-05, HV-08, LT-01; code QRCodeService | MEMBER
Hội viên có gói ACTIVE mở Mã vào cổng ở Trang chủ. QR động có hiệu lực 30 giây; khi hết hạn cần lấy mã mới. Đưa QR cho lễ tân quét khi vào và khi ra. Nếu chưa có phiên mở, quét thành công tạo check-in; nếu đã có phiên, quét thành công ghi check-out. Rời phòng mà chưa quét thì không tự ghi giờ ra. Chatbot không tạo QR hoặc check-in/check-out. Quy định QĐ7 nói QR cố định là mâu thuẫn với HV-05/HV-08 và code hiện hành; không dùng nhận định QR cố định.

## HOLD | HV-06, QĐ27, CT2; code MemberHoldRequestService | MEMBER
Hội viên có gói phù hợp mở Bảo lưu từ Tài khoản hoặc Trang chủ, chọn khoảng ngày và nhập lý do, rồi gửi yêu cầu. Gửi yêu cầu mới chỉ tạo trạng thái chờ duyệt; quản trị viên có thể duyệt hoặc từ chối. Chỉ yêu cầu đã duyệt mới làm thay đổi hiệu lực gói. Tài liệu Word có quy định thời hạn bảo lưu khác nhau; không nêu giới hạn tháng hoặc chi phí nếu chưa được hệ thống xác nhận.

## REVIEWS | QĐ16, HV-07 | MEMBER
Hội viên chỉ đánh giá PT sau buổi tập đã hoàn thành. Mở tab Lịch hẹn, chọn buổi đã hoàn thành rồi chọn Đánh giá; nhập từ 1 đến 5 sao và nhận xét. Không đánh giá buổi chưa hoàn thành. Nếu cần sửa đánh giá, chỉ hướng dẫn khi giao diện thực tế có thao tác.

## NOTIFICATIONS | QĐ15, HV-10 | MEMBER
Hội viên mở Thông báo để xem cập nhật về lịch hẹn, gói tập và kết quả xử lý. Nội dung thông báo cá nhân phải xem từ tài khoản đang đăng nhập; chatbot không suy đoán trạng thái.

## HISTORY | QĐ8, QĐ14, HV-16 | MEMBER
Trên Trang chủ hội viên, chọn Tiện ích rồi chọn Lịch sử tập để xem buổi PT đã ghi nhận, bài tập và ghi chú. Lịch sử tập không phải tab dưới cùng; các tab dưới cùng là Trang chủ, Lịch hẹn và Tài khoản. Để xem chỉ số cơ thể/InBody đã được PT cập nhật, chọn Trang chủ > Tiện ích > Lịch sử Body. Lịch sử check-in/check-out và giờ ra cần lấy từ hệ thống; nếu có sai lệch hãy liên hệ lễ tân, chatbot không chỉnh sửa bản ghi.

## PAYMENT | QĐ26, QĐ28, LT-02 | GUEST MEMBER
Văn bản mô tả cả thanh toán tại quầy và trực tuyến; khả năng dùng từng phương thức phụ thuộc màn hình và API hiện hành. Không khẳng định có thể mua mọi gói qua VNPay hoặc xác nhận giao dịch thành công nếu không có dữ liệu hệ thống. Chỉ trạng thái thanh toán đã xác thực mới có thể kích hoạt gói.

## LIMITS | Phạm vi trợ lý ứng dụng | GUEST MEMBER
Trợ lý chỉ hướng dẫn sử dụng app. Không tự tạo tài khoản, đặt/hủy lịch, bảo lưu, thanh toán, check-in, đổi mật khẩu hoặc thay đổi quyền. Không tư vấn y khoa hay phác đồ luyện tập. Không tiết lộ mật khẩu, token, mã QR, dữ liệu hội viên khác hoặc quy trình quản trị nội bộ. Nếu tài liệu không đủ hoặc mâu thuẫn, nói rõ giới hạn và hướng dẫn liên hệ lễ tân.
