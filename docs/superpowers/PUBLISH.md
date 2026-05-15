# Publication Checklist — Universal IR Remote

Steps to take after Stage 11 is merged. Do these in order.

---

## 1. Create the GitHub repository

1. Go to https://github.com/new
2. Account: `ruamdev` (or your personal account — the package is `io.github.ruamdev.irremote`)
3. Repository name: `universal-ir-remote`
4. Visibility: **Public**
5. Do NOT initialize with README (we already have one)
6. Click "Create repository"

---

## 2. Push all branches and tags

```bash
cd C:/Users/Ruam/Documents/universal-ir-remote

# Add remote
git remote add origin https://github.com/ruamdev/universal-ir-remote.git

# Push the current branch
git push -u origin refactor/stage-9-architecture

# Merge to main (on GitHub) or push directly:
git checkout -b main
git merge refactor/stage-9-architecture
git push -u origin main

# Create and push the v1.0.0 tag
git tag v1.0.0
git push origin v1.0.0
```

CI will run automatically on the tag push and verify all 4 guards.

---

## 3. Add screenshots (required for F-Droid)

Take 2–4 screenshots of the app running on a real device:
- Brand selection screen
- D-Pad remote screen
- Touchpad mode screen
- Settings screen (optional)

Save them to:
```
fastlane/metadata/android/en-US/images/phoneScreenshots/01.png
fastlane/metadata/android/en-US/images/phoneScreenshots/02.png
fastlane/metadata/android/pt-BR/images/phoneScreenshots/01.png
fastlane/metadata/android/pt-BR/images/phoneScreenshots/02.png
```

Commit and push:
```bash
git add fastlane/
git commit -m "docs: add store screenshots"
git push origin main
```

---

## 4. Add an app icon (recommended)

Place a 512×512 PNG at:
```
fastlane/metadata/android/en-US/images/icon.png
```

---

## 5. Submit to F-Droid

F-Droid does NOT use a web form — you submit via a Merge Request to their data repository.

1. Fork https://gitlab.com/fdroid/fdroiddata on GitLab
2. In your fork, create a new file:
   ```
   metadata/io.github.ruamdev.irremote.yml
   ```
   Copy the content from `metadata/io.github.ruamdev.irremote.yml` in this repo.
3. Open a Merge Request to `fdroid/fdroiddata` main branch
4. Title: `New app: Universal IR Remote (io.github.ruamdev.irremote)`
5. F-Droid volunteers review the MR — usually takes 1–4 weeks

**Requirements checklist before submitting:**
- [ ] GitHub repo is public
- [ ] Tag v1.0.0 exists and CI passes
- [ ] `assembleRelease` builds without local.properties (CI verifies this)
- [ ] No proprietary dependencies (CI Guard 3 verifies this)
- [ ] Screenshots are present in fastlane/metadata/
- [ ] GPL-3.0 license file exists

---

## 6. Build a signed release APK (for sideloading / GitHub Releases)

Create `local.properties` with your signing config (never commit this file):
```properties
signing.storeFile=path/to/your/keystore.jks
signing.storePassword=your-store-password
signing.keyAlias=your-key-alias
signing.keyPassword=your-key-password
```

Then build:
```bash
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Upload this APK to the GitHub Release created automatically by the v1.0.0 tag.
