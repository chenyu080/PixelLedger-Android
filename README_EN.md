<div align="center">
  <img src="docs/app-icon.png" alt="PixelLedger Icon" width="128" height="128" />
  <h1>PixelLedger (像素记账)</h1>
  <p><strong>100% Offline · Ad-Free · Zero Network Permissions · Native Android Expense Tracker</strong></p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0F766E?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Version-v2.4.0-F59E0B?style=flat-square" alt="Version v2.4.0" />
    <img src="https://img.shields.io/badge/License-MIT-059669?style=flat-square" alt="License MIT" />
  </p>
  <p>
    <a href="README.md">简体中文</a> · <strong>English</strong>
  </p>
</div>

---

> **Author's Note**: This app is a university student's very first attempt at building software with the help of AI. I truly hope it earns your recognition—if you find it useful, a **Star ⭐** or any feedback/Issue would mean a lot!

## Privacy & Design Philosophy

**PixelLedger** is a native Android personal finance app built with **Kotlin + Jetpack Compose + Material 3 + Room**, combining clean high-contrast Material 3 cards with a 16-bit retro pixel-style home screen widget.

- **100% Offline by Design**: `AndroidManifest.xml` requests **no network permissions** (no `INTERNET` permission). Every transaction, budget, and preference stays strictly on your device.
- **Zero Ads, Zero Tracking**: No splash ads, no third-party analytics SDKs, and no account registration required.
- **Full Data Ownership**: Export and restore complete JSON backups, generate Excel-friendly CSV spreadsheets, or share multi-page A4 PDF financial reports offline.

---

## Key Features (v2.4.0)

- **100% Offline Alipay / WeChat Bill Screenshot Import (New in v2.4.0)**:
  - **Multi-Image & Long-Screenshot OCR**: Bundled offline Chinese OCR engine (no Google Play Services required, **zero network permissions retained**). Batch-pick multiple bill lists, scrolling long screenshots, or single-bill detail screenshots to extract expenses and income;
  - **Customizable Transfer & Huabei Filter Rules**: Toggle automatic filtering for bank card deposits/withdrawals, Huabei/Jiebei/credit card repayments, Yu'e Bao/Lingqiantong mutual transfers, closed bills, and custom keywords (updates live, with 1-tap restore);
  - **Natural Expense/Refund Logging & Timestamp Dedup**: Logs purchases and subsequent refund credits as normal expense/income items (with inline `+ - × ÷` amount editing), merges overlapping screenshots, and flags duplicates by timestamp;
  - **Dual Categorization Modes**: Switch between **Mode 1 (Manual per-item category with offline keyword suggestions)** and **Mode 2 (Unified "Bill Import" category with bill descriptions saved to notes)**.
- **Multi-language & Multi-currency Support (v2.3.0)**:
  - **Live Language Switcher**: Switch instantly between **Follow System**, **简体中文 (Simplified Chinese)**, **繁體中文 (Traditional Chinese)**, **English**, and **日本語 (Japanese)** across all screens, dialogs, Android home widget, and PDF/CSV exports.
  - **12 Currencies**: Supports **CNY (¥)**, **USD ($)**, **EUR (€)**, **GBP (£)**, **JPY (JP¥)**, **HKD (HK$)**, **TWD (NT$)**, **KRW (₩)**, **SGD (S$)**, **AUD (A$)**, **CAD (C$)**, and **CHF**. Zero-decimal currencies (`JPY` / `KRW`) omit `.00` for whole amounts, and language/currency preferences are included in JSON v4 backups.
- **Built-in Expression Calculator**: Enter math expressions like `15+8.5` or `60÷3` directly in the amount input with quick `+` `-` `×` `÷` `=` `C` keypad buttons and live calculation preview.
- **Recurring Fixed Bills**: Schedule monthly (Day 1–31) or weekly (Mon–Sun) recurring expenses or income in **Settings → Recurring Bills**, choosing either **Auto-post on due date** or **One-tap confirmation prompt on launch**.
- **Custom Billing Cycles & Smart Budget Alerts**: Switch freely between calendar months (1st of month) and custom payday cycles (e.g., Day 15). Track cycle budget progress, configurable alert thresholds (70% / 80% / 90%), daily average spent, remaining daily allowance, and per-category sub-limits.
- **Interactive Spending Trend Charts**: Native Canvas charts in Weekly and Monthly/Cycle views supporting **Bar / Line** and **Expense / Income** toggles, actual daily pace vs. planned daily budget dashed lines, and tap-to-inspect daily amounts.
- **Daily, Weekly & Monthly Analytics**: Category totals, transaction counts, percentage bars, and tap-to-filter breakdowns across Daily, Weekly, Monthly/Cycle, and Search tabs.
- **Retro Pixel Home Screen Widget**: Deep-purple pixel-gradient Android widget displaying remaining daily allowance and budget status at a glance, with a one-tap **+ Add** shortcut.
- **Full Backup & Export**: Backward-compatible JSON backup & restore (Merge or Replace), UTF-8 BOM CSV export for Excel, and multi-page A4 PDF report generation/sharing.
- **Dark Mode**: Follow System, Light, and Dark appearance modes.

---

## Download & Installation

### Option 1: Direct APK Download (Recommended)
Visit the **[Releases](../../releases)** page on the right side of this repository, download the latest `PixelLedger-v2.4.0-android.apk`, and install it directly on your Android device.

### Option 2: Build in the Cloud via GitHub Actions
This repository includes [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):
- Fork this repository, open **Actions → Build Android APK**, and click **Run workflow** to compile and download the debug APK cleanly in the cloud.
- Pushing any tag starting with `v` (such as `v2.4.0`) automatically builds the APK and publishes a GitHub Release with the `.apk` attached.

### Option 3: Build Locally with Android Studio
1. Requirements: **Android Studio** (AGP 8.5.2 compatible), **JDK 17**, **Android SDK 35**.
2. Clone the repository and open its root directory in Android Studio:
   ```bash
   git clone https://github.com/<your-username>/PixelLedger.git
   ```
3. Wait for Gradle Sync (Gradle 8.7), connect an Android 8.0+ (API 26+) device or emulator, and click **Run**, or build via CLI:
   ```bash
   gradle assembleDebug
   ```

---

## Tech Stack & Project Structure

```text
app/src/main/java/com/pocketledger/app/
├── data/      # Room Database (AppDatabase, TransactionDao, TransactionEntity) & Preferences (incl. LocalizationPreferences)
├── export/    # BackupManager (JSON v4 / CSV) & PdfBillExporter (Multi-page A4 PDF)
├── ocr/       # Offline ML Kit Chinese OCR, coordinate-aware bill parser, bank-transfer filter & time-based deduplicator
├── ui/        # Jetpack Compose Screens (Daily, Weekly, Monthly, Search, Settings, BillImportDialog), AppStrings & Interactive Chart/Budget Components
└── widget/    # LedgerWidgetProvider retro pixel Android home widget
```

---

## License

Released under the [MIT License](LICENSE). Contributions, forks, and personal modifications are welcome.
