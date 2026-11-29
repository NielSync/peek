<div align="center">

# 🔍 Peek

**Your search engine, your results — but every link opens in *your* browser.**

[![Build release APK](https://github.com/NielSync/peek/actions/workflows/build.yml/badge.svg)](https://github.com/NielSync/peek/actions/workflows/build.yml)
![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84)
![UI](https://img.shields.io/badge/UI-Material%20You-6750A4)
![Status](https://img.shields.io/badge/status-open%20source%20·%20public%20soon-blue)

</div>

## 🤔 Why Peek?

Search engine apps (Bing, Yandex…) are browsers in disguise — and when you tap
a result, they trap it in an in-app tab instead of opening your browser. Peek
fixes exactly that:

1. Pick a search engine — privacy-friendly ones first
2. Search, with live suggestions as you type
3. Tap any result → **it opens in your external browser. Every time.**

No trapped tabs. No hunting for "open in browser". Just search, tap, go.

## ✨ Features

- 🛡️ **Privacy-first engines** — DuckDuckGo (default), Brave, SearXNG, Qwant and
  Startpage, each labeled with what makes it private. Google, Bing and Yandex are
  there too, clearly badged as *not private* — your call.
- 💬 **Live suggestions** — type and get suggestions straight from your
  engine, with your recent searches woven in when an engine doesn't offer a
  public suggestion API. You can even mix and match: search with Qwant while
  getting Google's suggestions, if you like.
- ✏️ **Edit-friendly suggestions** — tap the little arrow on a suggestion to
  drop it into the search bar for tweaking instead of searching it outright.
- 🧩 **Home-screen widget** — a clean, transparent, wallpaper-tinted search
  bar. Tap it and Peek opens with the keyboard already up, ready to type.
- 🌍 **Region tools** — tell engines you're browsing from another country
  (GB → US in one tap), no VPN needed. Persistent by default, or reset it
  automatically when you leave the app.
- 🧹 **Session isolation** — third-party cookies are always blocked, and
  cookies, cache and site storage are wiped when you switch engines or leave
  the app. Engines can't see each other, and nothing sticks around.
- 🚫 **Hide AI features** — one toggle, official routes only: DuckDuckGo switches
  to its dedicated no-AI endpoint (no Duck.ai chat) and Google gets plain web
  results with no AI Overviews. Engines without an official route are left
  untouched.
- ⏳ **Loading animation** — a chatbot-style pulsing indicator replaces the blank
  screen while slow result pages render.
- 🎨 **Material You** — dynamic color that follows your wallpaper, full dark
  mode, and a proper Material 3 interface: search bar, switches, cards.
- 🔗 **Link superpowers** — long-press any link to open it externally, copy
  it, or share it.
- 🕒 **Recent searches** — a private, on-device list you can clear or disable
  anytime.

## 🔒 Privacy, in plain words

- Peek has **no ads, no analytics, no accounts, no backend** — there is no
  server collecting anything, because Peek doesn't run one.
- Your settings and search history live only on your device.
- Peek talks **only** to the search engine you picked.
- Engines see a clean session: no cookies carry over between engines or
  between visits.

## 🚀 Getting started

1. Grab the latest APK from the
   [Actions tab](https://github.com/NielSync/peek/actions) — open any green
   run and download the `peek-release-apk` artifact — or build it yourself
   (see the end).
2. Sideload it: tap the APK and allow "install unknown apps" if Android asks.
3. Optional: long-press your home screen → **Widgets** → **Peek** → place the
   search bar.
4. Search, tap, and you're in your browser.

## 📱 Requirements

- Android 8.0 or newer (wallpaper-matching colors arrive on Android 12+)

## 🧰 Tech stack

For the curious — Peek is a small, fully client-side Android app:

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Jetpack Glance** for the home-screen widget
- **Jetpack DataStore** for on-device preferences
- **OkHttp** for the lightweight suggestion lookups
- Android **WebView** for rendering the engine's results page

<details>
<summary>🛠️ Build it yourself</summary>

Requires JDK 17, an Android SDK (compileSdk 36) and Gradle 8.14.3+:

```bash
gradle assembleRelease
```

The APK lands in `app/build/outputs/apk/release/`. Every push to this
repository is built automatically by GitHub Actions.

</details>

## 🗺️ Version history

| Version | Notes |
|---|---|
| 1.12 | Optional "Preload results while typing" mode (off by default) for instant search vs stability |
| 1.11 | Chatbot-style loading animation replaces the blank screen on slow results; Hide-AI locked to official routes only |
| 1.10 | Brave/Bing Hide-AI reverted after on-device testing (experience worse); engine change now loads results in the background with WebView lifecycle hygiene |
| 1.8 | No-AI mode uses the dedicated noai.duckduckgo.com endpoint; WebView render-process crash recovery (no more hung loading after restore) |
| 1.7 | Startpage returns via the Brave-segment URL; "Hide AI features" toggle (DuckDuckGo, Google); widget preview refreshed |
| 1.6 | Package identity renamed to com.nielsync.peek; CI token least-privilege |
| 1.5 | Optional auto-show keyboard on the home screen (at launch and after going home) |
| 1.4 | Settings keeps your session; long-press search icon = home; fill arrow on suggestions; mix-and-match suggestion source |
| 1.3 | Simplified version display — About shows the plain version number |
| 1.2 | About: open-source entry with repository link |
| 1.1 | FAB removed, keyboard/IME fix for AI chat bubbles, dynamic About version |
| 1.0 | Initial release: engines, suggestions, widget, region tools |

Android's internal `versionCode` increments with each release (currently 4)
and is not shown to users.

---

<div align="center">

If Peek saves you a tap, a ⭐ on the repo helps others find it.

</div>
