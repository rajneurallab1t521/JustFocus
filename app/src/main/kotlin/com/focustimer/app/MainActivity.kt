package com.focustimer.app

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focustimer.app.ui.main.FocusTimerScreen
import com.focustimer.app.ui.main.FocusTimerViewModel
import com.focustimer.app.ui.theme.FocusTimerTheme
import com.focustimer.app.util.DistractionFreeManager
import com.focustimer.app.util.FocusAlarmPlayer
import com.focustimer.app.util.FocusPrefs
import com.focustimer.app.widget.FocusTimerWidgetProvider

class MainActivity : ComponentActivity() {

    private val viewModel: FocusTimerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            FocusTimerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.updateDndPermission(
                                DistractionFreeManager.hasDndPermission(this@MainActivity),
                            )
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                LaunchedEffect(uiState.isSessionActive, uiState.isFinished, uiState.isLandscapeMode) {
                    if (uiState.isSessionActive) {
                        DistractionFreeManager.setImmersiveMode(this@MainActivity, true)
                        if (!uiState.isFinished) {
                            if (!uiState.isDndActive && viewModel.previousDndFilter == null) {
                                val previousFilter =
                                    DistractionFreeManager.enableDoNotDisturb(this@MainActivity)
                                if (previousFilter != null) {
                                    viewModel.previousDndFilter = previousFilter
                                    viewModel.setDndActive(true)
                                }
                            }
                        } else {
                            // Countdown completed: restore normal notification mode
                            DistractionFreeManager.restoreDoNotDisturb(
                                this@MainActivity,
                                viewModel.previousDndFilter,
                            )
                            viewModel.previousDndFilter = null
                            viewModel.setDndActive(false)
                        }
                        requestedOrientation = if (uiState.isLandscapeMode) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    } else {
                        DistractionFreeManager.setImmersiveMode(this@MainActivity, false)
                        DistractionFreeManager.restoreDoNotDisturb(
                            this@MainActivity,
                            viewModel.previousDndFilter,
                        )
                        viewModel.previousDndFilter = null
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }

                LaunchedEffect(uiState.effectiveTotalSeconds) {
                    if (uiState.effectiveTotalSeconds > 0L) {
                        FocusPrefs.setPresetSeconds(
                            this@MainActivity,
                            uiState.effectiveTotalSeconds,
                        )
                        FocusTimerWidgetProvider.updateAllWidgets(this@MainActivity)
                    }
                }

                LaunchedEffect(uiState.isSessionActive, uiState.isFinished) {
                    if (uiState.isSessionActive && uiState.isFinished) {
                        FocusAlarmPlayer.start(this@MainActivity)
                    } else {
                        FocusAlarmPlayer.stop()
                    }
                }

                BackHandler(enabled = uiState.isSessionActive) {
                    viewModel.requestCancelSession()
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    FocusTimerScreen(
                        uiState = uiState,
                        onSelectPreset = viewModel::selectPreset,
                        onSelectCustom = viewModel::selectCustom,
                        onCustomMinutesChange = viewModel::updateCustomMinutes,
                        onCustomSecondsChange = viewModel::updateCustomSeconds,
                        onStartFocus = viewModel::onStartClicked,
                        onTogglePauseResume = viewModel::togglePauseResume,
                        onRestart = viewModel::restartSession,
                        onToggleOrientation = viewModel::toggleOrientation,
                        onStopAndExit = viewModel::requestCancelSession,
                        onRequestDndPermission = {
                            viewModel.dismissDndRequiredDialog()
                            DistractionFreeManager.openDndSettings(this@MainActivity)
                        },
                        onDismissDndBanner = viewModel::dismissDndBanner,
                        onDismissDndRequiredDialog = viewModel::dismissDndRequiredDialog,
                        onStartAnywayWithoutDnd = viewModel::startAnywayWithoutDnd,
                        onDismissCancelConfirm = viewModel::dismissCancelConfirmDialog,
                        onConfirmCancel = viewModel::confirmCancelSession,
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            FocusAlarmPlayer.stop()
            DistractionFreeManager.restoreDoNotDisturb(this, viewModel.previousDndFilter)
        }
        super.onDestroy()
    }
}
