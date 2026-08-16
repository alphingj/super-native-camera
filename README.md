# Super Native Camera

A 100% free, open-source Android camera app that uses your device's full sensor potential. No premium features, no ads, no in-app purchases — just a powerful, professional camera app.

## Features

### Full Sensor Resolution
- Uses Camera2 API directly (not CameraX) for maximum control
- Queries `getHighResolutionOutputSizes()` for 50MP/108MP/200MP capture
- API 31+ support for `SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION`
- Automatic fallback chain for unsupported configurations

### Photo Capture
- Full-resolution JPEG capture (up to 108MP+)
- RAW/DNG capture with DngCreator metadata
- Simultaneous JPEG + RAW output
- Flash modes: Off, Auto, On
- Photo aspect ratios: 4:3, 16:9
- Output formats: JPEG, PNG, WebP
- Ultra HDR photo support (Android 14+)

### Video Recording
- Resolutions: 720p, 1080p, 4K, sensor-native
- Frame rates: 24fps, 25fps, 30fps, 60fps
- Codecs: H.264, H.265 (HEVC), AV1
- 8-bit SDR and 10-bit HLG HDR recording
- Custom bitrate control (10-100 Mbps)
- Audio sources: Internal, USB, Bluetooth
- Audio channels: Stereo, Mono

### Manual Controls
- ISO: Auto or manual (50-3200)
- Shutter speed: Auto or manual (1/30s to 16s)
- Focus distance: Auto or manual diopter control
- EV compensation: -2.0 to +2.0 stops
- White balance: Auto or manual Kelvin

### UI & Overlays
- Grid overlays: Rule of thirds, 4ths, Golden ratio, Crosshair
- Adjustable grid opacity
- Zebra stripes (overexposure warning)
- Touch-to-focus with visual ring
- Pinch-to-zoom with ratio display
- Real-time capture info display
- Recording timer

### Settings
- Organized by category: Video, Photo, UI, Advanced
- Persistent preferences
- Reset to defaults
- Anti-flicker: Auto, 50Hz, 60Hz, Off
- Orientation lock: Auto, Landscape, Portrait
- Shutter sound toggle
- Detailed filenames with metadata

### Advanced
- Lens binding modes: Auto, Direct, Compatibility
- Force override resolution checks
- Preview quality toggle (720p fallback)
- Experimental features (toggle)

## Technical Details

- **Min SDK**: 28 (Android 9)
- **Target SDK**: 35 (Android 15)
- **Language**: Kotlin + Compose
- **Camera API**: Camera2 (direct, not CameraX)
- **Image Processing**: NDK/C++ with libyuv for YUV→RGB conversion
- **UI Framework**: XML layouts for camera viewfinder (max performance) + Jetpack Compose for settings
- **Theme**: Material 3 (Dynamic Color on Android 12+)

## Building

### Prerequisites
- Android Studio Ladybug (2024.2) or later
- Android SDK 35
- NDK 26.1+

### Build
```bash
./gradlew assembleDebug
```

### Install
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Permissions

- **Camera** (required) — Camera access
- **Microphone** (required) — Video recording audio
- **Storage** (optional) — Photo/video saving on older devices
- **Location** (optional) — EXIF geotagging

## License

This project is licensed under the GNU General Public License v3.0 — see the [LICENSE](LICENSE) file for details.

## Contributing

Contributions are welcome! Please open an issue first to discuss what you'd like to change.

## Acknowledgments

- [Open Camera](https://opencamera.org.uk/) — Inspiration for Camera2 patterns
- [Google Camera Samples](https://github.com/android/camera-samples) — Official Camera2 examples
- [libyuv](https://chromium.googlesource.com/libyuv/libyuv/) — YUV processing library
