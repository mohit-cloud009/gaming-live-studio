# Gaming Live Studio

An independent, production-grade Android Live Streaming application built with **Kotlin**, **Jetpack Compose**, **MVVM**, **CameraX**, **MediaProjection**, **MediaCodec (H.264 + AAC)**, **AudioPlaybackCapture**, **Room**, **DataStore**, **EncryptedSharedPreferences**, and a **pure Kotlin RTMP/RTMPS streaming engine**.

## Key Features

- **Dark Gaming UI (`#101114` / `#1B1D22` / `#FF642D` / `#FFFFFF`)**: 4-tab bottom navigation (`Home`, `Studio`, `Overlays`, `Settings`).
- **Live Streaming Engine** (`streaming/`):
  - `MediaProjection` + `VirtualDisplay` + `MediaCodec` hardware H.264 encoding (`480p` / `720p` / `1080p`, `24` / `30` / `60 FPS`, `500–4000 Kbps` + Custom bitrate).
  - Dual Audio Capture (`AudioRecord` microphone + Android 10+ `AudioPlaybackCapture` internal game audio) mixed in real time (`AudioMixer`) and encoded to AAC-LC.
  - Real FLV muxer (`FlvMuxer`) + RTMP/RTMPS client (`RtmpClient`) with Start, Pause/Resume, Stop, exponential-backoff reconnection, adaptive bitrate, and live health telemetry.
  - `StreamingForegroundService` with Android 14+ `mediaProjection|camera|microphone` foreground service types and draggable Floating Control Panel (`SYSTEM_ALERT_WINDOW`).
- **CameraX Facecam**: Front/rear switching, Circle/Rectangle shapes, draggable/adjustable size and position.
- **Interactive Overlay Editor**: Multi-layer Text, Image, Logo, and animated GIF overlays (Coil) with drag-to-move, scale, rotation, opacity, and Z-layer management.
- **Scene Management**: Persistent Room database with `Gameplay Scene`, `Starting Soon`, `BRB Scene`, `Ending Scene`, and `Facecam Scene` plus add/rename/delete/switch.
- **Live Chat**:
  - **Twitch**: Connects directly via anonymous read-only Twitch IRC (`irc.chat.twitch.tv:6667`) using your channel name.
  - **YouTube Live**: Polls YouTube Data API v3 `liveChat/messages` (requires your own YouTube Data API v3 Key and `liveChatId`).
  - **Kick / Custom RTMP**: Configured via RTMP Server URL and Stream Key in Settings (stored with AES-256 `EncryptedSharedPreferences` and never displayed in full).

## Device Limitations

- **Internal Audio (`AudioPlaybackCapture`)**: Requires **Android 10 (API 29)+**. Individual third-party apps/games can also opt out of audio capture via `android:allowAudioPlaybackCapture="false"`. On Android 8–9, the app automatically falls back to Microphone-only capture and displays this status clearly.

## Building & Signed Release APK

1. Open `/home/antigravity/GamingLiveStudio` in Android Studio (AGP 8.5.2, Gradle 8.8, JDK 17+) or build via CLI:
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew assembleDebug
   ./gradlew assembleRelease
   ```
2. **Release Signing**:
   - A development release keystore is included at `app/release-keystore.jks`.
   - For production Play Store distribution, generate your own keystore and set environment variables before building:
     ```bash
     export GLS_KEYSTORE_PATH=/path/to/your-release.jks
     export GLS_KEYSTORE_PASSWORD=your_store_password
     export GLS_KEY_ALIAS=your_alias
     export GLS_KEY_PASSWORD=your_key_password
     ./gradlew assembleRelease
     ```
