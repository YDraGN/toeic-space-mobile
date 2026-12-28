# Kiến trúc

> Tài liệu mô tả kiến trúc hiện tại của app. Chỗ code còn lệch với quy tắc được ghi ở mục 11.

## 1. Tổng quan

- **Pattern:** MVVM + Clean Architecture theo [Guide to app architecture](https://developer.android.com/topic/architecture) của Google.
- **Tổ chức code:** package-by-feature trong **một Gradle module** `:app`. Lý do và điều kiện tách module ở [ADR-0001](adr/0001-single-gradle-module.md).
- **Luồng dữ liệu một chiều (UDF):** state đi xuống (`StateFlow` → Composable), event đi lên (callback → ViewModel).
- **Single Source of Truth (SSOT):** mỗi loại dữ liệu có đúng một nơi sở hữu (Repository). Mọi màn hình chỉ quan sát nơi đó.

```text
┌──────────── presentation ────────────┐
│  XxxRoute ──▶ XxxScreen (stateless)  │
│     │  collectAsStateWithLifecycle   │
│     ▼                                │
│  XxxViewModel ── StateFlow<UiState>  │
└─────┬────────────────────────────────┘
      │ gọi
┌─────▼──────────── domain ────────────┐   Kotlin thuần, không import android.*
│  UseCase (khi cần) · Model           │
│  Repository interface                │
└─────▲────────────────────────────────┘
      │ implement
┌─────┴──────────── data ──────────────┐
│  RepositoryImpl                      │
│  RemoteDataSource (Retrofit ApiService, DTO, Mapper)
│  LocalDataSource (DataStore, Room)   │
└──────────────────────────────────────┘
```

## 2. Các lớp

| Lớp | Chứa | Được phụ thuộc vào |
|---|---|---|
| `presentation` | `XxxRoute`, `XxxScreen`, `XxxViewModel`, `XxxUiState`, component riêng của feature | `domain`, `core.ui` |
| `domain` | Model, `XxxRepository` (interface), `XxxUseCase` | Không phụ thuộc lớp nào khác |
| `data` | `XxxRepositoryImpl`, `XxxApiService`, `XxxDto`, mapper, local data source | `domain`, `core.network`, `core.datastore` |

Quy tắc:

1. ViewModel **không** biết Retrofit, DataStore hay Room. ViewModel chỉ gọi Repository hoặc UseCase.
2. **UseCase là tùy chọn.** Chỉ tạo UseCase khi logic được dùng lại ở nhiều nơi hoặc đủ phức tạp (tính điểm TOEIC, quyết định màn hình bắt đầu). Không tạo UseCase chỉ để chuyển tiếp lời gọi tới Repository.
3. DTO (`@Serializable`) chỉ nằm trong `data/remote`. UI không bao giờ nhận DTO.
4. Một feature chưa gọi API hay DB thì được bỏ lớp `data` và `domain`.

## 3. Cấu trúc package

```text
com.toeicspace.android/
├── ToeicSpaceApp.kt                  # @HiltAndroidApp, khởi động việc chạy nền của app
├── MainActivity.kt                   # setContent, giao diện sáng/tối, nhận lần bấm thông báo
├── ui/
│   ├── ToeicSpaceNavHost.kt          # ghép graph của các feature
│   ├── OpenTappedNotification.kt     # mở trang từ thông báo đẩy
│   └── StudyToolsHost.kt             # đồng hồ nhỏ và bảng hết giờ trên mọi trang
├── core/
│   ├── analytics/ · crash/           # Firebase Analytics, Crashlytics
│   ├── common/                       # AppResult, AppError, Clock, Dispatcher qualifier
│   ├── data/                         # SessionRepository, ThemeRepository, offlineFirst(...)
│   ├── database/                     # Room: nội dung đã mở để đọc offline (ADR-0007)
│   ├── datastore/                    # UserPreferencesDataSource, SessionTokenStore (mã hoá)
│   ├── di/                           # các module Hilt dùng chung
│   ├── media/                        # ForegroundPlayer: dừng tiếng khi rời app
│   ├── model/                        # SessionState, AuthUser, ThemePreference
│   ├── network/                      # OkHttp, AuthInterceptor, TokenAuthenticator, safeApiCall
│   ├── notifications/                # FCM, kênh thông báo, thẻ thông báo trong app
│   ├── realtime/                     # kết nối SignalR
│   └── ui/                           # theme, components, markdown, WindowWidth, TestTags
└── feature/
    ├── splash/ · onboarding/ · auth/
    ├── main/                         # khung tab: đầu trang, thanh dưới, rail, nút nổi sổ từ
    ├── home/ · practice/             # tab Trang chủ, Luyện tập (ghép từ feature khác)
    ├── vocabulary/                   # tab Từ vựng, flashcard, phiên ôn, sổ từ → Content
    ├── classes/                      # tab Lớp học, bài tập, bảng tin, tài liệu → Classroom
    ├── profile/                      # tab Cá nhân, avatar, đơn làm giáo viên → Identity
    ├── course/ · enrollment/ · lesson/   # khóa học, ghi danh, trình học → Content
    ├── checkout/                     # thanh toán khóa học → Payment
    ├── exam/                         # đề thi, luyện theo part → Assessment
    ├── dictation/ · grammar/ · news/ · video/   # các trò học → Content
    ├── notification/                 # danh sách thông báo → Notification
    └── studytools/                   # lịch nhắc học, bộ đếm giờ, chỉ trên máy (ADR-0008)
```

Feature có gọi API thì chia `data/`, `domain/`, `navigation/`, `presentation/`. `home`, `practice`, `main` và `splash` không có lớp `data`.

## 4. Single Source of Truth cho phiên đăng nhập

Trạng thái phiên quyết định toàn bộ luồng Loading → Onboarding → Auth → Home, nên chỉ có một nguồn duy nhất:

```kotlin
sealed interface SessionState {
    data object Loading : SessionState
    data class Ready(
        val isOnboardingCompleted: Boolean,
        val user: AuthUser?, // null = khách hoặc chưa đăng nhập
        val isGuest: Boolean, // phân biệt khách với người đã đăng xuất
    ) : SessionState
}

data class AuthUser(
    val id: String,
    val fullName: String,
    val email: String,
    val role: UserRole, // User (học viên) | Teacher | Admin, theo Identity service
)

interface SessionRepository {
    val session: Flow<SessionState>
    suspend fun completeOnboarding()
    suspend fun continueAsGuest()
    suspend fun signOut()
}
```

- `SplashViewModel` đọc `session` rồi chọn màn đầu tiên. `MainViewModel` đổi `session` thành `Viewer` (khách hoặc thành viên) cho các tab.
- `SessionState` đọc hoàn toàn từ máy, nên mở app lúc mất mạng vẫn vào đúng màn.
- Khi refresh token thất bại hoặc người dùng đăng xuất, `session` phát giá trị mới và app tự quay về Auth. Màn hình con không tự điều hướng.

## 5. ViewModel & UI state

```kotlin
@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value) }
}
```

- Mỗi màn hình có một `XxxUiState`: dùng `data class` cho form, `sealed interface` cho các trạng thái loại trừ nhau (Loading / Content / Error).
- Composable thu state bằng `collectAsStateWithLifecycle()`, không dùng `collectAsState()`.
- **Event một lần** (điều hướng, snackbar) được ưu tiên mô hình hoá thành state. Điều hướng do người dùng bấm thì Screen gọi thẳng callback (`onNavigateToSignUp`), không cần đi vòng qua ViewModel.
- ViewModel không giữ `String` hiển thị. ViewModel trả về enum, `AppError` hoặc `@StringRes`, composable đọc chuỗi bằng `stringResource`.
- Coroutine chạy trong `viewModelScope`. Dispatcher được inject (`@Dispatcher(IO)`), không hardcode `Dispatchers.IO`.

## 6. Navigation

- Dùng Navigation Compose với **route type-safe** (`@Serializable`). Không dùng route dạng chuỗi.
- Mỗi feature tự khai báo trong `feature/<x>/navigation/XxxNavigation.kt`:

```kotlin
@Serializable data object OnboardingDestination

fun NavController.navigateToOnboarding(navOptions: NavOptions? = null) =
    navigate(OnboardingDestination, navOptions)

fun NavGraphBuilder.onboardingScreen(
    onNavigateToSignUp: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    composable<OnboardingDestination> {
        OnboardingRoute(onNavigateToSignUp, onNavigateToSignIn, onContinueAsGuest)
    }
}
```

- `ui/ToeicSpaceNavHost.kt` chỉ làm việc ghép các hàm `xxxScreen(...)` lại với nhau.
- Đặt tên: `XxxDestination` cho object route, `XxxRoute` cho composable có ViewModel, `XxxScreen` cho composable stateless.

## 7. Dependency Injection (Hilt)

| Module | Provide |
|---|---|
| `NetworkModule` | `Json`, hai `OkHttpClient`, `Retrofit`, `SessionApiService`, `DeviceApiService` |
| `DataStoreModule`, `DatabaseModule` | `DataStore<Preferences>` cho cài đặt và phiên, Room và các DAO |
| `DispatchersModule`, `CoroutineScopesModule` | `@Dispatcher(IO)`, `@Dispatcher(Default)`, `@ApplicationScope` |
| `DataModule`, `FirebaseModule`, `RealtimeModule` | `@Binds` cho phần dùng chung của `core` |
| `XxxDataModule` (theo feature) | `XxxApiService`, `@Binds XxxRepositoryImpl → XxxRepository` |

Các đối tượng dùng chung toàn app (Retrofit, DataStore, Room) có scope `@Singleton`. Dùng `hiltViewModel()` từ artifact `androidx.hilt:hilt-lifecycle-viewmodel-compose`.

## 8. Kết quả & lỗi

```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data object Network : AppError                          // máy không có mạng
    data object ServerUnreachable : AppError                // có mạng nhưng server không trả lời
    data object Unauthorized : AppError                     // 401 sau khi refresh thất bại
    data class Validation(val fields: Map<String, List<String>>) : AppError
    data class Server(val code: String?, val status: Int) : AppError
    data object Unknown : AppError
}
```

- Không đặt tên `Result`, để tránh trùng với `kotlin.Result`.
- Loading **không** nằm trong `AppResult`. Loading là trạng thái của UI.
- Mapper ở lớp `data` chuyển `ProblemDetails` của backend thành `AppError`. Xem [api-integration.md](api-integration.md).

## 9. Khi backend chưa có API

- Phần chưa có backend thì ẩn, không hiện số giả ([ADR-0006](adr/0006-game-style-and-full-font-scale.md)). Danh sách ở [api-integration.md](api-integration.md#8-phần-backend-chưa-có).
- Code chính không chứa repository giả. Bản giả (`FakeXxx`) chỉ nằm trong `src/test`, dữ liệu mẫu cho preview nằm cạnh màn hình.

## 10. Kiểm thử

| Loại | Công cụ | Bắt buộc |
|---|---|---|
| ViewModel, UseCase, Mapper | JUnit4, `kotlinx-coroutines-test`, fake repository | Có |
| Repository | Fake API, MockWebServer | Khuyến khích |
| Room | `androidTest`, cần máy ảo hoặc máy thật, CI không chạy | Khi đổi schema hoặc câu SQL |
| UI | `createComposeRule()`, chỉ cho component quan trọng | Khuyến khích |
| Luồng đầy đủ | [Maestro](../maestro/README.md) trên máy ảo hoặc máy thật | Khuyến khích |

Ưu tiên **fake** (implement interface trong `src/test`) hơn mock. Đặt tên test theo dạng `` `signIn emits error when password is empty`() ``.

## 11. Chỗ code còn lệch

- **Feature import thẳng feature khác.** Theo [ADR-0001](adr/0001-single-gradle-module.md) thì phần dùng chung phải nằm ở `core`. Hiện `grammar` và `profile` dùng `classes.data`, còn nhiều feature dùng component trong `presentation` của `course`, `vocabulary`, `classes`, `notification`. Code mới không thêm trường hợp như vậy; phần cũ chuyển dần lên `core` khi có dịp sửa.
- **System splash.** [ADR-0003](adr/0003-splash-and-branded-loading.md) chọn `core-splashscreen` nhưng app chưa dùng thư viện này.
