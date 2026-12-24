# Netblem

<img src="store/graphics/logo.svg" width="96" alt="Netblem logo">

A lightweight Android home-screen widget for active APN, network status and Wi-Fi security.

[![Android build](https://github.com/francescodifilippo/netblem/actions/workflows/android-ci.yml/badge.svg)](https://github.com/francescodifilippo/netblem/actions/workflows/android-ci.yml)

## Features

- Displays the active cellular Access Point Name (APN).
- Wi-Fi indicator, security warnings when Android exposes security information, and customizable APN colors.
- Compact, resizable 2 × 1 home-screen widget.
- Tap the widget to open Android's APN settings.
- No root access, account, advertising or analytics required.

## Installation

Download the signed APK (release v1.5 uses the former application ID) from the [latest release](https://github.com/francescodifilippo/netblem/releases/latest). Install the APK on your Android device. A SHA-256 checksum is provided alongside the APK.

Requires Android 8.0 (API 26) or later.

## Usage

1. Touch and hold an empty area of your home screen.
2. Open the widget picker and find **Netblem**.
3. Add the widget and resize it as desired.
4. Tap it to open the system APN settings.
5. Tap the gear or launch Netblem to customize APN colors using the palette or color wheel.

Android controls access to cellular network information. If the current APN is unavailable, the widget displays a dash. Availability may vary by device, Android version and network connection. Netblem does not modify APN settings directly.

When Wi-Fi is active, a dot after the APN indicates the last known cellular APN. A question mark indicates unknown Wi-Fi security. Android may not expose the exact WPA generation or cipher. APN colors can be configured in the app; the list contains observed and manually entered APNs.

## Privacy

Network information is processed locally. The app does not collect or transmit personal data. See the [privacy policy](https://francescodifilippo.github.io/Netblem/privacy/).

## Building from source

The project uses Kotlin, Android SDK 36, JDK 17 and Gradle 8.11.1.

```sh
git clone https://github.com/francescodifilippo/netblem.git
cd netblem
gradle :app:assembleDebug
```

Install the required Android SDK and Gradle before building. The debug APK is generated in `app/build/outputs/apk/debug/`.

## Feedback

Report bugs or suggest improvements through [GitHub Issues](https://github.com/francescodifilippo/netblem/issues). When reporting a widget issue, include your Android version and device model, but avoid sharing private network information.

## License

Licensed under the [Apache License 2.0](LICENSE).
