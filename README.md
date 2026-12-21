# APN Selector

One resizable 2×1 home-screen widget shows the connected cellular APN when Android exposes it through network metadata. Tap it to open native APN settings. No privileged APN database access is needed for widget updates. If the APN is unavailable, the widget displays a dash.

## Build and signed artifacts

Application ID: `net.difilippo.apnselector`. The Kotlin namespace is retained for source compatibility with the widget classes. Android SDK 36 / minimum SDK 26, JDK 17, Gradle 8.11.1.

[Android build and signed release](https://github.com/francescodifilippo/apnselector/actions/workflows/android-ci.yml) runs on pushes to main, pull requests and manual dispatch. The build job runs tests and compiles debug and unsigned release artifacts. On trusted main pushes or manual main runs only, an isolated job signs and verifies:

- `apnselector-signed-apk`: `apnselector.apk` and SHA-256 checksum, using APN Selector's app signing key. Install directly on Android.
- `apnselector-play-aab`: `apnselector.aab` and SHA-256 checksum, using the common Google Play upload key. Upload the AAB to Play Console after satisfying current Play requirements.

The `apnselector-unsigned-intermediate` artifact is only an intermediate build output, not an installable release, and expires after one day. Signed artifacts have 45-day retention. No automatic Play Store publication is configured. Pull requests cannot access signing secrets. Gradle never receives the secret.

Signing keys are provisioned by the private `android-signing` repository and consumed via `ANDROID_SIGNING_BUNDLE`. The public certificate SHA-256 fingerprints are pinned in `scripts/sign_release.py`. A missing or mismatched key fails the signing job; it never falls back to temporary debug signing. Do not rotate or regenerate keys to resolve a build failure. Keep the offline encrypted backup permanently.

If you previously installed the debug application with ID `com.example.apnselector`, this release is a separate Android application. Future upgrades of `net.difilippo.apnselector` must retain the same signing identity and increase versionCode as appropriate. For matching APKs distributed via GitHub and Google Play, enroll the same app signing key in Play App Signing before first publication (the AAB is signed with the separate upload key). Before Play publication, review current target SDK, store listing, privacy, and functional requirements.

Privacy policy: https://francescodifilippo.github.io/apnselector/privacy/
