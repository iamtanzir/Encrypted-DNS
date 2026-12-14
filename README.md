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
- **Private DNS directory** - an Android Private DNS-style screen (Off / Automatic / provider hostname) with 90+ live-verified DoT resolvers, searchable, filterable, with per-resolver latency testing, hostname copy, in-app refresh, a diagnostics interference score, one-tap AutoFix, a today activity feed and grouped blocklist management. It is opened from **Settings → DNS Server**, so Settings has a single DNS entry.
- **Kahf Guard family protection** - one-tap Low / Medium / High tiers on the Kahf Guard resolver, enforced SafeSearch and YouTube Restricted Mode, content categories (adult, gambling, scams, piracy, social, ads, malware, bypass), a nightly bedtime pause and a parental PIN. Opens from Home quick actions and **Settings → Protection**, so it never covers the protection status.
- **App firewall** - per-app Wi-Fi / mobile / roaming blocking with day-of-week schedules, per-day time windows, an ask-when-an-app-connects prompt and default-deny for newly installed apps.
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

### Private DNS

**Settings → DNS Server → Private DNS directory** mirrors Android's own Private DNS screen: choose **Off**, **Automatic** (Cloudflare DoT)
or **Private DNS provider hostname** and type any DoT hostname. Below the mode switch there is a searchable
directory of 90+ live-verified resolvers, filterable by *encrypted*, *no filtering*, *ad blocking*, *family safe*
and *security*. Tapping a DoT row applies that hostname inside the app's VPN, so it works without root and
without changing the system-wide Private DNS setting.

The screen is organised into four tabs:

- **Servers** — the speed-sorted resolver browser. Cards show brand avatars, DoT/DoH badges, filter tags, the
  active-resolver highlight and a live connectivity overview with health checks.
- **Activity** — today's query counters (queries, blocked, security blocks, apps) plus a filterable feed
  (*all / blocked / allowed / security*) built from the on-device DNS log.
- **Diagnostics** — a single 0-100 interference score with per-step checks: internet reachability, DNS resolution,
  the real DoT handshake, the protection tunnel, Android Private DNS and enabled blocklists.
- **Protection** — blocklist management grouped by security, ads, privacy, social, regional and other. Entire
  groups or individual lists can be toggled, with active list and domain counters plus source/licence notes.

- **AutoFix** — one tap tests a shortlist of resolvers, applies the fastest working DoT host, verifies the
  handshake and records every profile attempt. It runs from the Diagnostics tab and never touches data.
- **Speed test** — tap *Test speeds* to measure the real DNS-over-TLS handshake (port 853) for every DoT resolver.
  Each row shows its latency, individual times can be retested, and *Fastest first* reorders the list.
- **Copy & system detection** — the copy button puts a hostname on the clipboard for Android's system Private DNS
  screen, and the app reads `private_dns_mode` / `private_dns_specifier` to show whether that exact resolver is
  already active system-wide.
- **In-app refresh** — the refresh action downloads the latest provider directory, validates every hostname,
  merges local extras (such as the Kahf Guard Low/Medium/High levels), caches it on device and keeps the previous
  list if the network or payload is unavailable.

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

## Originality and licensing note

Ideas themselves are not copyrightable. DNS filtering, VPN-based routing, trie/bloom
matching and similar techniques are general software concepts used by many independent
projects, and two programs solving the same problem can legitimately arrive at similar
approaches, architecture, or idiomatic Android/Kotlin patterns. Resemblance of concepts
or of commonplace techniques does not, by itself, imply copying.

This project is released under the GPLv3. Where it builds on GPL-licensed work, that
lineage is credited in the Credits section below and in [NOTICE](NOTICE), and the license
is complied with in full — including publishing the complete corresponding source. No
proprietary code is included, and third-party components are listed in NOTICE under
their own licenses.

The "Encrypted DNS" name and logo are this project's own branding and are not affiliated
with any upstream project.

If you believe any part of this repository infringes your rights, please contact the
maintainer with specifics so the matter can be reviewed and corrected promptly.

---

## Credits

- Design and Code Inspired by **NQM** — thank you for releasing it under the GPL.
- Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Koin](https://insert-koin.io/),
  [Compose Destinations](https://github.com/raamcosta/compose-destinations) and a Go-based tunnel
  (gVisor netstack, tun2socks).
- Filter lists are maintained by their respective communities (StevenBlack, AdGuard, EasyList, ABPindo and others).
