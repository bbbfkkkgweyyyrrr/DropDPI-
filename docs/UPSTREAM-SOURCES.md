# Upstream references

## Interface reference

- https://github.com/CherretGit/zaprett-app
- License declared by upstream: GNU General Public License v3.0.
- The current DropDPI revision uses the repository as a reference for navigation, status cards and settings organization. It does not contain copied upstream Kotlin sources, native libraries or DPI-circumvention code.

## Removed data imports

The previous DropDPI revision included domain and IP/CIDR catalog snapshots imported from https://github.com/mark3543634/Zapret-Android. They were removed from the application because catalog entries are not VPN endpoints and the app did not apply them to live traffic.

## Important distinction

DNS resolvers, IP lists and domain lists are not VPN servers. Importing a configuration file into the app also does not establish a tunnel. A real VPN connection requires an implemented compatible transport, Android VPN lifecycle integration, valid user-authorized configuration and testing on a device.
