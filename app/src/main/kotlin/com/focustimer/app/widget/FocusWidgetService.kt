package com.focustimer.app.widget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.focustimer.app.MainActivity
import com.focustimer.app.R
import com.focustimer.app.util.DistractionFreeManager
import com.focustimer.app.util.FocusAlarmPlayer
import com.focustimer.app.util.FocusPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that drives the widget's 1-second split-flap countdown updates
 * and triggers the completion alarm + normal notification restoration on finish.
 */
class FocusWidgetService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START, ACTION_REPEAT -> startOrRestartCountdown()
            ACTION_STOP -> stopCountdownAndService()
        }
        return START_NOT_STICKY
    }

    private fun startOrRestartCountdown() {
        ensureForeground()
        FocusAlarmPlayer.stop()

        val presetSeconds = FocusPrefs.getPresetSeconds(this)
        val endElapsedMs = SystemClock.elapsedRealtime() + presetSeconds * 1000L
        val existingPrevDnd = FocusPrefs.getWidgetPreviousDndFilter(this)
        val prevDnd = existingPrevDnd ?: DistractionFreeManager.enableDoNotDisturb(this)
        FocusPrefs.saveWidgetRunning(this, endElapsedMs, prevDnd)

        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                val remainingMs = (endElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                if (remainingMs <= 0L) {
                    onCountdownFinished()
                    break
                }
                FocusTimerWidgetProvider.updateAllWidgets(this@FocusWidgetService)
                val nextTickDelay = ((remainingMs - 1L) % 1000L).coerceIn(150L, 1000L)
                delay(nextTickDelay)
            }
        }
    }

    private fun onCountdownFinished() {
        DistractionFreeManager.restoreDoNotDisturb(
            this,
            FocusPrefs.getWidgetPreviousDndFilter(this),
        )
        FocusPrefs.markWidgetFinished(this)
        FocusAlarmPlayer.start(this)
        FocusTimerWidgetProvider.updateAllWidgets(this)
    }

    private fun stopCountdownAndService() {
        tickerJob?.cancel()
        FocusAlarmPlayer.stop()
        DistractionFreeManager.restoreDoNotDisturb(
            this,
            FocusPrefs.getWidgetPreviousDndFilter(this),
        )
        FocusPrefs.clearWidgetState(this)
        FocusTimerWidgetProvider.updateAllWidgets(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JustFocus Timer",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_play)
            .setContentTitle("JustFocus")
            .setContentText("Focus timer running")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.focustimer.app.widget.SERVICE_START"
        const val ACTION_REPEAT = "com.focustimer.app.widget.SERVICE_REPEAT"
        const val ACTION_STOP = "com.focustimer.app.widget.SERVICE_STOP"
        private const val CHANNEL_ID = "justfocus_widget_timer"
        private const val NOTIFICATION_ID = 4001

        fun startAction(context: Context, action: String) {
            val intent = Intent(context, FocusWidgetService::class.java).apply {
                this.action = action
            }
            if (action == ACTION_STOP) {
                context.startService(intent)
            } else {
                context.startForegroundService(intent)
            }
        }
    }
}
