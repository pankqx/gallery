# Gallery

A simple, fast Android gallery and file manager, built with Kotlin and Jetpack Compose.

## Features

- **Loading screen**: an animated photo-fan logo that shows how many photos it found.
- **Photos**: every photo on the phone in one grid, grouped by day (Today, Yesterday, dates). You can switch between 3, 4 and 5 columns.
- **Albums**: photos grouped by folder (Camera, Screenshots, WhatsApp, …), sorted by most recent.
- **Viewer**: the photo grows out of the grid when you open it. Swipe between photos, pinch or double-tap to zoom, tap to hide the bars. Share, see details, open in another app, or delete.
- **Files**: a full storage browser.
  - Storage cards show used and free space for internal storage and the SD card.
  - Categories: Images, Videos, Audio, Documents, Archives and APKs.
  - Quick access: Camera, Screenshots, Downloads, WhatsApp, and more.
  - Breadcrumb path bar, sorting by name, date or size, and a toggle for hidden files.
  - Long-press a file to open it with another app, share it, see details or delete it.
- Uses Material You colours on Android 12+ and follows dark mode.
- Refreshes on its own when new photos arrive.

## Install

Every push to `main` builds an APK with GitHub Actions.

1. On your phone, open **Releases** for this repo and download the latest `Gallery.apk`.
2. Tap it and allow "Install unknown apps" for your browser if Android asks.
3. Open Gallery, allow **Photos & media**, and allow **All files** (needed for the Files tab).

Every build is signed with the same key, so new versions install over the old one.

## Tech

Kotlin · Jetpack Compose · Material 3 · Navigation Compose with shared element transitions · Coil · MediaStore · minSdk 26 (Android 8), targetSdk 35.

## Build locally

```bash
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```
