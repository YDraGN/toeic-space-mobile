<h1 align="center">TOEICSpace Mobile</h1>

<p align="center">
  Native Android client for <b>TOEICSpace</b>: TOEIC Listening &amp; Reading practice combined with an LMS for language centers.
</p>

<p align="center">
  <a href="https://toeicspace.dpdns.org"><b>Live web app: toeicspace.dpdns.org</b></a>
</p>

<p align="center">
  <a href="https://github.com/YDraGN/toeic-space-mobile/actions/workflows/android-ci.yml"><img alt="Android CI" src="https://github.com/YDraGN/toeic-space-mobile/actions/workflows/android-ci.yml/badge.svg?branch=develop" /></a>
  <img alt="License" src="https://img.shields.io/badge/license-MIT-green" />
  <img alt="Min SDK" src="https://img.shields.io/badge/minSdk-28-3DDC84?logo=android&logoColor=white" />
  <img alt="Target SDK" src="https://img.shields.io/badge/targetSdk-37-3DDC84?logo=android&logoColor=white" />
</p>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img alt="Hilt" src="https://img.shields.io/badge/Hilt-DI-2196F3?style=for-the-badge&logo=android&logoColor=white" />
  <img alt="Coroutines" src="https://img.shields.io/badge/Coroutines%20%26%20Flow-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img alt="Retrofit" src="https://img.shields.io/badge/Retrofit%20%2B%20OkHttp-48B983?style=for-the-badge&logo=square&logoColor=white" />
  <img alt="Gradle" src="https://img.shields.io/badge/Gradle-Kotlin%20DSL-02303A?style=for-the-badge&logo=gradle&logoColor=white" />
</p>

---

## Overview

TOEICSpace Mobile shares the same accounts and backend (an ASP.NET Core microservices system behind an API Gateway) with the [TOEICSpace web app](https://toeicspace.dpdns.org). It is made for learners; teachers and administrators work on the web.

- **Courses:** catalog, course pages, free previews, enrollment, bank-transfer checkout by QR code, and a lesson player.
- **Exam practice:** timed mock tests that submit themselves when time is up, practice by TOEIC part, score reports, and answer review.
- **Vocabulary:** staged word sets, flashcards, spaced review, and a personal word book with folders, bulk import, and AI fill.
- **Dictation:** a listening game on a staged TOEIC map.
- **Grammar:** a roadmap of topics with theory, quizzes, stage tests, comments, and a mistake book.
- **Bilingual news and videos:** word lookup, translations, sentence dictation, and synced subtitles.
- **Classes:** sessions with Google Meet links, attendance, assignments, materials, results, and a live class feed.
- **Study tools:** study reminders and a study timer that run on the device.
- **Notifications:** a notification center and push notifications.
- **Offline:** opened word sets, grammar topics, and news articles stay readable without a network.
- **Guest mode:** try most of the learning content without an account.

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3, Navigation Compose (type-safe routes), Coil |
| Architecture | MVVM + Clean Architecture (UI / Domain / Data), package-by-feature, single Gradle module |
| DI | Hilt |
| Async | Kotlin Coroutines, Flow, `StateFlow` |
| Network | Retrofit, OkHttp, kotlinx.serialization, SignalR (live class feed) |
| Local storage | DataStore (Preferences), Room (offline content) |
| Media | Media3 ExoPlayer |
| Firebase | Cloud Messaging, Crashlytics, Analytics |
| Build | AGP 9, Gradle version catalog, ktlint |
| CI | GitHub Actions: ktlint, Android Lint, unit tests, debug build |

## Getting started

### Prerequisites

- Android Studio (latest stable)
- JDK 17 or newer to launch Gradle (the Gradle daemon itself runs on JDK 25 and is downloaded automatically, see `gradle/gradle-daemon-jvm.properties`)
- Android SDK Platform 37.1
- A device or emulator on Android 9 (API 28) or newer
- `google-services.json` of the team's Firebase project (see below)

### Setup

```bash
git clone git@github.com:YDraGN/toeic-space-mobile.git
cd toeic-space-mobile
cp local.properties.example local.properties
```

**1. Firebase.** Put `google-services.json` in `app/`. The build fails without it. Get it from a team member, or from Firebase Console → Project settings → Your apps. It is git-ignored: never commit it.

**2. `local.properties`.** Point the app at an API Gateway:

| Key | Value |
|---|---|
| `API_BASE_URL` | `http://10.0.2.2:5050/` from an emulator to a backend on the same computer. On a phone, use the computer's LAN IP. For the deployed backend: `https://toeicspace.dpdns.org/`. Must end with `/` |
| `AVATAR_CDN_URL` | Public address of the avatar bucket, the same value as `VITE_AVATAR_CDN_URL` on the web. Without it, uploaded avatars do not show |

The other keys in `local.properties.example` are not read by the build yet.

The deployed backend holds real accounts and orders, so test data-changing features on a local one. See [docs/api-integration.md](docs/api-integration.md).

### Common commands

```bash
./gradlew installDebug          # build and install on a connected device
./gradlew ktlintCheck           # code style
./gradlew lintDebug             # Android Lint
./gradlew testDebugUnitTest     # unit tests
./gradlew assembleDebug         # debug APK in app/build/outputs/apk/debug/
```

Every push to `develop` also uploads a debug APK as the `app-debug` artifact of the [Android CI](https://github.com/YDraGN/toeic-space-mobile/actions/workflows/android-ci.yml) run, kept for 14 days. That build has no backend address, so build locally when you need a working app.

## Project structure

```text
app/src/main/java/com/toeicspace/android/
├── ui/            # root navigation graph and app-wide hosts
├── core/          # shared code: ui (theme, components), network, realtime, database, datastore, di, ...
└── feature/       # one package per feature: auth, home, classes, course, exam, vocabulary, ...
    └── <feature>/
        ├── data/          # API services, DTOs, repository implementations
        ├── domain/        # models, repository interfaces
        └── presentation/  # Route + Screen composables, ViewModel, UiState
```

Details: [docs/architecture.md](docs/architecture.md).

## Documentation

| Document | Content |
|---|---|
| [Architecture](docs/architecture.md) | Layers, single source of truth, navigation, DI |
| [Coding conventions](docs/coding-conventions.md) | Kotlin, Compose, naming, constants, string resources |
| [Design system](docs/design-system.md) | Color, typography, spacing, dimensions, accessibility, orientation |
| [Screens flow](docs/screens-flow.md) | Start-up, tabs, every feature screen, guest mode |
| [API integration](docs/api-integration.md) | Gateway, authentication, endpoints by service, error format |
| [Push notifications](docs/push-notifications.md) | FCM token lifecycle, tap handling, how to test |
| [Study tools](docs/study-tools.md) | Study reminders and timer: alarms, permissions, how to test |
| [UI automation](maestro/README.md) | Maestro flows and how to run them |
| [Decision records](docs/adr/) | Why we made the key technical choices |
| [Contributing](CONTRIBUTING.md) | Branches, commits, pull requests, issues |

## Related repositories

- [toeic-space-be](https://github.com/bnguien/toeic-space-be): backend microservices and API Gateway
- [toeic-space-fe](https://github.com/bnguien/toeic-space-fe): web frontend, deployed at [toeicspace.dpdns.org](https://toeicspace.dpdns.org)

## License

Released under the [MIT License](LICENSE).
