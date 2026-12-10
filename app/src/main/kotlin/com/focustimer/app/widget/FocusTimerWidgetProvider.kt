package com.focustimer.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.focustimer.app.MainActivity
import com.focustimer.app.R
import com.focustimer.app.util.DistractionFreeManager
import com.focustimer.app.util.FocusAlarmPlayer
import com.focustimer.app.util.FocusPrefs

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
            ACTION_WIDGET_START -> handleStart(context)
            ACTION_WIDGET_STOP -> handleStop(context)
            ACTION_WIDGET_FINISHED -> handleFinished(context)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelFinishAlarm(context)
        FocusAlarmPlayer.stop()
        DistractionFreeManager.restoreDoNotDisturb(
            context,
            FocusPrefs.getWidgetPreviousDndFilter(context),
        )
        FocusPrefs.clearWidgetState(context)
    }

    private fun handleStart(context: Context) {
        FocusAlarmPlayer.stop()
        val presetSeconds = FocusPrefs.getPresetSeconds(context)
        val durationMs = presetSeconds * 1000L
        val endElapsedMs = SystemClock.elapsedRealtime() + durationMs
        val triggerWallMs = System.currentTimeMillis() + durationMs
        val prevDnd = DistractionFreeManager.enableDoNotDisturb(context)
        FocusPrefs.saveWidgetRunning(context, endElapsedMs, prevDnd)
        scheduleFinishAlarm(context, endElapsedMs, triggerWallMs)
        updateAllWidgets(context)
    }

    private fun handleStop(context: Context) {
        cancelFinishAlarm(context)
        FocusAlarmPlayer.stop()
        DistractionFreeManager.restoreDoNotDisturb(
            context,
            FocusPrefs.getWidgetPreviousDndFilter(context),
        )
        FocusPrefs.clearWidgetState(context)
        updateAllWidgets(context)
    }

    private fun handleFinished(context: Context) {
        DistractionFreeManager.restoreDoNotDisturb(
            context,
            FocusPrefs.getWidgetPreviousDndFilter(context),
        )
        FocusPrefs.markWidgetFinished(context)
        FocusAlarmPlayer.start(context)
        updateAllWidgets(context)
    }

    private fun scheduleFinishAlarm(
        context: Context,
        triggerAtElapsedMs: Long,
        triggerAtWallMs: Long,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = finishPendingIntent(context)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            val openAppPending = openAppPendingIntent(context)
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtWallMs, openAppPending)
            alarmManager.setAlarmClock(alarmClockInfo, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtElapsedMs,
                pending,
            )
        }
    }

    private fun cancelFinishAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(finishPendingIntent(context))
    }

    private fun finishPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, FocusTimerWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_FINISHED
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_FINISH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_WIDGET_START = "com.focustimer.app.widget.ACTION_START"
        const val ACTION_WIDGET_STOP = "com.focustimer.app.widget.ACTION_STOP"
        const val ACTION_WIDGET_FINISHED = "com.focustimer.app.widget.ACTION_FINISHED"
        private const val REQ_OPEN_APP = 100
        private const val REQ_START = 101
        private const val REQ_STOP = 102
        private const val REQ_FINISH = 103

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

        private fun formatPresetClock(totalSeconds: Long): String {
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            return "%02d:%02d".format(mins, secs)
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_focus_timer)
            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))

            val startIntent = Intent(context, FocusTimerWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_START
            }
            val startPending = PendingIntent.getBroadcast(
                context,
                REQ_START,
                startIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_start, startPending)

            val stopIntent = Intent(context, FocusTimerWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_STOP
            }
            val stopPending = PendingIntent.getBroadcast(
                context,
                REQ_STOP,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_stop, stopPending)

            val isRunning = FocusPrefs.isWidgetRunning(context)
            val isFinished = FocusPrefs.isWidgetFinished(context)
            val endElapsedMs = FocusPrefs.getWidgetEndElapsedMs(context)
            val nowElapsed = SystemClock.elapsedRealtime()

            if (isRunning && endElapsedMs > nowElapsed) {
                views.setTextViewText(R.id.widget_status_text, "Focus Mode\nActive")
                views.setViewVisibility(R.id.widget_preset_text, View.GONE)
                views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                views.setChronometerCountDown(R.id.widget_chronometer, true)
                views.setChronometer(R.id.widget_chronometer, endElapsedMs, null, true)
                views.setViewVisibility(R.id.widget_btn_start, View.GONE)
                views.setViewVisibility(R.id.widget_btn_stop, View.VISIBLE)
            } else if (isFinished || (isRunning && endElapsedMs <= nowElapsed)) {
                views.setTextViewText(R.id.widget_status_text, "Session\nComplete")
                views.setChronometer(R.id.widget_chronometer, nowElapsed, null, false)
                views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                views.setViewVisibility(R.id.widget_preset_text, View.VISIBLE)
                views.setTextViewText(R.id.widget_preset_text, "00:00")
                views.setTextColor(R.id.widget_preset_text, Color.parseColor("#F5BC57"))
                views.setViewVisibility(R.id.widget_btn_start, View.GONE)
                views.setViewVisibility(R.id.widget_btn_stop, View.VISIBLE)
            } else {
                val presetSeconds = FocusPrefs.getPresetSeconds(context)
                views.setTextViewText(R.id.widget_status_text, "Just Focus\nReady")
                views.setChronometer(R.id.widget_chronometer, nowElapsed, null, false)
                views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                views.setViewVisibility(R.id.widget_preset_text, View.VISIBLE)
                views.setTextViewText(R.id.widget_preset_text, formatPresetClock(presetSeconds))
                views.setTextColor(R.id.widget_preset_text, Color.parseColor("#F8FAFC"))
                views.setViewVisibility(R.id.widget_btn_start, View.VISIBLE)
                views.setViewVisibility(R.id.widget_btn_stop, View.GONE)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
