# DropDPI

## Version 0.6.0

- Real VPN engine: the app runs the official WireGuard userspace tunnel (`com.wireguard.android:tunnel`, `GoBackend`) through Android's `VpnService`.
- Connect/disconnect button is wired to the tunnel. "Connected" is shown only after the backend has actually brought the tunnel up; errors are shown in the Home screen and the log.
- Android VPN consent (`VpnService.prepare`) is requested before the first connection.
- Imported WireGuard `.conf` is validated on import and stored privately in the app's files directory.
- Navigation: Home, VPN configuration import, event log and Settings.

## Requirements and limits

- The user supplies their own WireGuard `.conf` (PrivateKey, Address, Peer with PublicKey, Endpoint, AllowedIPs). The app does not bundle servers.
- Bypassing YouTube/Telegram/other blocks depends on the server: the endpoint must be reachable from the user's network and must be outside the blocking region. Use a UDP port that is not blocked. WireGuard has no TLS fingerprint, but it is not a guaranteed bypass against every DPI system.
- The app does not yet verify traffic end-to-end (handshake/throughput checks). Connection status reflects the backend tunnel state only.
- Build verification: GitHub Actions (`./gradlew :app:assembleDebug`). Device testing (Android 8+, real VPN consent, background behaviour) is still required before release.
- The WireGuard library's own VPN service runs the tunnel; it is not yet a separate foreground service with a custom notification.

## Licensing

The WireGuard Android tunnel library is licensed under Apache-2.0; its bundled wireguard-go engine is MIT-licensed. Check the license texts shipped with the AAR before redistribution. The upstream reference application is licensed under GPL-3.0; this project uses its public feature layout and visual organization as reference only. See CherretGit/zaprett-app.
