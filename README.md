# Ledger — Android App

A simple, offline personal ledger for tracking money given to and received
from other people. Built with **Kotlin + Jetpack Compose + Room**, no
internet permission, no account, no ads.

## How to open this project

1. Install **Android Studio** (Koala or newer recommended).
2. Open Android Studio → **Open** → select this `Ledger/` folder.
3. Let Gradle sync. Android Studio will auto-generate the Gradle wrapper
   (`gradlew`, `gradle/wrapper/gradle-wrapper.jar`) on first sync — that's
   normal and expected, it's just not included in this text bundle.
4. Run on an emulator or physical device (minSdk 24 / Android 7.0+).

## What's implemented

- **Home screen** — list of people, search bar, color-coded balance
  (green = they owe you, red = you owe them, gray = settled), FAB to add
  a person, CSV export button in the top bar.
- **Person Profile screen** — balance summary card (Total Given, Total
  Received, net balance), full transaction history newest-first, tap a
  transaction to edit or delete it.
- **Add/Edit Transaction screen** — I Gave / I Received toggle, amount,
  date picker, optional note.
- **Room database** — two tables (`people`, `transactions`), all
  balances computed via SQL aggregation so the app stays fast with a
  lot of data. Fully offline — no `INTERNET` permission requested.
- **Material 3 theming** — dynamic color on Android 12+, light/dark
  mode follows the system theme automatically.
- **CSV export** — `ExportUtil.kt` writes all transactions to a `.csv`
  file and opens the system share sheet (email, Drive, WhatsApp, etc.).
- **Full backup/restore** — `BackupUtil.kt` copies the raw SQLite file
  itself, so a single `.db` file is the entire app's data — useful for
  moving to a new phone.

## Project structure

```
app/src/main/java/com/ledger/app/
├── data/            Room entities, DAOs, database, repository, preferences
├── ui/
│   ├── screens/     HomeScreen, PersonProfileScreen, AddTransactionScreen
│   ├── components/  Reusable composables (PersonRow, AddPersonDialog)
│   └── theme/       Color.kt, Type.kt, Theme.kt (Material 3)
├── navigation/       Single-Activity Compose Navigation graph
├── viewmodel/        LedgerViewModel + factory (state for all screens)
├── util/             Formatting, ExportUtil (CSV), BackupUtil (.db copy)
└── MainActivity.kt
```

## Not yet wired up (intentionally left as next steps)

- The Settings/dark-mode-override UI — `UserPreferences.kt` (DataStore)
  is ready, but there's no Settings screen yet to toggle it. Right now
  dark mode simply follows the system setting, which covers the
  "Dark mode" requirement without extra screens.
- PDF export — CSV export is fully wired; PDF would reuse the same
  `getAllTransactionsForExport()` data with an Android `PdfDocument`
  writer if you want it added.
- A "Restore backup" entry point in the UI — `BackupUtil.restoreBackup()`
  exists and works, it just needs a menu item + file picker (`ACTION_OPEN_DOCUMENT`)
  wired to call it and then restart the app process.

These are straightforward additions on top of the existing repository/
viewmodel structure — happy to add any of them next.
