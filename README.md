# Universal IR Remote

Control your TV with your phone's infrared blaster. No internet, no ads, no tracking.

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">](#)

---

## Features

- **D-Pad mode** — classic remote layout with power, volume, channels, navigation, and streaming shortcuts (Netflix, YouTube, Prime Video, Disney+, Globo Play, Max)
- **Touchpad mode** — swipe to navigate, tap to select, hold for continuous scroll
- **7 brands supported** — Sony, Samsung, LG, TCL, Philco, Philips, AOC
- **Multi-set IR codes** — automatic fallback across code sets per brand
- **Bilingual** — Portuguese (Brazil) and English
- **100% offline** — no internet permission, no accounts, no telemetry

## Requirements

- Android 5.0 (API 21) or higher
- Device with infrared blaster (Xiaomi, Poco, Redmi, and others)

## Build Locally

```bash
# Prerequisites: Java 17+, Android SDK API 35, ANDROID_HOME set

git clone https://github.com/ruamdev/universal-ir-remote.git
cd universal-ir-remote

# Debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew test

# Install on connected device
./gradlew installDebug
```

No signing config needed for debug builds. `local.properties` with signing keys is only required for release builds.

## Architecture

| Layer | Technology |
|-------|-----------|
| Language | Kotlin 1.9 |
| Build | Gradle 8.5.2 + Kotlin DSL |
| Min SDK | 21 (Android 5.0) |
| Target SDK | 35 (Android 15) |
| View system | XML + Fragments |
| Architecture | MVVM + StateFlow |
| DI | Manual (no Hilt/Koin — F-Droid compatible) |
| Hardware | `ConsumerIrManager` via `IrTransport` interface |
| Persistence | `SharedPreferences` |
| Tests | JUnit 4 + kotlinx-coroutines-test |

### Key Design Rules

- `feature/` modules never import `ConsumerIrManager` directly — always use `IrTransport`
- Zero proprietary dependencies (no GMS, Firebase, HMS)
- Signing config is optional and conditional — CI never requires a keystore

## Adding a New Brand

See [CONTRIBUTING.md](CONTRIBUTING.md).

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## License

[GPL-3.0](LICENSE) © 2026 ruamdev
