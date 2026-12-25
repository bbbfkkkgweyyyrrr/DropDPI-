# DropDPI implementation notes

## Current application

- Kotlin and Jetpack Compose.
- Zaprett-inspired home, configuration, event log and settings navigation.
- Persistent import of a local configuration file using Android's Storage Access Framework.
- Saved light/dark theme, Android dynamic colors and accent selection.
- No DNS/IP catalog UI or imported catalog assets.

## VPN status

The app does not currently implement a network tunnel or a VPN engine. Configuration import only persists the selected document URI and display name. It must not be described as a successful connection.

## Architecture references

- Android VpnService API: https://developer.android.com/reference/android/net/VpnService
- AmneziaWG Android: https://github.com/amnezia-vpn/amneziawg-android

Before integrating a VPN transport, verify its current source, build requirements, license, supported protocol parameters and ABI coverage. Keep the system VPN consent flow, foreground-service requirements, lifecycle recovery, DNS routing, error reporting and device testing explicit.

## Scope of this revision

The UI and local document-import changes are application-shell work. No DPI circumvention, packet manipulation, proxy-strategy execution or traffic transformation is included.
