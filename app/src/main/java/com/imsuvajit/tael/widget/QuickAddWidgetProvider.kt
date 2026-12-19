package com.imsuvajit.tael.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.imsuvajit.tael.MainActivity
import com.imsuvajit.tael.R
import com.imsuvajit.tael.data.MoneyDatabase
import com.imsuvajit.tael.data.TransactionTypes
import com.imsuvajit.tael.ui.formatDisplayMoney
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.YearMonth
import java.time.ZoneId

class QuickAddWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = appContext.getSharedPreferences("tael_prefs", Context.MODE_PRIVATE)
                val currency = prefs.getString("currency_symbol", "₹") ?: "₹"
                val privacyMode = prefs.getBoolean("privacy_mode", false)

                val displayTotal = if (privacyMode) {
                    formatDisplayMoney(0L, currency, privacyMode = true)
                } else {
                    val zone = ZoneId.systemDefault()
                    val ym = YearMonth.now(zone)
                    val startMillis = ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    val endMillis = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
                    val spentMinor = withTimeoutOrNull(7_000L) {
                        runCatching {
                            MoneyDatabase.getInstance(appContext).moneyDao()
                                .sumAmountInRange(TransactionTypes.EXPENSE, startMillis, endMillis)
                        }.getOrNull()
                    }?.coerceAtLeast(0L) ?: 0L
                    formatDisplayMoney(spentMinor, currency, privacyMode = false)
                }

                val views = RemoteViews(appContext.packageName, R.layout.widget_quick_add).apply {
                    setTextViewText(R.id.widget_month_total, displayTotal)
                    setOnClickPendingIntent(
                        R.id.widget_btn_expense,
                        buildQuickAddIntent(appContext, TransactionTypes.EXPENSE, 101)
                    )
                    setOnClickPendingIntent(
                        R.id.widget_btn_income,
                        buildQuickAddIntent(appContext, TransactionTypes.INCOME, 102)
                    )
                    setOnClickPendingIntent(
                        R.id.widget_center_area,
                        buildOpenAppIntent(appContext, 100)
                    )
                }
                appWidgetManager.updateAppWidget(appWidgetIds, views)
            } catch (_: Throwable) {
                // Keep widget receiver resilient against transient OS/DB errors
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildQuickAddIntent(context: Context, txType: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_QUICK_ADD
            putExtra(EXTRA_QUICK_ADD_TYPE, txType)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildOpenAppIntent(context: Context, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.imsuvajit.tael.ACTION_QUICK_ADD"
        const val EXTRA_QUICK_ADD_TYPE = "quick_add_type"

        fun requestRefresh(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val mgr = AppWidgetManager.getInstance(appContext)
                val ids = mgr.getAppWidgetIds(ComponentName(appContext, QuickAddWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(appContext, QuickAddWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(intent)
            }
        }
    }
}
