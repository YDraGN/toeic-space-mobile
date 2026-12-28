# Lịch nhắc học và bộ đếm giờ

Hai công cụ trong `feature/studytools`, chạy hoàn toàn trên máy. Lý do chọn cách lưu và cách đặt chuông: [ADR-0008](adr/0008-study-tools-on-device.md).

## Cách hoạt động

| Khi nào | App làm gì | Ở đâu |
|---|---|---|
| Lưu, bật, tắt, xóa lịch | Lưu danh sách, đặt **một** chuông cho lần nhắc gần nhất | `ReminderManager` |
| Tính lần nhắc tới | Hàm thuần, có test cho đổi ngày, đổi tháng, nhắc trước 1 và 2 ngày | `ReminderSchedule` |
| Đến giờ nhắc | Hiện thông báo có **Học luôn** và **Nhắc lại sau 10 phút** | `StudyAlarmReceiver`, `AndroidStudyNotifier` |
| Bấm thông báo | Tìm bài (bài tiếp theo thì hỏi tiến độ, chờ tối đa 4 giây), rồi mở bài | `StudyOpenViewModel`, `OpenStudyContent` |
| Bắt đầu, dừng, thêm giờ | Lưu giờ kết thúc, đặt chuông, cập nhật thông báo đang chạy | `StudyTimerController` |
| Hết giờ | Chuông và rung tối đa 60 giây, sau đó thông báo ở lại nhưng im lặng | `AndroidStudyNotifier` |
| Khởi động lại máy, cập nhật app, đổi giờ, đổi múi giờ | Tính lại và đặt lại chuông | `StudyAlarmReceiver` |
| Đang làm bài thi | Ẩn đồng hồ nhỏ và bảng hết giờ, để không lẫn với đồng hồ của đề. Rời bài thi thì hiện lại | `StudyToolsHost` |

- Danh sách bài lấy từ repository có sẵn của từng phần qua `StudyCatalog`. Thêm loại nội dung mới thì sửa `StudyKind`, `RepositoryStudyCatalog` và `openStudyContent`.
- Bài đã bị gỡ hoặc cần đăng nhập thì trang của bài tự báo, app không văng.
- Khách chỉ dùng được bộ đếm giờ và không chọn được bài để học kèm (`StudyTimerController` bỏ bài đi). Trang lịch nhắc mời đăng nhập, và `ReminderManager` không lưu hay đặt chuông cho khách.
- Ba kênh thông báo tách riêng: lịch nhắc, đồng hồ đang chạy, hết giờ.

## Quyền

| Quyền | Khi nào xin | Không có thì sao |
|---|---|---|
| `POST_NOTIFICATIONS` (Android 13+) | Sau khi lưu lịch đầu tiên hoặc bắt đầu bộ đếm giờ đầu tiên, có giải thích trước. Chỉ hỏi một lần | Trang hiện dải báo kèm nút bật |
| `SCHEDULE_EXACT_ALARM` (Android 12+) | Không hỏi. Trang hiện dải giải thích và mở cài đặt | Vẫn nhắc, có thể trễ |
| `RECEIVE_BOOT_COMPLETED`, `VIBRATE` | Có sẵn khi cài | |

## Kiểm thử

```powershell
./gradlew testDebugUnitTest --tests "*studytools*"
```

Trên máy thật:

1. Thêm lịch chỉ một lần, cách hiện tại 2 phút, nhắc đúng giờ. Tắt màn hình và chờ. Bấm **Học luôn** thì mở đúng bài.
2. Bấm **Nhắc lại sau 10 phút**, khởi động lại máy. Đúng giờ vẫn nhắc lại.
3. Đặt bộ đếm 1 phút, vuốt tắt app. Hết giờ thì có chuông, bấm **Tắt chuông** thì dừng.
4. Đặt bộ đếm 3 phút, khởi động lại máy, mở app. Thời gian còn lại vẫn đúng.
5. Để máy im lặng hoặc bật không làm phiền. Hết giờ thì không kêu.
6. Đặt bộ đếm 1 phút rồi vào làm đề thi. Không có gì che đồng hồ của đề, rời bài thì bảng hết giờ hiện ra.
7. Đăng xuất. Lịch của tài khoản đó không kêu nữa, đăng nhập lại thì vẫn còn.

### Máy chặn app chạy nền

Nếu không nhận được thông báo sau khi vuốt tắt app:

- **Xiaomi, Redmi (MIUI):** Cài đặt → Ứng dụng → ToeicSpace: bật **Tự khởi chạy**, đặt **Tiết kiệm pin** là **Không hạn chế**.
- **Oppo, Realme:** Cài đặt → Pin: cho ToeicSpace chạy nền và tự khởi chạy.
- **Samsung:** Cài đặt → Pin → Giới hạn sử dụng trong nền: bỏ ToeicSpace khỏi danh sách ngủ sâu.

Bấm **Buộc dừng** trong cài đặt thì Android hủy mọi chuông. Mở lại app là chuông được đặt lại.
