# APN Selector

A lightweight Android home-screen widget to display the APN currently in use.

[![Android build](https://github.com/francescodifilippo/apnselector/actions/workflows/android-ci.yml/badge.svg)](https://github.com/francescodifilippo/apnselector/actions/workflows/android-ci.yml)

## Features

- Displays the active cellular Access Point Name (APN).
- Wi-Fi indicator, security warnings when Android exposes security information, and customizable APN colors.
- Compact, resizable 2 × 1 home-screen widget.
- Tap the widget to open Android's APN settings.
- No root access, account, advertising or analytics required.

## Installation

Download the signed APK from the latest successful [Android build](https://github.com/francescodifilippo/apnselector/actions/workflows/android-ci.yml). Select the `apnselector-signed-apk` artifact, extract the ZIP and install the APK. GitHub may require you to sign in to download artifacts.

Requires Android 8.0 (API 26) or later.

## Usage

1. Touch and hold an empty area of your home screen.
2. Open the widget picker and find **APN Selector**.
3. Add the widget and resize it as desired.
4. Tap it to open the system APN settings.

Android controls access to cellular network information. If the current APN is unavailable, the widget displays a dash. Availability may vary by device, Android version and network connection. APN Selector does not modify APN settings directly.

When Wi-Fi is active, a dot after the APN indicates the last known cellular APN. A question mark indicates unknown Wi-Fi security. Android may not expose the exact WPA generation or cipher. APN colors can be configured in the app; the list contains observed and manually entered APNs.

## Privacy

Network information is processed locally. The app does not collect or transmit personal data. See the [privacy policy](https://francescodifilippo.github.io/apnselector/privacy/).

## Building from source

The project uses Kotlin, Android SDK 36, JDK 17 and Gradle 8.11.1.

```sh
git clone https://github.com/francescodifilippo/apnselector.git
cd apnselector
gradle :app:assembleDebug
```

Install the required Android SDK and Gradle before building. The debug APK is generated in `app/build/outputs/apk/debug/`.

## Feedback

Report bugs or suggest improvements through [GitHub Issues](https://github.com/francescodifilippo/apnselector/issues). When reporting a widget issue, include your Android version and device model, but avoid sharing private network information.

## License

Licensed under the [Apache License 2.0](LICENSE).
