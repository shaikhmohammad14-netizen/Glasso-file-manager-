# Frost Files — Android Build Prompt (Google AI Studio)

You are a senior Android engineer and UI craftsperson. Build **Frost Files**, a premium, fully working Android file manager with a **liquid jelly glass** UI and 7 selectable color themes. Output a complete, compilable Android Studio project (Kotlin + Jetpack Compose) that I can push to GitHub and build into an APK with GitHub Actions.

**Visual reference:** the attached Stitch export (`home_my_storage.html`, `files.html`, `file_selected.html`, `delete_dialog.html`, `cleaner.html`, `vault.html`, `settings.html`, `storage_analyzer.html`, `frost_files_design_system.md`). Match layout, spacing, shapes, copy, and hierarchy of those screens exactly. Where this prompt and the HTML differ, the HTML wins for visuals and this prompt wins for behavior.

**Hard rule: no fake data.** Every number, file, chart point, and size must come from the real device. If something has no real source yet, show a clean empty state, never placeholder values.

---

## 1. Project setup

- App name: **Frost Files**. Package: `com.frostfiles.app`.
- Kotlin 2.x, Jetpack Compose (latest stable BOM), Material 3, single Activity, Navigation Compose.
- `minSdk 26`, `targetSdk 35`, `compileSdk 35`, JDK 17, Gradle Kotlin DSL with a version catalog (`libs.versions.toml`).
- Architecture: MVVM. `ViewModel` + `StateFlow`, Kotlin coroutines (`Dispatchers.IO` for all disk work), repository layer. Manual DI is fine (an `AppContainer`), no Hilt required.
- Libraries: Coil 3 (+ video frame decoder) for thumbnails, DataStore Preferences, WorkManager, `androidx.biometric`, Google Tink (streaming AEAD) for the vault, **Haze** (`dev.chrisbanes.haze`) for real backdrop blur, `androidx.compose.ui:ui-text-google-fonts`, Material Icons Extended.
- Edge-to-edge, dark only. Respect system bars, gesture navigation, and `prefers-reduced-motion` (animator duration scale 0 disables jelly animation).
- Include the full Gradle wrapper, `.gitignore`, and a short `README.md`.

## 2. Design system (from the Stitch export)

**Fonts** (Google Fonts provider, with system fallback): **Public Sans** (display/headings), **Manrope** (UI labels, rows, body), **Reddit Mono** (file sizes, capacities, timestamps). Use `tabular-nums` and space-separated units everywhere (`87.4 GB`, `38 MB`, `68%`). Sentence case for headings and buttons.

| Token | Value |
|---|---|
| surface (Amber base) | `#15100D` |
| surface-container-low / container / high | `#201A17` / `#2A221E` / `#352F2C` |
| on-surface / on-surface-variant | `#FFFFFF` / `#CFC4BF` |
| outline / outline-variant | `#988F8A` / `#4D4541` |
| error | `#E0423B` |

**Type scale:** display 28/34 (mobile) 700 · headline 24/30 and 20/26 700 · title 18/24 700 and 15/20 600 · body 15/22 and 13/18 500 · label 14/18 700 and 12/16 600 · mono 12/16 600.

**Shapes:** pills (fully rounded) for nav bar, buttons, search, file rows, badges, toggles; circles for quick actions, avatar, swatches; 24dp for storage cards, folder tiles, chart panels, modals.

**Liquid jelly glass recipe** (build a reusable `JellySurface` composable and use it for every card, button, row, tab, toggle, and input):
1. Backdrop blur ~20dp via Haze (API 31+). On API 26–30 fall back to a more opaque translucent fill. The "Glass blur" setting switches blur on/off.
2. Fill: vertical gradient `white 16%` → `white 4%` → `black 10%` over a tinted translucent base (`rgba(110,92,82,0.36)` in Amber).
3. 1dp border `white 20%`.
4. Top specular highlight: a rounded gloss strip across the top 30% of the shape, `white 18%` → transparent.
5. Inner shadow at the bottom (dark) plus soft outer drop shadow.
6. **Accent jelly** (active tab, primary buttons, size badges): accent gradient with white sheen and a glow `0 8dp 24dp -4dp accent @ 45%`.
7. **Jelly press** (`Modifier.jellyClick`): on press squash with a spring to scale `0.96`, then overshoot on release (stiffness medium, damping ~0.45). Optional haptic tick when "Jelly haptics" is on. Motion: state change 140ms with `cubic-bezier(0.34,1.56,0.64,1)`, surface enter 240ms, exit 160ms.

**Background:** deep tinted base with three soft radial glows (top center, mid-left, bottom-right) taken from the active theme. Animate the color change between themes (~400ms).

## 3. Themes (7)

Persist the choice in DataStore. Tapping the avatar on Home cycles themes; Settings has the swatch picker. All themes keep identical layout and glass physics; only these values change.

| Theme | Accent | Base | Glow (top / left / bottom-right) | Storage-card gradient |
|---|---|---|---|---|
| Amber (default) | `#FF7A1A` | `#15100D` | amber 50% / amber 28% / teal 55% | `#FFD23F → #FF8A1F → #E8321E` |
| Mint | `#2EE6A6` | `#0B1513` | mint 45% / mint 25% / blue 55% | `#B8F5E0 → #2FC9A0 → #0F6B6B` |
| Lavender | `#A78BFA` | `#110E1C` | violet 50% / violet 28% / purple 55% | `#E0D4FF → #8D6DF5 → #3D1F9E` |
| Rose | `#FF4D8D` | `#1A0E12` | pink 50% / pink 25% / magenta 55% | `#FFD1C9 → #FF6B81 → #B5174A` |
| Ocean | `#2CB8FF` | `#0B1220` | blue 50% / blue 25% / navy 60% | `#A9E3FF → #2F9BFF → #1236A8` |
| Crimson | `#FF3B5C` | `#170B0B` | red 45% / red 25% / maroon 60% | `#FFB199 → #EF3B36 → #6E0F1A` |
| Graphite | `#94A3B8` | `#0E0F13` | silver 30% / silver 18% / slate 50% | `#F2F3F7 → #9AA0B3 → #3B4054` |

Mint `#2EE6A6` is also the secondary positive color in every theme (e.g. "Create vault").

## 4. Navigation

Floating pill bottom bar (glass, anchored above the safe area, content has ~96dp bottom padding): **Home, Files, Clean, Vault, Settings**. The active item is an accent jelly pill showing icon + label; inactive items show icon only. Icons: home, folder, auto_fix_high, lock, settings. The pill slides between tabs with a spring. Storage Analyzer is a pushed screen (back arrow), opened from the Home stats strip or a storage card.

## 5. Screens and real behavior

### 5.1 Home — "My Storage"
- Header: title, search button (opens Files with search focused), avatar (cycles theme).
- **Stats strip** (glass): Total / Used / Free with emoji-style icon circles. Real values from `StatFs` on shared storage. Tap opens Storage Analyzer.
- **Swipeable storage cards** (snap pager, 24dp, theme gradient + gloss): *Internal* (real), *SD Card* (shown only when a removable volume is mounted, via `StorageManager.storageVolumes`), *Cloud* (shown as a "Connect Google Drive" state; no fake sizes unless a real Drive integration is added). Each shows Used, "of X GB", and percent. Italic "Frost" wordmark on each card.
- **Quick actions** (4 round jelly buttons): *Send* → multi-select picker then system share sheet. *Receive* → Files opened on Downloads sorted by newest. *Docs* → Files filtered to documents. *Clean* → Cleaner (accent filled).
- **Folders** row (horizontal glass tiles): Downloads, Pictures, Documents, Music, Videos with real item counts.
- **Recent**: newest files (MediaStore + file scan), as pill rows with emoji icon, name, "Today 13:30 · Folder", and an accent size badge.
- **Statistic**: dropdown pill (All files / Images / Videos) and a smooth bezier line chart drawn on Canvas, orange = added, white = removed, Jan–Jun labels, a tooltip bubble with a white dot on the selected month (tap a month or drag). *Added* = size of files created or modified per month. *Removed* = sizes recorded when files are deleted through Frost Files. Persist monthly records in DataStore or Room. With no history yet, show an empty chart state.
- **Goals** (two small glass tiles with progress bars) and a **cleanup ring** tile: Goal 1 = free space vs a target in GB (default 50). Goal 2 = backup coverage of folders the user marked for backup. Both targets editable in a bottom sheet. The ring shows junk as a percent of used space and opens Cleaner.

### 5.2 Files
- Top row: title, a filter/sort button (name, date, size, type, folders first), view toggle.
- Glass search pill with live filtering (name, within the current folder; a toggle for searching the whole storage).
- Breadcrumb pills: `Internal › Frost › Downloads`, each tappable.
- Rows: pill with icon, name, `date · TYPE` or `N items · Folder`, size in mono. Real thumbnails for images and videos; icon for the rest.
- Tap folder opens. Tap file opens with the right app (FileProvider + MIME). APKs trigger the install flow. Long-press enters selection mode.
- Back button walks up the folder stack.

### 5.3 File selected
- Top bar: close (✕), "N selected", "Select all".
- Selected rows get an accent check and outline.
- Floating action pill above the bottom bar with round jelly buttons: **Share, Rename, Copy, Delete** (plus Move and Details in an overflow). Copy/Move use a destination picker with the same breadcrumb UI and a progress sheet for large jobs (foreground-safe coroutines).

### 5.4 Delete dialog
Centered jelly glass modal over a dimmed, blurred screen: delete_forever icon, **"Delete file?"**, "app-release.apk (38 MB) will be permanently deleted from Downloads. This cannot be undone.", buttons **Cancel** (glass) and **Delete** (accent). Multi-select shows the count and total size. Deletes are real and permanent. Update the "Removed" stats.

### 5.5 Cleaner
- Header: "Safe scan" badge, "Ready to reclaim", big **N GB junk**, "4 categories scanned · 0 personal files", a ring showing the cached share.
- Four toggle rows, each with real scan results: **Cache** (temp, `.tmp`, `.log`, `.thumbnails`, and similar leftover files in public storage plus the app's own cache), **Duplicate photos** (group by size, then hash: partial hash first, full hash on match; keep one per group), **Old APKs** (installer files, flag ones whose app is already installed at that version or newer), **Empty folders**. Each shows size and count (`148 copies`, `27 directories`).
- Large **Clean now · X GB** accent pill. Confirm with the delete dialog style, then delete only toggled categories and show a success state with the freed amount.
- Never touch `Android/data`, `Android/obb`, or personal media outside the toggled categories. Scan on `Dispatchers.IO` with a progress indicator and cancel support.

### 5.6 Vault
- Hero glass card: AES-256 badge, lock icon, "Private Vault", "Locked", description text, "14 files · Protected", "Biometric · PIN + Face" chips (counts must be real).
- **Create vault** (mint jelly) and **Unlock** (accent jelly).
- Real encryption: Tink `AES256_GCM_HKDF_4KB` streaming AEAD, keyset wrapped by an Android Keystore master key, stored in app-private storage. Unlock with `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`). When unlocked: list files, add files (move into the vault and encrypt), open or export (decrypt to a temp file), delete, and auto-lock on app background. Block screenshots on vault screens (`FLAG_SECURE`).

### 5.7 Settings
- **Theme** panel: "Amber Jelly Theme · 7 presets" with 7 round jelly swatches (selected one has a white ring).
- Toggles (jelly switch, thumb slides with overshoot): **Show hidden files**, **Glass blur**, **Jelly haptics**, **Auto-clean weekly** (WorkManager periodic job that scans and notifies, or cleans safe categories if the user enabled it).
- Buttons: **Backup** (zip chosen folders to a location picked via SAF) and **Reset** (confirm dialog, resets settings and theme only, never files).

### 5.8 Storage Analyzer
Back arrow header. **87.4 GB · 68% of 128 GB** as a donut chart by category (Images, Videos, Audio, Docs, APKs, Other) with a legend of sizes, then a **Largest files** list (icon, name, `folder · date`, size). All numbers are real, computed by a background scan with MediaStore for speed and a file walk for the rest. Cache the results and refresh in the background.

## 6. Permissions and platform details

- Android 11+: request **All files access** (`MANAGE_EXTERNAL_STORAGE`) with an on-theme explainer screen that deep-links to `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`. Android 8–10: `READ/WRITE_EXTERNAL_STORAGE` runtime permissions plus `requestLegacyExternalStorage`.
- Also declare `REQUEST_INSTALL_PACKAGES`, `POST_NOTIFICATIONS` (13+), `USE_BIOMETRIC`, and `QUERY_ALL_PACKAGES` only if needed for the old-APK check.
- `FileProvider` for opening and sharing. Handle `Intent.ACTION_VIEW` and share-to targets gracefully.
- Handle every error visibly with themed snackbars and empty states (permission denied, read-only SD card, file in use, out of space).
- Accessibility: content descriptions, 48dp touch targets, contrast AA on glass, TalkBack order.

## 7. Package layout

```
com.frostfiles.app
├─ MainActivity.kt, FrostApp.kt
├─ ui/theme      (FrostTheme, Themes, Typography, Shapes)
├─ ui/components (JellySurface, JellyButton, JellyToggle, PillNavBar, GlassSearch, StorageCard, LineChart, DonutChart, BreadcrumbBar, FileRow, JellyDialog)
├─ ui/home | files | cleaner | vault | settings | analyzer
├─ data          (FileRepository, StorageStats, MediaScanner, DuplicateFinder, JunkScanner, VaultManager, Prefs)
└─ work          (AutoCleanWorker)
```

## 8. App icon

Adaptive icon: a glossy glass folder with a small snowflake sparkle, amber-to-orange jelly gradient on a near-black `#15100D` background, with a specular highlight. Also supply a monochrome layer for themed icons.

## 9. GitHub Actions (include this file)

`.github/workflows/build.yml`: on push and manual dispatch, `ubuntu-latest`, `actions/checkout`, `actions/setup-java` (temurin 17), `gradle/actions/setup-gradle`, run `./gradlew assembleDebug`, then upload `app/build/outputs/apk/debug/*.apk` as an artifact named `FrostFiles-debug`. Make sure `gradlew` is executable (`chmod +x gradlew` in the workflow) and the project builds clean with no manual steps.

## 10. Deliverables and quality bar

1. Every file of the project, in full, with no "..." or TODO stubs.
2. The app must compile on the first try. Double-check imports, library versions, and Compose API usage.
3. Smooth 60/120 Hz scrolling: lazy lists with stable keys, thumbnails loaded off the main thread, scans cached.
4. Short README with build steps and the permission notes.
5. Finish with a self-check list confirming each screen in section 5 is implemented and which data comes from which real source.
