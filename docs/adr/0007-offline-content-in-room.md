# ADR-0007: Lưu nội dung đã mở vào Room để học offline

- **Trạng thái:** Accepted
- **Ngày:** 2026-12-28

## Bối cảnh

Mất mạng thì phần lớn trang chỉ hiện lỗi. Từ vựng có bản lưu dạng file nhưng không tách theo tài khoản, dù chi tiết bài học trả về cả phần người học tự sửa. Báo song ngữ chỉ giữ bài trong bộ nhớ, tắt app là mất.

## Quyết định

1. `core/database/ToeicSpaceDatabase` (file `toeic_space_offline.db`) giữ bản sao của nội dung chỉ đọc mà người học **đã mở**. Câu trả lời, tiến độ và hàng đợi gửi lên server không nằm ở đây.
2. Repository dùng `offlineFirst(...)`: trả bản trên máy ngay, rồi hỏi server.

   | Server trả lời | Trang hiện | Bản trên máy |
   |---|---|---|
   | Thành công | Dữ liệu mới | Thay bằng dữ liệu mới |
   | Mất mạng, quá giờ, 5xx, 429, 401 | Bản trên máy kèm `OfflineBanner`; không có bản nào thì `ErrorState` | Giữ nguyên |
   | 403, 404, 410 | Lỗi, vì nội dung đã bị gỡ | Xoá |

3. Bảng dùng chung cho mọi người (chặng, danh sách bài) không có cột chủ. Bảng cho biết ai đã mở gì, hoặc chứa phần người học tự sửa, có `ownerId` trong khoá chính (`guest` khi chưa đăng nhập). `OfflineContentCleaner` xoá hàng của tài khoản khác mỗi khi phiên đổi và mỗi lần mở app.
4. Giới hạn cho mỗi người: 60 bài từ vựng và 50 bài báo, bỏ bài lâu chưa mở nhất. Không có hạn dùng theo ngày.
5. File database không vào bản sao lưu của Android.
6. Không tự lưu ảnh và âm thanh. Ảnh bìa dùng cache sẵn có của Coil, thiếu thì hiện ảnh thay thế. Phát âm và nghe bài báo dùng giọng đọc của máy.

## Quy tắc đổi schema

- Schema xuất ra `app/schemas/` và được commit cùng code.
- Đổi entity thì tăng `version`, thêm `AutoMigration` hoặc `Migration`, và thêm test migration (cần `room-testing`). Không sửa file schema của phiên bản đã phát hành.
- Không dùng `fallbackToDestructiveMigration` khi nâng cấp: người đang offline sẽ mất bài đã lưu. Chỉ khi cài bản app cũ hơn đè lên thì database được tạo lại.

## Hệ quả

- API gửi `Cache-Control: no-store` cho mọi JSON để trình duyệt và proxy không giữ lại. Bản lưu này là lựa chọn riêng của app cho nội dung công khai, nên không áp dụng cho đáp án, đề thi hay nội dung trả phí nếu chưa thống nhất với backend.
- Unit test dùng DAO giả trong bộ nhớ. Câu SQL thật được kiểm tra trong `androidTest/.../ToeicSpaceDatabaseTest`, cần máy ảo hoặc máy thật.

## Xem lại khi

- Cần nút tải trước cả chặng, nội dung trả phí, hoặc tệp âm thanh offline.
