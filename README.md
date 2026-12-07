<div align="center">
  <img src="docs/icon.png" width="132" height="132" alt="Encrypted DNS">
  <h1>Encrypted DNS</h1>
  <p><strong>Encrypted DNS</strong> is a free, open-source, system-wide ad and tracker blocker for Android.</p>
  <p>DNS filtering through a local VPN or a root proxy — no root required, no account, no telemetry, no data collection.</p>
  <p>Built with Jetpack Compose and Material 3.</p>
</div>

---

## Features

- **Two routing modes** — system-wide blocking through Android `VpnService` (no root) or a root proxy using `iptables` redirection.
- **DNS filtering engine** — every query is matched against compressed Trie/Bloom filters in memory, so blocking is instant and offline.
- **Encrypted DNS** — DNS-over-HTTPS, DNS-over-TLS, DNS-over-QUIC and Oblivious DoH resolvers, with automatic fallback.
- **HTTPS filtering** — optional userspace TCP/IP stack with per-app MITM for browsers, cosmetic CSS and JS scriptlet injection.
- **Filter management** — many built-in lists (StevenBlack, AdGuard DNS, EasyList and more), region-aware defaults, and custom filter URLs compiled on-device.
- **Scheduled updates** — refresh filter lists every 6 / 12 / 24 / 48 hours.
- **Live query log** — searchable, filterable, per-app attribution, and one-tap block/allow rules.
- **Security lists** — phishing, malware and malvertising domains are blocked separately from ads.
- **Per-app control** — exclude selected apps from filtering or from the VPN.
- **Custom rules** — block or allow domains, wildcards and whole apps; 280+ domain passthrough list keeps banking and payment apps working.
- **Quick Settings tile & home screen widget** — toggle protection without opening the app.
- **Backup & restore** — export and import all settings.
- **Material 3 theming** — dark / light / system, Material You dynamic color and 7 accent colors.
- **Multi-language** — English, Vietnamese, Japanese, Korean, Chinese, Thai, Spanish, French, German, Russian and more.
- **Auto-start on boot** and auto-reconnect.

Everything runs locally. No analytics, no ads, no accounts.

---

## How it works

Encrypted DNS starts a local VPN interface (or installs an `iptables` redirect in root mode) and resolves DNS
queries itself. Each query is checked against the enabled filter lists using a memory-efficient trie; matches are
answered locally with `0.0.0.0`/`::`, while everything else is forwarded to the encrypted upstream resolver you
selected. Only DNS metadata is inspected — page content and traffic never leave the device.

When HTTPS filtering is enabled, a userspace TCP/IP stack terminates the browser's TCP flows, attributes them to
the owning app UID, and only intercepts flows from apps you selected. Certificate-pinned apps and the curated
passthrough list bypass interception.

---

## Build from source

### Requirements

- [Android Studio](https://developer.android.com/studio) Ladybug or newer (or just the Android SDK command-line tools)
- JDK 17 or newer (JDK 21 recommended)
- Android SDK **37.1** platform with **build-tools 36+**
- *(optional)* Go 1.23+ and `gomobile` — only needed if you want to rebuild the native tunnel

### Steps

1. Clone the repository:
   ```bash
   git clone https://github.com/iamtanzir/Encrypted-DNS.git
   cd Encrypted-DNS
   ```
2. Point Gradle at your SDK (`local.properties`):
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
3. Build a debug APK:
   ```bash
   ./gradlew assembleGithubDebug
   ```
   or the F-Droid-flavoured variant:
   ```bash
   ./gradlew assembleFdroidDebug
   ```
4. A signed release build requires your own keystore:
   ```bash
   ./gradlew assembleGithubRelease
   ```

The prebuilt native tunnel (`third_party/tunnel.aar`) is committed, so no Go toolchain or NDK download is needed
for a normal build. The Android TV companion app lives in `encryptedtv/` and builds with `assembleDebug`.

### Project layout

| Path | Purpose |
| --- | --- |
| `app/` | Phone/tablet application (UI, VPN service, DNS engine, filters) |
| `encryptedtv/` | Android TV interface |
| `protonvpn/` | Proton VPN WireGuard profile importer |
| `rules/` | Browser cosmetic/scriptlet rules bundled with the app |
| `third_party/tunnel.aar` | Prebuilt Go tunnel (gVisor netstack + filter compiler) |

---

## Privacy

- No analytics SDKs. Optional crash logs are stored only on your device and are never uploaded.
- Filter lists and settings are stored only on your device.
- Settings backup is a local file that you export yourself.
- The app never proxies or inspects your traffic beyond DNS answers (and HTTPS filtering only when enabled).

---

## License

Licensed under the **GNU General Public License v3.0**. You may use, study, modify and redistribute this
software under the terms of that license. See [LICENSE](LICENSE) for the full text, and [NOTICE](NOTICE) for
attribution of the original work this project is based on.

Because this is a GPLv3 application, the complete corresponding source is published in this repository.

---

## Credits

- Original application design and code: **Nguyen Quang Minh** — thank you for releasing it under the GPL.
- Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Koin](https://insert-koin.io/),
  [Compose Destinations](https://github.com/raamcosta/compose-destinations) and a Go-based tunnel
  (gVisor netstack, tun2socks).
- Filter lists are maintained by their respective communities (StevenBlack, AdGuard, EasyList, ABPindo and others).
