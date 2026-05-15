# Contributing to Universal IR Remote

Thank you for your interest in contributing!

## Before You Start

- Check existing [issues](https://github.com/ruamdev/universal-ir-remote/issues) to avoid duplicate work
- For new features, open an issue first to discuss the approach
- All contributions must keep the app F-Droid eligible (no proprietary dependencies)

## Development Setup

**Requirements:**
- Java 17+
- Android SDK with API 35 (`ANDROID_HOME` set)
- A device or emulator with IR blaster for manual testing

```bash
git clone https://github.com/ruamdev/universal-ir-remote.git
cd universal-ir-remote
./gradlew assembleDebug
./gradlew test
```

## Code Rules

These are enforced by CI and will block your PR if violated:

1. **No `ConsumerIrManager` in `feature/`** — use `IrTransport` interface only
2. **No keystore or key files** (`.jks`, `.keystore`, `.p12`, `.pem`)
3. **No proprietary dependencies** — no Google Mobile Services, Firebase, HMS
4. **Tag version must match `versionName`** on release tags

## Adding IR Codes for a New Brand

1. Add the brand to `Brand.kt` enum
2. Create `<brand>Codes.kt` in `core/ir/codes/`
3. Return a `List<IrCodeSet>` with at least one set
4. Register it in `IrCodeRepository`
5. Add the brand name to `strings.xml` (PT-BR and EN)

## Pull Request Checklist

- [ ] `./gradlew test` passes
- [ ] `./gradlew lint` passes with no new errors
- [ ] No proprietary dependencies added
- [ ] Strings added in both `values/strings.xml` and `values-en/strings.xml`
- [ ] New IR codes tested on a real device

## License

By contributing, you agree your changes will be licensed under [GPL-3.0](LICENSE).
