package com.shaawing.betterthannothing.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.shaawing.betterthannothing.BtnApplication
import com.shaawing.betterthannothing.MainActivity
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.AppContainer
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.buildTodaySummary
import com.shaawing.betterthannothing.data.currentDateFlow
import com.shaawing.betterthannothing.ui.theme.AppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZonedDateTime

/** Everything that decides how the widget looks. Equal snapshots need no redraw. */
data class WidgetSnapshot(val status: WidgetStatus, val theme: AppTheme)

@OptIn(ExperimentalCoroutinesApi::class)
fun widgetSnapshots(container: AppContainer): Flow<WidgetSnapshot> =
    combine(
        currentDateFlow().flatMapLatest { container.logRepository.observeToday(it) },
        container.settingsRepository.settings,
    ) { data, s ->
        WidgetSnapshot(
            status = buildWidgetStatus(buildTodaySummary(data, s.energyTargetKj)),
            theme = AppTheme.fromName(s.themeName) ?: AppTheme.Default,
        )
    }.distinctUntilChanged()

/** One-tap logging widget: today's status plus Food / Weight / Workout buttons. */
class QuickLogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        scheduleMidnightRefresh(context)
        refreshAsync(context, goAsync())
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        refreshAsync(context, goAsync())
    }

    override fun onEnabled(context: Context) = scheduleMidnightRefresh(context)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(refreshPendingIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            scheduleMidnightRefresh(context)
            refreshAsync(context, goAsync())
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.shaawing.betterthannothing.WIDGET_REFRESH"

        private fun refreshAsync(context: Context, pending: BroadcastReceiver.PendingResult) {
            val app = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
                try {
                    val container = (app as BtnApplication).container
                    withTimeoutOrNull(8_000) {
                        render(app, widgetSnapshots(container).first())
                    }
                } finally {
                    pending.finish()
                }
            }
        }

        private fun refreshPendingIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context, 0,
                Intent(context, QuickLogWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        /** Inexact, non-waking alarm for just after midnight: no exact-alarm permission needed. */
        private fun scheduleMidnightRefresh(context: Context) {
            context.getSystemService(AlarmManager::class.java)?.set(
                AlarmManager.RTC, nextMidnightRefreshMillis(ZonedDateTime.now()), refreshPendingIntent(context),
            )
        }

        private fun widgetIds(context: Context): IntArray =
            AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, QuickLogWidgetProvider::class.java))

        /** Redraws every placed widget (a no-op when there are none). */
        fun render(context: Context, snapshot: WidgetSnapshot) {
            val manager = AppWidgetManager.getInstance(context)
            for (id in widgetIds(context)) {
                val options = manager.getAppWidgetOptions(id)
                val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 70)
                manager.updateAppWidget(id, buildViews(context, snapshot, widthDp, heightDp))
            }
        }

        /** Keeps widgets fresh while the process is alive: started once from BtnApplication. */
        fun startRefreshing(context: Context, container: AppContainer) {
            val app = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
                widgetSnapshots(container).collect { snapshot ->
                    if (widgetIds(app).isNotEmpty()) render(app, snapshot)
                }
            }
        }

        private fun buildViews(context: Context, snapshot: WidgetSnapshot, widthDp: Int, heightDp: Int): RemoteViews {
            val c = snapshot.theme.colors
            val tall = heightDp >= 100
            val showLabels = widthDp >= 240
            val v = RemoteViews(context.packageName, R.layout.widget_quick_log)

            // Backgrounds can only be re-coloured at runtime on API 31+; older phones keep Diner.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                fun tint(id: Int, color: Int) = v.setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(color))
                tint(R.id.widget_shadow, c.shadow.toArgb())
                tint(R.id.widget_outline, c.ink.toArgb())
                tint(R.id.widget_fill, c.surface.toArgb())
                for (id in intArrayOf(R.id.btn_food_outline, R.id.btn_weight_outline, R.id.btn_workout_outline)) tint(id, c.ink.toArgb())
                tint(R.id.btn_food_fill, c.ketchupStrong.toArgb())
                tint(R.id.btn_weight_fill, c.mustard.toArgb())
                tint(R.id.btn_workout_fill, c.mint.toArgb())
            }

            v.setTextViewText(R.id.status_title, if (tall) snapshot.status.headline else snapshot.status.compact)
            v.setTextColor(R.id.status_title, c.ink.toArgb())
            v.setTextViewText(R.id.status_detail, snapshot.status.detail)
            v.setTextColor(R.id.status_detail, c.textBodyMuted.toArgb())
            v.setViewVisibility(R.id.status_detail, if (tall) View.VISIBLE else View.GONE)

            class Button(val outline: Int, val icon: Int, val label: Int, val on: Int, val kind: LogKind)
            val buttons = listOf(
                Button(R.id.btn_food_outline, R.id.btn_food_icon, R.id.btn_food_label, c.onKetchup.toArgb(), LogKind.Food),
                Button(R.id.btn_weight_outline, R.id.btn_weight_icon, R.id.btn_weight_label, c.onAccent.toArgb(), LogKind.Weight),
                Button(R.id.btn_workout_outline, R.id.btn_workout_icon, R.id.btn_workout_label, c.onAccent.toArgb(), LogKind.Workout),
            )
            for (b in buttons) {
                v.setInt(b.icon, "setColorFilter", b.on)
                v.setTextColor(b.label, b.on)
                v.setViewVisibility(b.label, if (showLabels) View.VISIBLE else View.GONE)
                v.setOnClickPendingIntent(b.outline, activityIntent(context, b.kind.ordinal + 1, QuickLogIntent.open(context, b.kind)))
            }

            // Status area: just open the app.
            val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            v.setOnClickPendingIntent(R.id.status_area, activityIntent(context, 0, open))
            return v
        }

        private fun activityIntent(context: Context, requestCode: Int, intent: Intent): PendingIntent =
            PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
