# Design system

Giao diện kiểu game học tập: cảnh vẽ ở đầu trang, thẻ trắng viền đậm có bóng cứng, mascot Oysteic dẫn chuyện. Token nằm ở `core/ui/theme/`, component dùng chung ở `core/ui/components/`. Lý do chọn ở [ADR-0006](adr/0006-game-style-and-full-font-scale.md).

## 1. Nguyên tắc chung

| Loại | Dùng | Không dùng |
|---|---|---|
| Màu | tên màu trong `Color.kt` (`OceanicInk`, `CardSurface`, `SkyTone`...) hoặc `LocalToeicColors` khi vẽ | `Color(0xFF...)` |
| Chữ | `MaterialTheme.typography.*`, `AppTextStyles.*` | `fontSize = 14.sp` |
| Khoảng cách | `Spacing.*` | `padding(12.dp)` |
| Kích thước chung | `Dimens.*` | `size(20.dp)` |
| Bo góc | `MaterialTheme.shapes.*`, `PillShape`, `SheetShape` | `RoundedCornerShape(24.dp)` |
| Nội dung chữ | `strings.xml` | chuỗi viết trong code |

Giá trị viết thẳng chỉ được có trong `theme/`, trong `private val` có tên rõ nghĩa ở đầu file (hình học riêng của một component), và trong hàm preview.

## 2. Màu

`ToeicColors` có một bản sáng và một bản tối, cùng tên màu. Các tên trong `Color.kt` tự trả về màu của giao diện đang dùng, nên màn hình không phải tự kiểm tra sáng hay tối.

| Tên | Vai trò |
|---|---|
| `OceanicInk`, `InkSoft`, `HintText` | Chữ chính, chữ phụ, gợi ý |
| `CardSurface`, `CardBorder`, `QuietFill` | Nền thẻ, viền thẻ, nền phụ trong thẻ |
| `AccentBlue` | Liên kết, nhãn đang chọn, chữ trên nút phụ |
| `PriceGreen` | Giá tiền, luôn to và đậm |
| `BrandDestructive` | Lỗi, thao tác xóa |
| `SkyTone`, `MintTone`, `LilacTone`, `PeachTone`, `BlushTone` | Nhãn và ô icon: nền nhạt kèm màu chữ cùng tông |

- `BrandGradientBrush` cho nút chính và mục đang chọn. Nút phụ có viền, nền trắng.
- `FloatingKeyBrush` màu cam chỉ dành cho phím nổi, để tách khỏi trang nền xanh.
- `HeroBrushes` cho thẻ lớn, mỗi chủ đề một màu. Nút trắng trên thẻ dùng chữ `HeroInks` cùng màu.
- Gradient giống nhau ở cả hai giao diện vì luôn mang chữ trắng (`OnHero`).
- Mỗi loại đề (TOEIC, IELTS...) có một màu riêng. Không dùng thẻ nền vàng.
- Báo đọc dùng bảng màu riêng `ReaderPaper` để người đọc chọn kiểu giấy.

## 3. Chữ

| Font | Dùng cho |
|---|---|
| Baloo 2 | Tiêu đề, số to, giá tiền |
| Be Vietnam Pro | Nội dung, nhãn, nút, có bản nghiêng riêng |
| Lora, Playfair Display | Chỉ trong trang đọc báo và danh sách báo kiểu cổ điển |

- Cả 15 kiểu của Material đều gán font của app, nên không chỗ nào rơi về font của máy.
- Không giãn chữ: không đặt `letterSpacing` ở `Type.kt` hay ở màn hình.
- Bản dịch dùng `AppTextStyles.Translation`, `TranslationSmall` hoặc `TranslationLarge`: chữ nghiêng, nhỏ hơn câu gốc 1 đến 2sp, cách câu gốc ít nhất `Spacing.xs`.
- Tiêu đề mục dùng `ToeicSectionHeader` có icon, không tự ghép `Text` với icon.

Cỡ nhỏ nhất là 12sp. Cần kiểu mới thì thêm vào `Type.kt`, không `.copy(fontSize = ...)` ở màn hình.

## 4. Hình khối

- Viền `Dimens.strokeThin` (2dp), bóng cứng bằng `Modifier.hardShadow`, không dùng `elevation`.
- Bo góc: 8dp ô nhỏ, 15dp nút và ô nhập, 18dp thẻ, 26dp khung trang và sheet.
- Nút cao 50dp (`Dimens.buttonHeight`), phím icon và nút gọn 44dp (`Dimens.smallKeySize`).
- Nền trang là giấy kẻ ô (`Modifier.pageBackground()`).

## 5. Khung trang

| Khung | Dùng cho |
|---|---|
| `ToeicScenePage` | Tab: cảnh vẽ cao, khung trang bo góc đè lên |
| `SceneAppBar`, `DetailScaffold` | Trang mở từ tab: đầu trang có nút quay lại trên cảnh. `compact = true` cho trang cần nhiều chỗ đọc |
| `SceneHeader` | Game toàn màn hình, có bản cảnh ban đêm cho giao diện tối |
| `DeepSeaPage` | Tải app, giới thiệu, đăng nhập |

Cảnh tự thu gọn khi bàn phím mở hoặc cửa sổ chia đôi quá thấp (`isSceneFolded()`).

## 6. Component hay dùng

| Component | Ghi chú |
|---|---|
| `PrimaryButton`, `SecondaryButton`, `TextLink`, `PillButton` | `compact = true` cho nút gọn trong thẻ |
| `BottomActionBar` | Nút chính ghim ở đáy trang |
| `EvenButtonRow` | Hàng nút cao bằng nhau, nhãn một dòng. Chữ to quá thì nút xuống hàng chứ không vỡ nhãn |
| `ListenButton` | Mọi nút nghe: có hiệu ứng chạm và trạng thái đang phát |
| `ToeicSearchField`, `SearchToggleKey` | Ô tìm kiếm và phím mở ô tìm. Tìm trong dữ liệu đã tải dùng `matchesSearch`, không phân biệt dấu |
| `ScrollToTopButton` | Danh sách dài, hiện khi đã cuộn qua hai mục. `showsAtOnce = true` để hiện ngay khi bắt đầu cuộn, cho danh sách có thể rất ngắn |
| `ToeicIconButton` | Phím icon vuông, có chấm hoặc số. `fill` đổi nền sang gradient đậm, icon tự chuyển trắng |
| `FloatingKey` | Phím nổi kéo được, bám cạnh trái hoặc phải. Mỗi trang tối đa một phím, đặt cuối `Box` |
| `AskSheet` | Hỏi lại trước việc khó hoàn tác (xóa, hủy, nộp, thoát), thay cho hộp thoại giữa màn |
| `ToeicSheet` | Khung của mọi tờ trượt từ đáy: viền, tay kéo hoặc Oysteic ngồi trên mép. Nút xác nhận đặt trong `footer` để không bị thanh điều hướng che |
| `ToeicTextField` | Gợi ý đặt trong `hints`: khi bàn phím mở, trang cuộn để thấy cả ô nhập và gợi ý |
| `ToeicCard`, `DashedCard`, `HeroCard` | Thẻ thường, chỗ trống, thẻ nổi bật |
| `ToeicSectionHeader`, `TaskRow`, `StatTile`, `IconTile` | Tiêu đề mục, việc cần làm, ô số liệu |
| `SegmentedTabs`, `ToeicFilterChip`, `ToneLabel` | Chọn tab (`isDone` thêm dấu tích), lọc, nhãn |
| `CourseCard`, `ClassCard` | Khóa học và lớp học, dùng ở mọi trang: nền trắng, không nền xám |
| `ToeicProgressBar`, `SegmentStrip`, `StarRow` | Tiến độ, từng câu của màn, sao |
| `MascotView`, `MascotTip`, `MascotMessage`, `SpeechBubble` | Oysteic |
| `LoadingState`, `ErrorState`, `EmptyState`, `OfflineBanner` | Trạng thái của trang |

Icon lấy từ bộ Lucide. Ảnh cảnh và mascot là WebP trong `res/drawable-nodpi`.

## 7. Trợ năng

- App theo cỡ chữ của máy, không giới hạn. Kiểm tra ở 200% và ở bề rộng 320dp.
- Khung có chữ dùng `heightIn(min = ...)`. Hàng nút dễ tràn dùng `FlowRow`. Trang dài cuộn được.
- Icon chỉ để trang trí đặt `contentDescription = null`. Nút chỉ có icon phải có mô tả.
- Phần tử tự vẽ có `role` và trạng thái. Thông báo vừa hiện dùng `liveRegion`.
- Bản đồ chặng có danh sách tương đương, mở sẵn khi đang bật TalkBack.

## 8. Màn hình lớn

Điện thoại giữ dọc theo [ADR-0002](adr/0002-orientation-policy.md). `currentWindowWidth()` chia ba cỡ: dưới 600dp, 600 đến 840dp, từ 840dp.

- Từ 600dp: `ToeicNavigationRail` thay thanh dưới. Rail mở rộng nằm đè lên nội dung.
- Từ 840dp: trang chủ chia hai cột, bản đồ có danh sách chặng bên phải, nghe chép có bảng cảnh bên trái, bài báo có bảng từ bên phải.
- Điện thoại luôn dọc: không viết bố cục hay preview ngang cho điện thoại, trừ video bài học toàn màn hình.

## 9. Preview

Component dùng `@ThemePreviews`, màn hình dùng `@ScreenPreviews`, bọc trong `PreviewTheme`. Hai annotation này vẽ sẵn bản sáng, tối, 320dp và chữ 200%.
