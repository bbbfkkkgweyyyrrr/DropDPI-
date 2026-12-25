# Upstream sources

Catalog data in app/src/main/assets/lists/ was imported from:

- Repository: https://github.com/mark3543634/Zapret-Android
- Upstream directory: app/src/main/assets/lists/
- Imported files: ipset-all.txt, ipset-exclude.txt, ipset-telegram.txt, list-google.txt, list-exclude.txt, list-general.txt
- The upstream README identifies the project license as MIT. Review the upstream repository's current license before redistributing modified copies.

The second reference application, https://github.com/CherretGit/zaprett-app, documents a repository-based model for lists, IP sets and strategies, and links to https://github.com/CherretGit/zaprett-hosts-repo. Its application code and strategy packages have not been copied here. No VPN credentials or public VPN server profiles were found in the inspected source files.

## Data freshness and behavior

These are snapshots from the upstream default branch at import time. They can become stale, incomplete or incorrect. The app currently displays them for inspection and search only; it does not apply the lists to live traffic. Do not treat an IP range or domain entry as a reachable server.

DNS presets are separate:
- Cloudflare DoH: https://cloudflare-dns.com/dns-query
- Google Public DNS DoH: https://dns.google/dns-query
- Quad9 Secure DoH: https://dns.quad9.net/dns-query
- Quad9 Unfiltered DoH: https://dns10.quad9.net/dns-query
- Cloudflare Families DoH: https://family.cloudflare-dns.com/dns-query

A DNS-over-HTTPS endpoint resolves DNS queries. It does not provide VPN tunneling or a remote internet exit location.
