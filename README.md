# AuraTV Launcher

A modern, lightweight, glassmorphic home launcher for **Nvidia Shield TV Pro** and other **Android TV / Google TV** devices (Android 9+), with a built-in **remote web control panel** (phone, tablet, and desktop friendly) and **Drawingboard** layout editor.

## Features

- **Modern 10-foot TV UI**
  - True 16:9 app banners (zero horizontal cropping) with clean glass cards for sideloaded square icons
  - Hero row + Quick Dock + custom rows
  - **D-Pad App Focus Lock:** keeps arrow navigation strictly on app cards; press **Back** to unlock the top bar (`Menu`, `Weather`, `Health`), and navigating back onto any app card automatically re-locks it
  - Remembers the last focused app tile when returning to Home
  - Hold **OK** on any app tile for quick actions (Move Left/Right, Switch Row, Hide, App Info)

- **Widgets & Interactive Modals**
  - **Clock & Date** (size, weight, color, 12h/24h, seconds, date format)
  - **Football / Soccer Fixtures** (free ESPN public scoreboard API, team crests, local kickoff times, live/FT scores, toggleable outer frame / row pills / header)
  - **Weather** (free Open-Meteo API, click for **5-day detailed forecast**, city search autocomplete in web panel)
  - **System Status & Health** (single-line IP/RAM/storage pill; click for **Health & Storage** dashboard with donut charts & QR code)
  - **Native Android App Widgets (`AppWidgetHost`)**

- **Embedded Remote Web Panel (`http://<tv-ip>:8080`)**
  - Zero external server required — served directly by the TV app
  - **Home Layout:** manage rows, reorder/hide/rename apps, upload custom banners or paste URLs, remotely launch apps
  - **Drawingboard:** interactive 16:9 drag-and-drop & resize canvas with an **Assets Palette** (mouse + touch friendly)
  - **Widgets:** leagues, favorite teams, weather city search, widget slot & order
  - **Theme & Wallpaper:** 8 built-in wallpapers + custom URL/upload, clickable swatch gallery, 6 quick presets, **Live TV Preview** sidebar, **Advanced Mode** for edge/focus/shadow/widget frame controls
  - **Health & Sync:** live health badge, RAM & Storage donut charts, **Export / Import JSON** to back up or sync across multiple TVs

- **Full Local TV Settings**
  - Press **Menu / Settings** on the remote (or select the Menu icon next to Weather) → **Launcher Settings** to customize everything directly on the TV without a phone.

## Build & Install

### Debug build
```powershell
.\gradlew.bat assembleDebug   # or gradle-8.12 assembleDebug
adb connect <TV_IP>:5555
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Signed Release build
1. Generate a keystore (`app\auratv-release.jks`) or supply `keystore.properties` (gitignored).
2. Run `gradle assembleRelease --no-daemon`.
3. Install `app\build\outputs\apk\release\app-release.apk`.

### Set as Default Home Launcher (optional)
On Android TV / Shield TV Pro, go to **Settings → Apps → Special app access → Home app** (or press Home and choose **Always** when prompted).
