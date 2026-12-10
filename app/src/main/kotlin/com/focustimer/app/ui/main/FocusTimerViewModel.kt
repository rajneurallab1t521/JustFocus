package com.focustimer.app.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PresetDuration(
    val value: Int,
    val unit: String,
    val totalSeconds: Long,
)

val DEFAULT_PRESETS = listOf(
    PresetDuration(30, "sec", 30L),
    PresetDuration(2, "min", 2 * 60L),
    PresetDuration(5, "min", 5 * 60L),
    PresetDuration(10, "min", 10 * 60L),
    PresetDuration(15, "min", 15 * 60L),
    PresetDuration(30, "min", 30 * 60L),
    PresetDuration(45, "min", 45 * 60L),
    PresetDuration(60, "min", 60 * 60L),
    PresetDuration(90, "min", 90 * 60L),
)

data class FocusTimerUiState(
    val selectedPresetSeconds: Long? = 15 * 60L,
    val isCustomSelected: Boolean = false,
    val customMinutesInput: String = "",
    val customSecondsInput: String = "",
    val isSessionActive: Boolean = false,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false,
    val totalMillis: Long = 15 * 60_000L,
    val remainingMillis: Long = 15 * 60_000L,
    val isLandscapeMode: Boolean = true,
    val hasDndPermission: Boolean = false,
    val isDndActive: Boolean = false,
    val showDndPermissionBanner: Boolean = true,
    val showCancelConfirmDialog: Boolean = false,
    val showDndRequiredDialog: Boolean = false,
) {
    val effectiveTotalSeconds: Long
        get() = if (isCustomSelected) {
            val mins = customMinutesInput.toIntOrNull()?.coerceIn(0, 999) ?: 0
            val secs = customSecondsInput.toIntOrNull()?.coerceIn(0, 59) ?: 0
            (mins * 60L) + secs
        } else {
            selectedPresetSeconds ?: (15 * 60L)
        }

    val effectiveMinutes: Int
        get() = (effectiveTotalSeconds / 60L).toInt()

    val canStart: Boolean
        get() = effectiveTotalSeconds > 0L

    val progress: Float
        get() = if (totalMillis > 0L) {
            (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val sessionLabel: String
        get() {
            val totalSec = totalMillis / 1000L
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            return when {
                mins > 0 && secs == 0L -> "$mins min session"
                mins > 0 -> "${mins}m ${secs}s session"
                else -> "${secs}s session"
            }
        }
}

class FocusTimerViewModel(
    private val tickIntervalMs: Long = 100L,
    private val currentTimeMs: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(FocusTimerUiState())
    val uiState: StateFlow<FocusTimerUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var endTimeMs: Long = 0L
    var previousDndFilter: Int? = null

    fun selectPreset(totalSeconds: Long) {
        _uiState.update {
            it.copy(
                selectedPresetSeconds = totalSeconds,
                isCustomSelected = false,
            )
        }
    }

    fun selectCustom() {
        _uiState.update {
            it.copy(
                isCustomSelected = true,
                selectedPresetSeconds = null,
            )
        }
    }

    fun updateCustomMinutes(rawInput: String) {
        val filtered = rawInput.filter { it.isDigit() }.take(3)
        _uiState.update {
            it.copy(
                isCustomSelected = true,
                selectedPresetSeconds = null,
                customMinutesInput = filtered,
            )
        }
    }

    fun updateCustomSeconds(rawInput: String) {
        val filtered = rawInput.filter { it.isDigit() }.take(2)
        val clamped = filtered.toIntOrNull()?.let { if (it > 59) "59" else filtered } ?: filtered
        _uiState.update {
            it.copy(
                isCustomSelected = true,
                selectedPresetSeconds = null,
                customSecondsInput = clamped,
            )
        }
    }

    fun updateDndPermission(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasDndPermission = granted,
                showDndPermissionBanner = if (granted) false else it.showDndPermissionBanner,
            )
        }
    }

    fun dismissDndBanner() {
        _uiState.update { it.copy(showDndPermissionBanner = false) }
    }

    fun setDndActive(active: Boolean) {
        _uiState.update { it.copy(isDndActive = active) }
    }

    fun onStartClicked() {
        if (!_uiState.value.canStart) return
        if (!_uiState.value.hasDndPermission) {
            _uiState.update { it.copy(showDndRequiredDialog = true) }
        } else {
            startFocusSession()
        }
    }

    fun dismissDndRequiredDialog() {
        _uiState.update { it.copy(showDndRequiredDialog = false) }
    }

    fun startAnywayWithoutDnd() {
        _uiState.update { it.copy(showDndRequiredDialog = false) }
        startFocusSession()
    }

    fun requestCancelSession() {
        val state = _uiState.value
        if (state.isSessionActive && !state.isFinished) {
            _uiState.update { it.copy(showCancelConfirmDialog = true) }
        } else {
            stopAndExitSession()
        }
    }

    fun dismissCancelConfirmDialog() {
        _uiState.update { it.copy(showCancelConfirmDialog = false) }
    }

    fun confirmCancelSession() {
        _uiState.update { it.copy(showCancelConfirmDialog = false) }
        stopAndExitSession()
    }

    fun startFocusSession() {
        val totalSeconds = _uiState.value.effectiveTotalSeconds
        if (totalSeconds <= 0L) return

        val totalMs = totalSeconds * 1000L
        timerJob?.cancel()
        endTimeMs = currentTimeMs() + totalMs

        _uiState.update {
            it.copy(
                isSessionActive = true,
                isRunning = true,
                isFinished = false,
                totalMillis = totalMs,
                remainingMillis = totalMs,
                isLandscapeMode = true,
            )
        }
        startTicker()
    }

    fun togglePauseResume() {
        val state = _uiState.value
        if (!state.isSessionActive || state.isFinished) return

        if (state.isRunning) {
            timerJob?.cancel()
            val remaining = (endTimeMs - currentTimeMs()).coerceAtLeast(0L)
            _uiState.update {
                it.copy(
                    isRunning = false,
                    remainingMillis = remaining,
                )
            }
        } else {
            endTimeMs = currentTimeMs() + state.remainingMillis
            _uiState.update { it.copy(isRunning = true) }
            startTicker()
        }
    }

    fun restartSession() {
        val state = _uiState.value
        if (!state.isSessionActive) return
        timerJob?.cancel()
        endTimeMs = currentTimeMs() + state.totalMillis
        _uiState.update {
            it.copy(
                isRunning = true,
                isFinished = false,
                remainingMillis = state.totalMillis,
            )
        }
        startTicker()
    }

    fun toggleOrientation() {
        _uiState.update { it.copy(isLandscapeMode = !it.isLandscapeMode) }
    }

    fun stopAndExitSession() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                isSessionActive = false,
                isRunning = false,
                isFinished = false,
                isDndActive = false,
                showCancelConfirmDialog = false,
            )
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val remaining = (endTimeMs - currentTimeMs()).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    _uiState.update {
                        it.copy(
                            remainingMillis = 0L,
                            isRunning = false,
                            isFinished = true,
                        )
                    }
                    break
                } else {
                    _uiState.update { it.copy(remainingMillis = remaining) }
                }
                delay(tickIntervalMs)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
