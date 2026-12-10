package com.focustimer.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.focustimer.app.MainActivity
import com.focustimer.app.R
import com.focustimer.app.util.DistractionFreeManager
import com.focustimer.app.util.FocusAlarmPlayer
import com.focustimer.app.util.FocusPrefs
import kotlin.math.ceil

class FocusTimerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_START -> FocusWidgetService.startAction(context, FocusWidgetService.ACTION_START)
            ACTION_WIDGET_REPEAT -> FocusWidgetService.startAction(context, FocusWidgetService.ACTION_REPEAT)
            ACTION_WIDGET_STOP -> {
                FocusAlarmPlayer.stop()
                DistractionFreeManager.restoreDoNotDisturb(
                    context,
                    FocusPrefs.getWidgetPreviousDndFilter(context),
                )
                FocusPrefs.clearWidgetState(context)
                FocusWidgetService.startAction(context, FocusWidgetService.ACTION_STOP)
                updateAllWidgets(context)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        FocusAlarmPlayer.stop()
        DistractionFreeManager.restoreDoNotDisturb(
            context,
            FocusPrefs.getWidgetPreviousDndFilter(context),
        )
        FocusPrefs.clearWidgetState(context)
        context.stopService(Intent(context, FocusWidgetService::class.java))
    }

    companion object {
        const val ACTION_WIDGET_START = "com.focustimer.app.widget.ACTION_START"
        const val ACTION_WIDGET_REPEAT = "com.focustimer.app.widget.ACTION_REPEAT"
        const val ACTION_WIDGET_STOP = "com.focustimer.app.widget.ACTION_STOP"
        private const val REQ_OPEN_APP = 100
        private const val REQ_START = 101
        private const val REQ_REPEAT = 102
        private const val REQ_STOP = 103

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, FocusTimerWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(componentName)
            for (id in ids) {
                updateAppWidget(context, appWidgetManager, id)
            }
        }

        private fun openAppPendingIntent(context: Context): PendingIntent {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun broadcastAction(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, FocusTimerWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun bindDigits(views: RemoteViews, totalSeconds: Long, textColor: Int) {
            val clamped = totalSeconds.coerceAtLeast(0L)
            val mins = (clamped / 60L).coerceAtMost(99L)
            val secs = clamped % 60L
            val m1 = (mins / 10L).toString()
            val m2 = (mins % 10L).toString()
            val s1 = (secs / 10L).toString()
            val s2 = (secs % 10L).toString()

            views.setTextViewText(R.id.widget_flap_m1, m1)
            views.setTextViewText(R.id.widget_flap_m2, m2)
            views.setTextViewText(R.id.widget_flap_s1, s1)
            views.setTextViewText(R.id.widget_flap_s2, s2)
            views.setTextColor(R.id.widget_flap_m1, textColor)
            views.setTextColor(R.id.widget_flap_m2, textColor)
            views.setTextColor(R.id.widget_flap_s1, textColor)
            views.setTextColor(R.id.widget_flap_s2, textColor)
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_focus_timer)
            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
            views.setOnClickPendingIntent(
                R.id.widget_btn_start,
                broadcastAction(context, ACTION_WIDGET_START, REQ_START),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_repeat,
                broadcastAction(context, ACTION_WIDGET_REPEAT, REQ_REPEAT),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_stop,
                broadcastAction(context, ACTION_WIDGET_STOP, REQ_STOP),
            )

            val isRunning = FocusPrefs.isWidgetRunning(context)
            val isFinished = FocusPrefs.isWidgetFinished(context)
            val endElapsedMs = FocusPrefs.getWidgetEndElapsedMs(context)
            val nowElapsed = SystemClock.elapsedRealtime()
            val whiteColor = Color.parseColor("#F8FAFC")
            val amberColor = Color.parseColor("#F5BC57")
            val cyanColor = Color.parseColor("#7DD8FF")

            if (isRunning && endElapsedMs > nowElapsed) {
                val remainingSec = ceil((endElapsedMs - nowElapsed) / 1000.0).toLong()
                bindDigits(views, remainingSec, whiteColor)
                views.setTextColor(R.id.widget_colon, cyanColor)
                views.setViewVisibility(R.id.widget_btn_start, View.GONE)
                views.setViewVisibility(R.id.widget_btn_repeat, View.GONE)
                views.setViewVisibility(R.id.widget_btn_stop, View.VISIBLE)
            } else if (isFinished || (isRunning && endElapsedMs <= nowElapsed)) {
                bindDigits(views, 0L, amberColor)
                views.setTextColor(R.id.widget_colon, amberColor)
                views.setViewVisibility(R.id.widget_btn_start, View.GONE)
                views.setViewVisibility(R.id.widget_btn_repeat, View.VISIBLE)
                views.setViewVisibility(R.id.widget_btn_stop, View.VISIBLE)
            } else {
                val presetSeconds = FocusPrefs.getPresetSeconds(context)
                bindDigits(views, presetSeconds, whiteColor)
                views.setTextColor(R.id.widget_colon, cyanColor)
                views.setViewVisibility(R.id.widget_btn_start, View.VISIBLE)
                views.setViewVisibility(R.id.widget_btn_repeat, View.GONE)
                views.setViewVisibility(R.id.widget_btn_stop, View.GONE)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
