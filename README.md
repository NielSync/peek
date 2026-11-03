# Peek — search privately, open outside

Peek is a small Material You Android app that fixes a simple annoyance: search
engine apps trap every link you tap inside their own in-app tabs. In Peek, the
results come from your chosen engine, but tapping any link hands it straight to
your external browser.

## Features

- **7 engines, privacy-first** — DuckDuckGo (default), Brave, SearXNG and Qwant,
  plus Google, Bing and Yandex (badged *not private*)
- **Live search suggestions** from each engine's own suggestion API, with a
  recent-searches fallback for engines without a public API
- **External-browser guarantee** — any link leaving the engine's own domain is
  opened via an `ACTION_VIEW` intent; long-press a link for open / copy / share
- **Session isolation** — third-party cookies are always rejected, first-party
  cookies live for one session only, and cookies, cache and site storage are
  wiped on engine switch and on exit
- **Region tools** — one universal region override (no VPN needed), applied
  through each engine's own URL parameters; persistent by default or
  per-session
- **Material You** — dynamic color, full dark mode, M3 search bar / switches /
  cards, adaptive launcher icon with a themed-icon (monochrome) layer
- **Home-screen widget** — transparent, monet-tinted frosted search bar
  (Jetpack Glance) that opens Peek with the keyboard already raised

## Building

Requires JDK 17 and an Android SDK (compileSdk 36).

```bash
gradle assembleRelease
```

APK output: `app/build/outputs/apk/release/app-release.apk`, signed with the
debug keystore for easy sideloading. The project intentionally ships no Gradle
wrapper — use Gradle 8.14.3+ (AGP 8.12.1, Kotlin 2.2.20).

## CI

`.github/workflows/build.yml` builds the release APK on **every push** (and on
demand via `workflow_dispatch`), then uploads it as a workflow artifact.

## No backend

Peek is fully client-side. It talks only to the search engines you choose and
stores preferences locally (Jetpack DataStore) — no servers, no accounts, no
analytics, no tracking of its own.

## Version history

| Version | Notes |
|---|---|
| 1.3 | Simplified version display — About shows the plain version number |
| 1.2 | About: open-source entry with repository link |
| 1.1 | FAB removed, keyboard/IME fix for AI chat bubbles, dynamic About version |
| 1.0 | Initial release: engines, suggestions, widget, region tools |

Android's internal `versionCode` increments with each release (currently 4)
and is not shown to users.
