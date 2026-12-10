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

## Build / release

- The Android TV module (`encryptedtv`) is a separate app. Do not change it unless the task explicitly targets TV.
- Build flavors one at a time (the machine has limited RAM): `assembleFdroidDebug`, then `assembleGithubRelease`.
- Bump `versionCode`/`versionName` in `app/build.gradle.kts` for every shipped release.
