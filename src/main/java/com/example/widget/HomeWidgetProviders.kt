package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.model.WidgetBackdrop
import com.example.model.sampleTracks
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/**
 * Applies the exact squircle/blur/aurora background rendered at the widget's real DPI & resized bounds.
 * Settings icon is intentionally omitted on the widget surface — settings appear only in the
 * launcher's native UI when long-pressing the widget (android:widgetFeatures="reconfigurable").
 */
private fun applyCustomBackground(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    views: RemoteViews,
    defaultWidthDp: Float,
    defaultHeightDp: Float,
    overrideBackdropRes: Int? = null,
    optionsOverride: Bundle? = null,
): WidgetBackgroundRenderer.WidgetPaletteColors {
    val style = WidgetSyncStore.resolveStyleForWidget(context, appWidgetId)
    val (wPx, hPx, refWidthDp) = WidgetBackgroundRenderer.targetSizePx(
        context = context,
        appWidgetManager = appWidgetManager,
        appWidgetId = appWidgetId,
        defaultWidthDp = defaultWidthDp,
        defaultHeightDp = defaultHeightDp,
        optionsOverride = optionsOverride,
    )
    val bmp = WidgetBackgroundRenderer.render(
        context = context,
        config = style.config,
        isDark = style.isDark,
        palette = style.palette,
        widthPx = wPx,
        heightPx = hPx,
        overrideBackdropRes = overrideBackdropRes,
        referenceWidthDp = refWidthDp,
    )
    views.setImageViewBitmap(R.id.widget_bg_image, bmp)
    return WidgetBackgroundRenderer.resolveColors(
        config = style.config,
        isDark = style.isDark,
        palette = style.palette,
        context = context,
    )
}

class ClockHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> renderWidget(context, appWidgetManager, id, null) }
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        id: Int,
        options: Bundle?,
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_clock)
        val colors = applyCustomBackground(context, appWidgetManager, id, views, 260f, 120f, optionsOverride = options)
        views.setTextColor(R.id.widget_clock_badge, colors.accentText)
        views.setTextColor(R.id.widget_clock_time, colors.primaryText)
        views.setTextColor(R.id.widget_clock_date, colors.secondaryText)
        views.setOnClickPendingIntent(R.id.widget_clock_root, openAppPendingIntent(context, 101))
        appWidgetManager.updateAppWidget(id, views)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetSyncStore.clearWidgetOverride(context, it) }
    }
}

class FocusHomeWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_ADD_10 = "com.example.widget.FOCUS_ADD_10"
        const val ACTION_RESET = "com.example.widget.FOCUS_RESET"
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_ADD_10 -> {
                WidgetSyncStore.setStepsCount(
                    context,
                    WidgetSyncStore.stepsCount(context) + 500,
                    syncedFromHealth = WidgetSyncStore.isHealthStepsSynced(context),
                )
                val mgr = AppWidgetManager.getInstance(context) ?: return
                val ids = mgr.getAppWidgetIds(ComponentName(context, FocusHomeWidgetProvider::class.java))
                onUpdate(context, mgr, ids)
            }

            ACTION_RESET -> {
                WidgetSyncStore.setStepsCount(context, 0, syncedFromHealth = false)
                val mgr = AppWidgetManager.getInstance(context) ?: return
                val ids = mgr.getAppWidgetIds(ComponentName(context, FocusHomeWidgetProvider::class.java))
                onUpdate(context, mgr, ids)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> renderWidget(context, appWidgetManager, id, null) }
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        id: Int,
        options: Bundle?,
    ) {
        val steps = WidgetSyncStore.stepsCount(context)
        val goal = WidgetSyncStore.stepsGoal(context).coerceAtLeast(1)
        val healthSynced = WidgetSyncStore.isHealthStepsSynced(context)

        val addIntent = PendingIntent.getBroadcast(
            context,
            201,
            Intent(context, FocusHomeWidgetProvider::class.java).apply { action = ACTION_ADD_10 },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val resetIntent = PendingIntent.getBroadcast(
            context,
            202,
            Intent(context, FocusHomeWidgetProvider::class.java).apply { action = ACTION_RESET },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val views = RemoteViews(context.packageName, R.layout.widget_focus)
        val colors = applyCustomBackground(context, appWidgetManager, id, views, 160f, 160f, optionsOverride = options)
        views.setTextColor(R.id.widget_focus_label, colors.accentText)
        views.setTextColor(R.id.widget_focus_value, colors.primaryText)
        views.setTextColor(R.id.widget_focus_goal, colors.secondaryText)
        views.setTextColor(R.id.widget_focus_reset_btn, colors.secondaryText)
        views.setTextViewText(R.id.widget_focus_label, if (healthSynced) "STEPS · HEALTH" else "STEPS COUNT")
        views.setTextViewText(R.id.widget_focus_value, String.format(Locale.getDefault(), "%,d", steps))
        views.setTextViewText(R.id.widget_focus_goal, "of ${String.format(Locale.getDefault(), "%,d", goal)} goal")
        views.setProgressBar(R.id.widget_focus_progress, goal, steps.coerceAtMost(goal), false)
        views.setOnClickPendingIntent(R.id.widget_focus_root, openAppPendingIntent(context, 102))
        views.setOnClickPendingIntent(R.id.widget_focus_add_btn, addIntent)
        views.setOnClickPendingIntent(R.id.widget_focus_reset_btn, resetIntent)
        appWidgetManager.updateAppWidget(id, views)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetSyncStore.clearWidgetOverride(context, it) }
    }
}

class CalendarHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> renderWidget(context, appWidgetManager, id, null) }
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        id: Int,
        options: Bundle?,
    ) {
        val cal = Calendar.getInstance()
        val month = SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time).uppercase()
        val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
        val weekday = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time)

        val views = RemoteViews(context.packageName, R.layout.widget_calendar)
        val colors = applyCustomBackground(context, appWidgetManager, id, views, 160f, 160f, optionsOverride = options)
        views.setTextColor(R.id.widget_calendar_month, colors.accentText)
        views.setTextColor(R.id.widget_calendar_day_num, colors.primaryText)
        views.setTextColor(R.id.widget_calendar_weekday, colors.secondaryText)
        views.setTextViewText(R.id.widget_calendar_month, month)
        views.setTextViewText(R.id.widget_calendar_day_num, dayNum)
        views.setTextViewText(R.id.widget_calendar_weekday, weekday)
        views.setOnClickPendingIntent(R.id.widget_calendar_root, openAppPendingIntent(context, 103))
        appWidgetManager.updateAppWidget(id, views)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetSyncStore.clearWidgetOverride(context, it) }
    }
}

class WeatherHomeWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_TOGGLE_UNIT = "com.example.widget.WEATHER_TOGGLE_UNIT"
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_UNIT) {
            WidgetSyncStore.toggleFahrenheit(context)
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(context, WeatherHomeWidgetProvider::class.java))
            onUpdate(context, mgr, ids)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> renderWidget(context, appWidgetManager, id, null) }
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        id: Int,
        options: Bundle?,
    ) {
        val useF = WidgetSyncStore.useFahrenheit(context)
        val weather = WidgetSyncStore.readCachedWeather(context)
        fun fmt(c: Int): Int = if (useF) kotlin.math.round(c * 9f / 5f + 32f).toInt() else c
        val temp = "${fmt(weather.tempCelsius)}°"
        val hl = "H ${fmt(weather.highCelsius)}° · L ${fmt(weather.lowCelsius)}°"
        val unit = if (useF) "°F" else "°C"

        val unitIntent = PendingIntent.getBroadcast(
            context,
            204,
            Intent(context, WeatherHomeWidgetProvider::class.java).apply { action = ACTION_TOGGLE_UNIT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val views = RemoteViews(context.packageName, R.layout.widget_weather)
        val style = WidgetSyncStore.resolveStyleForWidget(context, id)
        val fallbackSky = if (style.config.backdrop == WidgetBackdrop.NONE) {
            R.drawable.img_weather_sky
        } else {
            null
        }
        val colors = applyCustomBackground(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetId = id,
            views = views,
            defaultWidthDp = 260f,
            defaultHeightDp = 120f,
            overrideBackdropRes = fallbackSky,
            optionsOverride = options,
        )
        views.setTextColor(R.id.widget_weather_location, colors.accentText)
        views.setTextColor(R.id.widget_weather_temp, colors.primaryText)
        views.setTextColor(R.id.widget_weather_condition, colors.primaryText)
        views.setTextColor(R.id.widget_weather_hl, colors.secondaryText)
        views.setTextViewText(R.id.widget_weather_location, "${weather.locationName.uppercase()} · LIVE")
        views.setTextViewText(R.id.widget_weather_temp, temp)
        views.setTextViewText(R.id.widget_weather_condition, weather.conditionLabel)
        views.setTextViewText(R.id.widget_weather_hl, hl)
        views.setTextViewText(R.id.widget_weather_unit_btn, unit)
        views.setOnClickPendingIntent(R.id.widget_weather_root, openAppPendingIntent(context, 104))
        views.setOnClickPendingIntent(R.id.widget_weather_unit_btn, unitIntent)
        appWidgetManager.updateAppWidget(id, views)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetSyncStore.clearWidgetOverride(context, it) }
    }
}

class HabitsHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> renderWidget(context, appWidgetManager, id, null) }
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        id: Int,
        options: Bundle?,
    ) {
        val done = WidgetSyncStore.habitsDone(context)
        val total = WidgetSyncStore.habitsTotal(context)
        val summary = WidgetSyncStore.habitsSummary(context)

        val views = RemoteViews(context.packageName, R.layout.widget_habits)
        val colors = applyCustomBackground(context, appWidgetManager, id, views, 260f, 120f, optionsOverride = options)
        views.setTextColor(R.id.widget_habits_label, colors.accentText)
        views.setTextColor(R.id.widget_habits_count, colors.primaryText)
        views.setTextColor(R.id.widget_habits_summary, colors.secondaryText)
        views.setTextViewText(R.id.widget_habits_count, "$done / $total done")
        views.setTextViewText(R.id.widget_habits_summary, summary)
        views.setProgressBar(R.id.widget_habits_progress, total, done, false)
        views.setOnClickPendingIntent(R.id.widget_habits_root, openAppPendingIntent(context, 105))
        appWidgetManager.updateAppWidget(id, views)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetSyncStore.clearWidgetOverride(context, it) }
    }
}

class MediaHomeWidgetProvider : AppWidgetProvider() {
    companion object {
        const val ACTION_TOGGLE_PLAY = "com.example.widget.MEDIA_TOGGLE_PLAY"
        const val ACTION_NEXT_TRACK = "com.example.widget.MEDIA_NEXT_TRACK"
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_PLAY -> {
                com.example.data.LiveMediaBridge.dispatchPlayPause(context)
                WidgetSyncStore.toggleMediaPlaying(context)
                val mgr = AppWidgetManager.getInstance(context) ?: return
                val ids = mgr.getAppWidgetIds(ComponentName(context, MediaHomeWidgetProvider::class.java))
                onUpdate(context, mgr, ids)
            }

            ACTION_NEXT_TRACK -> {
                com.example.data.LiveMediaBridge.dispatchNext(context)
                WidgetSyncStore.advanceMediaTrack(context)
                val mgr = AppWidgetManager.getInstance(context) ?: return
                val ids = mgr.getAppWidgetIds(ComponentName(context, MediaHomeWidgetProvider::class.java))
                onUpdate(context, mgr, ids)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> renderWidget(context, appWidgetManager, id, null) }
    }

    private fun renderWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        id: Int,
        options: Bundle?,
    ) {
        val ext = com.example.data.LiveMediaBridge.externalMedia.value
        val isPlaying = ext?.isPlaying ?: (WidgetSyncStore.isMediaPlaying(context) || com.example.data.LiveMediaBridge.isSystemMusicActive(context))
        val track = sampleTracks[WidgetSyncStore.mediaTrackIndex(context)]

        val playIntent = PendingIntent.getBroadcast(
            context,
            206,
            Intent(context, MediaHomeWidgetProvider::class.java).apply { action = ACTION_TOGGLE_PLAY },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val nextIntent = PendingIntent.getBroadcast(
            context,
            207,
            Intent(context, MediaHomeWidgetProvider::class.java).apply { action = ACTION_NEXT_TRACK },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val views = RemoteViews(context.packageName, R.layout.widget_media)
        val colors = applyCustomBackground(context, appWidgetManager, id, views, 260f, 120f, optionsOverride = options)
        views.setTextColor(R.id.widget_media_badge, colors.accentText)
        views.setTextColor(R.id.widget_media_title, colors.primaryText)
        views.setTextColor(R.id.widget_media_artist, colors.secondaryText)
        views.setTextViewText(R.id.widget_media_badge, (ext?.sourceLabel ?: "SOUNDSCAPE").uppercase())
        views.setTextViewText(R.id.widget_media_title, ext?.title ?: track.title)
        views.setTextViewText(R.id.widget_media_artist, ext?.artist ?: "${track.artist} · ${track.bpmLabel}")
        views.setImageViewResource(
            R.id.widget_media_play_btn,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        views.setInt(R.id.widget_media_next_btn, "setColorFilter", colors.primaryText)
        views.setOnClickPendingIntent(R.id.widget_media_root, openAppPendingIntent(context, 106))
        views.setOnClickPendingIntent(R.id.widget_media_play_btn, playIntent)
        views.setOnClickPendingIntent(R.id.widget_media_next_btn, nextIntent)
        appWidgetManager.updateAppWidget(id, views)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetSyncStore.clearWidgetOverride(context, it) }
    }
}
