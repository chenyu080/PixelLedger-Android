<div align="center">
  <img src="docs/app-icon.png" alt="PixelLedger Icon" width="128" height="128" />
  <h1>像素记账 (PixelLedger)</h1>
  <p><strong>纯离线 · 无广告 · 零网络权限 · 属于你的原生安卓记账本</strong></p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0F766E?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Version-v2.4.0-F59E0B?style=flat-square" alt="Version v2.4.0" />
    <img src="https://img.shields.io/badge/License-MIT-059669?style=flat-square" alt="License MIT" />
  </p>
  <p>
    <strong>简体中文</strong> · <a href="README_EN.md">English</a>
  </p>
</div>

---

> **作者的话**：这款软件是一名大学生借助 AI 制作软件的第一次尝试，凝聚了许多打磨与想法，希望能得到大家的认可！如果觉得好用，欢迎点一颗 **Star ⭐** 或提 Issue 交流建议。

## 隐私与设计理念

「像素记账（PixelLedger）」基于 **Kotlin + Jetpack Compose + Material 3 + Room 本地数据库** 构建，融合清爽高对比度的 Material 3 卡片与 16-bit 像素风桌面小组件。

- **绝对离线**：`AndroidManifest.xml` 未申请任何网络权限（无 `INTERNET` 权限），所有账单、预算与偏好设置 100% 存储在手机本地。
- **零广告零追踪**：无开屏广告、无第三方统计 SDK、无需注册登录。
- **数据主权**：支持完整的 JSON 备份恢复、CSV（Excel 兼容）与多页 A4 PDF 报表导出。

---

## 核心功能（v2.4.0）

- **纯离线支付宝 / 微信账单截图识别（v2.4.0 新增）**：
  - **多图与长截图识别**：内嵌离线中文 OCR 引擎（不依赖 Google Play 服务、**保持零网络权限**），一次可选多张账单列表截图、滚屏长截图或单笔详情页，自动识别支出与进账；
  - **可自定义内部划转与花呗过滤**：可自由开关银行卡提现/充值/转账、花呗/借呗/信用卡还款、余额宝/零钱通互转、交易关闭及自定义过滤关键词（改动实时生效，也可折叠查看并一键恢复）；
  - **消费/退款正常记账 & 按时间判重**：消费支出与后续退款入账按正常收支分别识别，自动合并多图重叠并按消费时间比对本地账本标记疑似重复（审核页金额支持 `+ - × ÷` 算式微调）；
  - **双分类模式**：支持 **模式 1（逐条人工选择分类，附本地关键词推荐）** 与 **模式 2（统一归类为「账单识别」并把消费描述写入备注）**。
- **多语言与多货币本地化（v2.3.0）**：
  - **界面语言切换**：支持「跟随系统 / 简体中文 / 繁體中文 / English / 日本語」实时切换，并随安卓系统语言自动适配应用名称与桌面小组件；
  - **12 种常用货币单位**：支持 **CNY (¥)、USD ($)、EUR (€)、GBP (£)、JPY (JP¥)、HKD (HK$)、TWD (NT$)、KRW (₩)、SGD (S$)、AUD (A$)、CAD (C$)、CHF**，其中日元 / 韩元整数金额自动零小数显示；语言与货币偏好也会随 JSON v4 备份一并导出恢复。
- **内置简易计算器记账**：在「记一笔」金额框中直接输入 `15+8.5`、`60÷3` 等四则算式，附带 `+` `-` `×` `÷` `=` `C` 快捷按钮并实时预览结果。
- **周期性固定账单**：支持在「设置 → 周期性固定账单」中添加每月（1~31 日）或每周（周一~周日）重复收支，支持「到期自动入账」或「打开 App 弹窗一键确认」。
- **自定义账期 + 智能预算预警**：支持自然月 / 自定义账期起始日自由切换，实时展示账期总预算进度、预警线提示、日均使用额度、剩余日均可用及分类独立预算。
- **消费趋势图**：在周 / 月 / 账期页内置原生交互式趋势图，支持**柱状图 / 折线图**和**支出 / 收入**切换，叠加「实际日均」与「计划日均预算」虚线，点击任意日期查看当日金额。
- **日 / 周 / 月全维度统计**：在日账单、周账单（周一至周日）、月/账期账单中均提供各类消费总和、笔数与占比排行卡片，点击分类即可筛选明细。
- **像素风桌面小组件**：深紫像素渐变桌面小组件，在手机主屏实时查看剩余日均额度与预算状态，并一键跳转记一笔。
- **全格式导出与备份**：支持 JSON 完整备份与恢复（合并去重 / 覆盖恢复）、CSV（Excel）表格导出、以及多页 A4 PDF 账单导出。
- **深色模式**：支持跟随系统 / 浅色 / 深色三种主题切换。

---

## 下载与安装

### 方式一：直接下载安装包（推荐）
前往本仓库右侧的 **[Releases](../../releases)** 页面，下载最新版 `PixelLedger-v2.4.0-android.apk`，在安卓手机上直接安装即可。

### 方式二：GitHub Actions 云端自动构建
本仓库已配置 [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)：
- Fork 本仓库后，在仓库顶部 **Actions → Build Android APK** 点击 **Run workflow** 即可在云端自动编译并下载 APK；
- 每次推送以 `v` 开头的标签（如 `v2.4.0`）时，Actions 会自动编译并发布对应版本的 GitHub Release。

### 方式三：本地 Android Studio 编译
1. 环境要求：**Android Studio**（支持 AGP 8.5.2）、**JDK 17**、**Android SDK 35**。
2. 克隆仓库并在 Android Studio 中打开根目录：
   ```bash
   git clone https://github.com/<your-username>/PixelLedger.git
   ```
3. 等待 Gradle Sync 完成（Gradle 8.7），连接 Android 8.0+（API 26+）真机或模拟器点击 **Run**，或执行：
   ```bash
   gradle assembleDebug
   ```

---

## 技术栈与项目结构

```text
app/src/main/java/com/pocketledger/app/
├── data/      # Room 数据库 (AppDatabase, TransactionDao, TransactionEntity) 与 Preferences (含 LocalizationPreferences)
├── export/    # BackupManager (JSON v4 / CSV) 与 PdfBillExporter (多页 A4 PDF)
├── ocr/       # 纯离线 ML Kit 中文 OCR、二维坐标账单解析器、银行卡过滤与时间判重引擎
├── ui/        # Jetpack Compose 页面 (Daily, Weekly, Monthly, Search, Settings, BillImportDialog)、AppStrings 多语言与交互图表/预算组件
└── widget/    # LedgerWidgetProvider 像素风安卓桌面小组件
```

---

## 开源协议

本项目基于 [MIT License](LICENSE) 开源，欢迎学习、交流与二次开发。
