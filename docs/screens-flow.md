# Luồng màn hình

Giao diện theo [design-system.md](design-system.md) và [ADR-0006](adr/0006-game-style-and-full-font-scale.md).

## 1. Khởi động

```mermaid
flowchart TD
    A[Cold start] --> C[Loading<br/>đọc SessionState]
    C -->|chưa onboarding| D[Onboarding]
    C -->|đã onboarding, chưa đăng nhập, không phải khách| E[Auth: Sign in]
    C -->|đã đăng nhập hoặc là khách| H[Home shell]
    D -->|Sign up| F[Auth: Sign up]
    D -->|Sign in| E
    D -->|Dùng thử không cần tài khoản| H
    F --> V[Verify email] --> E
    E -->|Quên mật khẩu| R[Password reset] --> E
    E -->|thành công, mở từ một bài học| P[Về lại bài đó]
    E -->|thành công, còn lại| H
```

| Màn hình | Destination | Back stack sau khi rời màn |
|---|---|---|
| Loading | `SplashDestination` | Bị xoá (`popUpTo(inclusive = true)`) |
| Onboarding | `OnboardingDestination` | Bị xoá khi người dùng chọn một hướng đi |
| Auth | `SignInDestination`, `SignUpDestination`, `VerifyEmailDestination`, `ForgotPasswordDestination` | Bị xoá khi đăng nhập thành công |
| Home shell | `MainDestination`, các tab nằm trong `MainGraph` | Gốc của app |

- Cờ "đã xem onboarding" được ghi khi người dùng **chọn** một hướng đi. Nếu thoát giữa chừng thì lần sau mở lại Onboarding.
- Khách có thể mở Auth bất cứ lúc nào từ nút "Đăng nhập" ở đầu trang hoặc từ các card mời đăng ký. Đăng nhập xong thì về lại khóa học, bộ từ, chủ đề ngữ pháp, bài báo hoặc màn nghe chép đang xem dở (`onEnterApp` trong `ToeicSpaceNavHost`). Không có trang nào thì mở Trang chủ.

## 2. Loading

- Hiển thị mascot, logo, slogan và indicator ngọc trai.
- Thời gian hiển thị theo [ADR-0003](adr/0003-splash-and-branded-loading.md): **tối thiểu 3 giây** (`MIN_SPLASH_MILLIS`), và chờ thêm nếu `SessionState` chưa sẵn sàng. Hai việc chạy song song, cái nào xong sau thì quyết định lúc chuyển màn.
- Màn hình tiếp theo được chọn **chỉ từ dữ liệu local**: cờ onboarding, chế độ khách và user đã cache. Splash không gọi mạng, nên mở app khi offline vẫn vào thẳng Home.
- Mất mạng: **không chặn** người dùng. Phiên được kiểm tra với backend ở request cần đăng nhập đầu tiên.

## 3. Onboarding

- Pager gồm 3 slide giới thiệu và 1 trang chọn cách bắt đầu.
- Slide 1–3: mascot, greeting, kicker (nhãn nhỏ viết hoa), tiêu đề, mô tả có đoạn in đậm, 2–3 tag. Mỗi slide có nút "Tiếp theo".
- Trang 4: **Đăng ký tài khoản mới** (primary), **Đã có tài khoản? Đăng nhập** (secondary), **Dùng thử không cần tài khoản** (text button).
- Nút "Bỏ qua" chuyển tới trang 4, và bị ẩn khi đang ở trang 4.
- Trên màn ≥600dp: mascot đặt bên trái, card bên phải.

## 4. Auth

| Màn | Thành phần | API |
|---|---|---|
| Sign in | Email, mật khẩu (nút hiện/ẩn), nút Đăng nhập, link Quên mật khẩu, link Đăng ký | `auth/login` |
| Sign up | Họ tên, email, số điện thoại (tùy chọn), mật khẩu, xác nhận mật khẩu | `auth/register` → `challengeId` |
| Verify email | Ô OTP 6 số, nút Gửi lại có đếm ngược | `auth/verify-email`, `auth/resend-verification` |
| Forgot password | Email → OTP → mật khẩu mới (3 bước trên cùng một màn) | `password-reset/otp`, `/verify`, `/confirm` |

Mã lỗi backend được map sang chuỗi theo [api-integration.md](api-integration.md#10-bảng-mã-lỗi).

Quy tắc chung của các màn Auth, nhằm giảm tải cho backend:

- Mọi field được kiểm tra trên máy trước khi gửi. Form sai không tạo request nào.
- Nút gửi bị khoá khi đang chờ phản hồi, nên bấm nhiều lần cũng chỉ có một request.
- Ô OTP chỉ nhận 6 chữ số và tự gửi khi đủ 6 số. Nút "Gửi lại mã" có đếm ngược theo `cooldownSeconds` (mặc định 60 giây).
- Đăng nhập khi email chưa xác thực: app tự gửi lại OTP rồi mở màn Verify email.
- Xác thực email hoặc đặt lại mật khẩu xong: quay về Sign in với email điền sẵn và thông báo, back stack được xoá.
- "Dùng thử không cần tài khoản" chỉ lưu cờ khách trên máy, không gọi backend.
- Đăng xuất xoá session trên máy ngay (chạy được khi offline), rồi gọi `logout` ở nền nếu có mạng.

## 5. Home shell

### 5.1 Khung chung

| Thành phần | Spec |
|---|---|
| Đầu trang | Mỗi tab có một cảnh vẽ riêng (`MainTabPage`), logo, tiêu đề tab và các phím: công cụ học (nhắc học, bấm giờ), đổi sáng/tối, chuông có số thông báo chưa đọc. Khách thấy nút "Đăng nhập" thay cho chuông. Trang chủ của thành viên có thêm avatar, bấm vào thì sang tab Cá nhân |
| Bottom bar | 5 tab: **Trang chủ · Từ vựng · Luyện tập · Lớp học · Cá nhân** trên cửa sổ dưới 600dp. Luyện tập là phím tròn nổi ở giữa |
| Navigation rail | Cửa sổ từ 600dp (`WindowWidth` trong `core/ui`). Bấm ☰ để mở rộng. Rail mở rộng luôn nằm đè lên nội dung kèm lớp mờ, chạm ra ngoài hoặc Back để thu lại |
| Nút nổi sổ từ | `FloatingKey` màu cam trên cả 5 tab, mở "Sổ từ của tôi". Kéo được, thả ra thì bám cạnh trái hoặc phải, sau 3 giây không chạm thì mờ nhẹ. Trang báo không có nút này mà có icon sổ từ ở góc phải đầu trang |
| Nội dung | `MainDestination` trong root graph chứa `Scaffold`; các tab nằm trong graph lồng `MainGraph`, mỗi tab một destination |
| Tab mặc định | **Trang chủ** cho cả khách và thành viên |
| Đổi tab | Mỗi tab giữ state riêng (`saveState` / `restoreState`). Back quay về Trang chủ rồi mới thoát app |
| Mất mạng | Tên và loại người dùng lấy từ `SessionState` trên máy. Từ vựng, báo ([ADR-0007](adr/0007-offline-content-in-room.md)) và chủ đề ngữ pháp đã mở vẫn đọc được. Có mạng lại thì trang đang báo lỗi tự tải lại |

Dòng Điều khoản và Chính sách ở tab Cá nhân mở trang `/terms` và `/privacy` của web ngay trong app (`openInCustomTab`, địa chỉ ở `WebPages`).

### 5.2 Nội dung từng tab

Khách mở được cả 5 tab. Biến thể khách hay thành viên suy ra từ `SessionState` (qua `Viewer` trong `MainViewModel`).

| Tab | Khách | Thành viên |
|---|---|---|
| Trang chủ | Card mời đăng ký, các trò để học thử, khóa học nổi bật | Chuỗi ngày ôn từ, màn nghe chép đang dở, "Nhiệm vụ hôm nay" (từ đến hạn ôn, khóa học đang học, lớp của tôi), các trò, khóa học nổi bật |
| Từ vựng | Các chặng và bộ từ, không có tiến độ | Thêm thẻ từ đến hạn ôn, ôn bằng cách gõ từ, tiến độ từng chặng |
| Luyện tập | Phòng thi thử và các trò: nghe chép, từ vựng, báo, ngữ pháp, video | Thêm màn nghe chép đang dở |
| Lớp học | Card mời đăng nhập, khóa học nổi bật | Buổi học sắp tới, bài tập được giao, danh sách lớp, khóa học gần đây |
| Cá nhân | Card mời đăng ký, giao diện, thông báo, hỗ trợ | Hồ sơ, khóa học và lớp của tôi, thông tin tài khoản, đổi mật khẩu, đăng ký làm giáo viên, giao diện, thông báo, đăng xuất |

Bản debug có thêm nhóm "Công cụ dành cho dev" ở tab Cá nhân: gửi crash thử, ghi lỗi thử, sao chép FCM token.

### 5.3 Các trang mở từ tab

Các trang dưới đây nằm trong root graph, che cả thanh tab. "Khách" là phần dùng được khi chưa đăng nhập.

| Nhóm | Trang | Khách |
|---|---|---|
| Khóa học (`course`, `lesson`, `enrollment`) | Danh sách có bộ lọc, chi tiết và giáo trình, trình học (video, chữ, tệp), khóa học của tôi | Xem danh sách, chi tiết và bài học thử |
| Thanh toán (`checkout`) | Xem giá, nhập mã giảm giá, tạo đơn, mã QR chuyển khoản, tự cập nhật trạng thái. App không tự quyết định đơn đã trả: backend xác nhận qua webhook | Không, được đưa tới Đăng nhập |
| Phòng thi thử (`exam`) | Đề thi thử có giờ, luyện theo part, làm bài, kết quả, xem lại đáp án, lịch sử. Hết giờ thì tự nộp. Đáp án được gửi lên ngay khi chọn. Lựa chọn chưa gửi được chỉ giữ trong bộ nhớ và gửi lại trước khi nộp | Xem danh sách, đăng nhập để làm bài |
| Nghe chép (`dictation`) | Bản đồ chặng, màn chơi chế độ thường và Nâng cao | Chơi thử, không lưu lên tài khoản |
| Ngữ pháp (`grammar`) | Lộ trình, chủ đề (lý thuyết, từ vựng, bài tập), bài kiểm tra chặng, bình luận, sổ lỗi | Đọc được, đăng nhập để dùng sổ lỗi và bình luận |
| Báo song ngữ (`news`) | Danh sách, trang đọc (nghe, đổi ngôn ngữ, tra từ, kiểu giấy), nghe chép câu | Đọc được |
| Video song ngữ (`video`) | Danh mục, video của tôi (thêm bằng link YouTube), lộ trình nghe, trang xem có phụ đề song ngữ, bài điền từ và viết lại | Xem danh mục, đăng nhập để xem video |
| Từ vựng (`vocabulary`) | Chi tiết bộ từ, flashcard, phiên ôn | Xem bộ từ và flashcard |
| Sổ từ của tôi (`vocabulary`) | Từ đã lưu gom theo nơi lưu (từ vựng, báo...), thư mục, từ hay sai, ghi chú, thêm từ, nhập nhiều từ, điền nhanh bằng AI | Không, trang mời đăng nhập |
| Lớp học (`classes`) | Tổng quan, chi tiết lớp (buổi học, link Google Meet, điểm danh), bài tập, bảng tin cập nhật trực tiếp, tài liệu, kết quả | Không |
| Thông báo (`notification`) | Danh sách, bấm vào thì mở đúng trang. Xem [push-notifications.md](push-notifications.md) | Không |
| Công cụ học (`studytools`) | Lịch nhắc học, bộ đếm giờ. Xem [study-tools.md](study-tools.md) | Chỉ bộ đếm giờ, không chọn bài |

Nơi lưu của từ trong sổ (`WordOriginStore`) chỉ nằm trên máy vì backend chưa có trường này, nên cài lại app hoặc đổi máy là mất nhóm.

**Chưa có trong app:** đăng nhập Google, bài kiểm tra đầu vào, lộ trình học cá nhân, xóa tài khoản, bản tiếng Anh của giao diện.

### 5.4 Thông tin tài khoản

Màn full-screen trong root graph (`feature/profile/navigation`), mở từ dòng "Thông tin tài khoản" ở tab Cá nhân. Chưa có màn Cài đặt riêng: chọn giao diện sáng, tối nằm ngay ở tab Cá nhân.

| Chế độ | Nội dung |
|---|---|
| Xem | Avatar có nút máy ảnh: chọn ảnh, chỉnh trong khung tròn rồi tải lên (xem bên dưới). Nhóm Thông tin cá nhân: Họ và tên, Email, Số điện thoại, Ngày sinh, Giới tính, Giới thiệu bản thân. Nhóm Mục tiêu học: Mục tiêu điểm, Trình độ hiện tại. Trường trống hiện "Chưa cập nhật" |
| Sửa (nút ✏️) | Một form cho mọi trường, gửi một lần vì `PUT /users/me` thay toàn bộ hồ sơ. Email chỉ xem. Ngày sinh chọn bằng lịch (chỉ ngày trong quá khứ). Giới tính, Mục tiêu điểm, Trình độ chọn bằng chip. Kiểm tra giống `UpdateProfileValidator` (họ tên ≤100 ký tự, số di động Việt Nam, giới thiệu ≤300 ký tự). Back hoặc Huỷ đóng form |

Dữ liệu lấy từ `GET /users/me` mỗi lần mở tab Cá nhân hoặc màn này (`ProfileRepositoryImpl`, cache trong bộ nhớ). Trước khi tải xong hoặc khi offline, màn hình hiện họ tên và email lưu trong session. Lưu gửi `PUT /users/me`: thành công thì đóng form và báo "Đã lưu", lỗi thì giữ form để thử lại. Đổi họ tên cũng cập nhật tên trong session (lời chào ở Trang chủ). Avatar đi luồng riêng, độc lập với form, mở từ nút máy ảnh ở tab Cá nhân hoặc ở màn này: chọn ảnh bằng Photo Picker (không cần quyền bộ nhớ) → bảng "Chỉnh ảnh đại diện" (`AvatarCropSheet`) để kéo, xoay, phóng to; "Xác nhận" dùng vị trí vừa chỉnh, "Hủy thay đổi" dùng ảnh ở vị trí mặc định, nút X giữ ảnh cũ và không tải gì → cắt vuông quanh khung tròn, thu về tối đa 512px, nén WebP (`AndroidAvatarImageEncoder`) → `POST /users/me/avatar` với `contentType: image/webp` lấy link upload ký sẵn (15 phút, key cố định `avatars/user-{id}`) → `PUT` ảnh thẳng lên Cloudflare R2 bằng client không gắn token → `PUT /users/me` với `avatarUrl` mới và các trường còn lại. URL công khai ghép giống web: `AVATAR_CDN_URL` (trong `local.properties`, cùng giá trị `VITE_AVATAR_CDN_URL`) + key lấy từ link upload + `?v=<thời gian>` để ảnh cũ không bị cache. Trong lúc tải, avatar ở cả hai nơi hiện vòng xoay; xong thì snackbar "Đã cập nhật ảnh đại diện." hoặc lý do lỗi. Ảnh hiển thị bằng Coil, lỗi hoặc offline thì giữ icon mặc định.

### 5.5 Đổi mật khẩu

Màn full-screen trong root graph (`feature/auth/navigation/ChangePasswordNavigation.kt`), mở từ dòng "Đổi mật khẩu" ở tab Cá nhân, chỉ thành viên thấy. Thứ tự bước giống web vì backend kiểm tra mật khẩu hiện tại trước khi gửi OTP, và chỉ kiểm tra OTP ở request cuối:

| Bước | Nội dung | API |
|---|---|---|
| Mật khẩu | Mật khẩu hiện tại, mật khẩu mới, nhập lại. Kiểm tra trên máy trước (quy tắc đặt lại mật khẩu, mật khẩu mới phải khác mật khẩu hiện tại). Nút "Gửi mã" | `POST change-password/otp` → `cooldownSeconds` |
| OTP | Mã 6 số gửi tới email của tài khoản, tự gửi khi đủ 6 số. "Gửi lại mã" đếm ngược theo `cooldownSeconds`. "Sửa lại mật khẩu" (hoặc Back) quay về bước trước, giữ nội dung đã nhập; nếu mã cũ còn trong thời gian chờ thì không xin mã mới | `PUT change-password` |

Lỗi: `AUTH_INVALID_CREDENTIALS` quay về bước Mật khẩu với "Mật khẩu hiện tại chưa đúng"; `AUTH_PASSWORD_SAME_AS_OLD` báo dưới ô mật khẩu mới; `OTP_INVALID_OR_EXPIRED` xoá ô OTP và báo lỗi; 401 (phiên hết hạn) đưa về Đăng nhập. Thành công: backend thu hồi mọi refresh token, app xoá session trên máy và mở Đăng nhập (xoá back stack) với email điền sẵn và thông báo "Đã đổi mật khẩu". Mật khẩu và OTP chỉ nằm trong bộ nhớ, rời màn là làm lại từ đầu.

## 6. Trạng thái dùng chung

| Trạng thái | Component | Mascot |
|---|---|---|
| Đang tải | `LoadingState` | `oy2_waiting` |
| Lỗi mạng | `ErrorState` | `oy2_offline` |
| Lỗi server | `ErrorState` | `oy2_error` |
| Không có dữ liệu | `EmptyState` | `oy2_empty` |
| Khách mở chức năng cần tài khoản | `SignInRequiredState` (Đăng ký + Đăng nhập) | `oy2_locked` |
| Chức năng chưa có backend | `ComingSoonState` | `oy2_maintenance` |
