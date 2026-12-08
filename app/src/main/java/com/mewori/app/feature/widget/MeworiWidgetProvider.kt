package com.mewori.app.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.mewori.app.R
import com.mewori.app.data.repository.TaskRepositoryImpl.Companion.toDomain
import com.mewori.app.domain.model.DailyMood
import com.mewori.app.domain.model.SpecialDay
import com.mewori.app.domain.model.SpecialDayRepeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

open class MeworiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                    val summary = loadTodaySummary(context)
                    appWidgetIds.forEach { widgetId ->
                        updateWidgetView(context, appWidgetManager, widgetId, summary)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun loadTodaySummary(context: Context): WidgetSummary {
        val today = LocalDate.now()
        val epochDay = today.toEpochDay()
        val dateText = today.format(DateTimeFormatter.ofPattern("d MMM, EEE", Locale.getDefault()))

        return try {
            val db = MeworiWidgetRouter.entryPoint(context).database()
            val completedIds = db.taskCompletionDao().getCompletedTaskIdsForDay(epochDay).toHashSet()
            val todayItems = db.taskDao().getAll()
                .map { it.toDomain() }
                .filter { it.occursOn(today) }
                .map { item ->
                    val done = if (!item.effectiveCheckable) {
                        false
                    } else if (item.isRepeating) {
                        completedIds.contains(item.id)
                    } else {
                        item.isCompleted
                    }
                    item.copy(isCompleted = done)
                }
                .sortedWith(
                    compareBy<com.mewori.app.domain.model.TaskItem>(
                        { it.isCompleted },
                        { it.alarmHour == null },
                        { it.alarmHour ?: Int.MAX_VALUE },
                        { it.alarmMinute ?: Int.MAX_VALUE },
                        { it.sortOrder },
                        { it.createdAtMillis },
                    ),
                )

            val todaySpecials = db.specialDayDao().getAll()
                .map { entity ->
                    SpecialDay(
                        id = entity.id,
                        epochDay = entity.epochDay,
                        title = entity.title,
                        categoryLabel = entity.category,
                        repeatRule = runCatching { SpecialDayRepeat.valueOf(entity.repeatRule) }
                            .getOrDefault(SpecialDayRepeat.NONE),
                        repeatDaysMask = entity.repeatDaysMask,
                    )
                }
                .filter { it.occursOn(today) }

            val pageMood = db.dailyPageDao().getByEpochDay(epochDay)?.mood
                ?.let { DailyMood.fromId(it) }

            val checkableItems = todayItems.filter { it.effectiveCheckable }
            val nonCheckableReminders = todayItems.filterNot { it.effectiveCheckable }
            val pendingCheckable = checkableItems.filterNot { it.isCompleted }

            val displayLines = buildList {
                todaySpecials.forEach { add("★ ${it.title}") }
                nonCheckableReminders.forEach { rem ->
                    val timePrefix = rem.formattedAlarmTime?.let { "$it " }.orEmpty()
                    add("🔔 $timePrefix${rem.title}")
                }
                pendingCheckable.forEach { task ->
                    val timePrefix = task.formattedAlarmTime?.let { "$it " }.orEmpty()
                    add("• $timePrefix${task.title}")
                }
            }

            val lines = if (displayLines.isEmpty()) {
                if (checkableItems.isEmpty()) {
                    context.getString(R.string.widget_no_tasks)
                } else {
                    context.getString(R.string.widget_all_done)
                }
            } else {
                displayLines.take(4).joinToString(separator = "\n")
            }

            val countLabel = if (checkableItems.isEmpty()) {
                ""
            } else {
                context.getString(
                    R.string.widget_task_progress,
                    checkableItems.count { it.isCompleted },
                    checkableItems.size,
                )
            }
            WidgetSummary(
                dateLabel = dateText,
                moodEmoji = pageMood?.emoji,
                countLabel = countLabel,
                tasksBody = lines,
            )
        } catch (_: Throwable) {
            WidgetSummary(
                dateLabel = dateText,
                moodEmoji = null,
                countLabel = "",
                tasksBody = context.getString(R.string.widget_no_tasks),
            )
        }
    }

    private fun updateWidgetView(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        summary: WidgetSummary,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_mewori_today)
        val palette = WidgetThemeHelper.resolve(context)
        WidgetThemeHelper.applyCardChrome(views, palette)
        WidgetThemeHelper.applyPill(views, R.id.widget_date_pill_bg, R.id.widget_date, palette)
        views.setTextColor(R.id.widget_title, palette.accent)
        views.setTextColor(R.id.widget_count, palette.inkMuted)
        views.setTextColor(R.id.widget_tasks_body, palette.inkPrimary)

        views.setTextViewText(R.id.widget_date, summary.dateLabel)
        views.setTextViewText(R.id.widget_count, summary.countLabel)
        views.setTextViewText(R.id.widget_tasks_body, summary.tasksBody)
        if (summary.moodEmoji != null) {
            views.setViewVisibility(R.id.widget_mood_badge, View.VISIBLE)
            views.setTextViewText(R.id.widget_mood_badge, summary.moodEmoji)
        } else {
            views.setViewVisibility(R.id.widget_mood_badge, View.GONE)
        }

        views.setOnClickPendingIntent(
            R.id.widget_root,
            MeworiWidgetRouter.launchPendingIntent(context, MeworiWidgetRouter.DEST_TODAY, 100),
        )
        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private data class WidgetSummary(
        val dateLabel: String,
        val moodEmoji: String?,
        val countLabel: String,
        val tasksBody: String,
    )

    companion object {
        fun requestUpdate(context: Context) {
            MeworiWidgetRouter.requestUpdateAll(context)
        }
    }
}
