# HourCost — 72h Impulse-Buy Cooling Vault

**HourCost** is a privacy-first, 100% offline Android app built with Kotlin & Jetpack Compose. Before buying something impulsively, park it in the vault: HourCost converts the price into **real work hours** (using either your net hourly rate or your *free disposable hourly rate* after fixed costs and commute time), cools it down with a live countdown, and helps you make calm, regret-free decisions.

> Zero accounts · Zero tracking · Zero internet permission · 100% FOSS dependencies

---

## Features

- **Real & „Free“ Hourly Wage Calculator**
  - Direct net hourly rate input (`€`, `CHF`, or `$`), **or** calculate your honest *frei verfügbarer Stundenlohn*:
    ```text
    free_monthly = monthly_net - monthly_fixed_costs
    total_hours_per_month = (weekly_work_hours + daily_commute_hours * work_days_per_week) * 4.3333
    free_hourly_rate = free_monthly / total_hours_per_month
    ```
  - Every item converts its price into exact work hours/minutes (`Std.` / `Min.`) plus 8-hour workday equivalents (`Arbeitstage`) in the add and detail views.
- **Live Cooling Vault (24h / 48h / 72h / 7 days)**
  - Custom Compose `Canvas` countdown ring with a live second-accurate `JetBrains Mono` ticker.
  - Capture trigger moods (e.g. *Angebot / FOMO*, *Belohnung*, *Stress / Langeweile*), categories, optional product links, and notes to your future self.
  - Edit parked items inline (title, price, note), extend cooldowns (`+24 Std.`), get a gentle cooling-guard confirmation when buying early, or undo decisions/deletions via Snackbar.
- **Direct Share Receiver (`ACTION_SEND`)**
  - Share any product URL or text straight from a browser or shopping app into **HourCost** — title, link, and detected price are pre-filled automatically.
- **Offline Reminders (`WorkManager`)**
  - Optional local notifications when an item finishes cooling off and 7 days later for your reflection check.
- **7-Day Regret Check („Reue-Check“), Search & Streak**
  - One week after deciding, HourCost asks whether you still miss a skipped item or whether a purchase was genuinely worth it — feeding your personal decision archive, search, resistance rate & streak, and top trigger insight.
- **Home-Screen Widget**
  - Shows total money saved (respecting Discreet Mode) and active vault count with a 1-tap **+ Parken** shortcut.
- **Discreet Mode, Savings Goal & Portable Backups**
  - Hide monetary values across the Vault, Detail Sheet, Archive, and Widget with one tap.
  - Optional savings goal progress bar filled by every skipped impulse buy.
  - Full **JSON backup export & import** (settings + items) plus **CSV spreadsheet export**.
- **F-Droid-Friendly Supporter Extras (Buy Me a Coffee)**
  - External browser donation link via **Buy Me a Coffee** (no `INTERNET` permission, no Google Play Billing, no tracking).
  - Honor-system one-time unlock (`Einmal-Freischaltung`) adds 3 extra vault color palettes (*Salbei*, *Ozean*, *Kupfer*) and per-category breakdown analytics in the archive.

> Note: The in-app UI is currently in German (`de-DE`).

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (adaptive `NavigationBar` / `NavigationRail`)
- **Typography:** Plus Jakarta Sans · JetBrains Mono (bundled locally in `res/font/`)
- **Persistence:** Room (SQLite with explicit schema migrations) + DataStore Preferences
- **Background Work:** AndroidX WorkManager
- **Widget:** Native `AppWidgetProvider` (`RemoteViews`)

---

## F-Droid & GitHub Publishing

All proprietary Google Services, Firebase, Play Services, and Secrets plugins/dependencies have been removed. `dependenciesInfo` is disabled for both APKs and AABs, `fastlane/metadata/android/` listings (`de-DE` and `en-US` including 512×512 icon, 1024×500 feature graphic, and changelogs), GitHub Actions CI, and an MIT `LICENSE` are included.

### Steps to submit to F-Droid

1. Push your repository to GitHub and create a Git tag `v1.0.0`.
2. Add phone screenshots under `fastlane/metadata/android/de-DE/images/phoneScreenshots/` and `en-US/images/phoneScreenshots/`.
3. Open a request / Merge Request on `gitlab.com/fdroid/fdroiddata` using this starter metadata recipe (replace `<your-username>` and `<your-repo>`):

```yaml
Categories:
  - Money
License: MIT
SourceCode: https://github.com/<your-username>/<your-repo>
IssueTracker: https://github.com/<your-username>/<your-repo>/issues
AutoName: HourCost

RepoType: git
Repo: https://github.com/<your-username>/<your-repo>.git

Builds:
  - versionName: 1.0.0
    versionCode: 1
    commit: v1.0.0
    subdir: app
    gradle:
      - yes

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.0.0
CurrentVersionCode: 1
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
