# Frost Files

**Frost Files** is a dark-only Android file manager crafted in Kotlin & Jetpack Compose with a **Liquid Jelly Glass** design system and 7 animated color themes (`Amber`, `Mint`, `Lavender`, `Rose`, `Ocean`, `Crimson`, `Graphite`).

## Key Capabilities
- **My Storage (Home):** Real `StatFs` capacity summary, swipeable Internal / mounted SD Card / Cloud cards, quick actions (`Send`, `Receive`, `Docs`, `Clean`), real folder item counts, recent files with thumbnails, interactive 6-month Added vs. Removed bezier chart, editable Free Space & Backup goals, and cleanup ring.
- **Files:** Breadcrumb folder navigation, live folder & whole-storage search, list/grid toggle, sorting, real Coil image & video frame thumbnails, multi-select floating action pill (`Share`, `Rename`, `Copy`, `Move`, `Delete`, `Move to Vault`, `Details`), APK install flow, and `FileProvider` sharing.
- **Cleaner:** Safe cancellable background scanner (`Dispatchers.IO`) covering Cache/temp files, 3-stage SHA-256 Duplicate Photos, Old APKs (compared against installed package versions), and Empty Folders. Never touches `Android/data` or `Android/obb`.
- **Private Vault:** Real AES-256-GCM streaming encryption via Google Tink (`AES256_GCM_HKDF_4KB`) wrapped by Android Keystore, unlocked with `BiometricPrompt` (Biometric + Device Credential), screenshot-blocked via `FLAG_SECURE`, and auto-locked on backgrounding.
- **Storage Analyzer:** Real category donut chart (`Images`, `Videos`, `Audio`, `Docs`, `APKs`, `Other`) and top largest files list computed from `MediaStore` + filesystem scan.
- **Settings:** 7-preset Jelly Theme picker, `Show hidden files`, `Glass blur` (Haze API 31+ backdrop blur with API 24–30 fallback), `Jelly haptics`, weekly `WorkManager` Auto-clean schedule, SAF ZIP folder backup, and safe settings-only reset.

## Building Locally
```bash
chmod +x gradlew
./gradlew assembleDebug
```
The generated APK is located at `app/build/outputs/apk/debug/`.

## Permissions
- **All files access (`MANAGE_EXTERNAL_STORAGE` on Android 11+ / `READ` & `WRITE_EXTERNAL_STORAGE` on Android 8–10):** Required for browsing folders, analyzing storage, cleaning leftover junk, and moving files into the Private Vault.
- **`REQUEST_INSTALL_PACKAGES`:** Allows installing `.apk` files tapped in the file browser.
- **`QUERY_ALL_PACKAGES`:** Allows the Old APKs cleaner to verify whether an installer's app is already installed at the same or newer version.
- **`USE_BIOMETRIC`:** Protects the local AES-256 Private Vault.
- **`POST_NOTIFICATIONS` (Android 13+):** Optional alerts for weekly Auto-clean scan reports.
