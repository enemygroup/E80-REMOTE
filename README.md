# E80 REMOTE + E80 RECEIVER

A two-application Android project for controlling a Google TV / Android TV device from an Android phone over the same local Wi-Fi network.

> **Build and device status:** This source package has not been compiled or tested on physical devices in the current environment. The environment has no Android SDK or installed Gradle distribution and cannot resolve external download hosts. Do not treat the APKs or device-level behavior as verified until GitHub Actions and real-device tests pass.

## Repository layout

```text
E80-REMOTE/       Android phone app (com.e80.remote)
E80-RECEIVER/     Android TV app (com.e80.receiver)
shared/           Versioned JSON protocol, validation and pairing primitives
neumorph/         Shared Compose visual components
.github/workflows Build/test workflow
```

Both applications are Gradle application modules in one Android Studio project and can be built independently with the module tasks below.

## Implemented in source

- Separate phone and Android TV application modules.
- Dark cyan/blue Compose UI with press/focus states.
- Local NSD/mDNS discovery and manual IP/port connection.
- Six-digit, short-lived, one-time pairing PIN; rate limiting and authenticated reconnect challenge.
- Phone and TV pairing keys encrypted at rest with Android Keystore AES-GCM.
- Versioned JSON WebSocket protocol, bounded message sizes, strict message/action validation, command acknowledgements and heartbeat.
- Automatic reconnect with capped backoff.
- TV-side volume up/down and mute through `AudioManager`.
- TV-side Back and Home through an optional AccessibilityService that the user must enable manually.
- TV app discovery and launch for packages exposing Android TV Leanback or standard launcher activities.
- Phone voice input using Android's speech-recognition activity, Hindi/English language choice, on-device TTS feedback, and a small offline parser for volume, mute, Back and Home.
- Touchpad gestures and phone keyboard UI; these are visible but their receiver actions remain unsupported until an appropriate TV-side integration is added.
- GitHub Actions workflow for shared unit tests and both debug APK builds.

## Important security limitation

**The current transport is `ws://` (cleartext), not TLS.** The pairing PIN is sent over the local network and command traffic is not encrypted in transit. Android Keystore protects saved keys at rest, and the receiver authenticates paired devices with an HMAC challenge, but this does not make the network channel confidential. Pair only on a trusted private Wi-Fi network. Do not use this build on public or untrusted networks. TLS with certificate pinning is not implemented and is a release blocker for production use.

The manifests explicitly allow cleartext traffic because the current WebSocket endpoint is `ws://`. This setting is broader than an ideal production network policy and must be removed when TLS is implemented.

## Google TV / Android limitations

An ordinary Android app cannot inject arbitrary key events into every other TV app. The receiver therefore reports unsupported controls rather than pretending to execute them.

| Feature | Current source behavior |
|---|---|
| Volume up/down, mute | Implemented with `AudioManager`; device behavior still needs testing |
| Back / Home | Implemented only when the user manually enables E80 RECEIVER Accessibility Service |
| D-pad / OK / Menu | Not implemented by receiver |
| Media play/pause/next/previous/seek | Not implemented; target app must expose a supported media session integration |
| Text input into arbitrary TV apps | Not implemented; needs a supported input method / TV integration |
| TV app list and launch | Implemented for visible Leanback / launcher activities; device testing required |
| Voice | Speech-recognition UI/parser implemented for volume, mute, Back and Home; recognition availability depends on the Android speech service |
| AI conversational mode | Not implemented; no API key is bundled |
| Recent apps / universal app search | Not implemented |

## Requirements

- Android Studio with Android SDK Platform 35 installed.
- JDK 17.
- Gradle 8.10.2 (the included `gradlew` bootstrap script uses an installed Gradle if available, otherwise downloads Gradle 8.10.2).
- A phone running Android 8.0+ (min SDK 26).
- Google TV / Android TV running Android 9.0+ (min SDK 28), with support for installing a locally built APK.

## Build

From the repository root:

```bash
./gradlew :shared:test
./gradlew :E80-REMOTE:assembleDebug
./gradlew :E80-RECEIVER:assembleDebug
```

Windows PowerShell / Command Prompt:

```bat
gradlew.bat :shared:test
gradlew.bat :E80-REMOTE:assembleDebug
gradlew.bat :E80-RECEIVER:assembleDebug
```

Debug APK outputs:

- `E80-REMOTE/build/outputs/apk/debug/E80-REMOTE-debug.apk`
- `E80-RECEIVER/build/outputs/apk/debug/E80-RECEIVER-debug.apk`

The CI workflow builds both and uploads them as one artifact named `E80-debug-apks`.

## Install and pair

1. Build and install `E80-RECEIVER` on the Google TV using Android Studio, ADB, or the TV's supported APK installation method.
2. Open E80 RECEIVER and tap **Start receiver**. Keep the TV and phone on the same Wi-Fi network.
3. Read the temporary PIN displayed on the TV.
4. Install and open E80 REMOTE on the phone. Open **Devices**, select the discovered TV (or enter its local IP and port `8765`), then enter the PIN.
5. After pairing, reconnects use the saved Keystore-protected key and a fresh challenge.
6. To use Back and Home, manually enable E80 RECEIVER under the TV's Accessibility settings. This is optional and can be disabled there at any time.

## Permissions

- `INTERNET`, network state and Wi-Fi state: local network discovery and WebSocket communication.
- `RECORD_AUDIO`: requested only when the user starts voice recognition.
- TV connected-device foreground service permissions: keep the receiver server running while the user has started it.
- Accessibility Service: optional, manually enabled by the user for Back and Home global actions only; it does not retrieve window content.

## Tests and verification

Shared unit tests cover pairing PIN generation/expiry/rate limiting, HMAC helpers, JSON protocol validation and app-launch message validation. They have **not** been executed in this environment. GitHub Actions is configured to run them and build both apps. A successful CI run is required before calling the build verified. Physical Google TV tests are still required for network discovery, foreground-service behavior, AudioManager volume behavior, accessibility actions, launcher visibility and app launching.

## Known gaps before production

1. Replace cleartext WebSocket with TLS and certificate pinning; securely provision and rotate trust material.
2. Implement and device-test D-pad / OK / Menu, supported MediaSession controls, and text entry through documented TV APIs or an explicitly enabled accessibility/input integration.
3. Add app icons/artwork, receiver-side device rename and full device management UX.
4. Add an optional user-configured AI provider only after privacy, consent, storage and network security flows are implemented.
5. Execute CI and physical device tests; record exact Android TV models and supported controls.

## License

MIT. See [LICENSE](LICENSE).


## QR pairing and app information

Current app version: **1.1.0** (version code **4**). Developer: **ROHIT RAJ**. Both applications use the shared dark neumorphic UI theme and display their package ID, platform, version, and developer in About.

Start E80 RECEIVER on Google TV. When it is running and has a local Wi-Fi IPv4 address, it displays a QR code containing the receiver address, port, and current one-time PIN. In E80 REMOTE, open Devices and tap **Scan TV QR**. The phone uses Google Code Scanner, validates the E80 pairing URI, connects to the receiver, and submits the temporary PIN. The QR code rotates with the PIN and is intended for pairing on a trusted local network. QR contents are visible to anyone who can view the TV screen; do not display it in public.

Both apps show their app name, package ID, version (1.0.0), app information, and developer **ROHIT RAJ** in About. The phone scanner uses Google Play services Code Scanner; availability of Google Play services is required.
