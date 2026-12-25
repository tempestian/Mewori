package com.tempestian.mewori.widget

/**
 * Concrete AppWidgetProvider subclasses placed under the runtime applicationId package
 * (`com.tempestian.mewori`) so OEM launchers such as Xiaomi MIUI/HyperOS (`com.miui.home`)
 * resolve `ComponentInfo{com.tempestian.mewori/...}` cleanly without throwing
 * `IllegalArgumentException: Unknown component` when `namespace != applicationId`.
 */
class MeworiWidgetProvider : com.mewori.app.feature.widget.MeworiWidgetProvider()

class MeworiPlannedWidgetProvider : com.mewori.app.feature.widget.MeworiPlannedWidgetProvider()

class MeworiDiaryMoodWidgetProvider : com.mewori.app.feature.widget.MeworiDiaryMoodWidgetProvider()

class MeworiCycleWidgetProvider : com.mewori.app.feature.widget.MeworiCycleWidgetProvider()

class MeworiHabitsWidgetProvider : com.mewori.app.feature.widget.MeworiHabitsWidgetProvider()
