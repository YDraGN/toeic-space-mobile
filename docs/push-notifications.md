# Thông báo đẩy (FCM)

Backend lưu thông báo, rồi gửi qua Firebase Cloud Messaging (FCM) tới các máy đã đăng nhập. Phần backend: `docs/push-notifications.md` trong repo `toeic-space-be`.

## Cách hoạt động

| Khi nào | App làm gì | Ở đâu |
|---|---|---|
| Đăng nhập, mở lại app, FCM đổi token | `PUT /notification/api/v1/devices` với token của máy | `PushTokenRegistrar` |
| Đăng xuất | `DELETE /notification/api/v1/devices` bằng access token vừa dùng, rồi xóa FCM token trên máy | `SessionRepositoryImpl`, `PushTokenRegistrar` |
| Hết phiên, đổi mật khẩu | Xóa FCM token trên máy. Backend tự dọn token cũ ở lần gửi sau | `PushTokenRegistrar` |
| Nhận khi app đang đóng hoặc chạy nền | Hệ thống tự hiện thông báo | Mặc định khai báo trong `AndroidManifest.xml` |
| Nhận khi app đang mở | Hiện thẻ ở đầu trang, bấm **Xem thông báo** thì mở danh sách | `ToeicMessagingService`, `InAppNoticeHost` |
| Bấm **Nhắc lại sau 10 phút** | Hiện lại thông báo, bấm vào vẫn mở đúng trang. Chỉ có ở thông báo do app tự hiện | `SnoozeReceiver` |
| Bấm thông báo | Đánh dấu đã đọc, mở đúng trang. Bấm Back thì về danh sách thông báo | `NotificationTapViewModel`, `OpenTappedNotification` |

- Gửi token thất bại thì app không báo lỗi, lần mở app sau sẽ gửi lại. Backend chưa có API này (404) thì app vẫn chạy bình thường.
- Xóa token lúc mất mạng thì lần mở app sau sẽ xóa lại.
- Trang cần mở được tính bằng `notificationTarget()`, dùng chung với màn hình Thông báo. Loại chưa biết thì mở danh sách thông báo.
- Android 13 trở lên cần quyền thông báo: bật ở **Cá nhân → Thông báo**.

## Kiểm thử

### 1. Unit test

```powershell
./gradlew testDebugUnitTest --tests "*PushTokenRegistrarTest" --tests "*SessionRepositorySignOutTest" --tests "*NotificationTapViewModelTest"
```

### 2. Bấm thông báo, không cần Firebase

Mở app, đăng nhập, rồi chạy lệnh sau. Lệnh tạo đúng intent mà hệ thống gửi khi bấm thông báo. Thay `CLASS_ID` bằng id lớp có thật (lấy từ URL `/my-classes/<id>` trên web).

```powershell
adb shell am start -f 0x14000000 -n com.toeicspace.android/.MainActivity --es notificationId test --es type ClassStarted --es relatedEntityId CLASS_ID
```

Kết quả: mở trang chi tiết lớp, bấm Back về danh sách thông báo. Thử cả khi app đang mở và sau khi tắt hẳn app.

### 3. Gửi từ trang web Firebase, không cần backend mới

Cần máy có Google Play (máy ảo loại Google Play cũng được) và đã bật quyền thông báo.

1. Trong app bản debug: **Cá nhân → Công cụ dành cho dev → Sao chép FCM token**.
2. Mở [Firebase Console](https://console.firebase.google.com), chọn project của app → **Messaging** → tạo chiến dịch loại **Notification**.
3. Nhập tiêu đề, nội dung → **Send test message** → dán token → **Test**.
4. Thử lần lượt: app đang mở, app chạy nền, app đã vuốt tắt.

Kết quả: app đang mở thì hiện thẻ ở đầu trang, hai lần sau hiện ở khay thông báo. Tin gửi thử không kèm `notificationId` nên bấm vào chỉ mở app.

### 4. Toàn bộ luồng, từ website tới điện thoại

Cần backend đã có API thiết bị, đã chạy migration và đã điền `FIREBASE_SERVICE_ACCOUNT_BASE64`. Khóa phải thuộc cùng project Firebase với `google-services.json` của app.

1. Trên điện thoại: đăng nhập tài khoản **học viên** đã ở trong một lớp, bật quyền thông báo, rồi đưa app về nền.
2. Trên website: đăng nhập tài khoản **giáo viên** của lớp đó, giao một bài tập hoặc đăng một bài lên bảng tin lớp.
3. Điện thoại hiện thông báo. Bấm vào thì mở đúng bài tập hoặc bài đăng, và thông báo chuyển thành đã đọc.
4. Đăng xuất trên điện thoại, giao thêm một bài tập. Điện thoại **không** nhận nữa.
5. Đăng nhập tài khoản học viên khác trên cùng điện thoại. Chỉ nhận thông báo của tài khoản mới.

### Không nhận được thông báo

| Kiểm tra | Cách xem |
|---|---|
| Quyền thông báo | **Cá nhân → Thông báo** đang bật |
| App đã gửi token chưa | Logcat lọc `okhttp`: `PUT …/notification/api/v1/devices` trả `204`. Trả `404` là backend chưa có API này |
| Backend có bật FCM không | Biến `FIREBASE_SERVICE_ACCOUNT_BASE64` của `notification-api` có giá trị |
| Khóa đúng project không | Log `notification-api` có `SenderIdMismatch` là sai project |
| App bị **Force stop** | Android chặn FCM tới khi mở lại app. Vuốt tắt app thì vẫn nhận |
