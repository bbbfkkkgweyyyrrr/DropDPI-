# DropDPI

Android network toolkit prototype built with Kotlin and Jetpack Compose.

## Implemented in 0.1.0

- Android Gradle project using Kotlin, Compose and Material 3.
- Dark interface with a red accent and a custom vector app icon.
- Three screens: Home, DNS profiles and Settings.
- Built-in DNS-over-HTTPS resolver entries for Cloudflare, Google Public DNS and Quad9.
- Add and remove custom HTTPS DNS profile entries.
- Local profile persistence using Android SharedPreferences.
- Internet permission declared in the manifest.
- GitHub Actions workflow for a debug APK build.

## Not implemented yet

- No VPN tunnel or traffic forwarding.
- No DPI engine or packet processing.
- No live DNS endpoint health check or latency measurement.
- No server subscription importer.
- No release APK has been built or device-tested yet.

DNS-over-HTTPS URLs are resolver endpoints, not VPN or proxy servers. A saved endpoint is not proof that it is reachable from a particular network. Only add endpoints you trust.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 35. Sync Gradle and run the app. The GitHub Actions workflow is in .github/workflows/android-ci.yml; its status must be checked in the Actions tab after the workflow runs.

## Research and licenses

See docs/RESEARCH.md for project and documentation references. External source code has not been copied into this repository. Before reusing any third-party code, review its license and preserve required notices.

## License

See LICENSE.
