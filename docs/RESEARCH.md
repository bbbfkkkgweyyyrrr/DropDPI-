# DropDPI research notes

## Public DNS presets

The app's resolver catalog contains provider-documented DNS-over-HTTPS endpoints:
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
- LibreXrayVPN (GPL-3.0-or-later): https://github.com/Ko4Learner/LibreXrayVPN
- OpenGateVPN (GPL-3): https://github.com/IyedAmiri/OpenGateVPN

Review licenses before copying or adapting source. GPL components impose source and redistribution obligations on derivative works. Keep third-party code and notices separate from DropDPI's original code.

## Planned implementation

1. Persist user profiles and resolver selection using DataStore.
2. Add a resolver health check using a DNS query over the selected protocol, with measured latency and clear timeout/error states.
3. Add import/export for user-provided profiles with validation and redaction of secrets in logs.
4. Implement VPN lifecycle only after selecting and integrating a maintained, correctly licensed network core.
5. Add instrumentation tests and a reproducible CI build.

No third-party public proxy credentials or anonymous relay list is bundled. Public relay operators can observe metadata and may be untrustworthy.
