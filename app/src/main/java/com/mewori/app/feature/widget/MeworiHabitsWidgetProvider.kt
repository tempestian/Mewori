package com.mewori.app.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.mewori.app.R
import com.mewori.app.core.util.AppLocaleManager
import com.mewori.app.core.util.HabitStatsCalculator
import com.mewori.app.data.repository.HabitRepositoryImpl.Companion.toDomain
import com.mewori.app.domain.model.HabitItem
import com.mewori.app.domain.model.HabitLogStatus
import com.mewori.app.domain.model.HabitTargetType
import com.mewori.app.domain.model.HabitType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

open class MeworiHabitsWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_HABIT_QUICK_ACTION) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId > 0L) {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        if (MeworiWidgetRouter.isAppLockedForWidgets(appContext)) return@launch
                        val entryPoint = MeworiWidgetRouter.entryPoint(appContext)
                        val habit = entryPoint.database().habitDao().getById(habitId)?.toDomain()
                        val today = LocalDate.now()
                        val todayEpoch = today.toEpochDay()
                        if (habit != null && !habit.isArchived && habit.occursOn(today)) {
                            val coordinator = entryPoint.habitCoordinator()
                            if (habit.habitType == HabitType.YES_NO) {
                                coordinator.toggleYesNo(habit.id, todayEpoch)
                            } else {
                                coordinator.adjustCount(habit.id, todayEpoch, habit.effectiveStepValue)
                            }
                        }
                        withTimeoutOrNull(8_000L) {
                            MeworiWidgetRouter.updateAllNow(appContext)
                        }
                    } catch (t: Throwable) {
                        if (t is CancellationException) throw t
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        MeworiWidgetRouter.launchProviderUpdate(
            pendingResult = goAsync(),
            context = context,
            kind = MeworiWidgetRouter.WidgetKind.HABITS,
            widgetIds = appWidgetIds,
            scheduleMidnight = true,
        )
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        MeworiWidgetRouter.launchProviderUpdate(
            pendingResult = goAsync(),
            context = context,
            kind = MeworiWidgetRouter.WidgetKind.HABITS,
            widgetIds = intArrayOf(appWidgetId),
            scheduleMidnight = false,
        )
    }

    override fun onEnabled(context: Context) {
        MeworiWidgetRouter.scheduleMidnightRefresh(context)
    }

    override fun onDisabled(context: Context) {
        MeworiWidgetRouter.cancelMidnightRefreshIfUnused(context)
    }

    private data class HabitWidgetRow(
        val habitId: Long,
        val title: String,
        val meta: String,
        val actionSymbol: String,
        val isDone: Boolean,
        val isOverLimit: Boolean,
    )

    private data class HabitsWidgetState(
        val doneCount: Int,
        val totalCount: Int,
        val rows: List<HabitWidgetRow>,
        val isLocked: Boolean = false,
    )

    companion object {
        const val ACTION_HABIT_QUICK_ACTION = "com.tempestian.mewori.action.WIDGET_HABIT_QUICK_ACTION"
        const val EXTRA_HABIT_ID = "extra_widget_habit_id"
        private const val REQUEST_CODE_QUICK_ACTION_BASE = 9_500

        internal suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val localizedContext = AppLocaleManager.wrapForWidgets(context)
            val state = loadHabitsState(context)
            appWidgetIds.forEach { widgetId ->
                updateWidgetView(context, localizedContext, appWidgetManager, widgetId, state)
            }
        }

        private suspend fun loadHabitsState(appContext: Context): HabitsWidgetState {
            val today = LocalDate.now()
            val todayEpoch = today.toEpochDay()
            return try {
                if (MeworiWidgetRouter.isAppLockedForWidgets(appContext)) {
                    return HabitsWidgetState(0, 0, emptyList(), isLocked = true)
                }
                val entryPoint = MeworiWidgetRouter.entryPoint(appContext)
                val db = entryPoint.database()
                val logsToday = db.habitLogDao().getForDay(todayEpoch)
                    .associate { it.habitId to it.toDomain() }
                val dueHabits = db.habitDao().getAllActive()
                    .map { it.toDomain() }
                    .filter { it.occursOn(today) }

                val hasFlexible = dueHabits.any { it.isFlexible }
                val recentLogsByHabit = if (hasFlexible) {
                    db.habitLogDao().getFromDay(today.minusDays(31L).toEpochDay())
                        .groupBy { it.habitId }
                        .mapValues { (_, list) -> list.associate { it.epochDay to it.toDomain() } }
                } else {
                    emptyMap()
                }
                val weekStartsOnMonday = if (hasFlexible) {
                    runCatching {
                        entryPoint.userPreferencesDataStore().preferencesFlow.first().weekStartsOnMonday
                    }.getOrDefault(true)
                } else {
                    true
                }

                val nonSkipped = dueHabits.filter { logsToday[it.id]?.status != HabitLogStatus.SKIPPED }
                val doneCount = nonSkipped.count { it.isLogEffectivelyDone(logsToday[it.id]) }

                val sortedRows = dueHabits
                    .sortedWith(
                        compareBy<HabitItem>(
                            {
                                val log = logsToday[it.id]
                                if (it.isLogEffectivelyDone(log) || log?.status == HabitLogStatus.SKIPPED) 1 else 0
                            },
                            { it.sortOrder },
                        ),
                    )
                    .take(4)
                    .map { habit ->
                        val log = logsToday[habit.id]
                        val isDone = habit.isLogEffectivelyDone(log)
                        val isOverLimit = habit.isLogOverLimit(log)
                        val isSkipped = log?.status == HabitLogStatus.SKIPPED
                        val meta = when {
                            isSkipped -> "–"
                            habit.habitType == HabitType.COUNTABLE -> {
                                val cur = HabitItem.formatValue(log?.value ?: 0.0)
                                val target = HabitItem.formatValue(habit.effectiveTargetValue)
                                val sep = if (habit.targetType == HabitTargetType.AT_MOST) "/≤" else "/"
                                val warn = if (isOverLimit) "⚠ " else ""
                                "$warn$cur$sep$target"
                            }
                            habit.isFlexible -> {
                                val progress = HabitStatsCalculator.calculateFlexiblePeriodProgress(
                                    habit = habit,
                                    logsByEpochDay = recentLogsByHabit[habit.id].orEmpty(),
                                    referenceDate = today,
                                    weekStartsOnMonday = weekStartsOnMonday,
                                )
                                progress?.let { (done, target) -> "$done/$target" }.orEmpty()
                            }
                            else -> ""
                        }
                        val symbol = when {
                            habit.habitType == HabitType.COUNTABLE -> "+${HabitItem.formatValue(habit.effectiveStepValue)}"
                            isDone -> "✓"
                            else -> "○"
                        }
                        HabitWidgetRow(
                            habitId = habit.id,
                            title = habit.title,
                            meta = meta,
                            actionSymbol = symbol,
                            isDone = isDone,
                            isOverLimit = isOverLimit,
                        )
                    }

                HabitsWidgetState(
                    doneCount = doneCount,
                    totalCount = nonSkipped.size,
                    rows = sortedRows,
                )
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                HabitsWidgetState(0, 0, emptyList())
            }
        }

        private fun quickActionPendingIntent(context: Context, habitId: Long, slotIndex: Int): PendingIntent {
            val intent = Intent(context, com.tempestian.mewori.widget.MeworiHabitsWidgetProvider::class.java).apply {
                action = ACTION_HABIT_QUICK_ACTION
                putExtra(EXTRA_HABIT_ID, habitId)
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_QUICK_ACTION_BASE + slotIndex,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun updateWidgetView(
            appContext: Context,
            localizedContext: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int,
            state: HabitsWidgetState,
        ) {
            val views = RemoteViews(appContext.packageName, R.layout.widget_mewori_habits)
            val palette = WidgetThemeHelper.resolve(appContext)
            WidgetThemeHelper.applyCardChrome(views, palette)
            WidgetThemeHelper.applyPill(views, R.id.widget_habits_count_bg, R.id.widget_habits_count, palette)
            views.setTextColor(R.id.widget_habits_header, palette.accent)
            views.setTextColor(R.id.widget_habits_empty, palette.inkSecondary)

            views.setTextViewText(R.id.widget_habits_header, localizedContext.getString(R.string.widget_habits_name))
            val countText = when {
                state.isLocked -> localizedContext.getString(R.string.widget_locked_title)
                state.totalCount > 0 -> "${state.doneCount}/${state.totalCount}"
                else -> "0"
            }
            views.setTextViewText(R.id.widget_habits_count, countText)
            views.setTextViewText(
                R.id.widget_habits_empty,
                localizedContext.getString(
                    if (state.isLocked) R.string.widget_locked_desc else R.string.widget_habits_empty,
                ),
            )

            val openAppIntent = MeworiWidgetRouter.launchPendingIntent(
                appContext,
                MeworiWidgetRouter.DEST_UPCOMING,
                105,
            )
            views.setOnClickPendingIntent(R.id.widget_habits_root, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_habits_header_row, openAppIntent)

            val slots = listOf(
                intArrayOf(
                    R.id.widget_habit_row_1,
                    R.id.widget_habit_title_1,
                    R.id.widget_habit_meta_1,
                    R.id.widget_habit_action_wrap_1,
                    R.id.widget_habit_action_bg_1,
                    R.id.widget_habit_action_1,
                ),
                intArrayOf(
                    R.id.widget_habit_row_2,
                    R.id.widget_habit_title_2,
                    R.id.widget_habit_meta_2,
                    R.id.widget_habit_action_wrap_2,
                    R.id.widget_habit_action_bg_2,
                    R.id.widget_habit_action_2,
                ),
                intArrayOf(
                    R.id.widget_habit_row_3,
                    R.id.widget_habit_title_3,
                    R.id.widget_habit_meta_3,
                    R.id.widget_habit_action_wrap_3,
                    R.id.widget_habit_action_bg_3,
                    R.id.widget_habit_action_3,
                ),
                intArrayOf(
                    R.id.widget_habit_row_4,
                    R.id.widget_habit_title_4,
                    R.id.widget_habit_meta_4,
                    R.id.widget_habit_action_wrap_4,
                    R.id.widget_habit_action_bg_4,
                    R.id.widget_habit_action_4,
                ),
            )

            if (state.rows.isEmpty()) {
                views.setViewVisibility(R.id.widget_habits_empty, View.VISIBLE)
                views.setViewVisibility(R.id.widget_habits_list, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_habits_empty, View.GONE)
                views.setViewVisibility(R.id.widget_habits_list, View.VISIBLE)
                slots.forEachIndexed { idx, slot ->
                    val rowId = slot[0]
                    val titleId = slot[1]
                    val metaId = slot[2]
                    val actionWrapId = slot[3]
                    val actionBgId = slot[4]
                    val actionId = slot[5]
                    val row = state.rows.getOrNull(idx)
                    if (row == null) {
                        views.setViewVisibility(rowId, View.GONE)
                    } else {
                        views.setViewVisibility(rowId, View.VISIBLE)
                        views.setTextViewText(titleId, row.title)
                        views.setTextColor(titleId, if (row.isDone) palette.inkMuted else palette.inkPrimary)
                        views.setTextViewText(metaId, row.meta)
                        views.setTextColor(
                            metaId,
                            if (row.isOverLimit) palette.error else palette.inkSecondary,
                        )
                        views.setInt(
                            actionBgId,
                            "setColorFilter",
                            if (row.isOverLimit) palette.errorBg else palette.pillBg,
                        )
                        views.setTextViewText(actionId, row.actionSymbol)
                        views.setContentDescription(actionWrapId, "${row.title}: ${row.actionSymbol}")
                        views.setTextColor(
                            actionId,
                            when {
                                row.isOverLimit -> palette.error
                                row.isDone -> palette.accent
                                else -> palette.inkPrimary
                            },
                        )
                        views.setOnClickPendingIntent(
                            actionWrapId,
                            quickActionPendingIntent(appContext, row.habitId, idx),
                        )
                    }
                }
            }

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
