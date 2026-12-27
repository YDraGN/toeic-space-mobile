# ADR-0006: Giao diện kiểu game học tập, cỡ chữ theo hệ thống

- **Trạng thái:** Accepted
- **Ngày:** 2026-12-27
- **Thay cho:** [ADR-0004](0004-font-scale-cap.md), [ADR-0005](0005-stitch-mockups-as-reference.md)

## Bối cảnh

App đổi từ bộ giao diện dạng sổ tay sang kiểu game học tập: cảnh vẽ ở đầu trang, khối có viền đậm và bóng cứng, có giao diện tối. Người dùng cần chữ to vẫn phải dùng được mọi màn, không chỉ màn đọc.

## Quyết định

1. Token trong `core/ui/theme/` là chuẩn. Màn chưa có bản vẽ thì ghép từ component trong `core/ui/components/`.
2. App không giới hạn `fontScale`. Mỗi màn phải dùng được ở cỡ chữ 200% và bề rộng 320dp: khung có chữ dùng `heightIn(min = ...)`, hàng nút dùng `FlowRow`, trang dài cuộn được.
3. Giao diện sáng và tối dùng chung tên màu. Người dùng chọn sáng, tối hoặc theo máy ở tab Cá nhân.
4. Dữ liệu backend chưa có thì ẩn, không bịa số.

## Hệ quả

- Mỗi màn có `@ScreenPreviews` (sáng, tối, 320dp, chữ 200%).
- Ảnh cảnh vẽ làm APK nặng hơn, nên chỉ lưu WebP trong `drawable-nodpi`.

## Xem lại khi

- Team có bộ token dùng chung giữa web và mobile.
