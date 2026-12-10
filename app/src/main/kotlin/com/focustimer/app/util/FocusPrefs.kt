package com.focustimer.app.util

import android.content.Context

object FocusPrefs {
    private const val PREFS_NAME = "stay_focus_prefs"
    private const val KEY_PRESET_SECONDS = "last_preset_seconds"
    private const val KEY_WIDGET_RUNNING = "widget_is_running"
    private const val KEY_WIDGET_FINISHED = "widget_is_finished"
    private const val KEY_WIDGET_END_ELAPSED_MS = "widget_end_elapsed_ms"
    private const val KEY_WIDGET_PREV_DND = "widget_prev_dnd_filter"
    private const val DEFAULT_PRESET_SECONDS = 15 * 60L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPresetSeconds(context: Context): Long =
        prefs(context).getLong(KEY_PRESET_SECONDS, DEFAULT_PRESET_SECONDS).coerceAtLeast(1L)

    fun setPresetSeconds(context: Context, seconds: Long) {
        if (seconds <= 0L) return
        prefs(context).edit().putLong(KEY_PRESET_SECONDS, seconds).apply()
    }

    fun isWidgetRunning(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WIDGET_RUNNING, false)

    fun isWidgetFinished(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WIDGET_FINISHED, false)

    fun getWidgetEndElapsedMs(context: Context): Long =
        prefs(context).getLong(KEY_WIDGET_END_ELAPSED_MS, 0L)

    fun getWidgetPreviousDndFilter(context: Context): Int? {
        val v = prefs(context).getInt(KEY_WIDGET_PREV_DND, -1)
        return if (v == -1) null else v
    }

    fun saveWidgetRunning(context: Context, endElapsedMs: Long, previousDndFilter: Int?) {
        prefs(context).edit()
            .putBoolean(KEY_WIDGET_RUNNING, true)
            .putBoolean(KEY_WIDGET_FINISHED, false)
            .putLong(KEY_WIDGET_END_ELAPSED_MS, endElapsedMs)
            .putInt(KEY_WIDGET_PREV_DND, previousDndFilter ?: -1)
            .apply()
    }

    fun markWidgetFinished(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_WIDGET_RUNNING, false)
            .putBoolean(KEY_WIDGET_FINISHED, true)
            .putInt(KEY_WIDGET_PREV_DND, -1)
            .apply()
    }

    fun clearWidgetState(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_WIDGET_RUNNING, false)
            .putBoolean(KEY_WIDGET_FINISHED, false)
            .putLong(KEY_WIDGET_END_ELAPSED_MS, 0L)
            .putInt(KEY_WIDGET_PREV_DND, -1)
            .apply()
    }

    fun formatPresetLabel(totalSeconds: Long): String {
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return when {
            mins > 0 && secs == 0L -> "$mins min"
            mins > 0 -> "${mins}m ${secs}s"
            else -> "$secs sec"
        }
    }
}
