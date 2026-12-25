# DropDPI

Android network toolkit built with Kotlin and Jetpack Compose.

## Current status
The first UI prototype includes:
- Home dashboard and connection-state preview
- Profile screen
- Editable local DNS, DoH and SOCKS5 server list
- Settings screen
- Custom vector launcher icon

Important: the Start button is currently a UI demonstration. No VPN service, traffic tunnel, DNS resolver or DPI engine is connected yet. Server entries are local UI data and are not contacted.

## Build
Open this project in Android Studio with JDK 17 and Android SDK 35, then run the app configuration.

## Architecture research
The Android project structure and VPN-service approach were reviewed against ByeDPIAndroid: https://github.com/dovecoteescapee/ByeDPIAndroid. That project is GPL-3.0; this prototype does not copy its implementation files. Any future reuse or integration must preserve the applicable license, notices and source-distribution obligations.

## License
The original DropDPI UI prototype is provided under the MIT License. Third-party components retain their own licenses.
