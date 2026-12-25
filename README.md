# DropDPI

Android network toolkit built with Kotlin and Jetpack Compose.

## Current status
The initial Android project includes:
- Home dashboard, profiles, server list and settings screens
- Custom vector launcher icon
- Built-in catalog of provider-documented DNS-over-HTTPS resolvers (Cloudflare, Google Public DNS, Quad9 and Cloudflare Families)
- Manual server entry and removal
- GitHub Actions workflow for a Gradle debug build

**Important:** this is still an early prototype. The Start button is a UI demonstration. There is no VPN tunnel, DPI engine, live resolver health check, or persistent profile storage yet. DNS entries are official public resolver endpoints, not VPN/proxy servers, and their availability is not guaranteed from every network.

## Build
Open this project in Android Studio with JDK 17 and Android SDK 35, then run the app configuration. CI is configured in `.github/workflows/android-ci.yml`; check the Actions tab for the result of the first run.

## Research and licenses
Architecture references and provider documentation are listed in [docs/RESEARCH.md](docs/RESEARCH.md). External projects are references only; their code has not been copied into this repository. Check each project's license before any future reuse.

## License
The original DropDPI UI prototype is provided under the MIT License. Third-party components retain their own licenses.
