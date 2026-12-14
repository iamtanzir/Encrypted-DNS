# Project rules for coding agents

## Resolver / DNS directory data

- Resolver data lives in three places and must stay consistent:
  - `app/src/main/java/com/encrypteddns/app/data/entities/PrivateDnsCatalog.kt` (DoT/DoH directory used by Private DNS)
  - `app/src/main/java/com/encrypteddns/app/data/entities/DnsProvider.kt` (built-in plain / DoH provider list)
  - `../DNS-Server-List/data/dns-servers.json` (remote refresh source; only `dot`, `doh`, `dot+doh` entries are valid there)
- **Always de-duplicate before adding anything.** Check hostnames case-insensitively and IP addresses exactly across all three files. A hostname or IP that already exists must be reused/updated, never added a second time. Do not wait for the user to ask for this. Do the check silently and do not report "duplicate removed" on every change; only mention duplicates if they actually required a decision.
- Verify an endpoint works before adding it: DoT on port 853, plain DNS on port 53, DoH over HTTPS. Do not add dead services.
- Provider websites are allowed. Never put upstream article, forum, gist or comparison-site links in the app UI; encode the information directly in code instead.
- Keep categories consistent with the existing lowercase built-in categories (`security`, `ads`, `annoyances`, ...).
- After data changes run:
  - the duplicate check (no duplicate provider ids, hostnames or IPs)
  - `PrivateDnsCatalogTest` and `PrivateDnsCatalogRepositoryTest`
  - `python scripts/validate.py` in `../DNS-Server-List`

## Kahf Guard / family protection

- Tiers are fixed by the resolver: `low.kahfguard.com`, `medium.kahfguard.com` (SafeSearch), `high.kahfguard.com` (SafeSearch + YouTube Restricted). Never invent extra tiers; `KahfGuardLevel` must match this table exactly.
- DoH equivalent is `https://<tier-host>/dns-query`. The resolver certificate is issued for `kahfguard.com` on DoT port 853.
- Content categories map to the bundled HaGeZi lists by exact list name in `KahfContentFilter`; toggling a category only enables/disables that list row.
- Bedtime is a global pause inside `FirewallManager.shouldBlock()`, not a per-app rule. It must also make `hasActiveRules()` true, otherwise the engine firewall checker stays off.
- The parental PIN is salted SHA-256 and is verified before any destructive Kahf Guard action. Never log the PIN, salt or hash.
- Do not add website, store, promo, upstream repo or gist links to the app UI for these features.

## UI structure

- One settings row per value. Settings has a single "DNS Server" row; the verified DoT directory ("Private DNS") is opened from inside that screen (`PrivateDnsDirectoryCard`), not as a second Settings row showing the same upstream.
- Multiple navigation shortcuts are fine, duplicate settings surfaces are not: never render the same preference value in two Settings rows.
- The home hero must start with the protection state (`HomeStatusHeader`). Feature promos such as Kahf Guard go to the Quick Actions card or Settings, never above the hero.
- Kahf Guard status in Settings comes from `KahfGuardLevel.fromHost(upstreamDNS)`; do not add a second stored "level" value.
- `SettingsProtectionInvariantTest` guards these rules; extend it when changing Settings or the home hero.

## Firewall

- The firewall is DNS-level (Go engine `FirewallChecker`). `FirewallRule.blockLan` has no packet-level implementation in the vendored `third_party/tunnel.aar`; do not claim it works.
- Per-day schedules are Monday-first bitmasks (`scheduleDays`) with optional `scheduleDayOverrides` text windows encoded by `FirewallScheduleTimes`.
- `NewAppFirewallMonitor` must keep using a dynamically registered `ACTION_PACKAGE_ADDED` receiver started from the Application class.

## Room schema

- `AppDatabase` exports its schema. Every entity change needs a version bump, a `MIGRATION_x_y` with explicit SQL, and registration in `ALL_MIGRATIONS`.
- Migrations must add columns with `NOT NULL DEFAULT <value>` matching the Kotlin default.
- Current database version: 22 (firewall: `blockRoaming` 20, `blockLan` 21, `scheduleDays`/`scheduleDayOverrides` 22).

## Upstream reference

- `pass-with-high-score/blockads-android` is the GPL feature reference. Port behaviour, not identity: keep `com.encrypteddns.app`, our file layout and our Compose style.
- Before porting anything engine-related, confirm the vendored `tunnel.aar` exposes the needed `tunnel.Tunnel` method (use `javap`). If it does not, skip or reimplement without the engine.
- No third-party telemetry: upstream's opt-in Sentry metrics are intentionally not part of this app.
- Detailed working notes live in `.agents/skills/encrypted-dns-dev/SKILL.md`.

## Build / release

- The Android TV module (`encryptedtv`) is a separate app. Do not change it unless the task explicitly targets TV.
- Build flavors one at a time (the machine has limited RAM): `assembleFdroidDebug`, then `assembleGithubRelease`.
- Bump `versionCode`/`versionName` in `app/build.gradle.kts` for every shipped release.
- Prefer targeted unit tests (`--tests 'com.encrypteddns.app.service.FirewallManager*'`) because the full suite can exceed the command timeout.
- Do not edit resources while a Gradle build is running; the Kotlin compile snapshots generated `R` and reports stale unresolved references.
