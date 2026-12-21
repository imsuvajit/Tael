# Tael

Tael is an offline-first personal finance and expense tracker for Android. It is written in Kotlin with Jetpack Compose (Material 3) and Room, compiles down to a ~2 MB APK, and has no ads, trackers, Google Play Services, or third-party UI/blur libraries.

Requires Android 8.0+ (API 26) and is licensed under GPLv3.

## Screenshots

| Welcome | Overview |
| :---: | :---: |
| <img src="https://github.com/user-attachments/assets/c22d559b-a9c8-4fce-b8eb-101263d34633" width="240" alt="Welcome Screen" /> | <img src="https://github.com/user-attachments/assets/4a44f4fe-f967-48a1-9065-ab101eeb937a" width="240" alt="Overview" /> |
| **New Transaction** | **History** |
| <img src="https://github.com/user-attachments/assets/9750cff4-b708-4ed1-8059-99cd1c537bf9" width="240" alt="New Transaction" /> | <img src="https://github.com/user-attachments/assets/e8369c46-3542-482d-b29c-ff13339fe425" width="240" alt="History" /> |
| **Charts** | **Settings** |
| <img src="https://github.com/user-attachments/assets/78568648-8e26-4395-ae01-10e009c3635e" width="240" alt="Charts" /> | <img src="https://github.com/user-attachments/assets/1606b3a7-83bd-4a82-9bb1-a910164d006a" width="240" alt="Settings" /> |

## What it does

**Transactions & History**
- Fast entry dialog with an inline math calculator (`+`, `-`, `*`, `/`), smart suggestions for frequent categories, tags, and notes, and a customizable form layout where you can reorder or hide optional fields.
- Scrollable month strip, search across notes/categories/tags, date filters (day, month, year, or custom range), receipt-only filter, and long-press multi-select for bulk editing or deleting.
- Attach receipt photos to entries (EXIF-rotated, resized to max 1600px, and saved locally as WebP).

**Categories, Budgets & Recurring**
- Two-level categories (parent + subcategories) with custom ordering, safe category merging, built-in vector icons, emoji/text badges, or cropped gallery images.
- Monthly budgets (overall or per category) with live progress indicators on Overview.
- Weekly, monthly, and yearly recurring bills or income with optional auto-posting or one-tap Log / Skip reminders.

**Standalone Loans & Debts**
- Track money lent or borrowed, due dates, and partial repayments completely separate from your regular spending, budgets, charts, and widget totals.

**Charts & Home Widget**
- Cash-flow bar charts across This Month, 3M, 6M, 1Y, and All Time, plus category/subcategory donut breakdowns and tag totals.
- Home-screen quick-add widget with shared currency formatting (including Indian numbering like `₹1,00,000.00`).

**Themes & Liquid Glass (v3.60)**
- 6 color presets (Emerald, Ocean, Indigo, Amber, Mono, and Material You Dynamic on Android 12+), Light/Dark/System modes, and Pure Black (AMOLED).
- Optional **Liquid Glass** theme (off by default, toggleable live in Settings or during first-time setup). Uses frosted translucent cards, specular borders, and native Android 12+ dialog backdrop blur (`FLAG_BLUR_BEHIND`), with automatic fallback on Android 8-11 and low-RAM devices. Pairing it with Pure Black (AMOLED) keeps a true `#000000` background with smoked obsidian glass cards and dialogs.

**Backup, Import & Optional Cloud Sync**
- Export full local JSON backups or CSV spreadsheets, and import Tael JSON backups or CSV files from **Cashew** and **My Expenses / Expense Manager**.
- Optional self-hosted sync over **S3 / Cloudflare R2** or **WebDAV** using gzipped Room v4 snapshots with Last-Write-Wins (LWW) merging, plus rolling cloud backups (keeps the last 5 snapshots).
- Supports sync on app open, after save, or on a periodic WorkManager schedule.

## Privacy & Security

- Everything stays local by default, and OS auto-backup is disabled (`android:allowBackup="false"`).
- When you set an encryption passphrase for cloud sync, snapshots, rolling backups, and synced media are encrypted on-device before upload using **AES-256-GCM** with **PBKDF2 (600,000 iterations)**.
- Sync credentials are stored via Android Keystore and kept out of saved instance state bundles.
- Optional biometric / device PIN App Lock and Privacy Mode (masks balances across screens and the widget), both enabling `FLAG_SECURE` to block Recents previews and screenshots.

## Install

1. Grab the latest signed `.apk` from [GitHub Releases](../../releases).
2. Install on Android 8.0 or newer (`minSdk 26`).
3. On first launch, the Welcome screen lets you pick your currency (43 built-in + custom symbols) and theme, or restore an existing backup / connect cloud sync right away. Existing users upgrading from earlier versions skip setup automatically.

## Tech Stack & Layout

- **Language & UI:** Kotlin (JVM 17), Jetpack Compose (Material 3, `material-icons-core` only)
- **Storage & Sync:** Room v4 (KSP), OkHttp, WorkManager (on-demand init), ProfileInstaller
- **Target:** `minSdk 26`, `targetSdk 36`, `compileSdk 36`

Source code lives under `app/src/main/java/com/imsuvajit/tael/`:

- Root (`MainActivity.kt`, `MoneyViewModel.kt`, `MoneyModels.kt`, `TaelApplication.kt`) for app shell, App Lock, state orchestration, and WorkManager setup.
- `ui/` for the theme/Liquid Glass engine (`Theme.kt`), onboarding (`WelcomeScreen.kt`), tabs (`OverviewTab.kt`, `HistoryTab.kt`, `ChartsTab.kt`, `SettingsTab.kt`), shared rows/components, loans (`LoanScreen.kt`, `LoanDialogs.kt`), sync UI, and dialogs (`PickerDialogs.kt`, `TransactionDialogs.kt`, `ManagementDialogs.kt`).
- `data/` for Room v4 schema/migrations (`MoneyDatabase.kt`, `LoanEntities.kt`), JSON/CSV codecs (`BackupImporter.kt`, `JsonBackupCodec.kt`, `CsvBackupCodec.kt`), EXIF/WebP media handling (`MediaManager.kt`), and recurring rule processing (`RecurringProcessor.kt`).
- `sync/` for `CloudCrypto.kt`, Keystore config (`SyncConfig.kt`), S3/WebDAV clients (`RemoteStorageClients.kt`), sync/merge engine (`SyncEngine.kt`), rolling backups (`CloudBackupManager.kt`), and `SyncWorker.kt`.
- `widget/` for `QuickAddWidgetProvider.kt`.

## Planned

- Unit tests for encryption, sync merging, JSON/CSV import, and loan calculations, plus Room migration tests.
- Reproducible build cleanup and Fastlane metadata for an F-Droid submission.

## License

Licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).
