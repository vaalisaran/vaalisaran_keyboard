# Vaalisaran Keyboard

A fast, privacy-first, 100% offline Android custom keyboard (`InputMethodService`) and Jetpack Compose companion settings app.

## Key Features
- **100% Offline & Zero Network Access**: Does not declare `android.permission.INTERNET` or `ACCESS_NETWORK_STATE`. Zero analytics, zero ads, zero telemetry, and zero typing history storage.
- **Clean Classic Dark & Frost Light Themes**: Matte dark-grey (`#121315` / `#2E2F33`) and soft light-grey (`#E3E3E3`) Material-inspired design, with full custom color/size/spacing controls in the companion app.
- **Responsive Multi-Touch Typing Engine**:
  - Hardware-accelerated `Canvas` renderer with multi-thumb roll-over (`ACTION_POINTER_DOWN` / `ACTION_POINTER_UP`) for zero dropped characters during fast typing.
  - Dedicated `1–0` number row, staggered QWERTY alignment (also supports QWERTZ & AZERTY), Symbols (`?123`, `=\<`), and 10-key Number Pad (`1234`).
  - Custom vector icons for Shift (outline / filled white / Caps Lock underline) and context-aware Enter actions (Newline, Go, Next, Search, Send, Done).
  - Long-press **Comma (`,`)** quick popup for **Settings**, **Emoji**, and **Clipboard**; long-press **Spacebar** for Android's keyboard switcher.
- **Full Unicode Emoji Panel**: Recycled `GridView` across all standard Unicode categories and Country Flags, filtered by `Paint.hasGlyph(...)` so only supported emojis render, plus Kaomoji, skin tones, search tags, and favorites.
- **Single-Item Zero-History Privacy Clipboard**:
  - Disabled by default. When enabled, reads only on explicit user action, keeps at most **1 latest item in memory** (zero disk persistence), excludes `EXTRA_IS_SENSITIVE` / OTPs, and wipes Android's system clipboard on **Clear All**.
- **Security & Privacy Controls**:
  - Automatic password & sensitive-field protection (`EditorInfo` detection).
  - Optional **Privacy Mode** and **Settings App Lock** (PBKDF2WithHmacSHA256 + Android Keystore AES-256-GCM + optional Biometrics).

## Project Structure
- `:app` — `NeonGlassImeService` (`InputMethodService`), Jetpack Compose companion UI (`MainActivity`), adaptive launcher icon, manifest, and instrumentation tests.
- `:keyboard-ui` — Hardware-accelerated `NeonKeyCanvasView`, `EmojiPanelView`, `ClipboardPanelView`, `CursorControlPanelView`.
- `:keyboard-engine` — `TypingEngine`, `ClipboardController`, `GlideDecoder`.
- `:keyboard-layouts` — QWERTY, QWERTZ, AZERTY, Symbols, Secondary Symbols, Number Pad, and secure layouts.
- `:settings` — `KeyboardSettings` and Jetpack DataStore `SettingsRepository`.
- `:themes` — `KeyboardTheme`, `BuiltInThemes` (`gboardDark`, `lightGlass`), and `ThemeSerializer`.
- `:privacy` — `SensitiveFieldDetector` and `EffectivePrivacyState`.
- `:security` — `SettingsLockManager` (Keystore + PBKDF2 + Biometric).
- `:emoji` — Unicode emoji ranges, `EmojiCatalog`, `KaomojiCatalog`, `EmojiRepository`.
- `:dictionary`, `:language-engine`, `:suggestion-engine` — Offline dictionaries, personal dictionary, text shortcuts, and optional suggestion/autocorrect engine.

## Requirements
- **Minimum SDK**: API 26 (Android 8.0)
- **Target & Compile SDK**: API 35 (Android 15)
- **JDK**: Java 17+ (tested with Android Studio JBR / OpenJDK 21)

## Build & Install
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build Release APK (R8 minified)
./gradlew assembleRelease

# Install Debug APK on connected device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Activation on Android
1. Open **Vaalisaran Keyboard** and complete the setup guide, or go to **Android Settings → System → Languages & input → On-screen keyboard → Manage on-screen keyboards** and enable **Vaalisaran Keyboard**.
2. Tap any text field and select **Vaalisaran Keyboard** from the system keyboard switcher.
