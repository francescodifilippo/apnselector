# APN Selector

Android home-screen widgets for displaying the connected mobile Internet APN (1×1) and configured APNs with a unique connected match highlighted (4×2). Both open the native APN settings; they do not modify APNs. Open APN Selector from the app launcher for permission controls and read-only diagnostics.

Android 11+ restricts access to the APN database for modern-target apps, even with phone permission. APN Selector attempts subscription-specific provider reads and separately checks the public legacy cellular NetworkInfo metadata, where a device may expose the connected APN. If the device withholds the configured list or the connected APN, the widgets report this explicitly. A preferred APN, when accessible, is labeled separately; it is not proof of an active data connection. Network callbacks refresh the widgets while the app process is running; periodic updates and returning from APN settings also refresh them. No root, ADB, Shizuku, accessibility service or privileged permission is needed for the available functionality.

## Build and signed artifacts

Application ID: `net.difilippo.apnselector`. The Kotlin namespace is retained for source compatibility with the widget classes. Android SDK 35 / minimum SDK 26, JDK 17, Gradle 8.11.1.

[Android build and signed release](https://github.com/francescodifilippo/apnselector/actions/workflows/android-ci.yml) runs on pushes to main, pull requests and manual dispatch. The build job runs tests and compiles debug and unsigned release artifacts. On trusted main pushes or manual main runs only, an isolated job signs and verifies:

- `apnselector-signed-apk`: `apnselector.apk` and SHA-256 checksum, using APN Selector's app signing key. Install directly on Android.
- `apnselector-play-aab`: `apnselector.aab` and SHA-256 checksum, using the common Google Play upload key. Upload the AAB to Play Console after satisfying current Play requirements.

The `apnselector-unsigned-intermediate` artifact is only an intermediate build output, not an installable release, and expires after one day. Signed artifacts have 45-day retention. No automatic Play Store publication is configured. Pull requests cannot access signing secrets. Gradle never receives the secret.

Signing keys are provisioned by the private `android-signing` repository and consumed via `ANDROID_SIGNING_BUNDLE`. The public certificate SHA-256 fingerprints are pinned in `scripts/sign_release.py`. A missing or mismatched key fails the signing job; it never falls back to temporary debug signing. Do not rotate or regenerate keys to resolve a build failure. Keep the offline encrypted backup permanently.

If you previously installed the debug application with ID `com.example.apnselector`, this release is a separate Android application. Future upgrades of `net.difilippo.apnselector` must retain the same signing identity and increase versionCode as appropriate. For matching APKs distributed via GitHub and Google Play, enroll the same app signing key in Play App Signing before first publication (the AAB is signed with the separate upload key). Before Play publication, review current target SDK, store listing, privacy, and functional requirements.
