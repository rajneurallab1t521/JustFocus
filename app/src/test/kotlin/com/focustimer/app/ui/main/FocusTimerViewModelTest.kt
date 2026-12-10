package com.focustimer.app.ui.main

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FocusTimerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun defaultPresetsContainNineRequiredDurations() {
        assertEquals(9, DEFAULT_PRESETS.size)
        assertEquals(
            listOf(30L, 120L, 300L, 600L, 900L, 1800L, 2700L, 3600L, 5400L),
            DEFAULT_PRESETS.map { it.totalSeconds },
        )
    }

    @Test
    fun selectPresetAndCustomMinutesUpdateEffectiveDuration() {
        val viewModel = FocusTimerViewModel()
        viewModel.selectPreset(30L)
        assertEquals(30L, viewModel.uiState.value.effectiveTotalSeconds)
        assertFalse(viewModel.uiState.value.isCustomSelected)

        viewModel.selectPreset(5 * 60L)
        assertEquals(5, viewModel.uiState.value.effectiveMinutes)
        assertFalse(viewModel.uiState.value.isCustomSelected)

        viewModel.updateCustomMinutes("45abc")
        assertTrue(viewModel.uiState.value.isCustomSelected)
        assertEquals("45", viewModel.uiState.value.customMinutesInput)
        assertEquals(45, viewModel.uiState.value.effectiveMinutes)
        assertTrue(viewModel.uiState.value.canStart)

        viewModel.updateCustomMinutes("0")
        assertEquals(0, viewModel.uiState.value.effectiveMinutes)
        assertFalse(viewModel.uiState.value.canStart)

        viewModel.updateCustomSeconds("45")
        assertEquals(45L, viewModel.uiState.value.effectiveTotalSeconds)
        assertTrue(viewModel.uiState.value.canStart)

        viewModel.updateCustomSeconds("90")
        assertEquals("59", viewModel.uiState.value.customSecondsInput)
    }

    @Test
    fun startSessionOpensInLandscapeAndCountsDown() = runTest(testDispatcher) {
        var now = 1_000L
        val viewModel = FocusTimerViewModel(
            tickIntervalMs = 1_000L,
            currentTimeMs = { now },
        )

        viewModel.selectPreset(2 * 60L)
        viewModel.startFocusSession()
        runCurrent()

        val started = viewModel.uiState.value
        assertTrue(started.isSessionActive)
        assertTrue(started.isRunning)
        assertTrue(started.isLandscapeMode)
        assertEquals(120_000L, started.totalMillis)
        assertEquals(120_000L, started.remainingMillis)

        now += 30_000L
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(90_000L, viewModel.uiState.value.remainingMillis)

        viewModel.toggleOrientation()
        assertFalse(viewModel.uiState.value.isLandscapeMode)

        viewModel.togglePauseResume()
        assertFalse(viewModel.uiState.value.isRunning)

        now += 60_000L
        advanceTimeBy(1_000L)
        runCurrent()
        // Remaining should stay frozen while paused
        assertEquals(90_000L, viewModel.uiState.value.remainingMillis)

        viewModel.stopAndExitSession()
        assertFalse(viewModel.uiState.value.isSessionActive)
        assertFalse(viewModel.uiState.value.isRunning)
    }

    @Test
    fun formatCountdownFormatsMinutesAndHours() {
        assertEquals("00:00", formatCountdown(0L))
        assertEquals("02:00", formatCountdown(120_000L))
        assertEquals("01:59", formatCountdown(118_500L))
        assertEquals("01:05:00", formatCountdown(3_900_000L))
    }

    @Test
    fun startPromptsForDndWhenNotGrantedAndCancelAlertsWhileRunning() {
        val viewModel = FocusTimerViewModel()
        viewModel.updateDndPermission(false)
        viewModel.onStartClicked()
        assertTrue(viewModel.uiState.value.showDndRequiredDialog)
        assertFalse(viewModel.uiState.value.isSessionActive)

        viewModel.startAnywayWithoutDnd()
        assertFalse(viewModel.uiState.value.showDndRequiredDialog)
        assertTrue(viewModel.uiState.value.isSessionActive)

        viewModel.requestCancelSession()
        assertTrue(viewModel.uiState.value.showCancelConfirmDialog)
        assertTrue(viewModel.uiState.value.isSessionActive)

        viewModel.dismissCancelConfirmDialog()
        assertFalse(viewModel.uiState.value.showCancelConfirmDialog)
        assertTrue(viewModel.uiState.value.isSessionActive)

        viewModel.requestCancelSession()
        viewModel.confirmCancelSession()
        assertFalse(viewModel.uiState.value.showCancelConfirmDialog)
        assertFalse(viewModel.uiState.value.isSessionActive)
    }
}
