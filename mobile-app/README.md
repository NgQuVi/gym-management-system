# PulseFit Mobile App

Ứng dụng Flutter dùng chung cho hội viên và huấn luyện viên. Chức năng được hiển thị theo vai trò đăng nhập, bao gồm hồ sơ, huấn luyện viên, lịch khả dụng, đặt và quản lý lịch tập, thông báo và đánh giá buổi tập.

Ứng dụng gọi trực tiếp `gym-api`. API mặc định là `http://10.0.2.2:8081` trên Android Emulator và `http://localhost:8081` trên Web, Windows và các môi trường local khác.

## Chạy ứng dụng

```powershell
flutter pub get
flutter run
```

Để dùng backend trên một máy khác trong mạng nội bộ:

```powershell
flutter run --dart-define=API_BASE_URL=http://192.168.1.10:8081
```

Để chạy hoặc đóng gói bản ứng dụng chỉ dành cho PT, thêm `APP_ROLE=TRAINER`.
Backend sẽ từ chối tài khoản không thuộc vai trò PT bằng HTTP 403; phiên hội viên
đã lưu trên thiết bị cũng bị xóa khi mở bản PT.

```powershell
flutter run --dart-define=APP_ROLE=TRAINER
flutter build apk --dart-define=APP_ROLE=TRAINER --dart-define=API_BASE_URL=https://your-api.example.com
```
