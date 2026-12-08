package com.mewori.app.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.mewori.app.R
import com.mewori.app.core.util.CycleCalculator
import com.mewori.app.core.util.CyclePhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

open class MeworiCycleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                    val summary = loadCycleSummary(context)
                    appWidgetIds.forEach { widgetId ->
                        updateWidgetView(context, appWidgetManager, widgetId, summary)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadCycleSummary(context: Context): CycleWidgetSummary {
        return try {
            val prefs = MeworiWidgetRouter.entryPoint(context)
                .userPreferencesDataStore()
                .preferencesFlow
                .first()
            if (!prefs.cycleTrackingEnabled) {
                return CycleWidgetSummary(
                    phaseLabel = "",
                    headline = context.getString(R.string.widget_cycle_disabled_title),
                    subtitle = context.getString(R.string.widget_cycle_disabled_desc),
                    progressPercent = 0,
                    showProgress = false,
                )
            }
            val status = CycleCalculator.currentStatus(
                lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                cycleLengthDays = prefs.cycleLengthDays,
                periodDurationDays = prefs.periodDurationDays,
                today = LocalDate.now(),
            ) ?: return CycleWidgetSummary(
                phaseLabel = "",
                headline = context.getString(R.string.cycle_not_set),
                subtitle = context.getString(R.string.widget_cycle_set_prompt),
                progressPercent = 0,
                showProgress = false,
            )

            val phaseLabel = when (status.phase) {
                CyclePhase.MENSTRUAL -> context.getString(R.string.cycle_phase_menstrual)
                CyclePhase.FOLLICULAR -> context.getString(R.string.cycle_phase_follicular)
                CyclePhase.FERTILE -> context.getString(R.string.cycle_phase_fertile)
                CyclePhase.LUTEAL -> context.getString(R.string.cycle_phase_luteal)
                CyclePhase.LATE -> context.getString(R.string.cycle_phase_late)
            }
            val headline = when {
                status.lateDays > 0L -> context.getString(R.string.cycle_late_days_headline, status.lateDays)
                status.daysUntilNextPeriod == 0L -> context.getString(R.string.cycle_expected_today_headline)
                else -> context.getString(R.string.cycle_days_until_next_headline, status.daysUntilNextPeriod)
            }
            val subtitle = context.getString(
                R.string.cycle_day_progress_short,
                status.cycleDay,
                status.cycleLengthDays,
            )
            CycleWidgetSummary(
                phaseLabel = phaseLabel,
                headline = headline,
                subtitle = subtitle,
                progressPercent = (status.progressFraction * 100f).toInt().coerceIn(0, 100),
                showProgress = true,
            )
        } catch (_: Throwable) {
            CycleWidgetSummary(
                phaseLabel = "",
                headline = context.getString(R.string.widget_cycle_disabled_title),
                subtitle = context.getString(R.string.widget_cycle_disabled_desc),
                progressPercent = 0,
                showProgress = false,
            )
        }
    }

    private fun updateWidgetView(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        summary: CycleWidgetSummary,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_mewori_cycle)
        val palette = WidgetThemeHelper.resolve(context)
        WidgetThemeHelper.applyCardChrome(views, palette)
        WidgetThemeHelper.applyPill(views, R.id.widget_cycle_phase_bg, R.id.widget_cycle_phase, palette)
        WidgetThemeHelper.applyProgressColors(views, R.id.widget_cycle_progress, palette)
        views.setTextColor(R.id.widget_cycle_header, palette.accent)
        views.setTextColor(R.id.widget_cycle_headline, palette.inkPrimary)
        views.setTextColor(R.id.widget_cycle_sub, palette.inkSecondary)

        if (summary.phaseLabel.isNotBlank()) {
            views.setViewVisibility(R.id.widget_cycle_phase_container, View.VISIBLE)
            views.setTextViewText(R.id.widget_cycle_phase, summary.phaseLabel)
        } else {
            views.setViewVisibility(R.id.widget_cycle_phase_container, View.GONE)
        }
        views.setTextViewText(R.id.widget_cycle_headline, summary.headline)
        views.setTextViewText(R.id.widget_cycle_sub, summary.subtitle)
        views.setViewVisibility(
            R.id.widget_cycle_progress,
            if (summary.showProgress) View.VISIBLE else View.GONE,
        )
        views.setProgressBar(R.id.widget_cycle_progress, 100, summary.progressPercent, false)

        views.setOnClickPendingIntent(
            R.id.widget_cycle_root,
            MeworiWidgetRouter.launchPendingIntent(context, MeworiWidgetRouter.DEST_CYCLE, 103),
        )
        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private data class CycleWidgetSummary(
        val phaseLabel: String,
        val headline: String,
        val subtitle: String,
        val progressPercent: Int,
        val showProgress: Boolean,
    )
}
