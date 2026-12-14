# Frost Files — Android Build Prompt (Google AI Studio)

You are a senior Android engineer and UI craftsperson. Build **Frost Files**, a premium, fully working Android file manager with a **liquid jelly glass** UI and 7 selectable color themes. Output a complete, compilable Android Studio project (Kotlin + Jetpack Compose) that I can push to GitHub and build into an APK with GitHub Actions.

**Visual reference:** the full Stitch export is embedded in the appendices of this file: the design system (Appendix A) and the exact HTML of all 8 screens (Appendix B: home, files, file selected, delete dialog, cleaner, vault, settings, storage analyzer). Match layout, spacing, shapes, copy, and hierarchy of those screens exactly. Where this prompt and the HTML differ, the HTML wins for visuals and this prompt wins for behavior. The HTML uses Tailwind and Material Symbols as a mock-up format only: rebuild everything natively in Jetpack Compose, never in a WebView.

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

---

# Appendix A — Stitch design system

---
name: "Frost Files"
description: "Liquid jelly glass design system for a dark, moody Android file manager with warm ambient glow and 7 selectable accent themes."
---

## Overview

Frost Files is a premium Android file manager (portrait 9:16) that pairs **liquid jelly glass** surfaces with a dark, moody finance-dashboard aesthetic. Every card, button, tab, toggle, and input is a glossy translucent pill or 24px rounded container featuring a crisp top specular highlight, soft inner shadow, frosted backdrop blur, and subtle ambient glow.

The default **Amber** theme anchors on a near-black warm brown ground (`#15100d`) with warm amber-orange glow and `#ff7a1a` accent highlights. Six additional theme variants (**Mint**, **Lavender**, **Rose**, **Ocean**, **Crimson**, **Graphite**) preserve the exact layout, typography, and glass physics while shifting the accent color and ambient background glow.

## Colors

The palette uses `#15100d` as the deep warm-brown canvas ground, paired with translucent neutral glass containers and crisp `#FFFFFF` foreground typography. The default **Amber** accent (`#ff7a1a`) and its deeper `#C25700` companion (`primary-50`) provide high-visibility interactive states, while **Mint** (`#2ee6a6`) supports secondary positive actions like Vault creation.

```yaml
colors:
  surface: "#15100d"
  on-surface: "#FFFFFF"
  surface-container-low: "#201A17"
  surface-container: "#2A221E"
  surface-container-high: "#352F2C"
  on-surface-variant: "#CFC4BF"
  outline: "#988F8A"
  outline-variant: "#4D4541"
  accent: "#ff7a1a"
  on-accent: "#15100d"
  primary: "#C25700"
  on-primary: "#FFFFFF"
  primary-40: "#9C4500"
  primary-50: "#C25700"
  primary-60: "#EB6B01"
  primary-70: "#FF8D47"
  primary-80: "#FFB68E"
  primary-90: "#FFDBCA"
  mint: "#2ee6a6"
  on-mint: "#002114"
  mint-40: "#006C4B"
  mint-80: "#23E1A1"
  amber: "#ff7a1a"
  lavender: "#a78bfa"
  rose: "#ff4d8d"
  ocean: "#2cb8ff"
  crimson: "#ff3b5c"
  graphite: "#94a3b8"
  error: "#E0423B"
  on-error: "#070707"
  error-60: "#FF5449"
```

## Typography

**Public Sans** anchors display and section headings with clean grotesque geometry, **Manrope** handles all UI labels, file rows, and body copy with generous open counters, and **Reddit Mono** renders tabular file sizes, storage capacities, and timestamps.

```yaml
typography:
  display-lg:
    fontFamily: "Public Sans"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Public Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-lg:
    fontFamily: "Public Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.3px
  headline-md:
    fontFamily: "Public Sans"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Manrope"
    fontSize: 18px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Manrope"
    fontSize: 15px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Manrope"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Manrope"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Manrope"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 18px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Manrope"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Manrope"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "Reddit Mono"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Built for Android portrait (`390px` base width, 9:16 aspect) on a fluid single-column grid with `16px` page margins and `12px–16px` card gutters. A floating pill bottom navigation bar (`Home`, `Files`, `Clean`, `Vault`, `Settings`) sits anchored above the bottom safe area with generous bottom padding (`96px`) on scrollable content.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Visual hierarchy relies on **Liquid Jelly Glass** layering rather than opaque cards:
- **Glass Surfaces:** Semi-translucent backgrounds (`rgba(255, 255, 255, 0.06)` to `0.10`) with `backdrop-filter: blur(20px)`, a `1px` top-lit specular border (`rgba(255, 255, 255, 0.18)`), and a soft inner top highlight (`inset 0 1px 1px rgba(255, 255, 255, 0.22)`).
- **Jelly Accent Pills:** Active tabs, primary CTAs, and storage badges use a glossy radial/linear gradient with an inner specular sheen and a diffused accent glow (`0 8px 24px -4px rgba(255, 122, 26, 0.45)`).
- **Ambient Background Glow:** Soft radial glows behind the top header and hero storage cards give depth without harsh edges.

## Shapes

Every interactive surface is fully rounded: pills (`9999px`) for navigation bars, buttons, search inputs, file rows, badges, and toggles; circles (`9999px`) for quick action buttons, avatars, and theme swatches; and `24px` (`xl`) for storage cards, folder tiles, chart containers, and modals.

```yaml
rounded:
  sm: 8px
  DEFAULT: 16px
  md: 16px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel springy and tactile like liquid jelly: quick press compression (`scale(0.97)`) on tap, smooth pill sliding on navigation and toggles, and gentle deceleration for modals and sheets. Respect `prefers-reduced-motion`.

```yaml
motion:
  state-change:
    duration: 140ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone:** Crisp, confident, and helpful—like a smart utility you enjoy opening.
- **Capitalisation:** Sentence case for section headings, toggle labels, and button actions (`Clean now`, `Create vault`, `Delete file?`); title case for proper folder names (`Downloads`, `Pictures`).
- **Numbers & Units:** Always use `tabular-nums` with space-separated units (`87.4 GB`, `38 MB`, `2.3 GB`, `68%`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
- **Toggle** → `@components/toggle.html` — `toggle-standard`, `toggle-label`, `toggle-description`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`

---

# Appendix B — Stitch screens (HTML reference)

## B.1 Home (My Storage) (`home_my_storage.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Home — My Storage · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    [hidden] { display: none !important; }
    :root {
      --accent: #ff7a1a;
      --glow-color: rgba(255, 122, 26, 0.24);
    }
    .ambient-bg {
      background-image:
        radial-gradient(circle at 20% -5%, var(--glow-color), transparent 52%),
        radial-gradient(circle at 85% 28%, rgba(255, 122, 26, 0.12), transparent 45%);
    }
    .jelly-glass {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(22px);
      -webkit-backdrop-filter: blur(22px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.22), 0 12px 32px -8px rgba(0,0,0,0.55);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.12) 0%, rgba(255,255,255,0.05) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
    .jelly-storage-internal {
      background: linear-gradient(135deg, #fbbf24 0%, #ff7a1a 52%, #e11d48 100%);
      border: 1px solid rgba(255,255,255,0.34);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.48), 0 16px 36px -8px rgba(255,122,26,0.45);
    }
    .jelly-storage-sd {
      background: linear-gradient(135deg, #9a3412 0%, #7c2d12 55%, #431407 100%);
      border: 1px solid rgba(255,255,255,0.28);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.34), 0 16px 36px -8px rgba(154,52,18,0.45);
    }
    .jelly-storage-cloud {
      background: linear-gradient(135deg, #fde047 0%, #f97316 60%, #c2410c 100%);
      border: 1px solid rgba(255,255,255,0.30);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.40), 0 16px 36px -8px rgba(249,115,22,0.35);
    }
    .no-scrollbar::-webkit-scrollbar { display: none; }
    .no-scrollbar { -ms-overflow-style: none; scrollbar-width: none; }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-28 gap-section" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top Header -->
    <header class="flex items-center justify-between gap-gutter-md">
      <h1 data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface">My Storage</h1>
      <div class="flex items-center gap-gutter-sm">
        <button data-component-id="button-icon" data-component-type="button" data-component-variant="icon" type="button" aria-label="Search storage" class="jelly-pill w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface transition-transform duration-state-change ease-state-change active:scale-95">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">search</span>
        </button>
        <img src="https://lh3.googleusercontent.com/aida/ALJJyrCMzNuGBjmUKK_Zd7kuH_dAOpCwEs93xBAlJAQQADgrSDQ3AGrF7Qay8Fa5zKwUqqwSV4UrXx8zwQgaZ3ir4W3Vxz77RLSXxi99tA1e9j6tQgwpqeWqFWPZJ9J0R-KDgjZ1n_cOA2XsiHxkxGDOuMon-QuV7UV-UcRW04TSIqSm1FXcrT4aiSgJZ_5OeaSYqcZL2PvtqvKuWjA0Gj1FDyxBnb6-Et_W1CNHXxDEoyaTxc7Z7StY" alt="User profile avatar" class="w-11 h-11 rounded-full object-cover border border-on-surface/25 shadow-lg">
      </div>
    </header>

    <!-- Stats Strip -->
    <section aria-label="Storage summary" class="grid grid-cols-3 gap-gutter-sm">
      <div class="jelly-glass rounded-full px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-accent text-title-md shrink-0" aria-hidden="true">hard_drive</span>
        <div class="min-w-0">
          <span data-design-text-token="label-sm" class="block font-label text-label-sm text-on-surface-variant">Total</span>
          <span data-design-text-token="mono-sm" class="block font-mono text-mono-sm text-on-surface tabular-nums">128 GB</span>
        </div>
      </div>
      <div class="jelly-glass rounded-full px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-accent text-title-md shrink-0" aria-hidden="true">pie_chart</span>
        <div class="min-w-0">
          <span data-design-text-token="label-sm" class="block font-label text-label-sm text-on-surface-variant">Used</span>
          <span data-design-text-token="mono-sm" class="block font-mono text-mono-sm text-on-surface tabular-nums">87.4 GB</span>
        </div>
      </div>
      <div class="jelly-glass rounded-full px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-mint text-title-md shrink-0" aria-hidden="true">check_circle</span>
        <div class="min-w-0">
          <span data-design-text-token="label-sm" class="block font-label text-label-sm text-on-surface-variant">Free</span>
          <span data-design-text-token="mono-sm" class="block font-mono text-mono-sm text-on-surface tabular-nums">40.6 GB</span>
        </div>
      </div>
    </section>

    <!-- Swipeable Glossy Storage Cards -->
    <section aria-label="Storage volumes" class="-mx-page-margin px-page-margin">
      <div class="flex gap-gutter-md overflow-x-auto snap-x snap-mandatory no-scrollbar pb-gutter-xs">
        <!-- Internal -->
        <article data-component-id="card-action" data-component-type="card" data-component-variant="action" class="jelly-storage-internal rounded-xl p-gutter-xl min-w-[292px] snap-center shrink-0 flex flex-col justify-between gap-gutter-lg text-on-accent">
          <header class="flex items-center justify-between">
            <div class="flex items-center gap-gutter-sm">
              <span class="material-symbols-outlined text-headline-md text-on-accent" aria-hidden="true">smartphone</span>
              <h2 data-design-text-token="title-lg" class="font-title text-title-lg text-on-accent">Internal</h2>
            </div>
            <span data-design-text-token="label-md" class="font-label text-label-md bg-surface/65 text-on-surface px-gutter-md py-gutter-xs rounded-full">Frost</span>
          </header>
          <div class="flex items-end justify-between gap-gutter-md">
            <div>
              <span data-design-text-token="label-md" class="block font-label text-label-md text-on-accent/80">Used</span>
              <p data-design-text-token="title-lg" class="font-title text-title-lg text-on-accent tabular-nums">87.4 GB of 128 GB</p>
            </div>
            <span data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-accent tabular-nums">68%</span>
          </div>
        </article>

        <!-- SD Card -->
        <article data-component-id="card-action" data-component-type="card" data-component-variant="action" class="jelly-storage-sd rounded-xl p-gutter-xl min-w-[292px] snap-center shrink-0 flex flex-col justify-between gap-gutter-lg text-on-surface">
          <header class="flex items-center justify-between">
            <div class="flex items-center gap-gutter-sm">
              <span class="material-symbols-outlined text-headline-md text-on-surface" aria-hidden="true">sd_card</span>
              <h2 data-design-text-token="title-lg" class="font-title text-title-lg text-on-surface">SD Card</h2>
            </div>
            <span data-design-text-token="label-md" class="font-label text-label-md bg-surface/65 text-on-surface px-gutter-md py-gutter-xs rounded-full">Frost</span>
          </header>
          <div class="flex items-end justify-between gap-gutter-md">
            <div>
              <span data-design-text-token="label-md" class="block font-label text-label-md text-on-surface-variant">Used</span>
              <p data-design-text-token="title-lg" class="font-title text-title-lg text-on-surface tabular-nums">41 GB of 256 GB</p>
            </div>
            <span data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface tabular-nums">16%</span>
          </div>
        </article>

        <!-- Cloud -->
        <article data-component-id="card-action" data-component-type="card" data-component-variant="action" class="jelly-storage-cloud rounded-xl p-gutter-xl min-w-[292px] snap-center shrink-0 flex flex-col justify-between gap-gutter-lg text-on-accent">
          <header class="flex items-center justify-between">
            <div class="flex items-center gap-gutter-sm">
              <span class="material-symbols-outlined text-headline-md text-on-accent" aria-hidden="true">cloud</span>
              <h2 data-design-text-token="title-lg" class="font-title text-title-lg text-on-accent">Cloud</h2>
            </div>
            <span data-design-text-token="label-md" class="font-label text-label-md bg-surface/65 text-on-surface px-gutter-md py-gutter-xs rounded-full">Frost</span>
          </header>
          <div class="flex items-end justify-between gap-gutter-md">
            <div>
              <span data-design-text-token="label-md" class="block font-label text-label-md text-on-accent/80">Used</span>
              <p data-design-text-token="title-lg" class="font-title text-title-lg text-on-accent tabular-nums">9.2 GB of 15 GB</p>
            </div>
            <span data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-accent tabular-nums">61%</span>
          </div>
        </article>
      </div>
    </section>

    <!-- Four Round Quick Actions -->
    <section aria-label="Quick actions" class="grid grid-cols-4 gap-gutter-md">
      <button type="button" class="flex flex-col items-center gap-gutter-sm group">
        <span class="jelly-pill w-14 h-14 rounded-full inline-flex items-center justify-center text-accent transition-transform duration-state-change ease-state-change group-active:scale-95">
          <span class="material-symbols-outlined text-headline-md" aria-hidden="true">north_east</span>
        </span>
        <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Send</span>
      </button>
      <button type="button" class="flex flex-col items-center gap-gutter-sm group">
        <span class="jelly-pill w-14 h-14 rounded-full inline-flex items-center justify-center text-accent transition-transform duration-state-change ease-state-change group-active:scale-95">
          <span class="material-symbols-outlined text-headline-md" aria-hidden="true">south_west</span>
        </span>
        <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Receive</span>
      </button>
      <button type="button" class="flex flex-col items-center gap-gutter-sm group">
        <span class="jelly-pill w-14 h-14 rounded-full inline-flex items-center justify-center text-accent transition-transform duration-state-change ease-state-change group-active:scale-95">
          <span class="material-symbols-outlined text-headline-md" aria-hidden="true">description</span>
        </span>
        <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Docs</span>
      </button>
      <button type="button" class="flex flex-col items-center gap-gutter-sm group">
        <span class="jelly-accent w-14 h-14 rounded-full inline-flex items-center justify-center text-on-accent transition-transform duration-state-change ease-state-change group-active:scale-95">
          <span class="material-symbols-outlined text-headline-md" aria-hidden="true">auto_fix_high</span>
        </span>
        <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Clean</span>
      </button>
    </section>

    <!-- Folders Horizontal Row -->
    <section aria-label="Folders" class="flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between">
        <h2 data-design-text-token="headline-md" class="font-headline text-headline-md text-on-surface">Folders</h2>
        <a href="#files" data-design-text-token="label-md" class="font-label text-label-md text-accent">See all</a>
      </div>
      <div class="flex gap-gutter-md overflow-x-auto no-scrollbar -mx-page-margin px-page-margin pb-gutter-xs">
        <a href="#downloads" data-component-id="card-interactive" data-component-type="card" data-component-variant="interactive" class="jelly-glass rounded-xl p-gutter-lg min-w-[132px] shrink-0 flex flex-col gap-gutter-sm transition-transform duration-state-change ease-state-change active:scale-95">
          <span class="material-symbols-outlined text-accent text-headline-lg" aria-hidden="true">download</span>
          <div>
            <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Downloads</h3>
            <p data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant tabular-nums">14 items</p>
          </div>
        </a>
        <a href="#pictures" data-component-id="card-interactive" data-component-type="card" data-component-variant="interactive" class="jelly-glass rounded-xl p-gutter-lg min-w-[132px] shrink-0 flex flex-col gap-gutter-sm transition-transform duration-state-change ease-state-change active:scale-95">
          <span class="material-symbols-outlined text-accent text-headline-lg" aria-hidden="true">image</span>
          <div>
            <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Pictures</h3>
            <p data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant tabular-nums">1,204 items</p>
          </div>
        </a>
        <a href="#documents" data-component-id="card-interactive" data-component-type="card" data-component-variant="interactive" class="jelly-glass rounded-xl p-gutter-lg min-w-[132px] shrink-0 flex flex-col gap-gutter-sm transition-transform duration-state-change ease-state-change active:scale-95">
          <span class="material-symbols-outlined text-accent text-headline-lg" aria-hidden="true">article</span>
          <div>
            <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Documents</h3>
            <p data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant tabular-nums">86 items</p>
          </div>
        </a>
        <a href="#music" data-component-id="card-interactive" data-component-type="card" data-component-variant="interactive" class="jelly-glass rounded-xl p-gutter-lg min-w-[132px] shrink-0 flex flex-col gap-gutter-sm transition-transform duration-state-change ease-state-change active:scale-95">
          <span class="material-symbols-outlined text-accent text-headline-lg" aria-hidden="true">music_note</span>
          <div>
            <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Music</h3>
            <p data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant tabular-nums">312 items</p>
          </div>
        </a>
        <a href="#videos" data-component-id="card-interactive" data-component-type="card" data-component-variant="interactive" class="jelly-glass rounded-xl p-gutter-lg min-w-[132px] shrink-0 flex flex-col gap-gutter-sm transition-transform duration-state-change ease-state-change active:scale-95">
          <span class="material-symbols-outlined text-accent text-headline-lg" aria-hidden="true">movie</span>
          <div>
            <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Videos</h3>
            <p data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant tabular-nums">48 items</p>
          </div>
        </a>
      </div>
    </section>

    <!-- Recent Files -->
    <section aria-label="Recent files" class="flex flex-col gap-gutter-md">
      <h2 data-design-text-token="headline-md" class="font-headline text-headline-md text-on-surface">Recent</h2>
      <div class="flex flex-col gap-gutter-sm">
        <div role="button" tabindex="0" data-component-id="card-interactive-2" data-component-type="card" data-component-variant="interactive" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
          <div class="flex items-center gap-gutter-md min-w-0">
            <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
              <span class="material-symbols-outlined" aria-hidden="true">deployed_code</span>
            </div>
            <div class="min-w-0">
              <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">app-release.apk</h3>
              <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Today 13:30 · Downloads</p>
            </div>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-accent text-on-accent px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">38 MB</span>
        </div>

        <div role="button" tabindex="0" data-component-id="card-interactive-2" data-component-type="card" data-component-variant="interactive" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
          <div class="flex items-center gap-gutter-md min-w-0">
            <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
              <span class="material-symbols-outlined" aria-hidden="true">image</span>
            </div>
            <div class="min-w-0">
              <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">poster.png</h3>
              <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Today 09:12 · Downloads</p>
            </div>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-accent text-on-accent px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">2.4 MB</span>
        </div>
      </div>
    </section>

    <!-- Statistic Section -->
    <section aria-label="Storage statistics" class="jelly-glass rounded-xl p-gutter-lg flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between gap-gutter-sm">
        <div>
          <h2 data-design-text-token="headline-md" class="font-headline text-headline-md text-on-surface">Statistic</h2>
          <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Added vs removed · 6 months</p>
        </div>
        <div class="relative">
          <button id="statFilterBtn" type="button" class="jelly-pill rounded-full px-gutter-md py-gutter-xs inline-flex items-center gap-gutter-xs text-on-surface">
            <span id="statFilterLabel" data-design-text-token="label-md" class="font-label text-label-md">All files</span>
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">expand_more</span>
          </button>
        </div>
      </div>

      <!-- Legend -->
      <div class="flex items-center gap-gutter-lg">
        <div class="flex items-center gap-gutter-xs">
          <span class="w-2.5 h-2.5 rounded-full bg-accent"></span>
          <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant">Added</span>
        </div>
        <div class="flex items-center gap-gutter-xs">
          <span class="w-2.5 h-2.5 rounded-full bg-on-surface"></span>
          <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant">Removed</span>
        </div>
      </div>

      <!-- Smooth SVG Line Chart -->
      <div class="relative pt-gutter-sm">
        <svg viewBox="0 0 320 130" class="w-full h-36 overflow-visible" role="img" aria-label="6-month added vs removed storage trend">
          <defs>
            <linearGradient id="addedFill" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="#ff7a1a" stop-opacity="0.32"></stop>
              <stop offset="100%" stop-color="#ff7a1a" stop-opacity="0.0"></stop>
            </linearGradient>
          </defs>
          <!-- Subtle horizontal grid -->
          <line x1="10" y1="25" x2="310" y2="25" stroke="rgba(255,255,255,0.08)" stroke-dasharray="3 3"></line>
          <line x1="10" y1="65" x2="310" y2="65" stroke="rgba(255,255,255,0.08)" stroke-dasharray="3 3"></line>
          <line x1="10" y1="105" x2="310" y2="105" stroke="rgba(255,255,255,0.08)" stroke-dasharray="3 3"></line>

          <!-- Added Area & Curve (Orange) -->
          <path d="M16,90 C54,84 72,54 114,58 C156,62 172,30 212,34 C252,38 274,64 304,46 L304,110 L16,110 Z" fill="url(#addedFill)"></path>
          <path d="M16,90 C54,84 72,54 114,58 C156,62 172,30 212,34 C252,38 274,64 304,46" fill="none" stroke="#ff7a1a" stroke-width="3" stroke-linecap="round"></path>

          <!-- Removed Curve (White) -->
          <path d="M16,100 C54,96 76,82 114,88 C152,94 176,72 212,78 C248,84 276,92 304,84" fill="none" stroke="#ffffff" stroke-width="2.5" stroke-linecap="round" stroke-opacity="0.85"></path>

          <!-- Active Point & Tooltip Bubble at Apr -->
          <circle cx="212" cy="34" r="5" fill="#ff7a1a" stroke="#ffffff" stroke-width="2"></circle>
          <g transform="translate(174, 2)">
            <rect x="0" y="0" width="76" height="24" rx="12" fill="#2A221E" stroke="rgba(255,255,255,0.22)"></rect>
            <text x="38" y="16" text-anchor="middle" fill="#ffffff" font-family="Reddit Mono, monospace" font-size="11" font-weight="600">+14.2 GB</text>
          </g>
        </svg>

        <div class="grid grid-cols-6 text-center mt-gutter-xs">
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Jan</span>
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Feb</span>
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Mar</span>
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-accent">Apr</span>
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">May</span>
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Jun</span>
        </div>
      </div>
    </section>

    <!-- Goals Card + Cleanup Ring -->
    <section aria-label="Goals and cleanup progress" class="grid grid-cols-3 gap-gutter-md items-stretch">
      <article class="col-span-2 jelly-glass rounded-xl p-gutter-lg flex flex-col justify-between gap-gutter-md">
        <div class="flex items-center justify-between">
          <h2 data-design-text-token="title-lg" class="font-title text-title-lg text-on-surface">Goals</h2>
          <span class="material-symbols-outlined text-accent" aria-hidden="true">track_changes</span>
        </div>
        <div class="flex flex-col gap-gutter-md">
          <div>
            <div class="flex items-center justify-between mb-gutter-xs">
              <span data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Free 50GB</span>
              <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface tabular-nums">60%</span>
            </div>
            <div class="h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div class="h-full rounded-full bg-accent w-[60%]"></div>
            </div>
          </div>
          <div>
            <div class="flex items-center justify-between mb-gutter-xs">
              <span data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Backup</span>
              <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-mint tabular-nums">89%</span>
            </div>
            <div class="h-2 rounded-full bg-surface-container-high overflow-hidden">
              <div class="h-full rounded-full bg-mint w-[89%]"></div>
            </div>
          </div>
        </div>
      </article>

      <article class="jelly-glass rounded-xl p-gutter-md flex flex-col items-center justify-center gap-gutter-sm text-center">
        <div class="relative w-20 h-20 flex items-center justify-center">
          <svg viewBox="0 0 80 80" class="w-20 h-20 -rotate-90">
            <circle cx="40" cy="40" r="32" fill="none" stroke="rgba(255,255,255,0.12)" stroke-width="7"></circle>
            <circle cx="40" cy="40" r="32" fill="none" stroke="#ff7a1a" stroke-width="7" stroke-linecap="round" stroke-dasharray="201" stroke-dashoffset="70"></circle>
          </svg>
          <span data-design-text-token="title-md" class="absolute font-mono text-title-md text-on-surface tabular-nums">65%</span>
        </div>
        <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface-variant">Cleanup</span>
      </article>
    </section>

  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">home</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Home</span>
      </a>
      <a href="#files" aria-label="Files" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">folder</span>
      </a>
      <a href="#clean" aria-label="Clean" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      </a>
      <a href="#vault" aria-label="Vault" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">lock</span>
      </a>
      <a href="#settings" aria-label="Settings" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">settings</span>
      </a>
    </div>
  </nav>

  <script>
    const filters = ['All files', 'Images', 'Videos'];
    let idx = 0;
    const btn = document.getElementById('statFilterBtn');
    const lbl = document.getElementById('statFilterLabel');
    if (btn && lbl) {
      btn.addEventListener('click', () => {
        idx = (idx + 1) % filters.length;
        lbl.textContent = filters[idx];
      });
    }
  </script>


</body></html>
````

## B.2 Files (`files.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Files · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    .ambient-bg {
      background-image: radial-gradient(circle at 20% -5%, rgba(255, 122, 26, 0.22), transparent 52%);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-28 gap-gutter-lg" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Header -->
    <header class="flex items-center justify-between gap-gutter-md">
      <h1 data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface">Files</h1>
      <button type="button" aria-label="Sort files" class="jelly-pill w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">tune</span>
      </button>
    </header>

    <!-- Glass Search Pill -->
    <div class="jelly-pill rounded-full px-gutter-lg py-gutter-sm flex items-center gap-gutter-md">
      <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">search</span>
      <input type="search" placeholder="Search files, APKs, folders..." aria-label="Search files, APKs, folders" class="bg-transparent border-none focus:ring-0 p-0 w-full font-body text-body-lg text-on-surface placeholder:text-on-surface-variant">
    </div>

    <!-- Breadcrumb Pills -->
    <nav aria-label="Folder path" class="flex items-center gap-gutter-xs overflow-x-auto">
      <a href="#internal" class="jelly-pill rounded-full px-gutter-md py-gutter-xs inline-flex items-center gap-gutter-xs text-on-surface-variant shrink-0">
        <span class="material-symbols-outlined text-body-md" aria-hidden="true">smartphone</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Internal</span>
      </a>
      <span class="material-symbols-outlined text-outline text-body-md" aria-hidden="true">chevron_right</span>
      <a href="#frost" class="jelly-pill rounded-full px-gutter-md py-gutter-xs text-on-surface-variant shrink-0">
        <span data-design-text-token="label-md" class="font-label text-label-md">Frost</span>
      </a>
      <span class="material-symbols-outlined text-outline text-body-md" aria-hidden="true">chevron_right</span>
      <span class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-xs shrink-0">
        <span data-design-text-token="label-md" class="font-label text-label-md">Downloads</span>
      </span>
    </nav>

    <!-- Folder & File Pill Rows -->
    <section aria-label="Folder contents" class="flex flex-col gap-gutter-sm">
      <!-- Folder row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">folder</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Releases</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant tabular-nums">6 items · Folder</p>
          </div>
        </div>
        <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">chevron_right</span>
      </div>

      <!-- Folder row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">folder</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Design Assets</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant tabular-nums">19 items · Folder</p>
          </div>
        </div>
        <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">chevron_right</span>
      </div>

      <!-- File row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">deployed_code</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">app-release.apk</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Today 13:30 · APK</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-accent text-on-accent px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">38 MB</span>
      </div>

      <!-- File row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">image</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">poster.png</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Today 09:12 · PNG</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">2.4 MB</span>
      </div>

      <!-- File row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">picture_as_pdf</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Q4_Invoice.pdf</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Yesterday · PDF</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">1.8 MB</span>
      </div>

      <!-- File row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">movie</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">product-reel.mp4</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Dec 11 · MP4</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">142 MB</span>
      </div>

      <!-- File row -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">folder_zip</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">brand-kit-v3.zip</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Dec 09 · Archive</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">64.5 MB</span>
      </div>
    </section>

  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-label="Home" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">home</span>
      </a>
      <a href="#files" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">folder</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Files</span>
      </a>
      <a href="#clean" aria-label="Clean" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      </a>
      <a href="#vault" aria-label="Vault" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">lock</span>
      </a>
      <a href="#settings" aria-label="Settings" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">settings</span>
      </a>
    </div>
  </nav>


</body></html>
````

## B.3 File selected (`file_selected.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>File Selected · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    .ambient-bg {
      background-image: radial-gradient(circle at 20% -5%, rgba(255, 122, 26, 0.22), transparent 52%);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-selected-row {
      background: linear-gradient(180deg, rgba(255,122,26,0.26) 0%, rgba(255,122,26,0.12) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,122,26,0.65);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.28), 0 8px 24px -6px rgba(255,122,26,0.35);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-44 gap-gutter-lg" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Header with selection count -->
    <header class="flex items-center justify-between gap-gutter-md">
      <div class="flex items-center gap-gutter-md">
        <button type="button" aria-label="Clear selection" class="jelly-pill w-10 h-10 rounded-full inline-flex items-center justify-center text-on-surface">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
        </button>
        <h1 data-design-text-token="headline-lg" class="font-headline text-headline-lg text-on-surface tabular-nums">1 selected</h1>
      </div>
      <button type="button" class="jelly-pill rounded-full px-gutter-md py-gutter-xs text-accent">
        <span data-design-text-token="label-md" class="font-label text-label-md">Select all</span>
      </button>
    </header>

    <!-- Glass Search Pill -->
    <div class="jelly-pill rounded-full px-gutter-lg py-gutter-sm flex items-center gap-gutter-md">
      <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">search</span>
      <input type="search" placeholder="Search files, APKs, folders..." aria-label="Search files, APKs, folders" class="bg-transparent border-none focus:ring-0 p-0 w-full font-body text-body-lg text-on-surface placeholder:text-on-surface-variant">
    </div>

    <!-- Breadcrumb Pills -->
    <nav aria-label="Folder path" class="flex items-center gap-gutter-xs overflow-x-auto">
      <a href="#internal" class="jelly-pill rounded-full px-gutter-md py-gutter-xs inline-flex items-center gap-gutter-xs text-on-surface-variant shrink-0">
        <span class="material-symbols-outlined text-body-md" aria-hidden="true">smartphone</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Internal</span>
      </a>
      <span class="material-symbols-outlined text-outline text-body-md" aria-hidden="true">chevron_right</span>
      <span class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-xs shrink-0">
        <span data-design-text-token="label-md" class="font-label text-label-md">Downloads</span>
      </span>
    </nav>

    <!-- Folder & File Pill Rows -->
    <section aria-label="Folder contents" class="flex flex-col gap-gutter-sm">
      <!-- Highlighted Selected File Row -->
      <div role="button" tabindex="0" aria-pressed="true" class="jelly-selected-row rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full jelly-accent flex items-center justify-center text-on-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">check</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">app-release.apk</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Today 13:30 · APK</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-accent text-on-accent px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">38 MB</span>
      </div>

      <!-- Unselected rows -->
      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">image</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">poster.png</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Today 09:12 · PNG</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">2.4 MB</span>
      </div>

      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">picture_as_pdf</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Q4_Invoice.pdf</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Yesterday · PDF</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">1.8 MB</span>
      </div>

      <div role="button" tabindex="0" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/15 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">movie</span>
          </div>
          <div class="min-w-0">
            <h2 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">product-reel.mp4</h2>
            <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Dec 11 · MP4</p>
          </div>
        </div>
        <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">142 MB</span>
      </div>
    </section>

  </div>

  <!-- Floating Action Pill Above Bottom Bar -->
  <div role="toolbar" aria-label="File actions" class="fixed bottom-24 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full px-gutter-lg py-gutter-sm grid grid-cols-4 gap-gutter-sm">
      <button type="button" class="flex flex-col items-center gap-gutter-xs text-on-surface">
        <span class="w-10 h-10 rounded-full bg-surface-container-high/80 inline-flex items-center justify-center">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">share</span>
        </span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm">Share</span>
      </button>
      <button type="button" class="flex flex-col items-center gap-gutter-xs text-on-surface">
        <span class="w-10 h-10 rounded-full bg-surface-container-high/80 inline-flex items-center justify-center">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">edit</span>
        </span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm">Rename</span>
      </button>
      <button type="button" class="flex flex-col items-center gap-gutter-xs text-on-surface">
        <span class="w-10 h-10 rounded-full bg-surface-container-high/80 inline-flex items-center justify-center">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">content_copy</span>
        </span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm">Copy</span>
      </button>
      <button type="button" class="flex flex-col items-center gap-gutter-xs text-primary-80">
        <span class="w-10 h-10 rounded-full jelly-accent text-on-accent inline-flex items-center justify-center">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">delete</span>
        </span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-primary-80">Delete</span>
      </button>
    </div>
  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-label="Home" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">home</span>
      </a>
      <a href="#files" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">folder</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Files</span>
      </a>
      <a href="#clean" aria-label="Clean" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      </a>
      <a href="#vault" aria-label="Vault" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">lock</span>
      </a>
      <a href="#settings" aria-label="Settings" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">settings</span>
      </a>
    </div>
  </nav>


</body></html>
````

## B.4 Delete dialog (`delete_dialog.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Delete Dialog · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    .ambient-bg {
      background-image: radial-gradient(circle at 50% 45%, rgba(255, 122, 26, 0.20), transparent 55%);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-modal {
      background: linear-gradient(180deg, rgba(46,36,31,0.92) 0%, rgba(24,18,15,0.95) 100%);
      backdrop-filter: blur(28px);
      -webkit-backdrop-filter: blur(28px);
      border: 1px solid rgba(255,255,255,0.22);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.28), 0 28px 56px -12px rgba(0,0,0,0.8);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg relative" data-stitch-vh="min-h-[884px]===min-h-screen">
  <!-- Dimmed Underlying Files View -->
  <div aria-hidden="true" class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-28 gap-gutter-lg opacity-35 blur-sm pointer-events-none select-none" data-stitch-vh="min-h-[884px]===min-h-screen">
    <header class="flex items-center justify-between">
      <span class="font-headline text-headline-lg text-on-surface">1 selected</span>
    </header>
    <div class="jelly-pill rounded-full px-gutter-lg py-gutter-sm flex items-center gap-gutter-md">
      <span class="material-symbols-outlined text-on-surface-variant">search</span>
      <span class="font-body text-body-lg text-on-surface-variant">Search files...</span>
    </div>
    <div class="flex flex-col gap-gutter-sm">
      <div class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between">
        <span class="font-title text-title-md text-on-surface">app-release.apk</span>
        <span class="font-mono text-mono-sm text-on-surface">38 MB</span>
      </div>
      <div class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between">
        <span class="font-title text-title-md text-on-surface">poster.png</span>
        <span class="font-mono text-mono-sm text-on-surface">2.4 MB</span>
      </div>
      <div class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between">
        <span class="font-title text-title-md text-on-surface">Q4_Invoice.pdf</span>
        <span class="font-mono text-mono-sm text-on-surface">1.8 MB</span>
      </div>
    </div>
  </div>

  <!-- Centered Jelly Glass Modal -->
  <div class="fixed inset-0 z-50 flex items-center justify-center p-gutter-lg bg-surface/60 backdrop-blur-md">
    <dialog open role="alertdialog" data-component-id="modal-alert" data-component-type="modal" data-component-variant="alert" aria-labelledby="modal-alert-01-title" aria-describedby="modal-alert-01-body" class="static jelly-modal rounded-xl p-gutter-xl w-full max-w-xs text-on-surface m-0 flex flex-col gap-gutter-lg">
      <header class="flex flex-col items-center text-center gap-gutter-md">
        <div class="w-14 h-14 rounded-full bg-accent/20 border border-accent/40 flex items-center justify-center text-accent">
          <span class="material-symbols-outlined text-headline-lg" aria-hidden="true">delete_forever</span>
        </div>
        <h1 id="modal-alert-01-title" data-design-text-token="headline-md" class="font-headline text-headline-md text-on-surface">Delete file?</h1>
      </header>

      <div id="modal-alert-01-body" class="text-center">
        <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant text-pretty">
          <span class="text-on-surface font-title">app-release.apk</span> (38 MB) will be permanently deleted from Downloads. This cannot be undone.
        </p>
      </div>

      <footer class="grid grid-cols-2 gap-gutter-md">
        <button type="button" class="jelly-pill text-on-surface rounded-full py-gutter-md px-gutter-lg font-label text-label-lg transition-transform duration-state-change ease-state-change active:scale-95">
          <span data-design-text-token="label-lg">Cancel</span>
        </button>
        <button type="button" class="jelly-accent text-on-accent rounded-full py-gutter-md px-gutter-lg font-label text-label-lg transition-transform duration-state-change ease-state-change active:scale-95">
          <span data-design-text-token="label-lg">Delete</span>
        </button>
      </footer>
    </dialog>
  </div>


</body></html>
````

## B.5 Cleaner (`cleaner.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Cleaner · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    .ambient-bg {
      background-image: radial-gradient(circle at 50% -5%, rgba(255, 122, 26, 0.25), transparent 55%);
    }
    .jelly-glass {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(22px);
      -webkit-backdrop-filter: blur(22px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.22), 0 12px 32px -8px rgba(0,0,0,0.55);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
    .jelly-switch-off {
      background: rgba(255,255,255,0.12);
      border: 1px solid rgba(255,255,255,0.18);
      box-shadow: inset 0 2px 4px rgba(0,0,0,0.4);
    }
    .jelly-switch-on {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 100%);
      border: 1px solid rgba(255,255,255,0.35);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.4), 0 4px 14px rgba(255,122,26,0.45);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-28 gap-section" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Header -->
    <header class="flex items-center justify-between gap-gutter-md">
      <h1 data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface">Cleaner</h1>
      <span class="jelly-pill rounded-full px-gutter-md py-gutter-xs inline-flex items-center gap-gutter-xs text-mint">
        <span class="material-symbols-outlined text-body-md" aria-hidden="true">verified_user</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Safe scan</span>
      </span>
    </header>

    <!-- Big 2.3 GB Junk Hero Card -->
    <article data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated" class="jelly-glass rounded-xl p-gutter-xl flex items-center justify-between gap-gutter-lg">
      <div class="flex flex-col gap-gutter-xs">
        <span data-design-text-token="label-md" class="font-label text-label-md text-primary-80">Ready to reclaim</span>
        <div class="flex items-baseline gap-gutter-sm">
          <span data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface tabular-nums">2.3 GB</span>
          <span data-design-text-token="title-lg" class="font-title text-title-lg text-on-surface-variant">junk</span>
        </div>
        <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant text-balance">4 categories scanned · 0 personal files</p>
      </div>
      <div class="relative w-20 h-20 flex items-center justify-center shrink-0">
        <svg viewBox="0 0 80 80" class="w-20 h-20 -rotate-90">
          <circle cx="40" cy="40" r="32" fill="none" stroke="rgba(255,255,255,0.12)" stroke-width="7"></circle>
          <circle cx="40" cy="40" r="32" fill="none" stroke="#ff7a1a" stroke-width="7" stroke-linecap="round" stroke-dasharray="201" stroke-dashoffset="70"></circle>
        </svg>
        <span data-design-text-token="mono-sm" class="absolute font-mono text-mono-sm text-on-surface tabular-nums">65%</span>
      </div>
    </article>

    <!-- Toggle Rows -->
    <section aria-label="Junk categories" class="flex flex-col gap-gutter-sm">
      <label data-component-id="toggle-description" data-component-type="toggle" data-component-variant="with-description" class="jelly-glass rounded-xl px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">cached</span>
          </div>
          <div>
            <span data-design-text-token="title-md" class="block font-title text-title-md text-on-surface">Cache</span>
            <span data-design-text-token="body-md" class="block font-body text-body-md text-on-surface-variant tabular-nums">1.24 GB · App temp data</span>
          </div>
        </div>
        <button type="button" role="switch" aria-checked="true" aria-label="Toggle Cache" class="jelly-toggle jelly-switch-on relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-5 transition-transform duration-state-change"></span>
        </button>
      </label>

      <label data-component-id="toggle-description" data-component-type="toggle" data-component-variant="with-description" class="jelly-glass rounded-xl px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">photo_library</span>
          </div>
          <div>
            <span data-design-text-token="title-md" class="block font-title text-title-md text-on-surface">Duplicate photos</span>
            <span data-design-text-token="body-md" class="block font-body text-body-md text-on-surface-variant tabular-nums">640 MB · 148 copies</span>
          </div>
        </div>
        <button type="button" role="switch" aria-checked="true" aria-label="Toggle Duplicate photos" class="jelly-toggle jelly-switch-on relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-5 transition-transform duration-state-change"></span>
        </button>
      </label>

      <label data-component-id="toggle-description" data-component-type="toggle" data-component-variant="with-description" class="jelly-glass rounded-xl px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">deployed_code</span>
          </div>
          <div>
            <span data-design-text-token="title-md" class="block font-title text-title-md text-on-surface">Old APKs</span>
            <span data-design-text-token="body-md" class="block font-body text-body-md text-on-surface-variant tabular-nums">380 MB · 9 installers</span>
          </div>
        </div>
        <button type="button" role="switch" aria-checked="true" aria-label="Toggle Old APKs" class="jelly-toggle jelly-switch-on relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-5 transition-transform duration-state-change"></span>
        </button>
      </label>

      <label data-component-id="toggle-description" data-component-type="toggle" data-component-variant="with-description" class="jelly-glass rounded-xl px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md min-w-0">
          <div class="w-10 h-10 rounded-full bg-surface-container-high flex items-center justify-center text-on-surface-variant shrink-0">
            <span class="material-symbols-outlined" aria-hidden="true">folder_off</span>
          </div>
          <div>
            <span data-design-text-token="title-md" class="block font-title text-title-md text-on-surface">Empty folders</span>
            <span data-design-text-token="body-md" class="block font-body text-body-md text-on-surface-variant tabular-nums">40 MB · 27 directories</span>
          </div>
        </div>
        <button type="button" role="switch" aria-checked="false" aria-label="Toggle Empty folders" class="jelly-toggle jelly-switch-off relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-0 transition-transform duration-state-change"></span>
        </button>
      </label>
    </section>

    <!-- Large Orange Clean Now Pill -->
    <button data-component-id="button-primary" data-component-type="button" data-component-variant="primary" type="button" class="jelly-accent text-on-accent rounded-full py-gutter-lg px-gutter-xl w-full inline-flex items-center justify-center gap-gutter-sm font-label text-label-lg transition-transform duration-state-change ease-state-change active:scale-95">
      <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      <span data-design-text-token="label-lg">Clean now · 2.3 GB</span>
    </button>

  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-label="Home" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">home</span>
      </a>
      <a href="#files" aria-label="Files" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">folder</span>
      </a>
      <a href="#clean" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">auto_fix_high</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Clean</span>
      </a>
      <a href="#vault" aria-label="Vault" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">lock</span>
      </a>
      <a href="#settings" aria-label="Settings" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">settings</span>
      </a>
    </div>
  </nav>

  <script>
    document.querySelectorAll('.jelly-toggle').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.preventDefault();
        const isOn = btn.getAttribute('aria-checked') === 'true';
        btn.setAttribute('aria-checked', String(!isOn));
        btn.classList.toggle('jelly-switch-on', !isOn);
        btn.classList.toggle('jelly-switch-off', isOn);
        const thumb = btn.querySelector('span');
        if (thumb) {
          thumb.classList.toggle('translate-x-5', !isOn);
          thumb.classList.toggle('translate-x-0', isOn);
        }
      });
    });
  </script>


</body></html>
````

## B.6 Vault (`vault.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Vault · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    .ambient-bg {
      background-image:
        radial-gradient(circle at 50% 18%, rgba(255, 122, 26, 0.22), transparent 52%),
        radial-gradient(circle at 80% 70%, rgba(46, 230, 166, 0.12), transparent 45%);
    }
    .jelly-glass {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(24px);
      -webkit-backdrop-filter: blur(24px);
      border: 1px solid rgba(255,255,255,0.18);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.24), 0 16px 40px -10px rgba(0,0,0,0.6);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
    .jelly-mint {
      background: linear-gradient(180deg, #52febc 0%, #2ee6a6 55%, #00b87a 100%);
      border: 1px solid rgba(255,255,255,0.38);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(46,230,166,0.4);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col justify-between px-page-margin pt-gutter-lg pb-28 gap-section" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Header -->
    <header class="flex items-center justify-between gap-gutter-md">
      <h1 data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface">Vault</h1>
      <span class="jelly-pill rounded-full px-gutter-md py-gutter-xs inline-flex items-center gap-gutter-xs text-mint">
        <span class="material-symbols-outlined text-body-md" aria-hidden="true">enhanced_encryption</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">AES-256</span>
      </span>
    </header>

    <!-- Locked Private Vault Card -->
    <main class="flex flex-col gap-gutter-lg my-auto">
      <article data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated" class="jelly-glass rounded-xl p-gutter-xl flex flex-col items-center text-center gap-gutter-lg">
        <div class="w-20 h-20 rounded-full bg-accent/20 border border-accent/40 flex items-center justify-center text-accent shadow-lg">
          <span class="material-symbols-outlined text-display-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">lock</span>
        </div>

        <div class="flex flex-col gap-gutter-xs">
          <h2 data-design-text-token="headline-lg" class="font-headline text-headline-lg text-on-surface">Private Vault Locked</h2>
          <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant text-pretty max-w-xs">
            Sensitive documents, IDs, and private media stay encrypted inside your local Frost container.
          </p>
        </div>

        <div class="grid grid-cols-2 gap-gutter-sm w-full">
          <div class="jelly-pill rounded-xl p-gutter-md flex flex-col items-center gap-gutter-xs">
            <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface tabular-nums">14 files</span>
            <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Protected</span>
          </div>
          <div class="jelly-pill rounded-xl p-gutter-md flex flex-col items-center gap-gutter-xs">
            <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-mint tabular-nums">Biometric</span>
            <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">PIN + Face</span>
          </div>
        </div>

        <!-- Action Buttons: Create vault (Mint) + Unlock (Orange) -->
        <div class="grid grid-cols-2 gap-gutter-md w-full pt-gutter-xs">
          <button data-component-id="button-mint" data-component-type="button" data-component-variant="secondary" type="button" class="jelly-mint text-on-mint rounded-full py-gutter-md px-gutter-md font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-transform duration-state-change ease-state-change active:scale-95">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">add_moderator</span>
            <span data-design-text-token="label-lg">Create vault</span>
          </button>

          <button data-component-id="button-primary" data-component-type="button" data-component-variant="primary" type="button" class="jelly-accent text-on-accent rounded-full py-gutter-md px-gutter-md font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-transform duration-state-change ease-state-change active:scale-95">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">fingerprint</span>
            <span data-design-text-token="label-lg">Unlock</span>
          </button>
        </div>
      </article>
    </main>

    <div aria-hidden="true"></div>
  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-label="Home" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">home</span>
      </a>
      <a href="#files" aria-label="Files" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">folder</span>
      </a>
      <a href="#clean" aria-label="Clean" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      </a>
      <a href="#vault" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">lock</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Vault</span>
      </a>
      <a href="#settings" aria-label="Settings" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">settings</span>
      </a>
    </div>
  </nav>


</body></html>
````

## B.7 Settings (`settings.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Settings · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    :root {
      --theme-accent: #ff7a1a;
      --theme-glow: rgba(255, 122, 26, 0.24);
    }
    .ambient-bg {
      background-image: radial-gradient(circle at 25% -5%, var(--theme-glow), transparent 55%);
    }
    .jelly-glass {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(22px);
      -webkit-backdrop-filter: blur(22px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.22), 0 12px 32px -8px rgba(0,0,0,0.55);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-accent {
      background: linear-gradient(180deg, color-mix(in srgb, var(--theme-accent) 82%, white) 0%, var(--theme-accent) 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px var(--theme-glow);
    }
    .jelly-swatch {
      border: 1px solid rgba(255,255,255,0.35);
      box-shadow: inset 0 2px 2px rgba(255,255,255,0.45), 0 6px 14px -4px rgba(0,0,0,0.5);
    }
    .jelly-switch-off {
      background: rgba(255,255,255,0.12);
      border: 1px solid rgba(255,255,255,0.18);
      box-shadow: inset 0 2px 4px rgba(0,0,0,0.4);
    }
    .jelly-switch-on {
      background: var(--theme-accent);
      border: 1px solid rgba(255,255,255,0.35);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.4), 0 4px 14px var(--theme-glow);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-28 gap-section" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Header -->
    <header class="flex items-center justify-between gap-gutter-md">
      <h1 data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface">Settings</h1>
      <span id="activeThemeBadge" data-design-text-token="label-md" class="jelly-pill rounded-full px-gutter-md py-gutter-xs font-label text-label-md text-on-surface">Amber</span>
    </header>

    <!-- 7-Swatch Jelly Theme Picker -->
    <section aria-label="Theme picker" class="jelly-glass rounded-xl p-gutter-lg flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between">
        <h2 data-design-text-token="title-lg" class="font-title text-title-lg text-on-surface">Jelly Theme</h2>
        <span data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">7 presets</span>
      </div>
      <div class="grid grid-cols-7 gap-gutter-sm">
        <button type="button" data-theme-name="Amber" data-accent="#ff7a1a" data-glow="rgba(255,122,26,0.28)" aria-label="Amber theme" aria-pressed="true" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-amber ring-2 ring-on-surface ring-offset-2 ring-offset-surface mx-auto transition-transform duration-state-change active:scale-90"></button>
        <button type="button" data-theme-name="Mint" data-accent="#2ee6a6" data-glow="rgba(46,230,166,0.25)" aria-label="Mint theme" aria-pressed="false" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-mint mx-auto transition-transform duration-state-change active:scale-90"></button>
        <button type="button" data-theme-name="Lavender" data-accent="#a78bfa" data-glow="rgba(167,139,250,0.26)" aria-label="Lavender theme" aria-pressed="false" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-lavender mx-auto transition-transform duration-state-change active:scale-90"></button>
        <button type="button" data-theme-name="Rose" data-accent="#ff4d8d" data-glow="rgba(255,77,141,0.26)" aria-label="Rose theme" aria-pressed="false" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-rose mx-auto transition-transform duration-state-change active:scale-90"></button>
        <button type="button" data-theme-name="Ocean" data-accent="#2cb8ff" data-glow="rgba(44,184,255,0.26)" aria-label="Ocean theme" aria-pressed="false" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-ocean mx-auto transition-transform duration-state-change active:scale-90"></button>
        <button type="button" data-theme-name="Crimson" data-accent="#ff3b5c" data-glow="rgba(255,59,92,0.26)" aria-label="Crimson theme" aria-pressed="false" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-crimson mx-auto transition-transform duration-state-change active:scale-90"></button>
        <button type="button" data-theme-name="Graphite" data-accent="#94a3b8" data-glow="rgba(148,163,184,0.22)" aria-label="Graphite theme" aria-pressed="false" class="theme-swatch jelly-swatch w-10 h-10 rounded-full bg-graphite mx-auto transition-transform duration-state-change active:scale-90"></button>
      </div>
      <div class="grid grid-cols-7 text-center">
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Amber</span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Mint</span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Laven</span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Rose</span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Ocean</span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Crims</span>
        <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">Graph</span>
      </div>
    </section>

    <!-- Jelly Toggles -->
    <section aria-label="Preferences" class="flex flex-col gap-gutter-sm">
      <label data-component-id="toggle-label" data-component-type="toggle" data-component-variant="with-label" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md">
          <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">visibility</span>
          <span data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Show hidden files</span>
        </div>
        <button type="button" role="switch" aria-checked="false" aria-label="Show hidden files" class="jelly-toggle jelly-switch-off relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-0 transition-transform duration-state-change"></span>
        </button>
      </label>

      <label data-component-id="toggle-label" data-component-type="toggle" data-component-variant="with-label" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md">
          <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">blur_on</span>
          <span data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Glass blur</span>
        </div>
        <button type="button" role="switch" aria-checked="true" aria-label="Glass blur" class="jelly-toggle jelly-switch-on relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-5 transition-transform duration-state-change"></span>
        </button>
      </label>

      <label data-component-id="toggle-label" data-component-type="toggle" data-component-variant="with-label" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md">
          <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">vibration</span>
          <span data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Jelly haptics</span>
        </div>
        <button type="button" role="switch" aria-checked="true" aria-label="Jelly haptics" class="jelly-toggle jelly-switch-on relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-5 transition-transform duration-state-change"></span>
        </button>
      </label>

      <label data-component-id="toggle-label" data-component-type="toggle" data-component-variant="with-label" class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md cursor-pointer">
        <div class="flex items-center gap-gutter-md">
          <span class="material-symbols-outlined text-on-surface-variant" aria-hidden="true">schedule</span>
          <span data-design-text-token="title-md" class="font-title text-title-md text-on-surface">Auto-clean weekly</span>
        </div>
        <button type="button" role="switch" aria-checked="false" aria-label="Auto-clean weekly" class="jelly-toggle jelly-switch-off relative inline-flex h-7 w-12 items-center rounded-full p-1 shrink-0">
          <span class="h-5 w-5 rounded-full bg-on-surface shadow-md translate-x-0 transition-transform duration-state-change"></span>
        </button>
      </label>
    </section>

    <!-- Backup & Reset Buttons -->
    <section aria-label="Data actions" class="grid grid-cols-2 gap-gutter-md">
      <button type="button" class="jelly-accent text-on-accent rounded-full py-gutter-md px-gutter-lg font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-transform duration-state-change active:scale-95">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">cloud_upload</span>
        <span data-design-text-token="label-lg">Backup</span>
      </button>
      <button type="button" class="jelly-pill text-on-surface rounded-full py-gutter-md px-gutter-lg font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-transform duration-state-change active:scale-95">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">restart_alt</span>
        <span data-design-text-token="label-lg">Reset</span>
      </button>
    </section>

  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-label="Home" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">home</span>
      </a>
      <a href="#files" aria-label="Files" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">folder</span>
      </a>
      <a href="#clean" aria-label="Clean" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      </a>
      <a href="#vault" aria-label="Vault" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">lock</span>
      </a>
      <a href="#settings" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">settings</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Settings</span>
      </a>
    </div>
  </nav>

  <script>
    const root = document.documentElement;
    const badge = document.getElementById('activeThemeBadge');
    const swatches = document.querySelectorAll('.theme-swatch');
    swatches.forEach((swatch) => {
      swatch.addEventListener('click', () => {
        swatches.forEach((s) => {
          s.setAttribute('aria-pressed', 'false');
          s.classList.remove('ring-2', 'ring-on-surface', 'ring-offset-2', 'ring-offset-surface');
        });
        swatch.setAttribute('aria-pressed', 'true');
        swatch.classList.add('ring-2', 'ring-on-surface', 'ring-offset-2', 'ring-offset-surface');
        root.style.setProperty('--theme-accent', swatch.dataset.accent);
        root.style.setProperty('--theme-glow', swatch.dataset.glow);
        if (badge) badge.textContent = swatch.dataset.themeName;
      });
    });

    document.querySelectorAll('.jelly-toggle').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.preventDefault();
        const isOn = btn.getAttribute('aria-checked') === 'true';
        btn.setAttribute('aria-checked', String(!isOn));
        btn.classList.toggle('jelly-switch-on', !isOn);
        btn.classList.toggle('jelly-switch-off', isOn);
        const thumb = btn.querySelector('span');
        if (thumb) {
          thumb.classList.toggle('translate-x-5', !isOn);
          thumb.classList.toggle('translate-x-0', isOn);
        }
      });
    });
  </script>


</body></html>
````

## B.8 Storage Analyzer (`storage_analyzer.html`)

````html
<!DOCTYPE html><html lang="en"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Storage Analyzer · Frost Files</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'surface': '#15100d',
        'on-surface': '#FFFFFF',
        'surface-container-low': '#201A17',
        'surface-container': '#2A221E',
        'surface-container-high': '#352F2C',
        'on-surface-variant': '#CFC4BF',
        'outline': '#988F8A',
        'outline-variant': '#4D4541',
        'accent': '#ff7a1a',
        'on-accent': '#15100d',
        'primary': '#C25700',
        'on-primary': '#FFFFFF',
        'primary-40': '#9C4500',
        'primary-50': '#C25700',
        'primary-60': '#EB6B01',
        'primary-70': '#FF8D47',
        'primary-80': '#FFB68E',
        'primary-90': '#FFDBCA',
        'mint': '#2ee6a6',
        'on-mint': '#002114',
        'mint-40': '#006C4B',
        'mint-80': '#23E1A1',
        'amber': '#ff7a1a',
        'lavender': '#a78bfa',
        'rose': '#ff4d8d',
        'ocean': '#2cb8ff',
        'crimson': '#ff3b5c',
        'graphite': '#94a3b8',
        'error': '#E0423B',
        'on-error': '#070707',
        'error-60': '#FF5449',
      },
      borderRadius: {
        'sm': '8px',
        'DEFAULT': '16px',
        'md': '16px',
        'lg': '20px',
        'xl': '24px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        'section': '24px',
        'page-margin': '16px',
      },
      fontFamily: {
        'display': ['"Public Sans"', 'sans-serif'],
        'headline': ['"Public Sans"', 'sans-serif'],
        'title': ['"Manrope"', 'sans-serif'],
        'body': ['"Manrope"', 'sans-serif'],
        'label': ['"Manrope"', 'sans-serif'],
        'mono': ['"Reddit Mono"', 'monospace'],
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '42px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '34px', letterSpacing: '-0.4px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '30px', letterSpacing: '-0.3px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '26px', letterSpacing: '-0.2px', fontWeight: '700' }],
        'title-lg': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '700' }],
        'title-md': ['15px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '500' }],
        'body-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
        'label-lg': ['14px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '700' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'label-sm': ['12px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '600' }],
        'mono-sm': ['12px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '600' }],
      },
      transitionDuration: {
        'state-change': '140ms',
        'surface-enter': '240ms',
        'surface-exit': '160ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'surface-enter': '0ms',
        'surface-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'cubic-bezier(0.34, 1.56, 0.64, 1)',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Public+Sans:wght@600;700&amp;family=Manrope:wght@500;600;700&amp;family=Reddit+Mono:wght@500;600&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined { display: inline-block; width: 1em; height: 1em; line-height: 1 !important; box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle; }
    .ambient-bg {
      background-image: radial-gradient(circle at 50% 0%, rgba(255, 122, 26, 0.24), transparent 55%);
    }
    .jelly-glass {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(22px);
      -webkit-backdrop-filter: blur(22px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.22), 0 12px 32px -8px rgba(0,0,0,0.55);
    }
    .jelly-pill {
      background: linear-gradient(180deg, rgba(255,255,255,0.11) 0%, rgba(255,255,255,0.04) 100%);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border: 1px solid rgba(255,255,255,0.16);
      box-shadow: inset 0 1px 1px rgba(255,255,255,0.20), 0 8px 20px -6px rgba(0,0,0,0.45);
    }
    .jelly-accent {
      background: linear-gradient(180deg, #ff9447 0%, #ff7a1a 55%, #d95b00 100%);
      border: 1px solid rgba(255,255,255,0.36);
      box-shadow: inset 0 1.5px 1px rgba(255,255,255,0.45), 0 8px 24px -4px rgba(255,122,26,0.5);
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body min-h-[884px] ambient-bg" data-stitch-vh="min-h-[884px]===min-h-screen">
  <div class="max-w-md mx-auto min-h-[884px] flex flex-col px-page-margin pt-gutter-lg pb-28 gap-section" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Contextual Header -->
    <header class="flex items-center justify-between gap-gutter-md">
      <div class="flex items-center gap-gutter-md">
        <a href="#home" aria-label="Back to My Storage" class="jelly-pill w-10 h-10 rounded-full inline-flex items-center justify-center text-on-surface">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </a>
        <h1 data-design-text-token="headline-md" class="font-headline text-headline-md text-on-surface">Storage Analyzer</h1>
      </div>
      <span data-design-text-token="mono-sm" class="jelly-pill rounded-full px-gutter-md py-gutter-xs font-mono text-mono-sm text-primary-80 tabular-nums shrink-0">87.4 GB</span>
    </header>

    <!-- Donut Chart Card by Category -->
    <section aria-label="Storage breakdown by category" class="jelly-glass rounded-xl p-gutter-xl flex flex-col items-center gap-gutter-lg">
      <div class="relative w-44 h-44 flex items-center justify-center">
        <!-- Circumference = 2 * pi * 68 ≈ 427.25 -->
        <svg viewBox="0 0 180 180" class="w-44 h-44 -rotate-90" role="img" aria-label="Storage donut chart">
          <circle cx="90" cy="90" r="68" fill="none" stroke="rgba(255,255,255,0.08)" stroke-width="18"></circle>
          <!-- Images: 28% (120) -->
          <circle cx="90" cy="90" r="68" fill="none" stroke="#ff7a1a" stroke-width="18" stroke-dasharray="114 313" stroke-dashoffset="0" stroke-linecap="round"></circle>
          <!-- Videos: 34% (145) -->
          <circle cx="90" cy="90" r="68" fill="none" stroke="#fbbf24" stroke-width="18" stroke-dasharray="138 289" stroke-dashoffset="-120" stroke-linecap="round"></circle>
          <!-- Audio: 12% (51) -->
          <circle cx="90" cy="90" r="68" fill="none" stroke="#2ee6a6" stroke-width="18" stroke-dasharray="44 383" stroke-dashoffset="-264" stroke-linecap="round"></circle>
          <!-- Docs: 10% (43) -->
          <circle cx="90" cy="90" r="68" fill="none" stroke="#2cb8ff" stroke-width="18" stroke-dasharray="36 391" stroke-dashoffset="-314" stroke-linecap="round"></circle>
          <!-- APKs: 9% (38) -->
          <circle cx="90" cy="90" r="68" fill="none" stroke="#a78bfa" stroke-width="18" stroke-dasharray="32 395" stroke-dashoffset="-356" stroke-linecap="round"></circle>
          <!-- Other: 7% (30) -->
          <circle cx="90" cy="90" r="68" fill="none" stroke="#94a3b8" stroke-width="18" stroke-dasharray="25 402" stroke-dashoffset="-394" stroke-linecap="round"></circle>
        </svg>
        <div class="absolute flex flex-col items-center text-center">
          <span data-design-text-token="display-lg-mobile" class="font-display text-display-lg-mobile text-on-surface tabular-nums">68%</span>
          <span data-design-text-token="label-sm" class="font-label text-label-sm text-on-surface-variant">of 128 GB</span>
        </div>
      </div>

      <!-- Category Legend Pills -->
      <div class="grid grid-cols-2 gap-gutter-sm w-full">
        <div class="jelly-pill rounded-full px-gutter-md py-gutter-xs flex items-center justify-between gap-gutter-xs">
          <div class="flex items-center gap-gutter-xs">
            <span class="w-2.5 h-2.5 rounded-full bg-amber"></span>
            <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Images</span>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface-variant tabular-nums">24.5 GB</span>
        </div>
        <div class="jelly-pill rounded-full px-gutter-md py-gutter-xs flex items-center justify-between gap-gutter-xs">
          <div class="flex items-center gap-gutter-xs">
            <span class="w-2.5 h-2.5 rounded-full bg-primary-80"></span>
            <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Videos</span>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface-variant tabular-nums">29.7 GB</span>
        </div>
        <div class="jelly-pill rounded-full px-gutter-md py-gutter-xs flex items-center justify-between gap-gutter-xs">
          <div class="flex items-center gap-gutter-xs">
            <span class="w-2.5 h-2.5 rounded-full bg-mint"></span>
            <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Audio</span>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface-variant tabular-nums">10.5 GB</span>
        </div>
        <div class="jelly-pill rounded-full px-gutter-md py-gutter-xs flex items-center justify-between gap-gutter-xs">
          <div class="flex items-center gap-gutter-xs">
            <span class="w-2.5 h-2.5 rounded-full bg-ocean"></span>
            <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Docs</span>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface-variant tabular-nums">8.7 GB</span>
        </div>
        <div class="jelly-pill rounded-full px-gutter-md py-gutter-xs flex items-center justify-between gap-gutter-xs">
          <div class="flex items-center gap-gutter-xs">
            <span class="w-2.5 h-2.5 rounded-full bg-lavender"></span>
            <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">APKs</span>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface-variant tabular-nums">7.9 GB</span>
        </div>
        <div class="jelly-pill rounded-full px-gutter-md py-gutter-xs flex items-center justify-between gap-gutter-xs">
          <div class="flex items-center gap-gutter-xs">
            <span class="w-2.5 h-2.5 rounded-full bg-graphite"></span>
            <span data-design-text-token="label-md" class="font-label text-label-md text-on-surface">Other</span>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm text-on-surface-variant tabular-nums">6.1 GB</span>
        </div>
      </div>
    </section>

    <!-- Largest Files List -->
    <section aria-label="Largest files" class="flex flex-col gap-gutter-md">
      <h2 data-design-text-token="headline-md" class="font-headline text-headline-md text-on-surface">Largest files</h2>
      <div class="flex flex-col gap-gutter-sm">
        <div class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
          <div class="flex items-center gap-gutter-md min-w-0">
            <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
              <span class="material-symbols-outlined" aria-hidden="true">movie</span>
            </div>
            <div class="min-w-0">
              <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">4K_Drone_Cut.mp4</h3>
              <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Videos · Dec 10</p>
            </div>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-accent text-on-accent px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">3.4 GB</span>
        </div>

        <div class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
          <div class="flex items-center gap-gutter-md min-w-0">
            <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
              <span class="material-symbols-outlined" aria-hidden="true">folder_zip</span>
            </div>
            <div class="min-w-0">
              <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">raw-shoot-backup.zip</h3>
              <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Downloads · Dec 04</p>
            </div>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">1.9 GB</span>
        </div>

        <div class="jelly-pill rounded-full px-gutter-lg py-gutter-md flex items-center justify-between gap-gutter-md">
          <div class="flex items-center gap-gutter-md min-w-0">
            <div class="w-10 h-10 rounded-full bg-accent/20 flex items-center justify-center text-accent shrink-0">
              <span class="material-symbols-outlined" aria-hidden="true">deployed_code</span>
            </div>
            <div class="min-w-0">
              <h3 data-design-text-token="title-md" class="font-title text-title-md text-on-surface">studio-render-v4.apk</h3>
              <p data-design-text-token="body-md" class="font-body text-body-md text-on-surface-variant">Downloads · Nov 28</p>
            </div>
          </div>
          <span data-design-text-token="mono-sm" class="font-mono text-mono-sm jelly-pill text-on-surface px-gutter-md py-gutter-xs rounded-full tabular-nums shrink-0">684 MB</span>
        </div>
      </div>
    </section>

  </div>

  <!-- Floating Pill Bottom Navigation Bar -->
  <nav aria-label="Primary navigation" class="fixed bottom-4 left-4 right-4 z-40 max-w-md mx-auto">
    <div class="jelly-pill rounded-full p-gutter-xs flex items-center justify-between gap-gutter-xs">
      <a href="#home" aria-current="page" class="jelly-accent text-on-accent rounded-full px-gutter-md py-gutter-sm inline-flex items-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">home</span>
        <span data-design-text-token="label-md" class="font-label text-label-md">Home</span>
      </a>
      <a href="#files" aria-label="Files" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">folder</span>
      </a>
      <a href="#clean" aria-label="Clean" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">auto_fix_high</span>
      </a>
      <a href="#vault" aria-label="Vault" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">lock</span>
      </a>
      <a href="#settings" aria-label="Settings" class="w-11 h-11 rounded-full inline-flex items-center justify-center text-on-surface-variant">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">settings</span>
      </a>
    </div>
  </nav>


</body></html>
````
