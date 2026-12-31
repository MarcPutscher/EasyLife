package com.example.easylife.data.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Eine wiederverwendbare 1-Tipp-Schnellbuchungs-Vorlage (z. B. „Bäcker – 3,50 €“,
 * „Kantine – 6,50 €“, „Tanken – 60,00 €“).
 */
data class QuickBookingTemplate(
    val id: String,
    val label: String,
    val zweck: String,
    val amountText: String,
    val notiz: String = "",
    val isExpense: Boolean = true,
    val isBriefumschlag: Boolean = false
)

enum class WidgetSaldoMode(val key: String, val label: String) {
    MAIN_ONLY("main", "Konto & Bar"),
    BRIEFUMSCHLAG("envelope", "Briefumschlag"),
    TOTAL("total", "Gesamt");

    companion object {
        fun fromKey(key: String?): WidgetSaldoMode =
            entries.firstOrNull { it.key == key } ?: MAIN_ONLY
    }
}

data class WidgetConfig(
    val saldoMode: WidgetSaldoMode = WidgetSaldoMode.MAIN_ONLY,
    val preferredBudgetName: String = "",
    val discreteMode: Boolean = false,
    val showQuickBarOnHome: Boolean = true
)

sealed interface WidgetLaunchAction {
    data object OpenAddBooking : WidgetLaunchAction
    data object OpenReceiptScanner : WidgetLaunchAction
    data class ApplyQuickTemplate(val templateId: String) : WidgetLaunchAction
}

/**
 * Brücke für Deep-Link-Aktionen vom Android-Startbildschirm-Widget (`+ Buchung`,
 * `Bon scannen`, 1-Tipp-Vorlage) in die Compose-UI.
 */
object WidgetLaunchBridge {
    const val EXTRA_WIDGET_ACTION = "com.example.easylife.EXTRA_WIDGET_ACTION"
    const val EXTRA_QUICK_TEMPLATE_ID = "com.example.easylife.EXTRA_QUICK_TEMPLATE_ID"
    const val ACTION_OPEN_ADD_BOOKING = "open_add_booking"
    const val ACTION_OPEN_SCANNER = "open_scanner"
    const val ACTION_APPLY_TEMPLATE = "apply_template"

    private val _pendingAction = MutableStateFlow<WidgetLaunchAction?>(null)
    val pendingAction: StateFlow<WidgetLaunchAction?> = _pendingAction.asStateFlow()

    fun submit(action: WidgetLaunchAction) {
        _pendingAction.value = action
    }

    fun consume() {
        _pendingAction.value = null
    }
}

/**
 * Schema-freie Verwaltung für 1-Tipp-Schnellbuchungs-Vorlagen und Widget-Einstellungen
 * in `EasyLifePreferences` (100 % kompatibel zu bestehenden Room-v2-Backups).
 */
object QuickBookingTemplateState {
    const val KEY_TEMPLATES_V1 = "Beta_Quick_Booking_Templates_V1"
    const val KEY_WIDGET_CONFIG_V1 = "Beta_Widget_Config_V1"

    private val _templates = MutableStateFlow<List<QuickBookingTemplate>>(emptyList())
    val templates: StateFlow<List<QuickBookingTemplate>> = _templates.asStateFlow()

    private val _widgetConfig = MutableStateFlow(WidgetConfig())
    val widgetConfig: StateFlow<WidgetConfig> = _widgetConfig.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        _templates.value = deserializeTemplates(prefs.getString(KEY_TEMPLATES_V1, null))
        _widgetConfig.value = deserializeWidgetConfig(prefs.getString(KEY_WIDGET_CONFIG_V1, null))
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun upsertTemplate(context: Context, template: QuickBookingTemplate) {
        ensureInitialized(context)
        val clean = template.copy(
            id = template.id.ifBlank { UUID.randomUUID().toString().replace("-", "").take(10) },
            label = template.label.trim().ifBlank { template.zweck.trim().ifBlank { "Vorlage" } },
            zweck = template.zweck.trim(),
            amountText = template.amountText.trim(),
            notiz = template.notiz.trim()
        )
        val existing = _templates.value
        val next = if (existing.any { it.id == clean.id }) {
            existing.map { if (it.id == clean.id) clean else it }
        } else {
            existing + clean
        }
        persistTemplates(context, next)
    }

    fun deleteTemplate(context: Context, id: String) {
        ensureInitialized(context)
        persistTemplates(context, _templates.value.filterNot { it.id == id })
    }

    fun updateWidgetConfig(context: Context, config: WidgetConfig) {
        ensureInitialized(context)
        _widgetConfig.value = config
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_WIDGET_CONFIG_V1, serializeWidgetConfig(config)).apply()
    }

    fun findById(id: String): QuickBookingTemplate? = _templates.value.firstOrNull { it.id == id }

    private fun persistTemplates(context: Context, items: List<QuickBookingTemplate>) {
        _templates.value = items
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_TEMPLATES_V1, serializeTemplates(items)).apply()
    }

    // -------------------------------------------------------------------------
    // Reine JVM-testbare Hilfs- & Serialisierungsfunktionen
    // -------------------------------------------------------------------------

    fun starterPresets(): List<QuickBookingTemplate> = listOf(
        QuickBookingTemplate(
            id = "preset_baecker",
            label = "Bäcker",
            zweck = "Einkauf",
            amountText = "3,50",
            notiz = "Bäcker",
            isExpense = true
        ),
        QuickBookingTemplate(
            id = "preset_kantine",
            label = "Kantine",
            zweck = "Essen",
            amountText = "6,50",
            notiz = "Mittagessen Kantine",
            isExpense = true
        ),
        QuickBookingTemplate(
            id = "preset_tanken",
            label = "Tanken",
            zweck = "Auto",
            amountText = "60,00",
            notiz = "Tankstelle",
            isExpense = true
        )
    )

    fun toReviewQueue(template: QuickBookingTemplate, now: Date = Date()): ReceiptReviewQueueState {
        val normalizedAmount = template.amountText
            .replace("€", "")
            .replace(" ", "")
            .trim()
            .takeIf { it.isNotBlank() }
        val entry = ReceiptQueueEntry(
            zweckName = template.zweck.takeIf { it.isNotBlank() },
            amountText = normalizedAmount,
            detectedDate = now,
            noteText = template.notiz.ifBlank { template.label }
        )
        return ReceiptReviewQueueState(entries = listOf(entry), currentIndex = 0)
    }

    fun formatAmountForWidget(amount: Double, discreteMode: Boolean): String {
        if (discreteMode) return "•••,•• €"
        return String.format(Locale.GERMANY, "%,.2f €", amount)
    }

    fun serializeTemplates(items: List<QuickBookingTemplate>): String {
        return items.joinToString("\n") { t ->
            listOf(
                enc(t.id),
                enc(t.label),
                enc(t.zweck),
                enc(t.amountText),
                enc(t.notiz),
                if (t.isExpense) "1" else "0",
                if (t.isBriefumschlag) "1" else "0"
            ).joinToString("|")
        }
    }

    fun deserializeTemplates(raw: String?): List<QuickBookingTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 5) return@mapNotNull null
                val id = dec(parts[0]).ifBlank { return@mapNotNull null }
                val label = dec(parts[1]).ifBlank { "Vorlage" }
                val zweck = dec(parts[2])
                val amount = dec(parts[3])
                val notiz = dec(parts[4])
                val isExpense = parts.getOrNull(5) != "0"
                val isBrief = parts.getOrNull(6) == "1"
                QuickBookingTemplate(
                    id = id,
                    label = label,
                    zweck = zweck,
                    amountText = amount,
                    notiz = notiz,
                    isExpense = isExpense,
                    isBriefumschlag = isBrief
                )
            }
            .toList()
    }

    fun serializeWidgetConfig(config: WidgetConfig): String {
        return listOf(
            enc(config.saldoMode.key),
            enc(config.preferredBudgetName),
            if (config.discreteMode) "1" else "0",
            if (config.showQuickBarOnHome) "1" else "0"
        ).joinToString("|")
    }

    fun deserializeWidgetConfig(raw: String?): WidgetConfig {
        if (raw.isNullOrBlank()) return WidgetConfig()
        val parts = raw.split("|")
        return WidgetConfig(
            saldoMode = WidgetSaldoMode.fromKey(parts.getOrNull(0)?.let(::dec)),
            preferredBudgetName = parts.getOrNull(1)?.let(::dec).orEmpty(),
            discreteMode = parts.getOrNull(2) == "1",
            showQuickBarOnHome = parts.getOrNull(3) != "0"
        )
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")
    private fun dec(v: String): String = runCatching { URLDecoder.decode(v, "UTF-8") }.getOrDefault(v)
}
