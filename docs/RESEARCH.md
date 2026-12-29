# DropDPI implementation notes

## Current application

- Kotlin and Jetpack Compose.
- Zaprett-inspired home, configuration, event log and settings navigation.
- Persistent import of a local configuration file using Android's Storage Access Framework.
- Saved light/dark theme, Android dynamic colors and accent selection.
- No DNS/IP catalog UI or imported catalog assets.

## VPN status

The app runs Xray-core through `libv2ray` (AndroidLibXrayLite v26.12.22, gomobile AAR, downloaded by CI). `DropDpiVpnService` creates the TUN interface, passes its fd to `CoreController.startLoop`, and reports CONNECTED only after that call returns. Traffic-level verification is not implemented yet.

Reference sources:
- Android VpnService API: https://developer.android.com/reference/android/net/VpnService
- Xray-core TUN inbound (proxy/tun/README.md): https://github.com/XTLS/Xray-core
- AndroidLibXrayLite (gomobile API: NewCoreController, StartLoop(config, tunFd), StopLoop): https://github.com/2dust/AndroidLibXrayLite
- AmneziaWG Android (possible future DPI-hardened variant): https://github.com/amnezia-vpn/amneziawg-android

Before integrating a VPN transport, verify its current source, build requirements, license, supported protocol parameters and ABI coverage. Keep the system VPN consent flow, foreground-service requirements, lifecycle recovery, DNS routing, error reporting and device testing explicit.

## Scope of this revision

The UI and local document-import changes are application-shell work. No DPI circumvention, packet manipulation, proxy-strategy execution or traffic transformation is included.
