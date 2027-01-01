# Gaming Live Studio v2.0.0 — Testing Report

## 1. Automated Unit & Socket Integration Tests (`./gradlew testDebugUnitTest`)

| Test Suite | Scope | Status |
|---|---|---|
| `AudioMixerTest` | PCM-16 mixing, independent Mic/Internal gains, saturation clamping, mute isolation, LE byte round-trip | Passed |
| `FlvMuxerTest` | Annex-B NALU splitting, AVC Sequence Header (SPS/PPS), AVC Keyframe/Interframe tagging, AAC Sequence Header & raw frames | Passed |
| `PlatformAndRecommenderTest` | RTMP/RTMPS URL parsing, AES-256 stream key masking, low/mid/high-end bitrate/FPS/resolution recommendations, Twitch IRC `PRIVMSG` parsing | Passed |
| `RtmpClientIntegrationTest` | Real TCP socket RTMP C0/C1/C2 + S0/S1/S2 handshake, `connect`, `releaseStream`, `FCPublish`, `createStream`, `publish`, `@setDataFrame`, and FLV video/audio tag transmission | Passed |
| `MultiRtmpManagerTest` | Direct Multi-Output fan-out with isolated failure handling (one unreachable endpoint fails without dropping healthy RTMP stream) | Passed |

## 2. Physical Device / Hardware Verification Checklist (Requires Physical Android 10+ Device)

Because this build environment has no attached Android hardware (`adb devices` empty), the following hardware-dependent paths are implemented and compiled cleanly, and must be verified on a physical Android 10+ device:

- [ ] **Camera Permission & CameraX**: Front/rear switching, Torch, Linear Zoom, Tap-to-Focus, Exposure compensation, Photo capture to `Pictures/`.
- [ ] **Microphone & Internal Audio (`AudioPlaybackCapture`)**: Verify `AudioRecord` mic capture and game audio capture on Android 10+ (note: apps with `allowAudioPlaybackCapture="false"` block internal capture per Android OS policy).
- [ ] **Screen Capture (`MediaProjection`)**: 480p, 720p, and 1080p encoding via `GlStreamCompositor` + `MediaCodec` H.264, Landscape & Portrait orientation.
- [ ] **Live RTMP Broadcast & Reconnection**: Live broadcast to YouTube Live / Twitch / Kick / Custom RTMP, airplane-mode interruption, exponential backoff reconnect.
- [ ] **Local MP4 Recording (`MediaMuxer`)**: Standalone and simultaneous record-while-streaming to `Movies/GamingLiveStudio/`.
- [ ] **Floating Controller (`SYSTEM_ALERT_WINDOW`)**: Draggable overlay over active games with Pause/Resume/Stop controls.
