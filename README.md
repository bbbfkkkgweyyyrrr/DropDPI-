# DropDPI

Android application built with Kotlin and Jetpack Compose. The interface direction is inspired by the navigation, status cards and settings presentation of CherretGit/zaprett-app, while keeping DropDPI's own implementation.

## Version 0.5.0

- Reworked navigation: Home, VPN configuration import, event log and Settings.
- Zaprett-inspired dark, card-based interface with large service status, compact bottom navigation and settings sections.
- Dark/light theme, Android dynamic colors and four saved accent colors.
- Import and persist a local configuration file through Android's Storage Access Framework.
- Removed the previously imported domain/IP catalogs and the DNS preset/catalog UI. These are not VPN servers and were not part of a working tunnel implementation.
- The app reports that no VPN engine is installed; it does not pretend that importing a file starts a tunnel.

## Current limitations

This version is an application shell and local configuration picker. It does not create a VPN tunnel, process network traffic, or verify a remote connection. A compatible and separately audited VPN transport must be integrated before a real connection can be offered. No connection is reported as successful until a transport and device-level test exist.

## Build

Open in Android Studio with JDK 17 and Android SDK 35. GitHub Actions runs the Android debug APK build for pushes and pull requests to main.

## Third-party reference

The upstream reference application is licensed under GPL-3.0. This revision uses its public feature layout and visual organization as reference; no upstream implementation files or native DPI engine are included. See CherretGit/zaprett-app.
