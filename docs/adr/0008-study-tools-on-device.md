# ADR-0008: Lịch nhắc học và bộ đếm giờ chỉ nằm trên máy

- **Trạng thái:** Accepted
- **Ngày:** 2026-12-28

## Bối cảnh

Lịch nhắc và bộ đếm giờ phải chạy khi mất mạng, khi app đã tắt và sau khi khởi động lại máy. Backend chưa có API cho hai phần này. Database offline (ADR-0007) chỉ giữ bản sao nội dung đọc từ server, còn lịch nhắc là dữ liệu do người học tạo và không có bản gốc ở nơi khác.

## Quyết định

1. **Lưu trong một file Preferences DataStore riêng** (`toeic_space_study_tools`), mỗi danh sách là một chuỗi JSON. Vài chục lịch thì không cần bảng, và đổi trường dữ liệu không phải viết migration. Không dùng chung file với phiên đăng nhập hay cài đặt.
2. **Lịch nhắc tách theo tài khoản.** Đăng xuất hoặc đổi tài khoản thì lịch cũ được giữ trên máy nhưng ngừng kêu, đăng nhập lại thì chạy tiếp. Khách không đặt được lịch nhắc, chỉ dùng bộ đếm giờ không kèm bài học. File không vào bản sao lưu của Android.
3. **Bộ đếm giờ là của máy.** Đổi tài khoản thì đồng hồ vẫn chạy, nhưng bài học đi kèm được bỏ đi.
4. **Thời gian còn lại luôn tính từ giờ kết thúc đã lưu**, không đếm lùi trong bộ nhớ. Trong cùng một lần bật máy thì dùng `elapsedRealtime`, sau khi khởi động lại thì dùng đồng hồ thật.
5. **`AlarmManager`, không dùng WorkManager hay foreground service.** WorkManager có thể trễ nhiều phút. Đồng hồ đang chạy chỉ cần một thông báo có chronometer của hệ thống, nên không cần giữ app sống.
6. **`SCHEDULE_EXACT_ALARM`, không dùng `USE_EXACT_ALARM`.** Google Play chỉ cho app báo thức và app lịch dùng quyền thứ hai. Android 14 trở lên tắt sẵn quyền này, nên app giải thích và mở trang cài đặt. Chưa có quyền thì vẫn đặt chuông, có thể trễ vài phút.
7. **Không dùng full-screen intent.** Hết giờ học không khẩn cấp như báo thức hay cuộc gọi. Chuông là thông báo lặp tối đa 60 giây, có nút tắt, theo chế độ im lặng và không làm phiền.

## Hệ quả

- Gỡ app hoặc đổi máy là mất lịch nhắc.
- Mọi thay đổi phải đi qua `ReminderManager` và `StudyTimerController`, để dữ liệu, chuông và thông báo luôn khớp nhau.
- Một số máy Xiaomi, Oppo, Samsung chặn app chạy nền, app không tự bỏ qua được. Cách chỉnh nằm trong [hướng dẫn](../study-tools.md).

## Xem lại khi

- Backend có API lịch học, hoặc người học cần lịch trên nhiều máy.
