<div align="center">

# Tael

**An offline-first, privacy-focused personal finance app for Android.**  
Built with Kotlin, Jetpack Compose (Material 3), Room v4, and optional client-side encrypted cloud sync.

<p>
  <img alt="License: GPL v3" src="https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge" />
  <img alt="Platform" src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-JVM%2017-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
  <img alt="Min SDK" src="https://img.shields.io/badge/Min%20SDK-26-informational?style=for-the-badge" />
  <img alt="Target SDK" src="https://img.shields.io/badge/Target%20SDK-36-success?style=for-the-badge" />
</p>

<p>
  <a href="#-highlights">Highlights</a> •
  <a href="#-feature-tour">Feature Tour</a> •
  <a href="#-architecture--file-map">Architecture</a> •
  <a href="#-security--sync">Security & Sync</a> •
  <a href="#-install--migration">Install & Migration</a> •
  <a href="#-roadmap">Roadmap</a> •
  <a href="#-license">License</a>
</p>

</div>

---

## ✨ Highlights

| Area | What You Get |
| :--- | :--- |
| **Offline-First Ledger** | Local **Room v4** database with schema migrations (`1→2`, `2→3`, `3→4`), UUIDs, `updatedAt`, and soft-deletes (`isDeleted`) for Last-Write-Wins (LWW) sync. |
| **Standalone Loans** | Track **Lent** and **Borrowed** amounts and repayments separately from spending, budget, chart, and widget totals. |
| **Encrypted Cloud Sync** | Optional **S3 / Cloudflare R2** and **WebDAV** sync with gzipped snapshots, **AES-256-GCM + PBKDF2** (`MMENC1`) client-side encryption, and rolling cloud backups (max 5). |
| **Import & Export** | Validated v4 JSON backup/restore across all tables plus multi-format CSV import/export (**Tael**, **Cashew**, **My Expenses / Expense Manager**). |
| **Privacy & App Lock** | Biometric / device-credential lock, `FLAG_SECURE` Recents protection, Privacy Mode, and Android Keystore-backed sync credentials. |
| **Fast Cold Start** | Automatic Day/Night splash themes, on-demand WorkManager initialization (`TaelApplication`), `ProfileInstaller` Baseline Profiles, and off-main-thread Keystore reads. |
| **Customization & Widget** | Material 3 theme presets, AMOLED black mode, Indian numbering (`₹1,00,000.00`), customizable transaction form fields, and a home-screen quick-add widget. |

---

## 🧭 Feature Tour

<details>
<summary><b>📊 Transactions, Budgets & Charts</b></summary>

- **Customizable Transaction Form:** Reorder or hide optional fields (*Note*, *Date & Time*, *Screenshot / Receipt*, *Tags*) while keeping core fields pinned.
- **Smart Suggestions:** Tracks recent categories, frequent categories, frequent tags, and repeated note suggestions (3+ uses), computed off the main thread.
- **Bulk Actions:** Multi-select transactions to bulk-edit type, category, and add/remove tags, or bulk-delete using chunked SQLite queries.
- **Monthly Budgets:** Category-scoped or overall monthly spending limits with automatic duplicate-scope resolution.
- **Analytics & Charts (`ChartsTab.kt`):** Cash-flow buckets, donut/bar breakdowns, full All-Time range, and tag summaries with division-by-zero and overflow guards.

</details>

<details>
<summary><b>🔁 Recurring Rules, Categories & Tags</b></summary>

- **Recurring Bills:** Weekly, monthly, and yearly rules with optional auto-posting, deterministic transaction IDs (prevents duplicates), and one-tap **Log Now** or **Skip Once** actions.
- **2-Level Categories:** Parent categories and subcategories with reordering, safe merging (re-parenting children and transactions), built-in icons, and custom square-cropped WebP icons (128×128).
- **Tags:** Collapsible live-filtering Tags manager with duplicate guard, compact pill chips, and cross-reference soft-deletes.

</details>

<details>
<summary><b>🤝 Loans & Repayments</b></summary>

- Dedicated **Lent** and **Borrowed** tracking kept 100% separate from transaction, budget, chart, and widget totals.
- Full repayment timeline, automatic remaining-balance calculation, settled status sorting, and Privacy Mode masking on repayment inputs.

</details>

<details>
<summary><b>🎨 Themes, Adaptive Icon, Receipts & Widget</b></summary>

- **Automatic Day/Night Splash:** Uses native `Theme.Material` (`values/themes.xml` & `values-night/themes.xml`) so Dark Mode opens with a black starting window instead of a white flash.
- **Material 3 + AMOLED:** Multiple theme presets (including Dynamic Material You colors on Android 12+) with optional pure black AMOLED mode and synced system bar icons.
- **Adaptive & Monochrome Icon:** Flat geometric icon on deep slate-navy (`#161D26`) with a dedicated Android 13+ Material You `<monochrome>` layer.
- **Receipt Attachments:** EXIF-aware rotation handling, downscaling to max 1600px, atomic `.tmp` WebP compression, and path-traversal sanitization.
- **Quick-Add Widget (`QuickAddWidgetProvider`):** Home-screen widget sharing the app's currency/INR formatter and refreshing automatically on updates.

</details>

---

## 🏗️ Architecture & File Map

**Package:** `com.imsuvajit.tael`
**SDK:** `minSdk = 26` • `targetSdk = 36` • `compileSdk = 36` • JVM 17  
**Dependencies (100% FOSS):** Jetpack Compose Material 3 • Room • OkHttp • WorkManager • ProfileInstaller *(no Google Play Services, Firebase, or analytics SDKs)*

<details>
<summary><b>Click to expand the Project Structure</b></summary>

```text
app/src/main/java/com/imsuvajit/tael/
├── TaelApplication.kt            # On-demand WorkManager Configuration.Provider
├── MainActivity.kt               # Lifecycle, FLAG_SECURE, biometric app lock, tabs & dialogs
├── MoneyViewModel.kt             # Hydrated ledger flows, CRUD, off-main-thread init, media & sync triggers
├── data/
│   ├── MoneyDatabase.kt          # Room v4 schema, migrations (1_2, 2_3, 3_4), targeted SQL DAO helpers
│   ├── LoanEntities.kt           # Standalone LoanEntity & LoanPaymentEntity models
│   └── BackupImporter.kt         # Validated JSON (v4) backup/restore & safe multi-format CSV import/export
├── sync/
│   ├── CloudCrypto.kt            # MMENC1 AES-256-GCM + PBKDF2 (600k iterations) encryption & cache hygiene
│   ├── SyncConfig.kt             # SyncConfig, SyncStatusInfo & Keystore-backed SyncConfigStore
│   ├── SyncEngine.kt             # S3/R2 & WebDAV clients, LWW merge & rolling cloud backups (max 5)
│   └── SyncWorker.kt             # Retry-capped WorkManager periodic sync/backup with exponential backoff
├── ui/
│   ├── Theme.kt                  # Theme presets, AMOLED mode, INR/currency formatters, AppPillTextField
│   ├── Components.kt             # Shared pickers, date helpers, editors, filters & dialogs
│   ├── ChartsTab.kt              # Cash-flow buckets, donut/bar breakdowns & tag summaries
│   ├── LoanScreen.kt             # Loan overview card, list, detail timeline, editor & repayment dialogs
│   ├── SyncSettingsCard.kt       # Cloud sync status, restore picker & config dialog
│   └── CategoryIcons.kt          # Custom vector category icon registry
└── widget/
    └── QuickAddWidgetProvider.kt # Home-screen quick-add widget receiver
```

</details>

---

## 🔐 Security & Sync

<details>
<summary><b>Client-Side Encryption, Privacy & Startup Hardening</b></summary>

- **Zero-Knowledge Optional Sync:** When an encryption passphrase is set, gzipped snapshots and rolling backups are encrypted on-device with **AES-256-GCM** using **PBKDF2 (600,000 iterations)** and a 54-byte AAD header (`MMENC1` format), with plaintext-downgrade protection and key cache clearing on lock/config save.
- **Rolling Cloud Backups:** Keeps the latest **5 backups** under `backups/index.json` and updates the index before pruning older snapshots.
- **Keystore-Backed Credentials:** S3/R2 and WebDAV credentials are stored via Android Keystore (`SyncConfigStore`) and never placed inside `rememberSaveable` or saved-instance bundles.
- **App Lock & `FLAG_SECURE`:** Biometric / device-credential unlock with a 5-second background grace period, bounded 2-minute external-picker grace window, fail-closed lock restoration, and `FLAG_SECURE` whenever App Lock or Privacy Mode is enabled.
- **Smart Background Sync (`SyncWorker.kt`):** Runs via WorkManager only with network connectivity, retries transient failures up to **3 times** with exponential backoff, and stops immediately on permanent errors (wrong passphrase, HTTP 400/401/403, Keystore errors).
- **Safe File I/O & No OS Auto-Backup:** `android:allowBackup="false"`, truncating `"wt"` output streams, 25 MB local import cap, 50 MB remote read cap, atomic `.tmp` writes, and canonical path checks against path traversal.

</details>

---

## 📲 Installation

1. Download the latest **Tael** release APK from **GitHub Releases**.
2. Install and open **Tael**; configure **Settings** for JSON/CSV import/export or optional encrypted Cloud Sync.

### Building & Releasing

Release APKs are built via GitHub Actions (`.github/workflows/build.yml`) with R8 code & resource shrinking (`gradle assembleRelease`):

```bash
git add -A
git commit -m "chore: update README.md"
git push origin main
```

---

## 🗺️ Roadmap

- [x] Room v4 offline-first ledger with LWW soft-deletes & migrations (`1→2→3→4`)
- [x] Standalone Loans & Repayments tracking
- [x] Optional AES-256-GCM (`MMENC1`) S3/R2 & WebDAV sync + rolling backups (max 5)
- [x] Security, lifecycle, sync, and performance hardening pass
- [x] Package rename (`com.imsuvajit.tael`), adaptive + monochrome Material You icon, Day/Night splash, and cold-start optimizations
- [ ] **Liquid Glass Theme:** Translucent frosted surfaces, subtle highlights/borders, and low-end device fallback guard
- [ ] **Companion File Audit:** Parity review for `SyncConfig`, `Components`, `LoanEntities`, and `CategoryIcons`
- [ ] **Automated Tests & F-Droid Prep:** JVM unit tests (`CloudCrypto`, `SyncEngine`, `BackupImporter`, loan math), Room migration tests, and Fastlane metadata for F-Droid

---

## 📄 License

**Tael** is free and open-source software licensed under the **GNU General Public License v3.0 (GPL-3.0-only)** — see the [LICENSE](LICENSE) file for full details.

- **You can** use, study, modify, and fork this project for personal or community use.
- **Copyleft requirement:** If you distribute modified versions or forks of this app, you **must** distribute the full corresponding source code under the same **GPL-3.0** license.

---

<div align="center">
  <sub>Built for fast, private, offline-first personal finance tracking on Android.</sub>
</div>
