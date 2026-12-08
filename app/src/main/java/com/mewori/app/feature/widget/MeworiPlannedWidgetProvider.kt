package com.mewori.app.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.mewori.app.R
import com.mewori.app.core.util.CycleCalculator
import com.mewori.app.data.repository.TaskRepositoryImpl.Companion.toDomain
import com.mewori.app.domain.model.PlanItemType
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

open class MeworiPlannedWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                    val (totalCount, items) = loadUpcomingEvents(context)
                    appWidgetIds.forEach { widgetId ->
                        updateWidgetView(context, appWidgetManager, widgetId, totalCount, items)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadUpcomingEvents(context: Context): Pair<Int, List<PlannedWidgetItem>> {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        return try {
            val entryPoint = MeworiWidgetRouter.entryPoint(context)
            val db = entryPoint.database()
            val prefs = entryPoint.userPreferencesDataStore().preferencesFlow.first()

            val todayCompleted = db.taskCompletionDao().getCompletedTaskIdsForDay(todayEpoch).toHashSet()

            val taskItems = db.taskDao().getAll()
                .map { it.toDomain() }
                .mapNotNull { task ->
                    var nextDate = task.nextOccurrenceOnOrAfter(today) ?: return@mapNotNull null
                    var nextEpoch = nextDate.toEpochDay()
                    val isDone = if (!task.effectiveCheckable) {
                        false
                    } else if (task.isRepeating) {
                        nextEpoch == todayEpoch && todayCompleted.contains(task.id)
                    } else {
                        task.isCompleted
                    }
                    if (isDone) {
                        if (!task.isRepeating) return@mapNotNull null
                        nextDate = task.nextOccurrenceOnOrAfter(today.plusDays(1)) ?: return@mapNotNull null
                        nextEpoch = nextDate.toEpochDay()
                    }
                    val prefix = if (task.itemType == PlanItemType.REMINDER) "🔔 " else "✓ "
                    val daysLeft = nextEpoch - todayEpoch
                    PlannedWidgetItem(
                        title = "$prefix${task.title}",
                        badge = formatBadge(context, daysLeft),
                        customColorInt = task.colorArgb?.toInt(),
                        sortEpochDay = nextEpoch,
                    )
                }

            val specialItems = db.specialDayDao().getAll()
                .map { entity ->
                    SpecialDay(
                        id = entity.id,
                        epochDay = entity.epochDay,
                        title = entity.title,
                        categoryLabel = entity.category,
                        repeatRule = runCatching { SpecialDayRepeat.valueOf(entity.repeatRule) }
                            .getOrDefault(SpecialDayRepeat.NONE),
                        repeatDaysMask = entity.repeatDaysMask,
                        remindMe = entity.remindMe,
                        remindDaysBefore = entity.remindDaysBefore,
                        remindHour = entity.remindHour,
                        remindMinute = entity.remindMinute,
                        colorArgb = entity.colorArgb,
                        createdAtMillis = entity.createdAtMillis,
                    )
                }
                .mapNotNull { day ->
                    val nextDate = day.nextOccurrenceOnOrAfter(today) ?: return@mapNotNull null
                    val daysLeft = nextDate.toEpochDay() - todayEpoch
                    PlannedWidgetItem(
                        title = "★ ${day.title}",
                        badge = formatBadge(context, daysLeft),
                        customColorInt = day.colorArgb?.toInt(),
                        sortEpochDay = nextDate.toEpochDay(),
                    )
                }

            val cycleItems = if (prefs.cycleTrackingEnabled) {
                CycleCalculator.upcomingPredictedWindows(
                    lastStartEpochDay = prefs.lastPeriodStartEpochDay,
                    cycleLengthDays = prefs.cycleLengthDays,
                    periodDurationDays = prefs.periodDurationDays,
                    fromDate = today,
                    count = 1,
                ).map { window ->
                    val daysLeft = (window.startEpochDay - todayEpoch).coerceAtLeast(0L)
                    PlannedWidgetItem(
                        title = "♥ ${context.getString(R.string.cycle_predicted_title)}",
                        badge = formatBadge(context, daysLeft),
                        customColorInt = prefs.cycleColorArgb.toInt(),
                        sortEpochDay = window.startEpochDay,
                    )
                }
            } else {
                emptyList()
            }

            val allSorted = (taskItems + specialItems + cycleItems).sortedBy { it.sortEpochDay }
            allSorted.size to allSorted.take(4)
        } catch (_: Throwable) {
            0 to emptyList()
        }
    }

    private fun formatBadge(context: Context, daysLeft: Long): String = when (daysLeft) {
        0L -> context.getString(R.string.special_day_today)
        1L -> context.getString(R.string.special_day_tomorrow)
        else -> context.getString(R.string.special_day_days_left, daysLeft)
    }

    private fun updateWidgetView(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        totalCount: Int,
        items: List<PlannedWidgetItem>,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_mewori_planned)
        val palette = WidgetThemeHelper.resolve(context)
        WidgetThemeHelper.applyCardChrome(views, palette)
        WidgetThemeHelper.applyPill(views, R.id.widget_planned_count_bg, R.id.widget_planned_count, palette)
        views.setTextColor(R.id.widget_planned_header, palette.accent)
        views.setTextColor(R.id.widget_planned_empty, palette.inkSecondary)

        views.setTextViewText(R.id.widget_planned_count, totalCount.toString())

        val rowIds = listOf(
            Triple(R.id.widget_planned_row_1, R.id.widget_planned_dot_1, R.id.widget_planned_title_1 to R.id.widget_planned_badge_1),
            Triple(R.id.widget_planned_row_2, R.id.widget_planned_dot_2, R.id.widget_planned_title_2 to R.id.widget_planned_badge_2),
            Triple(R.id.widget_planned_row_3, R.id.widget_planned_dot_3, R.id.widget_planned_title_3 to R.id.widget_planned_badge_3),
            Triple(R.id.widget_planned_row_4, R.id.widget_planned_dot_4, R.id.widget_planned_title_4 to R.id.widget_planned_badge_4),
        )

        if (items.isEmpty()) {
            views.setViewVisibility(R.id.widget_planned_empty, View.VISIBLE)
            views.setViewVisibility(R.id.widget_planned_list, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_planned_empty, View.GONE)
            views.setViewVisibility(R.id.widget_planned_list, View.VISIBLE)
            rowIds.forEachIndexed { index, (rowId, dotId, textPair) ->
                val item = items.getOrNull(index)
                if (item != null) {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextColor(dotId, item.customColorInt ?: palette.accent)
                    views.setTextColor(textPair.first, palette.inkPrimary)
                    views.setTextColor(textPair.second, palette.inkSecondary)
                    views.setTextViewText(textPair.first, item.title)
                    views.setTextViewText(textPair.second, item.badge)
                } else {
                    views.setViewVisibility(rowId, View.GONE)
                }
            }
        }

        views.setOnClickPendingIntent(
            R.id.widget_planned_root,
            MeworiWidgetRouter.launchPendingIntent(context, MeworiWidgetRouter.DEST_UPCOMING, 101),
        )
        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private data class PlannedWidgetItem(
        val title: String,
        val badge: String,
        val customColorInt: Int?,
        val sortEpochDay: Long,
    )
}
