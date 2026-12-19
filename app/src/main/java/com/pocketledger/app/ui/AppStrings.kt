package com.pocketledger.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.pocketledger.app.data.AppCurrency
import com.pocketledger.app.data.AppLanguage
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.BudgetAlertLevel
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.RecurringBill
import com.pocketledger.app.data.RecurringFrequency
import com.pocketledger.app.data.ResolvedLanguage
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.ocr.BillSource
import com.pocketledger.app.ocr.FilterReason

val LocalAppStrings = staticCompositionLocalOf { AppStrings(ResolvedLanguage.ZH_CN) }
val LocalAppCurrency = staticCompositionLocalOf { AppCurrency.CNY }

class AppStrings(val lang: ResolvedLanguage) {

    private fun t(zh: String, tw: String, en: String, ja: String): String {
        return when (lang) {
            ResolvedLanguage.ZH_CN -> zh
            ResolvedLanguage.ZH_TW -> tw
            ResolvedLanguage.EN -> en
            ResolvedLanguage.JA -> ja
        }
    }

    // ---- Common ----
    val appName get() = t("像素记账", "像素記帳", "PixelLedger", "PixelLedger")
    val ok get() = t("确定", "確定", "OK", "決定")
    val cancel get() = t("取消", "取消", "Cancel", "キャンセル")
    val save get() = t("保存", "儲存", "Save", "保存")
    val delete get() = t("删除", "刪除", "Delete", "削除")
    val done get() = t("完成", "完成", "Done", "完了")
    val add get() = t("添加", "新增", "Add", "追加")
    val close get() = t("关闭", "關閉", "Close", "閉じる")
    val adjust get() = t("调整", "調整", "Adjust", "調整")
    val goSet get() = t("去设置", "去設定", "Set up", "設定する")
    val gotIt get() = t("知道了", "知道了", "Got it", "了解")
    val expense get() = t("支出", "支出", "Expense", "支出")
    val income get() = t("收入", "收入", "Income", "収入")
    val expenseShort get() = t("支", "支", "Exp", "出")
    val incomeShort get() = t("收", "收", "Inc", "入")
    val showAll get() = t("显示全部", "顯示全部", "Show All", "すべて表示")
    val quickAddFab get() = t("记一笔", "記一筆", "Add", "記帳")
    val unknownError get() = t("未知错误", "未知錯誤", "Unknown error", "不明なエラー")

    // ---- Navigation ----
    val tabDaily get() = t("日账单", "日帳單", "Daily", "日別")
    val tabWeekly get() = t("周账单", "週帳單", "Weekly", "週別")
    val tabMonthly get() = t("月账单", "月帳單", "Monthly", "月別")
    val tabCycle get() = t("账期", "帳期", "Cycle", "集計")
    val tabSearch get() = t("搜索", "搜尋", "Search", "検索")
    val tabSettings get() = t("设置", "設定", "Settings", "設定")

    val topTitleDaily get() = t("日账单", "日帳單", "Daily Ledger", "日別帳簿")
    val topTitleWeekly get() = t("周账单", "週帳單", "Weekly Ledger", "週別帳簿")
    val topTitleCycle get() = t("账期账单", "帳期帳單", "Billing Cycle", "集計期間")
    val topTitleMonthly get() = t("月账单", "月帳單", "Monthly Ledger", "月別帳簿")
    val topTitleSearch get() = t("账单搜索", "帳單搜尋", "Search Bills", "明細検索")
    val topTitleSettings get() = t("设置与备份", "設定與備份", "Settings & Backup", "設定とバックアップ")
    val exportPdfDesc get() = t("导出 PDF 账单", "匯出 PDF 帳單", "Export PDF Report", "PDFレポート出力")

    // ---- Summary Card ----
    fun countLabel(count: Int): String = t("共 $count 笔", "共 $count 筆", "$count items", "$count 件")
    val balance get() = t("结余", "結餘", "Balance", "収支差額")
    val totalExpense get() = t("总支出", "總支出", "Total Expense", "総支出")
    val totalIncome get() = t("总收入", "總收入", "Total Income", "総収入")
    fun filteredSummary(category: String, count: Int): String =
        t("已筛选「$category」（$count 笔）", "已篩選「$category」（$count 筆）", "Filtered: $category ($count)", "絞り込み「$category」（$count 件）")

    // ---- Daily Screen ----
    fun pendingRecurringBanner(count: Int): String = t(
        "有 $count 笔周期固定账单已到期，点击一键确认入账",
        "有 $count 筆週期固定帳單已到期，點擊一鍵確認入帳",
        "$count recurring bill(s) due — tap to confirm",
        "$count 件の定期項目が期日です。タップして確認"
    )
    val prevDay get() = t("前一天", "前一天", "Previous day", "前日")
    val nextDay get() = t("后一天", "後一天", "Next day", "翌日")
    val todaySuffix get() = t(" · 今天", " · 今天", " · Today", " · 今日")
    val backToToday get() = t("回到今天", "回到今天", "Today", "今日へ戻る")
    val dailyOverview get() = t("当日收支概览", "當日收支概覽", "Daily Summary", "本日の収支")
    val dailyCategoryTotals get() = t("当日各类消费总和", "當日各類消費總和", "Daily Category Totals", "本日カテゴリ合計")
    val emptyDailyTitle get() = t("这一天还没有记账记录", "這一天還沒有記帳記錄", "No records for this day", "この日の記録はまだありません")
    val emptyDailySub get() = t("点击右下角「记一笔」添加支出或收入", "點擊右下角「記一筆」新增支出或收入", "Tap Add to log an expense or income", "右下のボタンから収支を追加できます")
    val dailyDetailsHint get() = t("账单明细（点击可编辑或删除）", "帳單明細（點擊可編輯或刪除）", "Transactions (tap to edit or delete)", "明細一覧（タップで編集・削除）")

    // ---- Weekly Screen ----
    val prevWeek get() = t("上一周", "上一週", "Previous week", "前週")
    val nextWeek get() = t("下一周", "下一週", "Next week", "翌週")
    val thisWeekSuffix get() = t(" · 本周", " · 本週", " · This Week", " · 今週")
    fun weekSubtitle(year: Int): String = t(
        "${year}年 · 周一至周日（7天）",
        "${year}年 · 週一至週日（7天）",
        "$year · Mon – Sun (7 days)",
        "${year}年 · 月〜日（7日間）"
    )
    val backToCurrentWeek get() = t("回到本周", "回到本週", "This Week", "今週へ戻る")
    val weeklyOverview get() = t("周度收支概览", "週度收支概覽", "Weekly Summary", "週間収支")
    val weeklyTrendTitle get() = t("本周消费趋势图", "本週消費趨勢圖", "Weekly Spending Trend", "週間推移グラフ")
    val weeklyCategoryTotals get() = t("本周各类消费总和", "本週各類消費總和", "Weekly Category Totals", "週間カテゴリ合計")
    val emptyWeeklyTitle get() = t("这一周还没有账单记录", "這一週還沒有帳單記錄", "No records this week", "この週の記録はまだありません")
    val emptyTapAddSub get() = t("点击右下角「记一笔」开始记录吧", "點擊右下角「記一筆」開始記錄吧", "Tap Add to start tracking", "右下のボタンから記録を始めましょう")
    val weeklyDetailsTitle get() = t("本周按日账单明细", "本週按日帳單明細", "Daily Breakdown This Week", "今週の日別明細")

    // ---- Monthly / Cycle Screen ----
    val prevPeriod get() = t("上一账期", "上一帳期", "Previous period", "前の期間")
    val nextPeriod get() = t("下一账期", "下一帳期", "Next period", "次の期間")
    fun currentPeriodSuffix(isCustom: Boolean): String = if (isCustom) {
        t(" · 本期", " · 本期", " · Current", " · 今期")
    } else {
        t(" · 本月", " · 本月", " · This Month", " · 今月")
    }
    fun periodDaysLabel(range: String, days: Int): String =
        t("$range（${days}天）", "$range（${days}天）", "$range ($days days)", "$range（${days}日間）")
    fun cycleBadgeLabel(isCustom: Boolean, startDay: Int): String = if (isCustom) {
        t("自定义账期：每月${startDay}日开始 · 切换", "自訂帳期：每月${startDay}日開始 · 切換", "Custom cycle: Day $startDay · Switch", "カスタム期間：毎月${startDay}日開始 · 切替")
    } else {
        t("固定每月1日开始 · 切换", "固定每月1日開始 · 切換", "Calendar month (Day 1) · Switch", "毎月1日開始 · 切替")
    }
    fun backToCurrentPeriod(isCustom: Boolean): String = if (isCustom) {
        t("回到本期", "回到本期", "Current", "今期へ")
    } else {
        t("回到本月", "回到本月", "This Month", "今月へ")
    }
    fun periodOverview(isCustom: Boolean): String = if (isCustom) {
        t("本账期收支概览", "本帳期收支概覽", "Cycle Summary", "期間収支")
    } else {
        t("月度收支概览", "月度收支概覽", "Monthly Summary", "月間収支")
    }
    fun periodTrendTitle(isCustom: Boolean): String = if (isCustom) {
        t("账期消费趋势图", "帳期消費趨勢圖", "Cycle Spending Trend", "期間推移グラフ")
    } else {
        t("本月消费趋势图", "本月消費趨勢圖", "Monthly Spending Trend", "月間推移グラフ")
    }
    fun periodCategoryTotals(isCustom: Boolean): String = if (isCustom) {
        t("本账期各类消费总和", "本帳期各類消費總和", "Cycle Category Totals", "期間カテゴリ合計")
    } else {
        t("本月各类消费总和", "本月各類消費總和", "Monthly Category Totals", "月間カテゴリ合計")
    }
    val emptyMonthlyTitle get() = t("这个账期还没有账单记录", "這個帳期還沒有帳單記錄", "No records for this period", "この期間の記録はまだありません")
    val dailyDetailsListTitle get() = t("按日账单明细", "按日帳單明細", "Daily Breakdown", "日別明細")

    // ---- Search Screen ----
    val searchPlaceholder get() = t("搜索备注或原因分类（如：食堂、地铁）", "搜尋備註或分類（如：餐廳、捷運）", "Search notes or categories (e.g. lunch, metro)", "メモ・カテゴリを検索（例：ランチ、電車）")
    val clearText get() = t("清空", "清空", "Clear", "クリア")
    val filterAll get() = t("全部", "全部", "All", "すべて")
    val filterExpenseOnly get() = t("仅支出", "僅支出", "Expenses", "支出のみ")
    val filterIncomeOnly get() = t("仅收入", "僅收入", "Income", "収入のみ")
    val amountFilterDesc get() = t("金额范围筛选", "金額範圍篩選", "Filter by amount", "金額範囲で絞り込み")
    val searchPeriodAll get() = t("全部时间", "全部時間", "All Time", "全期間")
    val searchPeriodCycle get() = t("本账期", "本帳期", "This Cycle", "今期")
    val searchPeriodMonth get() = t("本月", "本月", "This Month", "今月")
    val searchPeriod30Days get() = t("近30天", "近30天", "Last 30d", "直近30日")
    val searchPeriodThisYear get() = t("今年", "今年", "This Year", "今年")
    val allCategories get() = t("全部分类", "全部分類", "All Categories", "すべて")
    val minAmount get() = t("最小金额", "最小金額", "Min", "最小金額")
    val maxAmount get() = t("最大金额", "最大金額", "Max", "最大金額")
    val resetAllFilters get() = t("重置全部筛选", "重設全部篩選", "Reset Filters", "すべてリセット")
    fun matchedCount(count: Int): String = t("匹配 $count 笔", "符合 $count 筆", "$count matched", "$count 件一致")
    val emptySearchTitle get() = t("没有找到符合条件的账单", "沒有找到符合條件的帳單", "No matching records found", "一致する明細が見つかりません")
    val emptySearchSub get() = t("尝试更换关键词或放宽筛选条件", "嘗試更換關鍵詞或放寬篩選條件", "Try another keyword or clear filters", "キーワードや条件を変更してください")

    // ---- Transaction Editor Sheet ----
    val addTransactionTitle get() = t("记一笔", "記一筆", "New Record", "記帳する")
    val editTransactionTitle get() = t("编辑账单", "編輯帳單", "Edit Record", "明細を編集")
    val deleteTransactionDesc get() = t("删除账单", "刪除帳單", "Delete record", "明細を削除")
    val amountLabel get() = t("金额（支持 15+8.5 算式计算）", "金額（支援 15+8.5 算式計算）", "Amount (supports 15+8.5 math)", "金額（15+8.5 などの計算式に対応）")
    val amountPlaceholder get() = t("0.00 或 12.5+6", "0.00 或 12.5+6", "0.00 or 12.5+6", "0.00 または 12.5+6")
    fun exprPreviewResult(formatted: String): String = t(
        "算式结果：$formatted（可直接保存或点 = 结算）",
        "算式結果：$formatted（可直接儲存或點 = 結算）",
        "Result: $formatted (save directly or tap =)",
        "計算結果：$formatted（そのまま保存または = で確定）"
    )
    val exprIncomplete get() = t("算式输入中，请补全数字…", "算式輸入中，請補全數字…", "Finish entering expression…", "計算式を入力中…")
    val expenseCategoryLabel get() = t("支出原因", "支出原因", "Expense Category", "支出カテゴリ")
    val incomeCategoryLabel get() = t("收入来源", "收入來源", "Income Source", "収入カテゴリ")
    val addCategoryChip get() = t("新增分类", "新增分類", "New", "新規追加")
    val noteOptional get() = t("备注（选填）", "備註（選填）", "Note (optional)", "メモ（任意）")
    val notePlaceholder get() = t("补充说明，例如：食堂午饭、买教材", "補充說明，例如：餐廳午飯、買書", "e.g. Lunch, Coffee, Subway", "例：ランチ、コーヒー、定期券")
    val invalidAmountError get() = t("请输入大于 0 的有效金额或完整算式", "請輸入大於 0 的有效金額或完整算式", "Enter a valid amount > 0 or complete expression", "0より大きい有効な金額または計算式を入力してください")
    val pickCategoryError get() = t("请选择一个原因分类", "請選擇一個原因分類", "Please select a category", "カテゴリを選択してください")
    val saveBill get() = t("保存账单", "儲存帳單", "Save Record", "保存する")
    val saveChanges get() = t("保存修改", "儲存修改", "Save Changes", "変更を保存")
    val newExpenseCatTitle get() = t("新增支出分类", "新增支出分類", "New Expense Category", "支出カテゴリを追加")
    val newIncomeCatTitle get() = t("新增收入分类", "新增收入分類", "New Income Category", "収入カテゴリを追加")
    val categoryNameLabel get() = t("分类名称", "分類名稱", "Category Name", "カテゴリ名")
    val categoryNamePlaceholder get() = t("例如：咖啡、宠物、房租", "例如：咖啡、寵物、房租", "e.g. Coffee, Pets, Rent", "例：カフェ、ペット、家賃")
    val addAndSelect get() = t("添加并选中", "新增並選中", "Add & Select", "追加して選択")
    val pickTimeTitle get() = t("选择记录时间", "選擇記錄時間", "Select Time", "時刻を選択")
    val deleteBillConfirmTitle get() = t("删除这笔账单？", "刪除這筆帳單？", "Delete this record?", "この明細を削除しますか？")
    fun deleteBillConfirmMsg(cat: String, formattedAmt: String): String = t(
        "删除后将无法恢复：${categoryDisplayName(cat)} $formattedAmt",
        "刪除後將無法恢復：${categoryDisplayName(cat)} $formattedAmt",
        "This cannot be undone: ${categoryDisplayName(cat)} $formattedAmt",
        "削除すると元に戻せません：${categoryDisplayName(cat)} $formattedAmt"
    )

    // ---- Budget & Billing Cycle ----
    val billingCycleModeTitle get() = t("账期计算模式", "帳期計算模式", "Billing Cycle Mode", "集計期間モード")
    val billingCycleChoosePrompt get() = t("选择每个月账单与预算的起止统计方式：", "選擇每個月帳單與預算的起止統計方式：", "Choose how monthly bills & budgets reset:", "月次集計と予算の開始日を選択してください：")
    val fixedFirstDay get() = t("固定每月1日开始", "固定每月1日開始", "Fixed 1st of month", "毎月1日開始（暦月）")
    val customStartDay get() = t("自定义起始日", "自訂起始日", "Custom start day", "開始日をカスタム")
    val quickPaydayPresets get() = t("常用发薪日 / 账单日快捷选择：", "常用發薪日 / 帳單日快捷選擇：", "Quick presets (payday / statement):", "よく使う設定（給料日など）：")
    fun dayOfMonthChip(d: Int): String = t("${d}日", "${d}日", "Day $d", "${d}日")
    val pickExactDayPrompt get() = t("或选择每月具体起始日（2日 ~ 31日）：", "或選擇每月具體起始日（2日 ~ 31日）：", "Or pick exact start day (2 – 31):", "または開始日を選択（2日〜31日）：")
    fun shortMonthNote(day: Int): String = t(
        "注：遇到 2 月等没有 $day 日的月份，将自动从该月最后一天起算。",
        "註：遇到 2 月等沒有 $day 日的月份，將自動從該月最後一天起算。",
        "Note: In shorter months (e.g. Feb), it starts on the last day of that month.",
        "注：${day}日がない月（2月など）は、その月の末日から開始されます。"
    )
    fun currentModeSummary(isCustom: Boolean, day: Int): String = if (!isCustom) {
        t("当前模式：自然月（每月 1 日 - 月末）", "當前模式：自然月（每月 1 日 - 月末）", "Current: Calendar Month (1st – End)", "現在：暦月（毎月1日〜末日）")
    } else {
        t("当前模式：每月 $day 日开始计算", "當前模式：每月 $day 日開始計算", "Current: Starts on Day $day each month", "現在：毎月 $day 日から集計")
    }
    fun periodRangeSummary(range: String, days: Int): String = t(
        "本账期范围：$range（共 $days 天）",
        "本帳期範圍：$range（共 $days 天）",
        "Current cycle: $range ($days days)",
        "今期の範囲：$range（全${days}日）"
    )
    val applyConfirm get() = t("确定应用", "確定套用", "Apply", "適用する")

    val monthlyBudgetCardTitle get() = t("账期总预算与日均额度", "帳期總預算與日均額度", "Cycle Budget & Daily Pace", "期間予算と1日あたり目安")
    val budgetEmptyHint get() = t(
        "设置每期支出上限和预警线（如 80%），实时查看剩余日均可使用额度并在快超支时提醒。",
        "設定每期支出上限和預警線（如 80%），即時查看剩餘日均可使用額度並在快超支時提醒。",
        "Set a spending cap and alert threshold (e.g. 80%) to track daily allowance in real time.",
        "期間の上限額と警告ライン（例：80%）を設定すると、1日あたりの残高を確認できます。"
    )
    val exceededLabel get() = t("已超支", "已超支", "Over Budget", "予算超過")
    val remainingAvailableLabel get() = t("本期剩余可用", "本期剩餘可用", "Remaining", "今期の残り予算")
    fun budgetUsedSummary(percentStr: String, threshold: Int): String = t(
        "已用 $percentStr（预警线 ${threshold}%）",
        "已用 $percentStr（預警線 ${threshold}%）",
        "$percentStr used (Alert at $threshold%)",
        "$percentStr 使用（警告 ${threshold}%）"
    )
    fun elapsedDaysTag(summary: BudgetSummary): String = when {
        summary.isCurrentMonth -> t("已过 ${summary.elapsedDays} 天", "已過 ${summary.elapsedDays} 天", "${summary.elapsedDays}d elapsed", "${summary.elapsedDays}日経過")
        summary.isPastMonth -> t("全期 ${summary.totalDaysInMonth} 天", "全期 ${summary.totalDaysInMonth} 天", "${summary.totalDaysInMonth}d total", "全${summary.totalDaysInMonth}日")
        else -> t("尚未开始", "尚未開始", "Not started", "未開始")
    }
    fun remainingDaysSub(summary: BudgetSummary): String = when {
        !summary.hasBudget -> t("设预算后计算", "設預算後計算", "Set budget first", "予算設定後に計算")
        summary.isPastMonth -> t("该期已结束", "該期已結束", "Period ended", "期間終了")
        summary.alertLevel == BudgetAlertLevel.EXCEEDED -> t("已超支（剩 ${summary.remainingDays} 天）", "已超支（剩 ${summary.remainingDays} 天）", "Over (${summary.remainingDays}d left)", "超過（残り${summary.remainingDays}日）")
        summary.isCurrentMonth -> t("含今日剩 ${summary.remainingDays} 天", "含今日剩 ${summary.remainingDays} 天", "${summary.remainingDays}d left incl. today", "本日含め残り${summary.remainingDays}日")
        else -> t("全期 ${summary.remainingDays} 天", "全期 ${summary.remainingDays} 天", "${summary.remainingDays}d total", "全${summary.remainingDays}日")
    }
    val dailyUsedLabel get() = t("日均使用额度", "日均使用額度", "Daily Avg Spent", "1日平均支出")
    val dailyAvailLabel get() = t("剩余日均可用", "剩餘日均可用", "Daily Allowance", "1日あたり残り目安")
    val notSet get() = t("未设置", "未設定", "Not set", "未設定")
    val ended get() = t("已结束", "已結束", "Ended", "終了")
    val budgetExceededBanner get() = t("本账期支出已超出预算，请注意控制后续消费！", "本帳期支出已超出預算，請注意控制後續消費！", "Spending has exceeded your budget for this period!", "今期の支出が予算を超過しています！")
    fun budgetWarningBanner(threshold: Int): String = t(
        "预算预警：本账期支出已达预警线（${threshold}%），请按剩余日均额度合理安排开销。",
        "預算預警：本帳期支出已達預警線（${threshold}%），請按剩餘日均額度合理安排開銷。",
        "Alert: Spending reached $threshold% of budget. Pace within your daily allowance.",
        "警告：支出が予算の${threshold}%に達しました。残り目安を意識して管理しましょう。"
    )

    val categoryBudgetsTitle get() = t("分类独立预算", "分類獨立預算", "Category Budgets", "カテゴリ別予算")
    val addLimit get() = t("添加限额", "新增限額", "Add Limit", "上限を追加")
    val categoryBudgetsHint get() = t(
        "可单独为“餐饮”“购物”“娱乐”等消费分类设定每期子上限，超支单独提醒。",
        "可單獨為「餐飲」「購物」「娛樂」等消費分類設定每期子上限，超支單獨提醒。",
        "Set sub-limits for Dining, Shopping, Entertainment, etc. with individual alerts.",
        "食費や買い物などカテゴリごとに上限を設定し、個別に警告できます。"
    )
    val overLimitShort get() = t("超支", "超支", "Over", "超過")
    val addCategoryBudgetTitle get() = t("添加分类独立预算", "新增分類獨立預算", "Add Category Budget", "カテゴリ予算を追加")
    fun editCategoryBudgetTitle(cat: String): String = t(
        "调整「${categoryDisplayName(cat)}」预算",
        "調整「${categoryDisplayName(cat)}」預算",
        "Edit ${categoryDisplayName(cat)} Budget",
        "「${categoryDisplayName(cat)}」の予算を調整"
    )
    val pickExpenseCat get() = t("选择消费分类", "選擇消費分類", "Choose Expense Category", "支出カテゴリを選択")
    val categoryLimitLabel get() = t("该分类每期限额", "該分類每期限額", "Cycle Limit for Category", "このカテゴリの期間上限")
    val categoryLimitPlaceholder get() = t("例如：800.00", "例如：800.00", "e.g. 800.00", "例：800.00")
    val pickCategoryShortErr get() = t("请选择一个分类", "請選擇一個分類", "Select a category", "カテゴリを選択してください")
    val enterPositiveBudgetErr get() = t("请输入大于 0 的预算金额", "請輸入大於 0 的預算金額", "Enter a budget amount > 0", "0より大きい予算額を入力してください")
    val deleteLimit get() = t("删除限额", "刪除限額", "Remove Limit", "上限を削除")

    fun compactBudgetBannerText(periodLabel: String, summary: BudgetSummary, percentStr: String): String = when {
        summary.alertLevel == BudgetAlertLevel.EXCEEDED -> t(
            "${periodLabel}已超支 ${Formatters.formatCents(-summary.remainingInCents)}（已用 $percentStr）",
            "${periodLabel}已超支 ${Formatters.formatCents(-summary.remainingInCents)}（已用 $percentStr）",
            "$periodLabel over by ${Formatters.formatCents(-summary.remainingInCents)} ($percentStr)",
            "${periodLabel} 超過 ${Formatters.formatCents(-summary.remainingInCents)}（$percentStr）"
        )
        summary.alertLevel == BudgetAlertLevel.WARNING -> t(
            "${periodLabel}预算预警：已用 $percentStr，剩余 ${Formatters.formatCents(summary.remainingInCents)}",
            "${periodLabel}預算預警：已用 $percentStr，剩餘 ${Formatters.formatCents(summary.remainingInCents)}",
            "$periodLabel alert: $percentStr used, ${Formatters.formatCents(summary.remainingInCents)} left",
            "${periodLabel} 警告：$percentStr 使用、残り ${Formatters.formatCents(summary.remainingInCents)}"
        )
        else -> t(
            "${periodLabel}预算进度：已用 $percentStr，剩余 ${Formatters.formatCents(summary.remainingInCents)}",
            "${periodLabel}預算進度：已用 $percentStr，剩餘 ${Formatters.formatCents(summary.remainingInCents)}",
            "$periodLabel: $percentStr used, ${Formatters.formatCents(summary.remainingInCents)} left",
            "${periodLabel}：$percentStr 使用、残り ${Formatters.formatCents(summary.remainingInCents)}"
        )
    }

    fun budgetSettingTitle(periodLabel: String): String = t(
        "设置 $periodLabel 预算",
        "設定 $periodLabel 預算",
        "Set $periodLabel Budget",
        "$periodLabel の予算設定"
    )
    val cycleExpenseBudgetLabel get() = t("本账期支出预算", "本帳期支出預算", "Cycle Expense Budget", "期間の支出予算")
    val budgetPlaceholder get() = t("例如：2000.00", "例如：2000.00", "e.g. 2000.00", "例：2000.00")
    fun dailyBudgetPreview(days: Int, formattedDaily: String): String = t(
        "折合本期（${days}天）日均预算约 $formattedDaily/天",
        "折合本期（${days}天）日均預算約 $formattedDaily/天",
        "Equals ~$formattedDaily/day across $days days",
        "今期（${days}日）の1日目安：約 $formattedDaily/日"
    )
    val warningRatioLabel get() = t("预警提醒比例（同时适用于总预算与分类预算）", "預警提醒比例（同時適用於總預算與分類預算）", "Alert Threshold (Total & Category Budgets)", "警告ライン（総予算・カテゴリ共通）")
    val applyAsDefaultBudget get() = t("设为每期默认预算", "設為每期預設預算", "Set as default for every period", "毎期のデフォルト予算にする")
    val disableBudget get() = t("关闭预算", "關閉預算", "Turn Off", "予算をオフ")

    val budgetAlertExceededTitle get() = t("预算超支提醒", "預算超支提醒", "Budget Exceeded", "予算超過アラート")
    val budgetAlertWarningTitle get() = t("预算预警提醒", "預算預警提醒", "Budget Alert", "予算警告アラート")
    fun budgetAlertMonthSummary(summary: BudgetSummary, pct: Int): String = t(
        "【账期总预算】${Formatters.formatPeriodTitle(summary.period)} 累计支出 ${Formatters.formatCents(summary.spentInCents)} / ${Formatters.formatCents(summary.budgetInCents)}（$pct%）。",
        "【帳期總預算】${Formatters.formatPeriodTitle(summary.period)} 累計支出 ${Formatters.formatCents(summary.spentInCents)} / ${Formatters.formatCents(summary.budgetInCents)}（$pct%）。",
        "[Cycle Budget] ${Formatters.formatPeriodTitle(summary.period)} spent ${Formatters.formatCents(summary.spentInCents)} / ${Formatters.formatCents(summary.budgetInCents)} ($pct%).",
        "【総予算】${Formatters.formatPeriodTitle(summary.period)} 累計支出 ${Formatters.formatCents(summary.spentInCents)} / ${Formatters.formatCents(summary.budgetInCents)}（$pct%）。"
    )
    fun budgetAlertMonthDetail(summary: BudgetSummary): String {
        val dailyAvail = summary.remainingDailyAvailableInCents
        return when {
            summary.alertLevel == BudgetAlertLevel.EXCEEDED -> t(
                "已超支 ${Formatters.formatCents(-summary.remainingInCents)}，日均已用 ${Formatters.formatCents(summary.dailyAverageSpentInCents)}/天。",
                "已超支 ${Formatters.formatCents(-summary.remainingInCents)}，日均已用 ${Formatters.formatCents(summary.dailyAverageSpentInCents)}/天。",
                "Over by ${Formatters.formatCents(-summary.remainingInCents)} (avg ${Formatters.formatCents(summary.dailyAverageSpentInCents)}/day).",
                "${Formatters.formatCents(-summary.remainingInCents)} 超過しています（平均 ${Formatters.formatCents(summary.dailyAverageSpentInCents)}/日）。"
            )
            dailyAvail != null && summary.remainingDays > 0 -> t(
                "剩余 ${Formatters.formatCents(summary.remainingInCents)}，余下 ${summary.remainingDays} 天日均可用 ${Formatters.formatCents(dailyAvail)}。",
                "剩餘 ${Formatters.formatCents(summary.remainingInCents)}，餘下 ${summary.remainingDays} 天日均可用 ${Formatters.formatCents(dailyAvail)}。",
                "${Formatters.formatCents(summary.remainingInCents)} left (${Formatters.formatCents(dailyAvail)}/day for ${summary.remainingDays}d).",
                "残り ${Formatters.formatCents(summary.remainingInCents)}（残り${summary.remainingDays}日間 ${Formatters.formatCents(dailyAvail)}/日）。"
            )
            else -> t(
                "剩余可用 ${Formatters.formatCents(summary.remainingInCents)}。",
                "剩餘可用 ${Formatters.formatCents(summary.remainingInCents)}。",
                "${Formatters.formatCents(summary.remainingInCents)} remaining.",
                "残り ${Formatters.formatCents(summary.remainingInCents)}。"
            )
        }
    }
    fun budgetAlertCatSummary(catAlert: CategoryBudgetStatus, pct: Int): String = t(
        "【分类限额 · ${categoryDisplayName(catAlert.category)}】本期已用 ${Formatters.formatCents(catAlert.spentInCents)} / ${Formatters.formatCents(catAlert.budgetInCents)}（$pct%）。",
        "【分類限額 · ${categoryDisplayName(catAlert.category)}】本期已用 ${Formatters.formatCents(catAlert.spentInCents)} / ${Formatters.formatCents(catAlert.budgetInCents)}（$pct%）。",
        "[${categoryDisplayName(catAlert.category)}] Used ${Formatters.formatCents(catAlert.spentInCents)} / ${Formatters.formatCents(catAlert.budgetInCents)} ($pct%).",
        "【カテゴリ上限 · ${categoryDisplayName(catAlert.category)}】使用 ${Formatters.formatCents(catAlert.spentInCents)} / ${Formatters.formatCents(catAlert.budgetInCents)}（$pct%）。"
    )

    // ---- Recurring Bills ----
    val recurringTitle get() = t("周期性固定账单", "週期性固定帳單", "Recurring Bills", "定期固定項目")
    val addRecurringButton get() = t("添加周期账单（房租/话费/会员等）", "新增週期帳單（房租/話費/會員等）", "Add Recurring Bill (Rent, Plan, Sub)", "定期項目を追加（家賃・通信費など）")
    val recurringEmptyHint get() = t(
        "还没有设置周期性账单。添加后可选择「到期自动入账」或「打开 App 弹窗一键确认」。",
        "還沒有設定週期性帳單。新增後可選擇「到期自動入帳」或「打開 App 彈窗一鍵確認」。",
        "No recurring bills yet. Choose auto-post on due date or one-tap confirm when opening.",
        "定期項目はまだありません。期日での自動記帳や起動時のワンタップ確認を設定できます。"
    )
    fun recurringFrequencyLabel(freq: RecurringFrequency): String = when (freq) {
        RecurringFrequency.MONTHLY -> t("每月", "每月", "Monthly", "毎月")
        RecurringFrequency.WEEKLY -> t("每周", "每週", "Weekly", "毎週")
    }
    fun recurringScheduleLabel(bill: RecurringBill): String = when (bill.frequency) {
        RecurringFrequency.MONTHLY -> {
            val d = bill.dayOfPeriod.coerceIn(1, 31)
            t("每月 $d 日", "每月 $d 日", "Monthly on Day $d", "毎月 ${d}日")
        }
        RecurringFrequency.WEEKLY -> {
            val idx = bill.dayOfPeriod.coerceIn(1, 7) - 1
            val dayName = weekDayLabels()[idx]
            t("每周$dayName", "每週$dayName", "Every $dayName", "毎週${dayName}曜")
        }
    }
    fun recurringMetaLine(bill: RecurringBill): String =
        "${categoryDisplayName(bill.category)} · ${recurringScheduleLabel(bill)} · ${if (bill.autoPost) t("自动入账", "自動入帳", "Auto-post", "自動記帳") else t("弹窗确认", "彈窗確認", "Prompt", "確認通知")}"
    fun nextExecutionDate(dateStr: String): String = t("下次执行：$dateStr", "下次執行：$dateStr", "Next due: $dateStr", "次回予定：$dateStr")
    val postNow get() = t("立即记一笔", "立即記一筆", "Post Now", "今すぐ記帳")
    fun weekDayLabels(): List<String> = when (lang) {
        ResolvedLanguage.ZH_CN -> listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
        ResolvedLanguage.ZH_TW -> listOf("週一", "週二", "週三", "週四", "週五", "週六", "週日")
        ResolvedLanguage.EN -> listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        ResolvedLanguage.JA -> listOf("月", "火", "水", "木", "金", "土", "日")
    }
    val addRecurringTitle get() = t("新增周期固定账单", "新增週期固定帳單", "New Recurring Bill", "定期項目を追加")
    val editRecurringTitle get() = t("编辑周期固定账单", "編輯週期固定帳單", "Edit Recurring Bill", "定期項目を編集")
    val recurringExpense get() = t("固定支出", "固定支出", "Recurring Expense", "固定支出")
    val recurringIncome get() = t("固定收入", "固定收入", "Recurring Income", "固定収入")
    val titleLabel get() = t("名称", "名稱", "Title", "名称")
    val recurringTitlePlaceholder get() = t("如：房租、话费、会员订阅、生活费", "如：房租、話費、會員訂閱、生活費", "e.g. Rent, Phone, Subscription", "例：家賃、携帯代、サブスク")
    val amountPerPeriod get() = t("每期金额", "每期金額", "Amount", "1回あたりの金額")
    val categoryLabel get() = t("分类", "分類", "Category", "カテゴリ")
    val repeatCycleLabel get() = t("重复周期", "重複週期", "Frequency", "繰り返し周期")
    fun monthlyExecutionDay(day: Int): String = t("每月执行日期（当前：每月 $day 日）", "每月執行日期（當前：每月 $day 日）", "Day of month (Current: Day $day)", "毎月の実行日（現在：${day}日）")
    val minusOneDay get() = t("-1 天", "-1 天", "-1 Day", "-1日")
    val plusOneDay get() = t("+1 天", "+1 天", "+1 Day", "+1日")
    val autoPostOnDue get() = t("到期自动入账", "到期自動入帳", "Auto-post on due date", "期日に自動記帳")
    val autoPostOffHint get() = t("关闭则在到期打开 App 时弹窗提示一键确认", "關閉則在到期打開 App 時彈窗提示一鍵確認", "If off, prompts for one-tap confirmation on launch", "オフの場合、起動時にワンタップ確認を表示します")
    val enterPositiveAmountErr get() = t("请输入大于 0 的有效金额", "請輸入大於 0 的有效金額", "Enter a valid amount > 0", "0より大きい有効な金額を入力してください")
    val selectCategoryErr get() = t("请选择分类", "請選擇分類", "Please select a category", "カテゴリを選択してください")
    fun dueRecurringTitle(count: Int): String = t("周期账单到期提醒（$count 笔）", "週期帳單到期提醒（$count 筆）", "Due Recurring Bills ($count)", "定期項目の期日通知（$count 件）")
    val skipThisPeriod get() = t("跳过本期", "跳過本期", "Skip", "スキップ")
    val confirmPost get() = t("确认入账", "確認入帳", "Confirm", "記帳する")
    val confirmAllPost get() = t("一键全部入账", "一鍵全部入帳", "Confirm All", "すべて記帳")
    val handleLater get() = t("稍后处理", "稍後處理", "Later", "後で")

    // ---- Charts & Category Stats ----
    val barChart get() = t("柱状", "柱狀", "Bar", "棒")
    val lineChart get() = t("折线", "折線", "Line", "折れ線")
    val barChartDesc get() = t("柱状图", "柱狀圖", "Bar chart", "棒グラフ")
    val lineChartDesc get() = t("折线图", "折線圖", "Line chart", "折れ線グラフ")
    val expenseTrend get() = t("支出趋势", "支出趨勢", "Expense Trend", "支出推移")
    val incomeTrend get() = t("收入趋势", "收入趨勢", "Income Trend", "収入推移")
    fun peakLabel(formatted: String): String = t("峰值 $formatted", "峰值 $formatted", "Peak $formatted", "最大 $formatted")
    val noExpenseInPeriod get() = t("当前时间段暂无支出记录", "當前時間段暫無支出記錄", "No expenses in this period", "この期間の支出はありません")
    val noIncomeInPeriod get() = t("当前时间段暂无收入记录", "當前時間段暫無收入記錄", "No income in this period", "この期間の収入はありません")
    fun chartTapHint(dateWithWeekday: String): String = t(
        "$dateWithWeekday（点击图表可查看其他日期）",
        "$dateWithWeekday（點擊圖表可查看其他日期）",
        "$dateWithWeekday (tap chart to inspect any day)",
        "$dateWithWeekday（タップで他の日を表示）"
    )
    fun dailyAvgStatLabel(isExpense: Boolean): String = if (isExpense) {
        t("日均支出", "日均支出", "Daily Avg Exp", "1日平均支出")
    } else {
        t("日均收入", "日均收入", "Daily Avg Inc", "1日平均収入")
    }
    val highestDayLabel get() = t("最高单日", "最高單日", "Peak Day", "最高日額")
    val activeDaysLabel get() = t("有记录天数", "有記錄天數", "Active Days", "記録日数")
    fun activeDaysValue(active: Int, total: Int): String = t("$active / ${total}天", "$active / ${total}天", "$active / ${total}d", "$active / ${total}日")
    fun dashedLegend(formattedBudgetDaily: String): String = t(
        "虚线说明：青色为实际日均支出，琥珀色为计划日均预算（$formattedBudgetDaily/天）",
        "虛線說明：青色為實際日均支出，琥珀色為計劃日均預算（$formattedBudgetDaily/天）",
        "Dashed lines: Teal = actual daily avg, Amber = planned budget ($formattedBudgetDaily/d)",
        "破線：青＝実際の1日平均、橙＝計画日割り予算（$formattedBudgetDaily/日）"
    )
    fun categoryStatsSubtitle(catCount: Int, formattedTotal: String): String = t(
        "共 $catCount 类 · 合计 $formattedTotal（点击分类可筛选明细）",
        "共 $catCount 類 · 合計 $formattedTotal（點擊分類可篩選明細）",
        "$catCount categories · Total $formattedTotal (tap to filter)",
        "$catCount カテゴリ · 合計 $formattedTotal（タップで絞り込み）"
    )
    val noExpenseStats get() = t("暂无支出分类统计数据", "暫無支出分類統計數據", "No expense stats yet", "支出データがありません")
    val noIncomeStats get() = t("暂无收入分类统计数据", "暫無收入分類統計數據", "No income stats yet", "収入データがありません")
    fun categoryWithCount(category: String, count: Int): String {
        val display = categoryDisplayName(category)
        return if (count > 0) t("$display (${count}笔)", "$display (${count}筆)", "$display ($count)", "$display (${count}件)") else display
    }

    // ---- Settings Screen ----
    val langAndCurrencyTitle get() = t("语言与货币", "語言與貨幣", "Language & Currency", "言語と通貨")
    val appLanguageLabel get() = t("界面语言", "介面語言", "Display Language", "表示言語")
    val currencyUnitLabel get() = t("记账货币单位", "記帳貨幣單位", "Currency", "通貨単位")
    val chooseCurrencyTitle get() = t("选择记账货币", "選擇記帳貨幣", "Select Currency", "通貨を選択")
    fun languageOptionLabel(option: AppLanguage): String = when (option) {
        AppLanguage.SYSTEM -> t("跟随系统", "跟隨系統", "System", "システム")
        else -> option.nativeLabel
    }
    fun themeModeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> t("跟随系统", "跟隨系統", "System", "システム")
        ThemeMode.LIGHT -> t("浅色模式", "淺色模式", "Light", "ライト")
        ThemeMode.DARK -> t("深色模式", "深色模式", "Dark", "ダーク")
    }
    val manageShort get() = t("管理", "管理", "Manage", "管理")
    fun recurringSummaryEnabled(activeCount: Int, nextDateStr: String): String = t(
        "已启用 $activeCount 项周期规则 · 最近到期：$nextDateStr",
        "已啟用 $activeCount 項週期規則 · 最近到期：$nextDateStr",
        "$activeCount active rule(s) · Next due: $nextDateStr",
        "$activeCount 件有効 · 次回：$nextDateStr"
    )
    val recurringSummaryEmpty get() = t(
        "尚未启用周期账单，可设置房租、话费、会员订阅或每月固定生活费。",
        "尚未啟用週期帳單，可設定房租、話費、會員訂閱或每月固定生活費。",
        "No recurring bills active. Add rent, phone plan, or subscriptions.",
        "定期項目はありません。家賃・通信費・サブスクなどを登録できます。"
    )
    val switchMode get() = t("切换模式", "切換模式", "Switch", "切替")
    val appearanceTitle get() = t("外观与深色模式", "外觀與深色模式", "Appearance & Dark Mode", "外観とダークモード")
    val categoryManagerTitle get() = t("消费与收入分类管理", "消費與收入分類管理", "Category Management", "カテゴリ管理")
    val resetDefault get() = t("恢复默认", "恢復預設", "Reset", "初期化")
    fun expenseCategoryChip(count: Int): String = t("支出分类 ($count)", "支出分類 ($count)", "Expenses ($count)", "支出 ($count)")
    fun incomeCategoryChip(count: Int): String = t("收入分类 ($count)", "收入分類 ($count)", "Income ($count)", "収入 ($count)")
    val addExpenseCatPlaceholder get() = t("添加新支出分类，如：咖啡、宠物", "新增支出分類，如：咖啡、寵物", "New expense category (e.g. Coffee)", "新しい支出カテゴリ（例：カフェ）")
    val addIncomeCatPlaceholder get() = t("添加新收入分类，如：奖金", "新增收入分類，如：獎金", "New income category (e.g. Bonus)", "新しい収入カテゴリ（例：ボーナス）")
    val enterCatNameFirst get() = t("请先输入分类名称", "請先輸入分類名稱", "Please enter a category name", "カテゴリ名を入力してください")
    fun catAddedNotice(name: String): String = t("已添加分类「$name」", "已新增分類「$name」", "Added category \"$name\"", "カテゴリ「$name」を追加しました")
    val catExistsNotice get() = t("该分类已存在", "該分類已存在", "Category already exists", "このカテゴリは既に存在します")
    val catRemoveTip get() = t("点击分类右侧 × 可移除（至少保留 1 个，不影响已记历史账单）", "點擊分類右側 × 可移除（至少保留 1 個，不影響已記歷史帳單）", "Tap × to remove (keep at least 1; past records stay intact)", "× で削除できます（最低1件必要・過去の明細には影響しません）")
    val keepOneCatNotice get() = t("至少需要保留 1 个分类", "至少需要保留 1 個分類", "Keep at least 1 category", "少なくとも1つのカテゴリが必要です")
    fun catRemovedNotice(name: String): String = t("已移除分类「${categoryDisplayName(name)}」", "已移除分類「${categoryDisplayName(name)}」", "Removed \"${categoryDisplayName(name)}\"", "「${categoryDisplayName(name)}」を削除しました")
    val backupSectionTitle get() = t("数据备份与恢复", "數據備份與恢復", "Backup & Restore", "バックアップと復元")
    fun backupSectionSubtitle(count: Int): String = t(
        "当前本地共保存 $count 笔账单。JSON 备份包含全部账单、周期账单、账期模式、自定义分类、语言货币与预算设置。",
        "當前本地共儲存 $count 筆帳單。JSON 備份包含全部帳單、週期帳單、帳期模式、自訂分類、語言貨幣與預算設定。",
        "$count local records. JSON backup includes records, recurring bills, cycle, categories, language, currency & budgets.",
        "現在 $count 件をローカル保存中。JSONには全明細・定期項目・集計期間・カテゴリ・言語通貨・予算が含まれます。"
    )
    val exportJsonButton get() = t("导出完整备份（JSON）", "匯出完整備份（JSON）", "Export Full Backup (JSON)", "完全バックアップをエクスポート (JSON)")
    val restoreJsonButton get() = t("从 JSON 备份恢复数据", "從 JSON 備份恢復數據", "Restore from JSON Backup", "JSONバックアップから復元")
    val exportCsvButton get() = t("导出全部账单为 CSV（Excel 表格）", "匯出全部帳單為 CSV（Excel 表格）", "Export All Records as CSV", "全明細を CSV でエクスポート")
    val widgetTipTitle get() = t("安卓桌面小组件已就绪", "安卓桌面小工具已就緒", "Android Home Widget Ready", "ホーム画面ウィジェット対応")
    val widgetTipDesc get() = t(
        "长按手机主屏幕空白处 → 点击「微件 / 小组件」→ 找到「像素记账」，即可在桌面实时查看本账期剩余日均可用额度，并点击「+ 记一笔」秒速记账。",
        "長按手機主螢幕空白處 → 點擊「小工具」→ 找到「像素記帳」，即可在桌面即時查看本帳期剩餘日均可用額度，並點擊「+ 記一筆」秒速記帳。",
        "Long-press your home screen → Widgets → PixelLedger to view daily allowance and quick-add transactions.",
        "ホーム画面を長押し → ウィジェット → PixelLedger を追加すると、1日あたりの残り予算確認や素早い記帳ができます。"
    )
    val chooseRestoreModeTitle get() = t("选择数据恢复方式", "選擇數據恢復方式", "Choose Restore Mode", "復元方法を選択")
    val restoreMergeDesc get() = t("• 合并导入：保留手机上现有账单，追加备份中的新记录（自动跳过重复项）。", "• 合併匯入：保留手機上現有帳單，追加備份中的新記錄（自動跳過重複項）。", "• Merge: Keep current records and append new ones (skips duplicates).", "• マージ復元：現在のデータを残し、重複を除いて追加します。")
    val restoreReplaceDesc get() = t("• 覆盖恢复：清空当前所有账单与预算设置，完全还原为备份文件内容。", "• 覆蓋恢復：清空當前所有帳單與預算設定，完全還原為備份檔案內容。", "• Replace: Wipe all current data and restore strictly from backup.", "• 上書き復元：現在の全データを削除し、バックアップ内容で置き換えます。")
    val restoreMergeBtn get() = t("合并导入（推荐）", "合併匯入（推薦）", "Merge (Recommended)", "マージ（推奨）")
    val restoreReplaceBtn get() = t("覆盖恢复", "覆蓋恢復", "Replace", "上書き復元")
    val resetCatConfirmTitle get() = t("恢复默认分类？", "恢復預設分類？", "Reset default categories?", "デフォルトに戻しますか？")
    fun resetCatConfirmMsg(isExpense: Boolean): String = if (isExpense) {
        t("将把当前支出分类列表重置为内置默认分类，已记录的历史账单不受影响。", "將把當前支出分類列表重設為內建預設分類，已記錄的歷史帳單不受影響。", "Reset expense categories to defaults. Existing transactions won't be affected.", "支出カテゴリを初期状態に戻します。過去の明細は保持されます。")
    } else {
        t("将把当前收入分类列表重置为内置默认分类，已记录的历史账单不受影响。", "將把當前收入分類列表重設為內建預設分類，已記錄的歷史帳單不受影響。", "Reset income categories to defaults. Existing transactions won't be affected.", "収入カテゴリを初期状態に戻します。過去の明細は保持されます。")
    }
    val confirmResetBtn get() = t("确认恢复", "確認恢復", "Reset", "リセット")
    val resetDoneNotice get() = t("已恢复默认分类", "已恢復預設分類", "Default categories restored", "デフォルトカテゴリに戻しました")

    // ---- LedgerApp Snackbars & Export Dialog ----
    fun pdfSaved(fileName: String): String = t("PDF 账单已保存：$fileName", "PDF 帳單已儲存：$fileName", "PDF saved: $fileName", "PDFを保存しました：$fileName")
    fun exportFailed(err: String?): String = t("导出失败：${err ?: unknownError}", "匯出失敗：${err ?: unknownError}", "Export failed: ${err ?: unknownError}", "エクスポート失敗：${err ?: unknownError}")
    fun jsonBackupSuccess(count: Int): String = t("备份成功，共导出 $count 笔账单与全部设置", "備份成功，共匯出 $count 筆帳單與全部設定", "Backed up $count records & all settings", "$count 件の明細と全設定をバックアップしました")
    fun jsonBackupFailed(err: String?): String = t("备份失败：${err ?: unknownError}", "備份失敗：${err ?: unknownError}", "Backup failed: ${err ?: unknownError}", "バックアップ失敗：${err ?: unknownError}")
    fun restoreSuccess(replace: Boolean, imported: Int, skipped: Int): String {
        val mode = if (replace) t("覆盖恢复完成", "覆蓋恢復完成", "Replace restore complete", "上書き復元完了") else t("合并导入完成", "合併匯入完成", "Merge import complete", "マージ復元完了")
        val skipText = if (skipped > 0) t("，跳过重复 $skipped 笔", "，跳過重複 $skipped 筆", ", skipped $skipped duplicates", "（重複 $skipped 件スキップ）") else ""
        return t("$mode：导入 $imported 笔$skipText", "$mode：匯入 $imported 筆$skipText", "$mode: imported $imported$skipText", "$mode：$imported 件インポート$skipText")
    }
    fun restoreFailed(err: String?): String = t("恢复失败：${err ?: unknownError}", "恢復失敗：${err ?: unknownError}", "Restore failed: ${err ?: unknownError}", "復元失敗：${err ?: unknownError}")
    fun csvExportSuccess(count: Int): String = t("CSV 导出成功，共 $count 笔账单", "CSV 匯出成功，共 $count 筆帳單", "CSV exported ($count records)", "CSVエクスポート完了（$count 件）")
    fun recurringSaved(title: String): String = t("已保存周期账单「$title」", "已儲存週期帳單「$title」", "Saved recurring bill \"$title\"", "定期項目「$title」を保存しました")
    val recurringDeleted get() = t("已删除周期账单", "已刪除週期帳單", "Deleted recurring bill", "定期項目を削除しました")
    fun recurringPostedNow(title: String): String = t("已立即入账：$title", "已立即入帳：$title", "Posted: $title", "記帳しました：$title")
    fun recurringConfirmedOne(title: String): String = t("已入账：$title", "已入帳：$title", "Confirmed: $title", "記帳完了：$title")
    fun recurringSkippedOne(title: String): String = t("已跳过本期：$title", "已跳過本期：$title", "Skipped: $title", "スキップ：$title")
    fun recurringConfirmedAll(count: Int): String = t("已一键入账 $count 笔周期账单", "已一鍵入帳 $count 筆週期帳單", "Posted $count recurring bill(s)", "$count 件の定期項目を記帳しました")
    fun recurringAutoPostedNotice(count: Int): String = t(
        "已自动入账 $count 笔周期固定账单",
        "已自動入帳 $count 筆週期固定帳單",
        "Auto-posted $count recurring bill(s)",
        "$count 件の定期項目を自動記帳しました"
    )
    fun recurringAutoPostedNotice(count: Int, names: String): String = t(
        "已自动入账 $count 笔周期账单：$names",
        "已自動入帳 $count 筆週期帳單：$names",
        "Auto-posted $count recurring bill(s): $names",
        "$count 件の定期項目を自動記帳：$names"
    )
    fun recurringAutoNote(title: String): String = t("周期账单：$title", "週期帳單：$title", "Recurring: $title", "定期：$title")
    fun switchedCustomCycle(day: Int): String = t("已切换为自定义账期（每月${day}日开始）", "已切換為自訂帳期（每月${day}日開始）", "Switched to custom cycle (starts Day $day)", "カスタム集計期間に切替（毎月${day}日開始）")
    val switchedNaturalMonth get() = t("已切换为自然月模式（每月1日开始）", "已切換為自然月模式（每月1日開始）", "Switched to calendar month (starts Day 1)", "暦月モードに切替（毎月1日開始）")
    val budgetUpdated get() = t("账期总预算已更新", "帳期總預算已更新", "Cycle budget updated", "期間予算を更新しました")
    val budgetDisabled get() = t("已关闭账期总预算", "已關閉帳期總預算", "Cycle budget turned off", "期間予算をオフにしました")
    fun catBudgetUpdated(cat: String): String = t("已更新「${categoryDisplayName(cat)}」每期限额", "已更新「${categoryDisplayName(cat)}」每期限額", "Updated limit for ${categoryDisplayName(cat)}", "「${categoryDisplayName(cat)}」の上限を更新しました")
    fun catBudgetRemoved(cat: String): String = t("已删除「${categoryDisplayName(cat)}」每期限额", "已刪除「${categoryDisplayName(cat)}」每期限額", "Removed limit for ${categoryDisplayName(cat)}", "「${categoryDisplayName(cat)}」の上限を削除しました")

    val exportPdfDialogTitle get() = t("导出 PDF 账单", "匯出 PDF 帳單", "Export PDF Report", "PDFレポート出力")
    fun exportPdfDialogSummary(periodLabel: String, count: Int): String = t(
        "账期：$periodLabel（共 $count 笔记录）",
        "帳期：$periodLabel（共 $count 筆記錄）",
        "Period: $periodLabel ($count records)",
        "期間：$periodLabel（全 $count 件）"
    )
    val saveToPhone get() = t("保存到手机本地", "儲存到手機本地", "Save to Device", "端末に保存")
    val sharePdf get() = t("直接分享 / 发送到微信等", "直接分享 / 傳送給好友", "Share PDF", "PDFを共有")
    val shareChooserTitle get() = t("分享 PDF 账单", "分享 PDF 帳單", "Share PDF Report", "PDFレポートを共有")
    fun shareFailed(err: String?): String = t("分享失败：${err ?: unknownError}", "分享失敗：${err ?: unknownError}", "Share failed: ${err ?: unknownError}", "共有失敗：${err ?: unknownError}")

    // ---- Widget ----
    val widgetAddButton get() = t("+ 记一笔", "+ 記一筆", "+ Add", "+ 記帳")
    fun widgetTitle(periodLabel: String): String = "$appName · $periodLabel"
    fun widgetRemainingDailyLabel(days: Int): String = t("剩余日均可用（剩 $days 天）", "剩餘日均可用（剩 $days 天）", "Daily Allowance (${days}d left)", "1日あたり残り目安（残${days}日）")
    fun widgetPeriodSpentLabel(isCustom: Boolean): String = if (isCustom) {
        t("本账期累计支出", "本帳期累計支出", "Cycle Spent", "今期支出合計")
    } else {
        t("本月累计支出", "本月累計支出", "Month Spent", "今月支出合計")
    }
    val widgetStatusExceeded get() = t("已超支", "已超支", "Over", "超過")
    val widgetStatusWarning get() = t("接近上限", "接近上限", "Alert", "警告")
    val widgetStatusNormal get() = t("预算正常", "預算正常", "On Track", "順調")
    val widgetStatusNoBudget get() = t("未设预算", "未設預算", "No Budget", "未設定")
    fun widgetSubInfo(spentStr: String, dailyAvgStr: String): String = t(
        "已支出 $spentStr · 日均 $dailyAvgStr",
        "已支出 $spentStr · 日均 $dailyAvgStr",
        "Spent $spentStr · Avg $dailyAvgStr/d",
        "支出 $spentStr · 平均 $dailyAvgStr/日"
    )

    // ---- PDF Report & CSV ----
    val pdfDailyTitle get() = t("像素记账 · 每日账单报表", "像素記帳 · 每日帳單報表", "PixelLedger · Daily Report", "PixelLedger · 日別レポート")
    val pdfWeeklyTitle get() = t("像素记账 · 每周账单报表", "像素記帳 · 每週帳單報表", "PixelLedger · Weekly Report", "PixelLedger · 週別レポート")
    fun pdfMonthlyTitle(isCustom: Boolean): String = if (isCustom) {
        t("像素记账 · 账期账单报表", "像素記帳 · 帳期帳單報表", "PixelLedger · Cycle Report", "PixelLedger · 集計期間レポート")
    } else {
        t("像素记账 · 月度账单报表", "像素記帳 · 月度帳單報表", "PixelLedger · Monthly Report", "PixelLedger · 月次レポート")
    }
    fun pdfFilePrefix(kind: String): String = when (kind) {
        "daily" -> t("像素记账_日账单_", "像素記帳_日帳單_", "PixelLedger_Daily_", "PixelLedger_Daily_")
        "weekly" -> t("像素记账_周账单_", "像素記帳_週帳單_", "PixelLedger_Weekly_", "PixelLedger_Weekly_")
        "cycle" -> t("像素记账_账期账单_", "像素記帳_帳期帳單_", "PixelLedger_Cycle_", "PixelLedger_Cycle_")
        else -> t("像素记账_月账单_", "像素記帳_月帳單_", "PixelLedger_Monthly_", "PixelLedger_Monthly_")
    }
    fun csvFileName(dateStr: String): String = t("像素记账_账单明细_$dateStr.csv", "像素記帳_帳單明細_$dateStr.csv", "PixelLedger_Records_$dateStr.csv", "PixelLedger_Records_$dateStr.csv")
    fun jsonFileName(dateStr: String): String = t("像素记账_备份_$dateStr.json", "像素記帳_備份_$dateStr.json", "PixelLedger_Backup_$dateStr.json", "PixelLedger_Backup_$dateStr.json")
    fun csvHeader(currencyCode: String): String = t(
        "时间,类型,原因分类,金额($currencyCode),备注",
        "時間,類型,原因分類,金額($currencyCode),備註",
        "Time,Type,Category,Amount ($currencyCode),Note",
        "日時,種別,カテゴリ,金額($currencyCode),メモ"
    )
    fun pdfHeaderSubtitle(periodLabel: String, exportedAt: String): String = t(
        "账期：$periodLabel    |    导出时间：$exportedAt",
        "帳期：$periodLabel    |    匯出時間：$exportedAt",
        "Period: $periodLabel    |    Exported: $exportedAt",
        "期間：$periodLabel    |    出力日時：$exportedAt"
    )
    val pdfFooterLeft get() = t("由 像素记账 App 本地导出", "由 像素記帳 App 本地匯出", "Exported offline by PixelLedger", "PixelLedger よりオフライン出力")
    fun pdfPageNumber(page: Int): String = t("第 $page 页", "第 $page 頁", "Page $page", "$page ページ")
    val pdfTxCountLabel get() = t("账单笔数", "帳單筆數", "Records", "明細数")
    val pdfExpenseBreakdownTitle get() = t("支出原因统计", "支出原因統計", "Expense Breakdown", "支出内訳")
    val pdfIncomeBreakdownTitle get() = t("收入来源统计", "收入來源統計", "Income Breakdown", "収入内訳")
    val pdfCategoryBudgetTitle get() = t("分类独立预算执行情况", "分類獨立預算執行情況", "Category Budgets", "カテゴリ別予算")
    val pdfTransactionsTitle get() = t("账单明细", "帳單明細", "Transactions", "明細一覧")
    val pdfNoTransactions get() = t("该账期内暂无账单记录。", "該帳期內暫無帳單記錄。", "No transactions in this period.", "この期間の明細はありません。")
    fun pdfColTime(showDate: Boolean): String = if (showDate) t("记录时间", "記錄時間", "Date & Time", "日時") else t("时间", "時間", "Time", "時刻")
    val pdfColType get() = t("类型", "類型", "Type", "種別")
    val pdfColCategory get() = t("原因分类", "原因分類", "Category", "カテゴリ")
    val pdfColNote get() = t("备注", "備註", "Note", "メモ")
    val pdfColAmount get() = t("金额", "金額", "Amount", "金額")
    fun pdfBudgetUnsetLine(periodName: String, dailyUsedStr: String, elapsedDesc: String): String = t(
        "$periodName 日均使用额度：$dailyUsedStr（$elapsedDesc）    |    未设置账期预算",
        "$periodName 日均使用額度：$dailyUsedStr（$elapsedDesc）    |    未設定帳期預算",
        "$periodName Daily Avg: $dailyUsedStr ($elapsedDesc)    |    No Budget Set",
        "$periodName 1日平均：$dailyUsedStr（$elapsedDesc）    |    予算未設定"
    )
    fun pdfBudgetHeaderLine(periodName: String, budgetStr: String, spentStr: String, usageStr: String): String = t(
        "$periodName 账期预算：$budgetStr    已支出：$spentStr（$usageStr）",
        "$periodName 帳期預算：$budgetStr    已支出：$spentStr（$usageStr）",
        "$periodName Budget: $budgetStr    Spent: $spentStr ($usageStr)",
        "$periodName 予算：$budgetStr    支出：$spentStr（$usageStr）"
    )
    fun pdfBudgetDailyLine(dailyUsedStr: String, elapsedDesc: String, remainingDailyLabel: String): String = t(
        "日均使用额度：$dailyUsedStr/天（$elapsedDesc）    |    剩余日均可用：$remainingDailyLabel",
        "日均使用額度：$dailyUsedStr/天（$elapsedDesc）    |    剩餘日均可用：$remainingDailyLabel",
        "Daily Avg: $dailyUsedStr/d ($elapsedDesc)    |    Allowance: $remainingDailyLabel",
        "1日平均：$dailyUsedStr/日（$elapsedDesc）    |    残り目安：$remainingDailyLabel"
    )
    fun pdfBudgetStatusLine(status: String): String = t("预算状态：$status", "預算狀態：$status", "Status: $status", "ステータス：$status")

    val cannotReadBackupFile get() = t("无法读取所选备份文件", "無法讀取所選備份檔案", "Cannot read selected backup file", "選択したバックアップファイルを読み込めません")
    val invalidBackupFormat get() = t("备份文件格式无效：缺少 transactions 数据", "備份檔案格式無效：缺少 transactions 資料", "Invalid backup file: missing transactions data", "無効なバックアップ形式です：transactions が見つかりません")
    val cannotOpenTargetFile get() = t("无法打开目标文件", "無法開啟目標檔案", "Cannot open target file", "保存先ファイルを開けません")

    fun pdfElapsedDesc(isCurrent: Boolean, isPast: Boolean, elapsedDays: Int, totalDays: Int): String = when {
        isCurrent -> t("已过 $elapsedDays 天", "已過 $elapsedDays 天", "Day $elapsedDays", "$elapsedDays 日経過")
        isPast -> t("全期 $totalDays 天", "全期 $totalDays 天", "$totalDays days total", "全 $totalDays 日")
        else -> t("尚未开始", "尚未開始", "Not started", "未開始")
    }

    fun pdfRemainingDailyLabel(isPast: Boolean, isCurrent: Boolean, formattedDaily: String?, remainingDays: Int): String = when {
        isPast -> ended
        formattedDaily != null -> {
            val dayTag = if (isCurrent) {
                t("含今日剩 $remainingDays 天", "含今日剩 $remainingDays 天", "$remainingDays d left incl. today", "本日含め残 $remainingDays 日")
            } else {
                t("全期 $remainingDays 天", "全期 $remainingDays 天", "$remainingDays days total", "全 $remainingDays 日")
            }
            t("$formattedDaily/天（$dayTag）", "$formattedDaily/天（$dayTag）", "$formattedDaily/d ($dayTag)", "$formattedDaily/日（$dayTag）")
        }
        else -> "-"
    }

    fun pdfBudgetAlertStatus(
        isExceeded: Boolean,
        isWarning: Boolean,
        warningThreshold: Int,
        formattedAbsRemaining: String
    ): String = when {
        isExceeded -> t("已超支 $formattedAbsRemaining", "已超支 $formattedAbsRemaining", "Over budget by $formattedAbsRemaining", "予算超過 $formattedAbsRemaining")
        isWarning -> t("已触发 $warningThreshold% 预警，剩余 $formattedAbsRemaining", "已觸發 $warningThreshold% 預警，剩餘 $formattedAbsRemaining", "Reached $warningThreshold% alert, left $formattedAbsRemaining", "警告しきい値 ${warningThreshold}% 到達、残り $formattedAbsRemaining")
        else -> t("预算正常，剩余 $formattedAbsRemaining", "預算正常，剩餘 $formattedAbsRemaining", "On track, left $formattedAbsRemaining", "順調、残り $formattedAbsRemaining")
    }

    // ---- Default Category Display Name Mapping (preserves stored keys, translates display) ----
    fun categoryDisplayName(raw: String): String {
        if (lang == ResolvedLanguage.ZH_CN) return raw
        return when (raw) {
            // Expense defaults
            "餐饮" -> t("餐饮", "餐飲", "Dining", "食費")
            "交通" -> t("交通", "交通", "Transit", "交通費")
            "购物" -> t("购物", "購物", "Shopping", "買い物")
            "居住" -> t("居住", "居住", "Housing", "住居")
            "学习" -> t("学习", "學習", "Study", "学習")
            "娱乐" -> t("娱乐", "娛樂", "Fun", "娯楽")
            "日用" -> t("日用", "日用", "Daily", "日用品")
            "医疗" -> t("医疗", "醫療", "Medical", "医療")
            "社交" -> t("社交", "社交", "Social", "交際費")
            "其他" -> t("其他", "其他", "Other", "その他")
            // Income defaults
            "生活费" -> t("生活费", "生活費", "Allowance", "仕送り")
            "工资" -> t("工资", "工資", "Salary", "給与")
            "兼职" -> t("兼职", "兼職", "Side Job", "副業")
            "奖学金" -> t("奖学金", "獎學金", "Scholarship", "奨学金")
            "理财" -> t("理财", "理財", "Invest", "投資")
            "红包" -> t("红包", "紅包", "Gift", "お祝い")
            "退款" -> t("退款", "退款", "Refund", "返金")
            Categories.CATEGORY_BILL_RECOGNITION -> t("账单识别", "帳單識別", "Bill Import", "明細取込")
            else -> raw
        }
    }

    // ---- Bill Screenshot Recognition & Import ----
    val billScanDesc get() = t("账单截图识别", "帳單截圖識別", "Scan Bill Screenshots", "明細スクショ読取")
    val billScanTitle get() = t("支付宝 / 微信账单识别", "支付寶 / 微信帳單識別", "Alipay & WeChat Bill Scan", "Alipay / WeChat 明細読取")
    val billScanCardSubtitle get() = t(
        "纯离线识别多张或长截图；消费与后续退款分别记为支出/收入，支持自定义花呗与银行卡过滤规则",
        "純離線識別多張或長截圖；消費與後續退款分別記為支出/收入，支援自訂花唄與銀行卡過濾規則",
        "100% offline multi/long-screenshot OCR; logs payments & refunds naturally with customizable bank/Huabei filter rules",
        "完全オフラインで複数・長尺スクショを読取。支出と返金を通常の入出金として記録し、銀行/花唄除外ルールも調整可能"
    )
    val billScanEntryBtn get() = t("选择截图识别", "選擇截圖識別", "Pick Screenshots", "画像を選択")
    val billScanReselect get() = t("重新选图", "重新選圖", "Re-pick", "再選択")
    val billScanIntroTitle get() = t("纯离线识别，截图仅在本地处理", "純離線識別，截圖僅在本地處理", "100% Offline Local Recognition", "完全オフライン・端末内完結")
    val billScanIntroBullet1 get() = t(
        "支持一次多选微信、支付宝账单列表、滚屏长截图或单笔详情页截图",
        "支援一次多選微信、支付寶帳單列表、滾屏長截圖或單筆詳情頁截圖",
        "Batch select WeChat / Alipay bill lists, long scrolling screenshots, or single transaction detail pages",
        "WeChat / Alipayの明細一覧・長尺スクショ・個別詳細をまとめて選択可能"
    )
    val billScanIntroBullet2 get() = t(
        "可按需过滤提现、充值、转账到银行卡、花呗/信用卡还款及余额宝/零钱通互转等内部划转",
        "可按需過濾提現、儲值、轉帳到銀行卡、花唄/信用卡還款及餘額寶/零錢通互轉等內部劃轉",
        "Configurable filters for bank card transfers, Huabei/credit repayments, Yu'e Bao/Lingqiantong moves, and custom keywords",
        "銀行入出金、花唄/クレカ返済、残高移動や独自キーワードの除外ルールを自由に設定可能"
    )
    val billScanIntroBullet3 get() = t(
        "消费与后续退款按正常收支入账，并按消费时间比对去重防止同一笔账单被重复导入",
        "消費與後續退款按正常收支入帳，並按消費時間比對去重防止同一筆帳單被重複匯入",
        "Logs purchases & refund credits as normal items and deduplicates across images/history by timestamp",
        "支出と後続の返金を通常の収支として認識し、時刻照合で複数画像・既存履歴との重複を防ぎます"
    )
    val billScanPickImagesBtn get() = t("选择账单截图（可多选）", "選擇帳單截圖（可多選）", "Select Bill Screenshots", "明細スクショを選択")
    fun billScanProgress(current: Int, total: Int): String = t(
        "正在离线识别第 $current / $total 张截图…",
        "正在離線識別第 $current / $total 張截圖…",
        "Scanning screenshot $current / $total offline…",
        "オフライン解析中 ($current / $total 枚)…"
    )
    val billScanEmptyTitle get() = t("未识别到可导入的消费或进账记录", "未識別到可匯入的消費或進帳記錄", "No valid transactions detected", "有効な明細が検出されませんでした")
    val billScanEmptyHint get() = t(
        "请尽量截取包含商户名称、消费时间与明确金额的微信或支付宝账单列表页或单笔详情页",
        "請盡量截取包含商戶名稱、消費時間與明確金額的微信或支付寶帳單列表頁或單筆詳情頁",
        "Please capture clear WeChat or Alipay bill list or detail screenshots showing description, timestamp, and amount",
        "店舗名・時刻・金額がはっきり写ったWeChatまたはAlipayの明細画面を選択してください"
    )
    fun billScanSummaryLine(active: Int, dupCount: Int, filteredCount: Int, overlapCount: Int): String {
        val parts = mutableListOf(t("待导入 $active 笔", "待匯入 $active 筆", "$active ready", "候補 $active 件"))
        if (dupCount > 0) parts.add(t("疑似重复 $dupCount 笔", "疑似重複 $dupCount 筆", "$dupCount duplicate(s)", "重複候補 $dupCount 件"))
        if (filteredCount > 0) parts.add(t("已跳过流转 $filteredCount 笔", "已跳過流轉 $filteredCount 筆", "$filteredCount filtered", "除外 $filteredCount 件"))
        if (overlapCount > 0) parts.add(t("合并重叠 $overlapCount 笔", "合併重疊 $overlapCount 筆", "$overlapCount merged", "統合 $overlapCount 件"))
        return parts.joinToString(" · ")
    }
    fun billScanFailedImagesNotice(failed: Int): String = t(
        "提示：有 $failed 张图片读取或识别失败",
        "提示：有 $failed 張圖片讀取或識別失敗",
        "Note: $failed image(s) failed to decode or scan",
        "注意：$failed 枚の画像で読取に失敗しました"
    )
    val billScanModeTitle get() = t("分类方式选择", "分類方式選擇", "Categorization Mode", "カテゴリ割り当て方法")
    val billScanModeManualTitle get() = t("1. 人工选择分类", "1. 人工選擇分類", "1. Manual per item", "1. 明細ごとに選択")
    val billScanModeManualDesc get() = t(
        "已按关键词预填推荐分类，可逐条点击切换",
        "已按關鍵字預填推薦分類，可逐條點擊切換",
        "Pre-filled by local keywords; tap any item to adjust",
        "キーワードで仮設定済み。各明細から個別に変更できます"
    )
    val billScanModeUnifiedTitle get() = t("2. 统一为「账单识别」", "2. 統一為「帳單識別」", "2. Unified \"Bill Import\"", "2.「明細取込」に統一")
    val billScanModeUnifiedDesc get() = t(
        "全部分类设为「账单识别」，账单描述写入备注",
        "全部分類設為「帳單識別」，帳單描述寫入備註",
        "Sets all to \"Bill Import\" & saves description to note",
        "すべて「明細取込」にし、説明をメモに保存します"
    )
    fun billScanSkippedBanner(count: Int): String = t(
        "已按过滤规则跳过 $count 笔内部划转/无效账单（点击查看）",
        "已按過濾規則跳過 $count 筆內部劃轉/無效帳單（點擊查看）",
        "Filtered $count transfer / invalid item(s) by rule (tap to review)",
        "ルールにより内部振替・無効明細 $count 件を除外（タップで確認）"
    )
    fun billScanFilterReasonLabel(reason: FilterReason): String = when (reason) {
        FilterReason.BANK_CARD_TRANSFER -> t("银行卡转入/转出", "銀行卡轉入/轉出", "Bank card transfer", "銀行口座振替")
        FilterReason.WALLET_MUTUAL_TRANSFER -> t("余额宝/零钱通互转", "餘額寶/零錢通互轉", "Wallet mutual transfer", "財布内の残高移動")
        FilterReason.HUABEI_CREDIT_REPAY -> t("花呗/信用还款", "花唄/信用還款", "Huabei / Credit repay", "花唄・クレカ返済")
        FilterReason.CLOSED_OR_FAILED -> t("交易关闭/失败", "交易關閉/失敗", "Closed / Failed", "取引終了 / 失敗")
        FilterReason.CUSTOM_KEYWORD -> t("自定义关键词", "自訂關鍵字", "Custom keyword", "カスタム語句")
    }
    val billScanRestoreBtn get() = t("恢复导入", "恢復匯入", "Restore", "復元")
    val billScanDuplicateBadge get() = t("疑似重复 · 默认不选", "疑似重複 · 預設不選", "Possible duplicate · unchecked", "重複の可能性・未選択")
    fun billScanDuplicateDetail(timeStr: String, category: String, note: String): String {
        val desc = if (note.isNotBlank()) " · $note" else ""
        return t(
            "本地已有同时间段账单：$timeStr（$category$desc）",
            "本地已有同時間段帳單：$timeStr（$category$desc）",
            "Matches existing entry at $timeStr ($category$desc)",
            "既存明細と一致：$timeStr（$category$desc）"
        )
    }

    fun billSourceLabel(source: BillSource): String = when (source) {
        BillSource.ALIPAY -> t("支付宝", "支付寶", "Alipay", "Alipay")
        BillSource.WECHAT -> t("微信", "微信", "WeChat", "WeChat")
        BillSource.UNKNOWN -> t("账单截图", "帳單截圖", "Bill Scan", "明細")
    }
    val billScanNoteLabel get() = t("账单描述 / 备注", "帳單描述 / 備註", "Bill Description / Note", "明細内容 / メモ")
    val billScanTapToChangeCat get() = t("点击改分类", "點擊改分類", "Tap to change", "タップで変更")
    val billScanTapAmountEdit get() = t("点击金额可加减计算", "點擊金額可加減計算", "Tap amount to edit/calc", "金額タップで加減編集")
    val billScanUnifiedCategoryHint get() = t("分类：账单识别 · 描述已入备注", "分類：帳單識別 · 描述已入備註", "Category: Bill Import · Note saved", "分類：明細取込・メモ保存")
    val billScanSelectNonDup get() = t("全选非重复", "全選非重複", "Select New", "新規を全選択")
    val billScanDeselectAll get() = t("全不选", "全不選", "Clear", "全解除")
    fun billScanImportBtn(count: Int): String = t(
        "确认导入 $count 笔账单",
        "確認匯入 $count 筆帳單",
        "Import $count Item(s)",
        "$count 件を取り込む"
    )
    fun billScanImportSuccess(count: Int): String = t(
        "已成功从截图导入 $count 笔账单",
        "已成功從截圖匯入 $count 筆帳單",
        "Imported $count transaction(s) from screenshots",
        "スクリーンショットから $count 件を取り込みました"
    )
    val billScanEditAmountTitle get() = t("调整识别金额（支持 + - × ÷）", "調整識別金額（支援 + - × ÷）", "Adjust Amount (+ - × ÷)", "金額を調整（+ - × ÷ 対応）")
    val billScanPickCategoryTitle get() = t("选择账单分类", "選擇帳單分類", "Select Category", "カテゴリを選択")

    // ---- Bill Filter Rules Settings ----
    val billFilterSettingsBtn get() = t("过滤规则", "過濾規則", "Filter Rules", "除外ルール")
    val billFilterDialogTitle get() = t("账单内部划转过滤设置", "帳單內部劃轉過濾設定", "Transfer & Repay Filter Rules", "内部振替・除外ルール設定")
    val billFilterDialogSubtitle get() = t(
        "勾选需要自动跳过的内部资金流动与还款类型（改动将实时应用）",
        "勾選需要自動跳過的內部資金流動與還款類型（改動將即時套用）",
        "Choose which internal transfers or repayments to auto-skip during recognition (updates live)",
        "認識時に自動除外する内部振替や返済を選択できます（即時反映）"
    )
    val billFilterBankCardTitle get() = t("零钱提现 / 充值 / 转账到银行卡", "零錢提現 / 儲值 / 轉帳到銀行卡", "Bank Card Deposits & Withdrawals", "銀行カード入出金・チャージ")
    val billFilterBankCardDesc get() = t(
        "跳过零钱提现、银行卡充值、转账到银行卡等账户间划转",
        "跳過零錢提現、銀行卡儲值、轉帳到銀行卡等帳戶間劃轉",
        "Skip cash withdrawals, top-ups, and transfers to/from bank cards",
        "銀行への出金・残高チャージ・口座間振込をスキップ"
    )
    val billFilterWalletTitle get() = t("余额宝 / 零钱通 / 网商银行互转", "餘額寶 / 零錢通 / 網商銀行互轉", "Yu'e Bao / Lingqiantong Transfers", "余額宝 / 零銭通などの内部移動")
    val billFilterWalletDesc get() = t(
        "跳过余额宝自动转入/转出、零钱通互转等内部理财划转",
        "跳過餘額寶自動轉入/轉出、零錢通互轉等內部理財劃轉",
        "Skip internal transfers with Yu'e Bao, Lingqiantong, and MYbank",
        "余額宝・零銭通・ネット銀行間の内部振替をスキップ"
    )
    val billFilterHuabeiTitle get() = t("花呗 / 借呗 / 信用卡还款", "花唄 / 借唄 / 信用卡還款", "Huabei / Credit Card Repayments", "花唄・借唄・クレカ返済")
    val billFilterHuabeiDesc get() = t(
        "跳过花呗账单还款、自动还款、借呗/信用卡/白条还款，防止重复记账",
        "跳過花唄帳單還款、自動還款、借唄/信用卡/白條還款，防止重複記帳",
        "Skip Huabei auto/manual repayments, Jiebei, and credit card repayments",
        "花唄自動引き落としやクレジットカード返済をスキップ"
    )
    val billFilterClosedTitle get() = t("交易关闭 / 支付失败 / 已撤销", "交易關閉 / 支付失敗 / 已撤銷", "Closed / Failed / Canceled Orders", "取引終了・支払失敗")
    val billFilterClosedDesc get() = t(
        "跳过未实际成交的交易关闭、支付失败或已取消订单",
        "跳過未實際成交的交易關閉、支付失敗或已取消訂單",
        "Skip closed, failed, or canceled transactions",
        "未完了・失敗・キャンセルされた取引をスキップ"
    )
    val billFilterCustomKeywordsTitle get() = t("自定义过滤关键词", "自訂過濾關鍵字", "Custom Filter Keywords", "カスタム除外キーワード")
    val billFilterCustomKeywordsPlaceholder get() = t("如：亲属卡、理财基金", "如：親屬卡、理財基金", "e.g. Family Card, Savings", "例：家族カード、積立")
    val billFilterResetBtn get() = t("恢复默认规则", "恢復預設規則", "Reset Defaults", "初期値に戻す")
}
