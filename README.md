# Ledger 2.1 for Android

Ledger records money you give to and receive from other people in Indian rupees. The app does not initiate payments or connect to your bank. **Ledger Test** is the development build. Its application ID and storage are separate from **Ledger**. The release package is `com.ledger.app.personal`. The earlier `com.ledger.app` package is a separate installation.

## Using Ledger

* **People** shows net balance, total receivables and total payables. Giving someone ₹1,000 and receiving ₹400 leaves ₹600 owed to you. Open a profile to set a due date, record a full or partial settlement, share a reminder through WhatsApp or another app, or export a statement. A due date covers the person's balance and clears when a saved payment settles it.
* **Transactions** support an account label, category, optional note and one compressed receipt image. Choose Scan total to review a suggestion from on-device Latin-script OCR. Tap a history entry for actions or swipe right to edit and left to delete. The profile menu also lets you change the name and avatar color.
* **Monthly repeats** create entries on the corresponding calendar day, clamping to shorter months. Enable only for amounts meant to post automatically. Past months are included. Turn off repeating on the original entry to stop it. A daily WorkManager job and app startup process overdue repeats. Background execution times depend on Android.
* **Reports** lets you narrow transactions by period, account, category and text. Try dates formatted as 2026-12-29. The chart shows given and received amounts. Accounts are labels for cash flows, with no bank connection or opening balance. Exports follow the current filters. CSV, XLSX and PDF reports are readable by recipients and unencrypted.
* **Tools** accepts simple English phrases like “Gave Rahul ₹500 yesterday for dinner” and “Received 200 from Asha”. Review the parsed result before saving. The phone's external speech service may process audio online. The split tool divides an expense you paid among yourself and the selected people, assigning leftover paise in selection order starting with you. Simple interest is calculated for the selected number of months without recording a transaction.
* **Settings** includes English and Hindi interface labels, four display modes, balance masking, screenshot blocking, phone authentication, daily reminders, encrypted backups and a recycle bin. Balance masking obscures displayed totals. Use the lock for privacy, since editing reveals transaction details. Add the widget through the Android home-screen widget picker.

## Data and recovery

Room stores integer paise in a SQLCipher database. The app wraps its random database password with an Android Keystore key. On first upgrade it converts the old Room database, checks the encrypted copy, then removes the old app database. Unsupported legacy amounts stop the upgrade. Each transaction must be positive, have no more than two decimal places and fit within ₹9,999,999,999.99.

The daily backup replaces one device-bound local snapshot. Uninstalling or clearing app storage removes it. Use **Save encrypted file** to keep a portable copy in a document provider such as Google Drive, when available. Remember the password separately. Backups include receipts and deleted records but exclude device preferences. The snapshot limit is 48 MiB. Restoring replaces the current ledger in one database transaction after decryption. A restore is not a merge. Keep a separate backup first.

## Build

Use JDK 17, Android SDK 34, Build Tools 34.0.0 and the included Gradle 8.7 wrapper. Set ANDROID_HOME or supply sdk.dir in local.properties. The minimum device version is Android 7.0.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
```

The following USB commands explicitly target the personal profile on this development phone. Verify the ID with `adb shell pm list users` before using another device. Avoid an unscoped install on a phone with a work profile.

```sh
adb install --user 0 -r -t app/build/outputs/apk/debug/app-debug.apk
adb install --user 0 -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument --user 0 -w com.ledger.app.debug.test/androidx.test.runner.AndroidJUnitRunner
adb shell pm uninstall --user 0 com.ledger.app.debug.test
adb shell am start --user 0 -n com.ledger.app.debug/com.ledger.app.MainActivity
```

The GitHub Actions workflow builds and tests on an emulator. For a signed release, set LEDGER_KEYSTORE to an absolute keystore path and supply LEDGER_STORE_PASSWORD, LEDGER_KEY_ALIAS and LEDGER_KEY_PASSWORD through the environment before running `./gradlew :app:assembleRelease`. A build without these credentials produces an unsigned release. Updating an existing production installation requires its signing identity. Keep signing keys out of source control.

For the local installation, the signing key is in the ignored `.signing/ledger-candidate.p12` file. The desktop keyring stores the password under Ledger local release candidate. Preserve the keystore, keyring entry and `.signing/key-id` outside Git for future upgrades. Run `.signing/sign-candidate.sh` after assembling an unsigned release here to produce `app/build/outputs/apk/release/ledger-2.1.apk`. Update this phone using `adb install --user 0 -r app/build/outputs/apk/release/ledger-2.1.apk`.

## Interface previews

Run `./gradlew :app:testDebugUnitTest` to exercise the Compose screens locally. The visual tests use fictitious entries in an in-memory database. They write sample PNGs under `app/build/ui` for light and dark dashboards, a compact Hindi AMOLED layout, a person profile, transaction entry, reports, tools and settings. They also exercise the new sort menu, search, filters and visibility controls.

Manrope is packaged locally with its SIL Open Font License in `app/src/main/assets/licenses/Manrope.txt`. The balance illustration uses Compose drawing primitives and the launcher mark is a vector resource.
