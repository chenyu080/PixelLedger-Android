package com.pocketledger.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.pocketledger.app.MainActivity
import com.pocketledger.app.R
import com.pocketledger.app.data.AppDatabase
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.BudgetAlertLevel
import com.pocketledger.app.data.BudgetPreferences
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.LocalizationPreferences
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.AppStrings
import com.pocketledger.app.ui.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class LedgerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                updateWidgetsInternal(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, LedgerWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            widgetScope.launch {
                updateWidgetsInternal(appContext, manager, ids)
            }
        }

        private suspend fun updateWidgetsInternal(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val budgetPrefs = BudgetPreferences(context)
            val localizationPrefs = LocalizationPreferences(context)
            val resolvedLang = localizationPrefs.getLanguage().resolve()
            val appCurrency = localizationPrefs.getCurrency()
            Formatters.apply(resolvedLang, appCurrency)
            val s = AppStrings(resolvedLang)

            val cycleConfig = budgetPrefs.getBillingCycleConfig()
            val today = LocalDate.now()
            val currentPeriod = BillingPeriod.containing(today, cycleConfig.effectiveStartDay)
            val (start, end) = currentPeriod.rangeMillis(ZoneId.systemDefault())

            val dao = AppDatabase.getInstance(context).transactionDao()
            val totalExpense = dao.getTotalAmountBetween(TransactionEntity.TYPE_EXPENSE, start, end)

            val config = budgetPrefs.getBudgetConfig(currentPeriod.anchorMonth)
            val summary = BudgetSummary(
                period = currentPeriod,
                budgetInCents = config.budgetInCents,
                spentInCents = totalExpense,
                warningThresholdPercent = config.warningThresholdPercent,
                isCustomForMonth = config.isCustomForMonth,
                referenceDate = today
            )

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_QUICK_ADD
                putExtra(MainActivity.EXTRA_OPEN_EDITOR, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val quickAddPending = PendingIntent.getActivity(
                context,
                1002,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val periodLabel = Formatters.formatPeriodTitle(currentPeriod)
            val primaryLabel: String
            val primaryValue: String
            val statusText: String
            val statusColor: Int

            if (summary.hasBudget) {
                primaryLabel = s.widgetRemainingDailyLabel(summary.remainingDays)
                primaryValue = Formatters.formatCents(summary.remainingDailyAvailableInCents ?: 0L)
                when (summary.alertLevel) {
                    BudgetAlertLevel.EXCEEDED -> {
                        statusText = s.widgetStatusExceeded
                        statusColor = Color.parseColor("#FECACA")
                    }
                    BudgetAlertLevel.WARNING -> {
                        statusText = s.widgetStatusWarning
                        statusColor = Color.parseColor("#FDE68A")
                    }
                    else -> {
                        statusText = s.widgetStatusNormal
                        statusColor = Color.parseColor("#A7F3D0")
                    }
                }
            } else {
                primaryLabel = s.widgetPeriodSpentLabel(currentPeriod.isCustomCycle)
                primaryValue = Formatters.formatCents(summary.spentInCents)
                statusText = s.widgetStatusNoBudget
                statusColor = Color.parseColor("#CCFBF1")
            }

            val subInfo = s.widgetSubInfo(
                Formatters.formatCents(summary.spentInCents),
                Formatters.formatCents(summary.dailyAverageSpentInCents)
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_ledger).apply {
                    setTextViewText(R.id.widget_month_title, s.widgetTitle(periodLabel))
                    setTextViewText(R.id.widget_primary_label, primaryLabel)
                    setTextViewText(R.id.widget_primary_value, primaryValue)
                    setTextViewText(R.id.widget_sub_info, subInfo)
                    setTextViewText(R.id.widget_status_badge, statusText)
                    setTextColor(R.id.widget_status_badge, statusColor)
                    setTextViewText(R.id.widget_add_button, s.widgetAddButton)
                    setOnClickPendingIntent(R.id.widget_root, openAppPending)
                    setOnClickPendingIntent(R.id.widget_add_button, quickAddPending)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
