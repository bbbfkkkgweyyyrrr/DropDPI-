# DropDPI implementation notes

## Current application

- Kotlin and Jetpack Compose.
- Zaprett-inspired home, configuration, event log and settings navigation.
- Persistent import of a local configuration file using Android's Storage Access Framework.
- Saved light/dark theme, Android dynamic colors and accent selection.
- No DNS/IP catalog UI or imported catalog assets.

## VPN status

The app integrates the official WireGuard userspace tunnel (`com.wireguard.android:tunnel:1.0.20250531`, Apache-2.0, native Go backend bundled per ABI, no NDK needed in this project). `TunnelManager` wraps `GoBackend`; the UI reports CONNECTED only after `setState(UP)` returns successfully. Traffic-level verification (handshake, throughput) is not implemented yet.

Reference sources:
- Android VpnService API: https://developer.android.com/reference/android/net/VpnService
- WireGuard Android (library source): https://github.com/WireGuard/wireguard-android
- AmneziaWG Android (possible future DPI-hardened variant): https://github.com/amnezia-vpn/amneziawg-android

Before integrating a VPN transport, verify its current source, build requirements, license, supported protocol parameters and ABI coverage. Keep the system VPN consent flow, foreground-service requirements, lifecycle recovery, DNS routing, error reporting and device testing explicit.

## Scope of this revision

The UI and local document-import changes are application-shell work. No DPI circumvention, packet manipulation, proxy-strategy execution or traffic transformation is included.
