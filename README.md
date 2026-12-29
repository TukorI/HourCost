# HourCost — Impulse-Buy Cooling Vault („Eisfach“)

**HourCost** is a privacy-first, 100% offline Android app built with Kotlin & Jetpack Compose. Before giving in to an impulse purchase, put it on ice (*„kaltstellen“*): HourCost converts the price into **real work hours & workdays** (using either your net hourly wage or your *brutally honest free disposable hourly wage* after fixed costs and commute time), cools it down with a live countdown, and nudges you with dry anti-consumerist humor toward calm, regret-free decisions.

> Zero accounts · Zero tracking · Zero internet permission · Cloud backup disabled · 100% FOSS dependencies

---

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="22%" alt="Freezer (Light)" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="22%" alt="Stats & Eco-Karma" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="22%" alt="Honest Hourly Wage Calculator" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="22%" alt="Freezer (Obsidian Dark)" />
</p>

---

## Features

### 1. Real & „Brutal ehrlicher“ Hourly Wage Calculator
- Set your direct net hourly wage (`€`, `CHF`, or `$`), **or** calculate your *frei verfügbarer Stundenlohn* (free disposable hourly rate):
  ```text
  free_monthly = monthly_net - monthly_fixed_costs
  total_hours_per_month = (weekly_work_hours + daily_commute_hours * work_days_per_week) * 4.3333
  free_hourly_rate = free_monthly / total_hours_per_month
  ```
- Every item converts its price into exact work hours/minutes (`Std.` / `Min.`) plus workday equivalents (`Arbeitstage`, calculated using your actual daily working hours in free-income mode) paired with dry work-time roasts.

### 2. Live Cooling Vault („Eisfach“ · 24h / 48h / 72h / 7d / 14d / 30d + Custom)
- Choose preset cooling periods (`24h`, `48h`, `72h`, `7 days`, `14 days`, `30 days`) or set any **custom duration (1–30 days)** for bigger purchases.
- **Subscription Trap Mode („Abo-Falle-Modus“):** Toggle monthly subscription mode when chilling an impulse (e.g. `14.99 €/mo`) to immediately see the **annual cost (`× 12`)** and annual life hours — marked clearly with a `SUB/YR` / `ABO/JAHR` badge across the freezer, details, and stats.
- Custom Jetpack Compose `Canvas` countdown ring with a live `JetBrains Mono` timer (automatically throttles background ticks when no countdown is active to save battery).
- Tag each impulse with a **category** (*Tech*, *Fashion*, *Home*, *Hobby*, *Other*), **trigger mood** (*Sale Rush*, *Self-Treat*, *Dopamine Dip*, *Gadget Hype*, *Real Need*), optional product link, and a note to your future self.
- **Full inline editing** of title, price, subscription toggle, category, trigger mood, link, and note.
- **Cooling guard & flexible actions:** extend any cooldown by `+24h`, get a gentle confirmation dialog before buying early, send archived items back into the cooling vault, or reverse decisions/deletions immediately via the **Undo Snackbar**.

### 3. Direct Share Receiver (`ACTION_SEND`)
- Share product links directly from your browser or shopping apps (optimized for **Amazon**, **Geizhals**, **Idealo**, Chrome, Firefox, and more) via **Share → HourCost**.
- Automatically cleans shop boilerplate, extracts product names even from pure Amazon/Geizhals/Idealo URLs, and detects any included price (supporting German and international formats such as `1.299 €`, `1.249,50 €`, `49,-`, and `€ 24.50`).
- Open saved links back in your browser or shopping app anytime — without HourCost ever needing `INTERNET` permission.

### 4. Local Reminders & 7-Day Reality Check („7-Tage-Beichtstuhl“)
- Offline `WorkManager` notifications alert you when an item has thawed and again 7 days after your decision.
- Transparent Android 13+ notification permission check directly in the settings switch.
- **7-Day Reality Check:** One week after skipping or buying an item, HourCost asks whether you still miss it or whether the purchase was actually worth your life time — feeding your personal regret and „never missed“ statistics.

### 5. Decision Archive, Search, Streaks & Eco-Karma („Bilanz“)
- Overview of **total money saved**, **life hours rescued**, **total spent**, **resistance rate (`%`)**, and active **resistance streak**.
- Detects your **top impulse trigger** across all entries.
- Full-text **search** and status filters (*All*, *Skipped*, *Bought*) across your history.
- **Eco & Anti-Consumer Karma:** estimates avoided CO₂ and packaging plastic from skipped purchases and unlocks milestone badges (*Minimalist*, *Dopamine Boss*, *Ad-Immune*).

### 6. Home-Screen Widget
- Native `AppWidgetProvider` widget displaying your saved total (respecting Incognito Mode) and live thawed/cooling item counts.
- Automatically refreshes when items change or thaw, with a 1-tap **`+ Put on ice` / `+ Kaltstellen`** shortcut straight into the add sheet.

### 7. Incognito Mode, Savings Goal & Portable Backups
- **Incognito Mode:** One-tap privacy mask across the Vault, Detail Sheet, Archive, Supporter Card, and Home-Screen Widget — hides monetary amounts, hourly wage, goal percentages, and derived work times.
- **Savings Goal:** Track how every skipped impulse buy fills a meaningful real-life goal via a live progress bar on the hero card.
- **JSON Backup Export & Import:** Full portable backup of items (including subscription flag) and settings via Android's Storage Access Framework (SAF), with automatic **duplicate detection** on import and schema/timestamp sanitization.
- **CSV Spreadsheet Export:** Export all items (including subscription flag, work minutes, and 7-day reflection answers) with automatic spreadsheet formula-injection protection.

### 8. FOSS-Friendly Supporter Extras (Buy Me a Coffee)
- Voluntary external donation link ([buymeacoffee.com/tukori](https://buymeacoffee.com/tukori)) accompanied by a satirical *Developer Coffee ROI* calculation (no `INTERNET` permission, no Google Play Billing, no tracking).
- Honor-system unlock enables 3 additional vault color palettes (*Sage*, *Cobalt*, *Amber* alongside default *Graphite*) and the per-category savings & spending breakdown in the archive.

> **Languages:** Full **English (`en-US`)** and **German (`de-DE`)** localization — automatically matching your Android system language, including Fastlane store listings (`fastlane/metadata/android/{de-DE,en-US}`).

---

## Privacy & Security

- **100% offline:** Zero `INTERNET` permission in `AndroidManifest.xml`.
- **On-device only:** Local Room database & DataStore preferences with `android:allowBackup="false"` so your data is never silently synced to cloud backups.
- **Security Policy:** See [`SECURITY.md`](SECURITY.md) for supported versions and private vulnerability reporting.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (adaptive `NavigationBar` on phones / `NavigationRail` on tablets & foldables, rotation-safe state preservation)
- **Typography:** Plus Jakarta Sans · JetBrains Mono (bundled locally in `res/font/`)
- **Persistence:** Room (SQLite with explicit migrations) + DataStore Preferences
- **Background Work:** AndroidX WorkManager
- **Widget:** Native `AppWidgetProvider` (`RemoteViews`)

---

## F-Droid, IzzyOnDroid & GitHub Releases

All proprietary Google Services, Firebase, Play Services, and Secrets dependencies are removed, and `dependenciesInfo` is disabled for both APKs and AABs.

- **Signed Release APKs (IzzyOnDroid-ready):** Pushing a Git tag `v*` triggers `.github/workflows/android-ci.yml`, which runs unit tests, builds a signed release APK (`HourCost-v*.apk`) using repository secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`), and attaches it to the GitHub Release.
- **F-Droid metadata starter recipe:**

```yaml
Categories:
  - Money
License: MIT
SourceCode: https://github.com/Tukorl/HourCost
IssueTracker: https://github.com/Tukorl/HourCost/issues
AutoName: HourCost

RepoType: git
Repo: https://github.com/Tukorl/HourCost.git

Builds:
  - versionName: 1.3.0
    versionCode: 3
    commit: v1.3.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.3.0
CurrentVersionCode: 3
```

---

## Building & Testing

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

---

## License

[MIT](LICENSE)
