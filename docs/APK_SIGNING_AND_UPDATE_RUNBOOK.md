# DHAMMA AUDIO — APK Signing Consistency & Play Store-Style In-Place Upgrade Runbook

## 1. Immutable Upgrade Compatibility Invariants
An existing installed Android APK on a user device can only be updated **without uninstalling** when **all four** conditions match:
1. **`applicationId` matches identically**: `com.aistudio.dhammaaudio.kmpzqx` (`app/build.gradle.kts`).
2. **Signing certificate fingerprint matches identically**: Same keystore & key alias (`4a8900f5bd94ddd74310dbce5e0084fc735a861956008ae659de3c9de9aaab39` from repo `debug.keystore` / `debug.keystore.base64` or CI `stableConfig`).
3. **`versionCode` is strictly monotonic** (`newVersionCode > installedVersionCode`).
4. **Local Room database upgrades cleanly without wiping user data**:
   - `DhammaDatabase` uses explicit `Migration` objects (`MIGRATION_4_5`) instead of `fallbackToDestructiveMigration`.

---

## 2. Current Keystore Audit Findings
- **Original installed APK (`.build-outputs/app-debug.apk`)**:
  - Package: `com.aistudio.dhammaaudio.kmpzqx`, `versionCode = 1`
  - Signed with repo `debug.keystore` (`SHA-256: 4A:89:00:F5:BD:94:DD:D7:43:10:DB:CE:5E:00:84:FC:73:5A:86:19:56:00:8A:E6:59:DE:3C:9D:E9:AA:AB:39`)
- **Current build (`app/build/outputs/apk/release/app-release.apk` & `debug/app-debug.apk`)**:
  - Package: `com.aistudio.dhammaaudio.kmpzqx`, `versionCode = 3` (`> 1`)
  - Uses CI `stableConfig` when `KEYSTORE_PATH`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD` are set, otherwise falls back read-only to repo `debug.keystore` (`4A:89:00:F5:...`) so local builds share the exact certificate as `.build-outputs/app-debug.apk`.
- **Production Release Signing (GitHub Actions)**:
  - Configured via `signingConfigs.create("stableConfig")` in `app/build.gradle.kts` reading:
    - `KEYSTORE_PATH` (decoded from `ANDROID_KEYSTORE_BASE64`)
    - `KEYSTORE_PASSWORD` (`ANDROID_KEYSTORE_PASSWORD`)
    - `KEY_ALIAS` (`ANDROID_KEY_ALIAS`)
    - `KEY_PASSWORD` (`ANDROID_KEY_PASSWORD`)
  - **CRITICAL**: Never rotate or overwrite `ANDROID_KEYSTORE_BASE64` after releasing to users, or Android will reject in-place upgrades with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.

---

## 3. Verifying Your Signing Fingerprint Before Releasing

### Verify Base64 Production Keystore
```bash
echo "$ANDROID_KEYSTORE_BASE64" | base64 --decode > /tmp/release-check.jks
keytool -list -v -keystore /tmp/release-check.jks -alias "$ANDROID_KEY_ALIAS"
rm -f /tmp/release-check.jks
```

### Verify Two APKs Share the Exact Same Signing Certificate
```bash
apksigner verify --print-certs old-release.apk
apksigner verify --print-certs app/build/outputs/apk/release/DHAMMA-AUDIO.apk
```
Both outputs **must** show identical `Signer #1 certificate SHA-256 digest`, and `aapt2 dump badging` must show:
- `package: name='com.aistudio.dhammaaudio.kmpzqx'`
- Newer `versionCode` strictly higher than the older APK
- `testOnly` absent

---

## 4. Safe In-Place Upgrade Checklist
1. Ensure GitHub Repository Settings -> Secrets and variables -> Actions contains all 4 secrets:
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`
2. Trigger `.github/workflows/android-apk.yml` on `main` (or push to `main`).
3. Workflow runs `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest`, builds signed `:app:assembleRelease` with `versionCode = 3 + GITHUB_RUN_NUMBER`, verifies `apksigner` + `aapt2`, and uploads `DHAMMA-AUDIO.apk`.
4. To test locally on a physical device via ADB:
   - Install older signed release APK (`adb install old-release.apk`), create favorites/playlist/download/progress, then run:
     `adb install -r DHAMMA-AUDIO.apk`
   - Expected result: Installs cleanly without `-d`/uninstall and retains all Favorites, Playlists, Downloads, Progress, and Settings.
