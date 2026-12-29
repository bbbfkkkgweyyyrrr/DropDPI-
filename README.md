# DropDPI

## Version 0.7.0

- Real VPN engine: Xray-core (`libv2ray`, AndroidLibXrayLite) runs inside an Android `VpnService`. All device traffic is routed through a TUN interface into the selected proxy.
- Supported share links: `vless://` (TCP, WebSocket, gRPC, XHTTP; TLS and Reality), `vmess://` (TCP, WebSocket, gRPC, XHTTP; TLS) and `trojan://`. `hysteria2` and `ss://` lines are skipped.
- Connect and disconnect are wired to the service. "Connected" is shown only after Xray's `startLoop` returns successfully with a live TUN file descriptor. Failures are shown on Home and in the log.
- Android VPN consent (`VpnService.prepare`) is requested before the first connection.
- The imported server list is stored privately in the app's files directory; you choose the active server in the «Конфиг» tab.
- The app's own package is excluded from the VPN, so the core's connections to the proxy do not loop back into the tunnel.

## Servers

- The app does not ship servers. Import a text file with one share link per line.
- A public list used for testing (85 VLESS, 46 VMess) is available from the upstream project: https://github.com/igareck/vpn-configs-for-russia (file `BLACK_VLESS_RUS_mobile.txt`, GPL-3.0). It is not committed to this repository because of its license. Copy the file to the device and import it.
- **Public servers are untrusted.** Their operators are unknown and they can see unencrypted traffic. Do not log into sensitive accounts through them. Prefer your own server or a trusted provider.
- Public lists change often; many entries will be offline. We could not test any of them from the build environment.

## Known limits (not yet verified)

- Not tested on a device. Build verification happens only in GitHub Actions. Expect to iterate on the first real run.
- Traffic is not verified end to end (no handshake or throughput checks). The status reflects only that the core started.
- IPv6 is not routed through the tunnel yet; it could bypass the VPN.
- DNS goes to 1.1.1.1 / 8.8.8.8 through the tunnel. Blocks on those resolvers may affect name resolution.
- On Android 14+, confirm that the foreground notification and VPN start work on a real device.

## Build

- CI downloads `libv2ray.aar` (v26.12.22) into `app/libs/` before `gradle :app:assembleDebug`. The AAR is not committed.
- Local builds need the same file in `app/libs/libv2ray.aar`.

## Licensing

- Xray-core is MPL-2.0; AndroidLibXrayLite is LGPL-3.0. Check both license texts before redistributing the APK.
- The upstream reference application for the UI is GPL-3.0; this project uses only its public layout as reference. See CherretGit/zaprett-app.
