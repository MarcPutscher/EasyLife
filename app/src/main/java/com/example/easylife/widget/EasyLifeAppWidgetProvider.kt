package com.example.easylife.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.easylife.MainActivity
import com.example.easylife.R
import com.example.easylife.data.dao.EasyLifeDatabase
import com.example.easylife.data.repository.BudgetRepository
import com.example.easylife.data.repository.TransaktionRepository
import com.example.easylife.data.util.DateTimeUtils
import com.example.easylife.data.util.PrivacySettingsState
import com.example.easylife.data.util.QuickBookingTemplateState
import com.example.easylife.data.util.WidgetLaunchBridge
import com.example.easylife.data.util.WidgetSaldoMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Leichtgewichtiges, speicherschonendes Android-Startbildschirm-Widget für EasyLife2:
 * Zeigt das aktuelle Restgeld (Konto & Bar / Briefumschlag / Gesamt), den Fortschrittsbalken
 * des wichtigsten Budgets sowie Direkt-Buttons für „+ Buchung“ und „Bon scannen“.
 */
class EasyLifeAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgetsInternal(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, EasyLifeAppWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateAllWidgetsInternal(context.applicationContext, mgr, ids)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.easylife.ACTION_REFRESH_WIDGET"

        /**
         * Aktualisiert alle angepinnten EasyLife2-Widgets asynchron im Hintergrund.
         */
        fun requestRefresh(context: Context) {
            val appCtx = context.applicationContext
            val mgr = AppWidgetManager.getInstance(appCtx)
            val ids = mgr.getAppWidgetIds(ComponentName(appCtx, EasyLifeAppWidgetProvider::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateAllWidgetsInternal(appCtx, mgr, ids)
            }
        }

        private suspend fun updateAllWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            QuickBookingTemplateState.ensureInitialized(context)
            PrivacySettingsState.ensureInitialized(context)
            val config = QuickBookingTemplateState.widgetConfig.value
            val isWidgetDiscrete = config.discreteMode || PrivacySettingsState.discreteModeEnabled.value

            val db = EasyLifeDatabase.getDatabase(context)
            val txRepo = TransaktionRepository(db)
            val budgetRepo = BudgetRepository(db)

            val saldoResult = runCatching {
                txRepo.getSaldoValues(DateTimeUtils.getTodayEndTicks())
            }.getOrNull()
            val mainSaldo = saldoResult?.mainSaldo ?: 0.0
            val letterSaldo = saldoResult?.letterSaldo ?: 0.0
            val displaySaldo = when (config.saldoMode) {
                WidgetSaldoMode.MAIN_ONLY -> mainSaldo
                WidgetSaldoMode.BRIEFUMSCHLAG -> letterSaldo
                WidgetSaldoMode.TOTAL -> mainSaldo + letterSaldo
            }

            val nowCal = Calendar.getInstance()
            val budgets = runCatching {
                budgetRepo.getEvaluatedBudgetsForMonth(
                    nowCal.get(Calendar.YEAR),
                    nowCal.get(Calendar.MONTH)
                )
            }.getOrDefault(emptyList())

            val selectedBudget = budgets.firstOrNull {
                config.preferredBudgetName.isNotBlank() &&
                    it.name.equals(config.preferredBudgetName, ignoreCase = true)
            } ?: budgets.firstOrNull { it.isMonthBudget } ?: budgets.firstOrNull()

            val saldoText = QuickBookingTemplateState.formatAmountForWidget(displaySaldo, isWidgetDiscrete)

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_easylife)
                views.setTextViewText(R.id.widget_saldo_label, "EasyLife2 · ${config.saldoMode.label}")
                views.setTextViewText(R.id.widget_saldo_value, saldoText)

                if (selectedBudget != null) {
                    views.setViewVisibility(R.id.widget_budget_container, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_budget_title,
                        "Budget: ${selectedBudget.name} (${selectedBudget.percentInt} %)"
                    )
                    val remainingLabel = if (isWidgetDiscrete) {
                        "•••,•• €"
                    } else if (selectedBudget.remaining >= 0.0) {
                        "Noch ${QuickBookingTemplateState.formatAmountForWidget(selectedBudget.remaining, false)}"
                    } else {
                        "${QuickBookingTemplateState.formatAmountForWidget(selectedBudget.remaining, false)}"
                    }
                    views.setTextViewText(R.id.widget_budget_remaining, remainingLabel)
                    views.setProgressBar(
                        R.id.widget_budget_progress,
                        100,
                        selectedBudget.percentInt.coerceIn(0, 100),
                        false
                    )
                } else {
                    views.setViewVisibility(R.id.widget_budget_container, View.GONE)
                }

                // Header öffnet die App regulär
                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openAppPending = PendingIntent.getActivity(
                    context,
                    100 + widgetId,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_header, openAppPending)

                // "+ Buchung" öffnet direkt das Buchungsformular
                val addBookingIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION, WidgetLaunchBridge.ACTION_OPEN_ADD_BOOKING)
                }
                val addBookingPending = PendingIntent.getActivity(
                    context,
                    200 + widgetId,
                    addBookingIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_add_booking, addBookingPending)

                // "Bon scannen" öffnet direkt das Formular mit Scanner-Hinweis
                val scanIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION, WidgetLaunchBridge.ACTION_OPEN_SCANNER)
                }
                val scanPending = PendingIntent.getActivity(
                    context,
                    300 + widgetId,
                    scanIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_scan_receipt, scanPending)

                // Manueller Aktualisieren-Button
                val refreshIntent = Intent(context, EasyLifeAppWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_WIDGET
                }
                val refreshPending = PendingIntent.getBroadcast(
                    context,
                    400 + widgetId,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)

                // 1-Tipp-Schnellbuchungen (bis zu 3 Vorlagen direkt im Widget)
                val quickTemplates = QuickBookingTemplateState.templates.value.take(3)
                val slotIds = intArrayOf(
                    R.id.widget_quick_tpl_1,
                    R.id.widget_quick_tpl_2,
                    R.id.widget_quick_tpl_3
                )
                if (quickTemplates.isNotEmpty()) {
                    views.setViewVisibility(R.id.widget_quick_templates_container, View.VISIBLE)
                    for (idx in slotIds.indices) {
                        val slotId = slotIds[idx]
                        val tpl = quickTemplates.getOrNull(idx)
                        if (tpl != null) {
                            views.setViewVisibility(slotId, View.VISIBLE)
                            val chipLabel = if (!isWidgetDiscrete && tpl.amountText.isNotBlank()) {
                                "⚡ ${tpl.label} · ${tpl.amountText}€"
                            } else {
                                "⚡ ${tpl.label}"
                            }
                            views.setTextViewText(slotId, chipLabel)
                            val tplIntent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                data = Uri.parse("easylife://quick_template/${tpl.id}")
                                putExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION, WidgetLaunchBridge.ACTION_APPLY_TEMPLATE)
                                putExtra(WidgetLaunchBridge.EXTRA_QUICK_TEMPLATE_ID, tpl.id)
                            }
                            val tplPending = PendingIntent.getActivity(
                                context,
                                500 + widgetId * 10 + idx,
                                tplIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(slotId, tplPending)
                        } else {
                            views.setViewVisibility(slotId, View.GONE)
                        }
                    }
                } else {
                    views.setViewVisibility(R.id.widget_quick_templates_container, View.GONE)
                    slotIds.forEach { views.setViewVisibility(it, View.GONE) }
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
