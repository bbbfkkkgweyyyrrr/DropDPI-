# DropDPI

Android network toolkit built with Kotlin and Jetpack Compose.

## Included in 0.4.0

- Material 3-inspired expressive interface with large rounded cards, Material navigation icons, dynamic Android wallpaper colors, and configurable accent color.
- Dark/light theme selection and saved appearance preferences.
- Home, DNS, searchable network-catalog and Settings screens.
- Built-in DNS-over-HTTPS profiles: Cloudflare, Google Public DNS, Quad9 Secure, Quad9 Unfiltered and Cloudflare Families.
- Add/remove custom DoH profile entries with local persistence.
- Imported upstream catalog files from https://github.com/mark3543634/Zapret-Android: list-general.txt, list-google.txt, list-exclude.txt, ipset-telegram.txt, ipset-all.txt and ipset-exclude.txt.
- Search through catalog entries in the app.
- Source attribution and update notes in docs/UPSTREAM-SOURCES.md.

## Important: what these entries are

The imported files contain domain names and IP/CIDR ranges. They are NOT VPN servers, do not contain VPN credentials, and cannot create an internet exit node. DNS endpoints are also not VPN servers.

The current app is a catalog and DNS-profile manager. It does NOT yet establish a VPN tunnel, forward packets, run a DPI engine, or verify that an endpoint is reachable. The app must not show a connected state until a real transport has been implemented and verified.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 35. Sync Gradle and run the app. A debug APK build workflow is configured in GitHub Actions; check its run status before treating an APK as tested.

## Sources and licenses

See docs/UPSTREAM-SOURCES.md. No third-party executable or application source code has been copied into this repository.
