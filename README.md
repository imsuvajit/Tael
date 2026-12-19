<div align="center">

# Tael

**A fast, offline-first, privacy-focused personal finance app for Android.**  
Built with Kotlin, Jetpack Compose (Material 3), Room v4, and optional client-side encrypted cloud sync — all in a ~2 MB, 100% FOSS APK.

<p>
  <img alt="Platform" src="https://img.shields.io/badge/Platform-Android%208%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-JVM%2017-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img alt="License" src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" />
</p>

<p>
  <a href="#-screenshots">Screenshots</a> •
  <a href="#-highlights">Highlights</a> •
  <a href="#-feature-tour">Feature Tour</a> •
  <a href="#-architecture--file-map">Architecture</a> •
  <a href="#-security--sync">Security & Sync</a> •
  <a href="#-installation">Installation</a> •
  <a href="#-roadmap">Roadmap</a> •
  <a href="#-license">License</a>
</p>

</div>

---

## 📱 Screenshots

| Welcome Screen | Overview |
| :---: | :---: |
| <img src="https://github.com/user-attachments/assets/c22d559b-a9c8-4fce-b8eb-101263d34633" width="240" alt="Welcome Screen" /> | <img src="https://github.com/user-attachments/assets/4a44f4fe-f967-48a1-9065-ab101eeb937a" width="240" alt="Overview" /> |
| **New Transaction** | **History** |
| <img src="https://github.com/user-attachments/assets/9750cff4-b708-4ed1-8059-99cd1c537bf9" width="240" alt="New Transaction" /> | <img src="https://github.com/user-attachments/assets/e8369c46-3542-482d-b29c-ff13339fe425" width="240" alt="History" /> |
| **Charts** | **Settings** |
| <img src="https://github.com/user-attachments/assets/78568648-8e26-4395-ae01-10e009c3635e" width="240" alt="Charts" /> | <img src="https://github.com/user-attachments/assets/1606b3a7-83bd-4a82-9bb1-a910164d006a" width="240" alt="Settings" /> |

---

## ✨ Highlights

| Area | What You Get |
| :--- | :--- |
| **Quick First-Launch Setup** | One-time **Welcome Screen** with currency picker, live-preview Material 3 themes, local JSON/CSV import, and optional Cloud Sync setup. |
| **Offline-First Ledger** | Local **Room v4** database with UUIDs, `updatedAt`, and soft-deletes (`isDeleted`) for Last-Write-Wins (LWW) conflict handling. |
| **Standalone Loans** | Track **Lent** and **Borrowed** amounts and partial repayments separately from spending, budget, chart, and widget totals. |
| **Encrypted Cloud Sync** | Optional **S3 / Cloudflare R2** and **WebDAV** sync with gzipped snapshots, **AES-256-GCM + PBKDF2** (`MMENC1`) encryption, and rolling cloud backups (up to 5 kept). |
| **Easy Import & Export** | Validated v4 JSON backup/restore plus direct CSV import/export (including **Cashew** and **Expense Manager** CSV formats). |
| **Privacy & App Lock** | Biometric / device-credential lock, Privacy Mode, `FLAG_SECURE` Recents protection, Android Keystore-backed credentials, and zero trackers or Play Services. |
| **Fast & Lightweight** | ~2 MB R8-shrunk APK, automatic Day/Night splash screen, on-demand WorkManager initialization, Baseline Profiles, AMOLED pure black mode, and a Quick-Add home widget. |

---

## 🧭 Feature Tour

<details>
<summary><b>👋 Welcome Setup & Personalization</b></summary>

- **One-Time Onboarding:** Pick from quick currency chips or browse all built-in and custom currencies, preview Material 3 accent colors, Light/Dark/System modes, and **Pure Black (AMOLED)** live before entering the app.
- **Instant Migration:** Restore a Tael JSON backup, import Cashew/Expense Manager CSVs, or connect **S3/R2** or **WebDAV** Cloud Sync directly from the welcome screen.
- **Material You Icon & Splash:** Adaptive launcher icon with an Android 13+ `<monochrome>` themed layer and automatic Day/Night starting window themes.

</details>

<details>
<summary><b>📊 Transactions, Budgets & Charts</b></summary>

- **Customizable Transaction Form:** Reorder or hide optional fields (*Note*, *Date & Time*, *Screenshot / Receipt*, *Tags*) while keeping required fields (*Type*, *Amount & Calculator*, *Category*) pinned.
- **Smart Suggestions:** Tracks recent categories, frequent categories, frequent tags, and repeated note suggestions (3+ uses).
- **Bulk Actions & History:** Compact month strip, live search, date/category/tag/receipt filters, multi-select bulk editing, and chunked bulk deletion.
- **Monthly Budgets:** Overall monthly or category-scoped spending limits with live progress bars.
- **Analytics & Charts (`ChartsTab.kt`):** Interactive cash-flow buckets, donut/bar category breakdowns, and tag summaries.

</details>

<details>
<summary><b>🔁 Recurring Bills, Categories & Tags</b></summary>

- **Recurring Rules:** Weekly, monthly, and yearly rules with optional auto-posting, deterministic transaction IDs (prevents duplicate postings), and one-tap **Log Now** or **Skip Once** actions.
- **2-Level Categories:** Parent categories and subcategories with reordering, safe merging (re-parenting children and transactions), built-in vector icons, and custom square-cropped WebP icons (128×128).
- **Tags:** Collapsible, live-filtering tag manager with case-insensitive deduplication and cross-reference soft-deletes.

</details>

<details>
<summary><b>🤝 Standalone Loans & Repayments</b></summary>

- Dedicated **Lent** and **Borrowed** tracking kept completely separate from transaction, budget, chart, and widget totals.
- Full repayment timeline, due-date reminders, automatic remaining-balance calculation, and settled status sorting.

</details>

<details>
<summary><b>📸 Receipts & Home Widget</b></summary>

- **Receipt Attachments:** EXIF-aware orientation correction, downscaling to max 1600px, atomic `.tmp` WebP compression, and path-traversal sanitization.
- **Quick-Add Widget (`QuickAddWidgetProvider`):** Home-screen widget with shared currency formatting (including Indian numbering `₹1,00,000.00`) and automatic refresh after edits, imports, or syncs.

</details>

---

## 🏗️ Architecture & File Map

**Package:** `com.imsuvajit.tael`  
**SDK:** `minSdk 26` (Android 8.0+) • `targetSdk 36` • JVM 17  
**100% FOSS Dependencies:** Jetpack Compose (Material 3, `material-icons-core`), Room (KSP), OkHttp, WorkManager, ProfileInstaller. Zero Google Play Services, Firebase, or analytics SDKs.

<details>
<summary><b>Click to expand the Project Structure</b></summary>

```text
app/src/main/java/com/imsuvajit/tael/
├── TaelApplication.kt            # On-demand WorkManager Configuration.Provider
├── MainActivity.kt               # Single-activity shell, WelcomeScreen gating, App Lock, tabs & dialogs
├── MoneyViewModel.kt             # Hydrated ledger flows, onboarding state, CRUD, media & sync triggers
├── data/
│   ├── MoneyDatabase.kt          # Room v4 schema, migrations (1_2, 2_3, 3_4), MoneyDao & soft-deletes
│   ├── LoanEntities.kt           # Standalone LoanEntity & LoanPaymentEntity models
│   └── BackupImporter.kt         # Validated JSON (v4) export/import & multi-format CSV import/export
├── sync/
│   ├── CloudCrypto.kt            # MMENC1 AES-256-GCM + PBKDF2 encryption & key cache management
│   ├── SyncConfig.kt             # SyncConfig, SyncStatusInfo & Keystore-backed SyncConfigStore
│   ├── SyncEngine.kt             # S3/R2 & WebDAV clients, LWW merge & rolling cloud backups (max 5)
│   └── SyncWorker.kt             # WorkManager periodic sync/backup with retry caps & error filtering
├── ui/
│   ├── WelcomeScreen.kt          # One-time setup: currency, live theme preview, import & Cloud Sync
│   ├── Theme.kt                  # Theme presets, AMOLED mode, system bar insets, money formatters
│   ├── Components.kt             # Shared pickers, editors, filters & dialogs
│   ├── ChartsTab.kt              # Cash-flow buckets, donut/bar breakdowns & tag summaries
│   ├── LoanScreen.kt             # Loan overview card, list, detail, editor & repayment dialogs
│   ├── SyncSettingsCard.kt       # Cloud sync status, restore picker & config dialog
│   └── CategoryIcons.kt          # Built-in vector category icon registry
└── widget/
    └── QuickAddWidgetProvider.kt # Home-screen quick-add widget receiver
```

</details>

---

## 🔐 Security & Sync

- **Zero-Knowledge Optional Sync:** When an encryption passphrase is set, gzipped snapshots and rolling backups are encrypted on-device with **AES-256-GCM** using **PBKDF2 (600,000 iterations)** and a 54-byte AAD header (`MMENC1` format), with plaintext-downgrade protection and key cache clearing on lock/config save.
- **Rolling Cloud Backups:** Keeps the latest **5 backups** under `backups/index.json` and updates the index before pruning older snapshots.
- **Keystore-Backed Credentials:** S3/R2 and WebDAV credentials are stored via Android Keystore (`SyncConfigStore`) and never placed inside `rememberSaveable` or saved-instance bundles.
- **App Lock & `FLAG_SECURE`:** Biometric / device-credential unlock with a 5-second background grace period, bounded 2-minute external-picker grace window, fail-closed lock restoration, crash-dialog lock gating, and `FLAG_SECURE` whenever App Lock or Privacy Mode is enabled.
- **Smart Background Sync (`SyncWorker.kt`):** On-demand WorkManager runs only with network connectivity, retries transient failures up to **3 times** with exponential backoff, and stops immediately on permanent errors (wrong passphrase, HTTP 400/401/403, Keystore errors).
- **Safe File I/O & No OS Auto-Backup:** `android:allowBackup="false"`, truncating `"wt"` output streams, 25 MB local import cap, 50 MB remote read cap, UTF-8 BOM stripping, atomic `.tmp` WebP writes, and canonical path checks against path traversal.

---

## 📲 Installation

1. Download the signed **Tael** `.apk` from **[GitHub Releases](../../releases)**.
2. Install on Android 8.0+ (`minSdk 26`).
3. Open **Tael** to pick your currency & theme—or import a local JSON/CSV backup or connect optional encrypted Cloud Sync right from the Welcome screen.

---

## 🗺️ Roadmap

- [x] Room v4 offline-first ledger with LWW soft-deletes & migrations (`1→2→3→4`)
- [x] Standalone Loans & Repayments tracking
- [x] Optional AES-256-GCM (`MMENC1`) S3/R2 & WebDAV sync + rolling backups (max 5)
- [x] Adaptive + Material You monochrome icon, Day/Night splash, and cold-start optimizations
- [x] One-time Welcome & Quick Setup screen with live theme preview, import, and Cloud Sync
- [ ] **Liquid Glass Theme:** Translucent frosted surfaces, subtle highlights/borders, and low-end device fallback guard
- [ ] **Remaining Companion Audit:** Parity review for `LoanEntities.kt` and `CategoryIcons.kt`
- [ ] **Automated Tests & F-Droid Prep:** JVM unit tests (`CloudCrypto`, `SyncEngine`, `BackupImporter`, loan math), Room migration tests, and Fastlane metadata for F-Droid

---

## 📄 License

**Tael** is free and open-source software licensed under the **GNU General Public License v3.0 (`GPL-3.0-only`)** — see the [LICENSE](LICENSE) file for full details.

- **You can** use, study, modify, and fork this project for personal or community use.
- **Copyleft requirement:** If you distribute modified versions or forks of this app, you **must** distribute the full corresponding source code under the same **GPL-3.0** license.
