---
name: encrypted-dns-dev
description: Work on the Encrypted DNS Android app (com.encrypteddns.app) and its DNS directory repo. Use for feature work, resolver data changes, Kahf Guard / family protection, firewall and bedtime logic, release builds, or comparing behaviour with the upstream blockads-android project.
---

# Encrypted DNS (com.encrypteddns.app)

Fork lineage of `blockads-android` (GPL-3.0). Keep this app's package
(`com.encrypteddns.app`), naming and Compose style. The upstream project is a
feature reference only: never copy its package names, never put upstream repo,
gist, forum, article or comparison links into app UI or code.

## Repository layout

- `app/` – the phone/tablet app (Kotlin, Compose, Room, Koin, DataStore).
- `encryptedtv/` – independent Android TV app. Do not touch it unless the task
  explicitly targets TV.
- `protonvpn/` – local module used by the phone app.
- `third_party/tunnel.aar` – vendored Go DNS/firewall engine. Its Java API is
  frozen; check `tunnel.Tunnel` with `javap` before assuming a method exists.
- `../DNS-Server-List/data/dns-servers.json` – remote resolver refresh source.
- `keystore/` – release signing material; never print secrets.

## Resolver data rules

Resolver data lives in three places and must stay consistent:

1. `app/src/main/java/com/encrypteddns/app/data/entities/PrivateDnsCatalog.kt`
2. `app/src/main/java/com/encrypteddns/app/data/entities/DnsProvider.kt`
3. `../DNS-Server-List/data/dns-servers.json`

- De-duplicate silently before adding: hostnames case-insensitively, IPs
  exactly. Never add a second copy of a host or IP.
- Verify endpoints before adding: DoT on 853, plain DNS on 53, DoH over HTTPS.
  A host that answers `0.0.0.0` from the local stub resolver is not proof it is
  dead; query a public resolver or DoT with an explicit IP.
- Provider websites are allowed in the catalogue. Article/forum/gist/comparison
  links are not.
- Built-in categories are lowercase in data (`ads`, `security`, `family`, …)
  while `FilterList` constants are uppercase (`CATEGORY_AD`, …). Compare
  case-insensitively. `FilterList.resolvedCategory()` checks the family block
  before security, because lists such as `HaGeZi Fake & Scam` carry the
  `family` category but also match the security name heuristic.
- After data changes run `PrivateDnsCatalogTest`,
  `PrivateDnsCatalogRepositoryTest` and `python scripts/validate.py` in
  `../DNS-Server-List`.

### Kahf Guard tiers (verified live over DoT, port 853)

| Tier | Host | Behaviour |
| --- | --- | --- |
| LOW | `low.kahfguard.com` | adult, gambling, dating, roblox blocked; normal Google |
| MEDIUM | `medium.kahfguard.com` | + SafeSearch (`google` → `216.239.38.120`) |
| HIGH | `high.kahfguard.com` | + YouTube Restricted (`youtube` → `216.239.38.120`) |

- DoH equivalent: `https://<host>/dns-query`.
- Resolver cert CN is `kahfguard.com`; all three tiers answer TLS 1.3.
- `KahfGuardLevel` mirrors this table — do not invent extra tiers.
- Local system DNS on the dev machine returns `0.0.0.0` for every
  `kahfguard.com` name, so verify from a public resolver.

## Kahf Guard feature surface

- Tier switch: writes upstream host + DoH URL, sets protocol to DoT, forces
  SafeSearch/Restricted flags that the tier enforces, restarts the engine.
- Content toggles: `KahfContentFilter` maps each category to one built-in list
  name (`HaGeZi NSFW Adult`, `HaGeZi Gambling`, `HaGeZi Fake & Scam`,
  `HaGeZi Anti-Piracy`, `HaGeZi Social Networks`, `HaGeZi Multi PRO mini`,
  `HaGeZi Threat Intelligence mini`, `HaGeZi DoH VPN Tor Bypass`).
  Toggling a category just enables/disables that list row.
- Bedtime: a global gate inside `FirewallManager.shouldBlock()` – it blocks
  every app, including explicitly allowed ones, while the window is active.
  Setting a bedtime auto-enables the firewall so the engine checker runs.
- Parental PIN: `ParentalPin` salted SHA-256 (constant-time compare). The UI
  locks destructive actions and asks for the PIN through `verifyPin`.
- All labels for the hub are English Compose literals; keep new strings in
  `res/values/` when they need translation.

### HaGeZi filter sources

Base template:
`https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/wildcard/<slug>-onlydomains.txt`

Use `originalUrl` in `app/src/fdroid/assets/preset/default_filters.json` so the
app compiles lists on-device. Verified slugs: `pro.mini`, `tif.mini`, `fake`,
`gambling.medium`, `nsfw`, `social`, `doh-vpn-proxy-bypass`, `anti.piracy`,
`urlshortener`, `nosafesearch`. Never remove duplicates from this file unless
the user asks; entries are curated.

## Firewall architecture

- The firewall is DNS-level: the Go engine asks `FirewallChecker` for a
  package/UID decision per query. There is no packet-level LAN rule support in
  the vendored AAR, so `FirewallRule.blockLan` / `getLanBlockedPackages()` are
  data-only today.
- `FirewallManager` keeps a `ConcurrentHashMap` cache with an identity check so
  rule updates reload cheaply. `hasActiveRules()` decides whether the engine
  checker is enabled — it must return true for prompt mode and for bedtime.
- Schedules are Monday-first bitmasks (`scheduleDays`) plus optional per-day
  windows (`scheduleDayOverrides`, encoded by `FirewallScheduleTimes` as
  `0=08:00-12:00|1=22:00-06:00`). Overnight windows belong to the day they
  started on.
- Newly installed apps: `NewAppFirewallMonitor` registers
  `ACTION_PACKAGE_ADDED` dynamically from the Application class (manifest
  receivers are not delivered for implicit broadcasts on Android 8+) and inserts
  a default-deny rule when both `firewallEnabled` and `firewallBlockNewApps`
  are on.
- Bedtime is *not* a firewall rule row; it is injected into the manager from
  preferences (`setBedtime`) and recreated on every engine start.

## Room / database

- `AppDatabase` has `exportSchema = true`; every entity change needs:
  version bump, a `MIGRATION_x_y` using raw SQL, and inclusion in
  `ALL_MIGRATIONS`.
- Column defaults matter: Room validates the actual schema against the entity,
  so migrations must use `NOT NULL DEFAULT …` matching the Kotlin defaults.
- Firewall schema history: 19→20 `blockRoaming`, 20→21 `blockLan`, 21→22
  `scheduleDays` + `scheduleDayOverrides`. Current version is 22.

## Wiring conventions

- Preferences: a small class per feature (`KahfGuardPreferences`,
  `VpnSecurityPreferences`, …) created in `AppPreferences` and exposed as a
  `val`; add matching `Flow` getters and `suspend` setters there.
- DI: Koin singletons and `viewModel { … }` factories live in
  `app/src/main/java/com/encrypteddns/app/di/AppModule.kt`.
- Navigation: navigation3 `NavKey` objects in `ui/data/NavigationKey.kt`, then
  `entry<Key> { … }` in `ui/HomeApp.kt`. Pass callbacks down from `HomeApp`,
  keep `showBottomBar` false for detail screens.
- After changing engine-relevant prefs call
  `ServiceController.requestRestart(context)` only when the tunnel is running.
- No third-party telemetry. Upstream's opt-in Sentry metrics
  (`AnalyticsTracker`) are intentionally not ported.

## UI invariants (learned from on-device bugs)

- **One settings row per value.** Settings exposes exactly one DNS row
  ("DNS Server"). The verified DoT directory ("Private DNS") is a sub-screen
  opened from inside the DNS Server screen (`PrivateDnsDirectoryCard`), never a
  second Settings row rendering the same upstream. Two rows that edit the same
  `upstreamDns` preference are a bug, even if their screens differ.
- **Multiple shortcuts are fine, duplicate settings are not.** A feature may have
  more than one entry point (Settings row + home quick-action tile), but each
  setting/value must be displayed and edited in exactly one place.
- **The home hero always starts with protection state.** `HomeStatusHeader`
  ("Protected"/"Unprotected" + power button) is the first content of
  `heroContent` in `HomeScreen`. Feature promos such as Kahf Guard live in the
  Quick Actions card or Settings, never as a card above the hero.
- Kahf Guard status in Settings is derived from the active upstream via
  `KahfGuardLevel.fromHost(upstreamDNS)` — never from a second stored value.
- `app/src/test/java/com/encrypteddns/app/ui/SettingsProtectionInvariantTest.kt`
  enforces these invariants at the source level. Keep its file paths in sync when
  moving screens, and extend it instead of relying on memory.

## Comparing with upstream

`pass-with-high-score/blockads-android` is the reference. Fastest workflow:

```powershell
# once per session
Invoke-WebRequest -Uri 'https://codeload.github.com/pass-with-high-score/blockads-android/zip/refs/heads/main' -OutFile up-repo.zip
Expand-Archive up-repo.zip -DestinationPath up-repo
```

Then diff the file lists, normalising
`app/src/main/java/app/pwhs/blockads/` → `app/src/main/java/com/encrypteddns/app/`.
Do not blindly port: check that the vendored `tunnel.aar` exposes the required
`tunnel.Tunnel` methods with `javap`.

## Build & test

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-24'
$env:JAVA_HOME_21_X64='C:\Users\Tanzir\AppData\Local\Temp\opencode\jdk21\jdk-21.0.13.1+2'
$env:ANDROID_HOME='C:\Users\Tanzir\AppData\Local\Temp\opencode\android-sdk'
& 'C:\Users\Tanzir\AppData\Local\Temp\opencode\gradle\gradle-9.4.1\bin\gradle.bat' --no-daemon -p . <task>
```

- Flavours: build one at a time (8 GB RAM). `assembleFdroidDebug` for a compile
  check, `assembleGithubRelease` for the shipped APK
  (`app/build/outputs/apk/github/release/app-github-universal-release.apk`).
- The full unit-test suite can exceed the timeout; run targeted filters, e.g.
  `:app:testFdroidDebugUnitTest --tests 'com.encrypteddns.app.service.FirewallManager*'`.
- Verify a release APK with
  `android-sdk/build-tools/<ver>/aapt2.exe dump badging` and `apksigner.bat verify --print-certs`.
- Bump `versionCode`/`versionName` in `app/build.gradle.kts` for every release;
  package the APK plus source/bundle zips under `dist/`.

## Gotchas

- PowerShell has no heredoc; write Python scripts to files instead of long
  `-c` one-liners with quotes.
- Gradle compiles from a snapshot: do not edit resources while a build is
  running or you get stale `R` errors.
- `GoTunnelAdapter` error lines use `Timber`; keep new logging there and never
  log domains or package names at info level.
- `Fab`-style floating bottom bar padding comes from
  `LocalFloatingBottomBarPadding`; add it to LazyColumn bottom padding.
