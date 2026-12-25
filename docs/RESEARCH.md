# DropDPI research notes

## Public DNS presets

The resolver catalog contains provider-documented DNS-over-HTTPS endpoints:
- Cloudflare: https://cloudflare-dns.com/dns-query
- Google Public DNS: https://dns.google/dns-query
- Quad9 Secure: https://dns.quad9.net/dns-query
- Quad9 Unfiltered: https://dns10.quad9.net/dns-query
- Cloudflare Families: https://family.cloudflare-dns.com/dns-query

These are DNS resolvers only. They are not VPN exits, SOCKS proxies, or guaranteed DPI-circumvention servers. Their availability and latency must be checked from the device and network where the app is used. Do not label a resolver "online" merely because it appears in this static catalog.

Provider documentation:
- Cloudflare DoH: https://developers.cloudflare.com/1.1.1.1/encryption/dns-over-https/
- Google secure DNS transports: https://developers.google.com/speed/public-dns/docs/secure-transports
- Quad9 services: https://docs.quad9.net/services/

## Android architecture references

- Android VpnService API: https://developer.android.com/reference/android/net/VpnService
- ByeDPIAndroid (GPL-3.0): https://github.com/dovecoteescapee/ByeDPIAndroid
- LibreXrayVPN (GPL-3.0-or-later): https://github.com/Ko4Learner/LibreXrayVPN
- WG Tunnel Android (MIT): https://github.com/wgtunnel/android

These projects are architecture and learning references only. Their source has not been copied into DropDPI. Review each repository's current LICENSE and NOTICE files before reusing code. GPL components impose source and redistribution obligations on derivative works. Keep third-party code and notices separate from DropDPI's original code.

## Current implementation

- Kotlin + Jetpack Compose application shell.
- Home, DNS profiles and settings screens.
- Built-in resolver entries for Cloudflare, Google Public DNS and Quad9.
- Add/remove user DNS profiles.
- Local persistence through SharedPreferences.
- Custom vector icon and Android Internet permission.
- GitHub Actions workflow for debug APK assembly.

## Remaining work

1. Add a real DNS-over-HTTPS query test, with latency, timeout and TLS error states. A plain HTTP response check must not be presented as a successful DNS resolution.
2. Add profile import/export with strict URL validation and secret redaction.
3. Add UI tests and repository tests for profile persistence.
4. Choose a maintained network core and verify its license, ABI support and Android compatibility before integrating it.
5. Implement and test VPN lifecycle, routing, foreground notification and recovery around that selected core.
6. Build and install debug APKs on physical Android devices and verify battery, reconnect and DNS behavior.

No third-party public proxy credentials or anonymous relay list is bundled. Public relay operators can observe metadata and may be untrustworthy.
