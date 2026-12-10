package com.focustimer.app.ui.main

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focustimer.app.R
import kotlin.math.ceil

private val ObsidianBg = Color(0xFF060A0F)
private val GlassSurface = Color(0xFF121821)
private val GlassBorder = Color(0xFF28323F)
private val CyanGlowStart = Color(0xFF8BE2FF)
private val CyanGlowEnd = Color(0xFF39A2EF)
private val AmberSand = Color(0xFFF5BC57)
private val MutedText = Color(0xFF94A3B8)

fun formatCountdown(millis: Long): String {
    if (millis <= 0L) return "00:00"
    val totalSeconds = ceil(millis / 1000.0).toLong()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Composable
fun FocusTimerScreen(
    uiState: FocusTimerUiState,
    onSelectPreset: (Long) -> Unit,
    onSelectCustom: () -> Unit,
    onCustomMinutesChange: (String) -> Unit,
    onCustomSecondsChange: (String) -> Unit,
    onStartFocus: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleOrientation: () -> Unit,
    onStopAndExit: () -> Unit,
    onRequestDndPermission: () -> Unit,
    onDismissDndBanner: () -> Unit,
    onDismissDndRequiredDialog: () -> Unit,
    onStartAnywayWithoutDnd: () -> Unit,
    onDismissCancelConfirm: () -> Unit,
    onConfirmCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!uiState.isSessionActive) {
        SetupFocusScreen(
            uiState = uiState,
            onSelectPreset = onSelectPreset,
            onSelectCustom = onSelectCustom,
            onCustomMinutesChange = onCustomMinutesChange,
            onCustomSecondsChange = onCustomSecondsChange,
            onStartFocus = onStartFocus,
            onRequestDndPermission = onRequestDndPermission,
            onDismissDndBanner = onDismissDndBanner,
            modifier = modifier,
        )

        if (uiState.showDndRequiredDialog) {
            AlertDialog(
                onDismissRequest = onDismissDndRequiredDialog,
                containerColor = GlassSurface,
                titleContentColor = Color.White,
                textContentColor = MutedText,
                title = { Text("Enable Focus Mode Access") },
                text = {
                    Text("Allow Do Not Disturb access so Just Focus can block all notifications and distractions while your timer runs.")
                },
                confirmButton = {
                    TextButton(onClick = onRequestDndPermission) {
                        Text("Open Settings", color = CyanGlowStart, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onStartAnywayWithoutDnd) {
                        Text("Start Anyway", color = MutedText)
                    }
                },
            )
        }
    } else {
        ActiveFocusScreen(
            uiState = uiState,
            onTogglePauseResume = onTogglePauseResume,
            onRestart = onRestart,
            onToggleOrientation = onToggleOrientation,
            onStopAndExit = onStopAndExit,
            modifier = modifier,
        )

        if (uiState.showCancelConfirmDialog) {
            AlertDialog(
                onDismissRequest = onDismissCancelConfirm,
                containerColor = GlassSurface,
                titleContentColor = Color.White,
                textContentColor = MutedText,
                title = { Text("Cancel Focus Timer?") },
                text = {
                    Text("Going back will reset and cancel the running countdown, and restore normal notifications.")
                },
                confirmButton = {
                    TextButton(
                        onClick = onConfirmCancel,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF4D4F)),
                    ) {
                        Text("Cancel & Reset", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissCancelConfirm) {
                        Text("Keep Focusing", color = CyanGlowStart)
                    }
                },
            )
        }
    }
}

@Composable
private fun AtmosphericDarkBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2238A5F0), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.18f),
                    radius = size.width * 0.85f,
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.18f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1838A5F0), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.92f),
                    radius = size.width * 0.7f,
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.5f, size.height * 0.92f),
            )
        }
        content()
    }
}

@Composable
private fun SetupFocusScreen(
    uiState: FocusTimerUiState,
    onSelectPreset: (Long) -> Unit,
    onSelectCustom: () -> Unit,
    onCustomMinutesChange: (String) -> Unit,
    onCustomSecondsChange: (String) -> Unit,
    onStartFocus: () -> Unit,
    onRequestDndPermission: () -> Unit,
    onDismissDndBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AtmosphericDarkBackground(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                Spacer(modifier = Modifier.height(22.dp))

                // Header with attached Logo + Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "Just Focus Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Just Focus",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Silence notifications, set distractions aside, and lock in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(22.dp))

                AnimatedVisibility(visible = !uiState.hasDndPermission && uiState.showDndPermissionBanner) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = GlassSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GlassBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Silence notifications",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Allow Do Not Disturb access",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText,
                                )
                            }
                            TextButton(onClick = onRequestDndPermission) {
                                Text("Allow", color = CyanGlowStart, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = onDismissDndBanner) {
                                Text("Later", color = MutedText)
                            }
                        }
                    }
                }

                Text(
                    text = "Choose Duration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))

                // 9 Preset Cards in 3 Rows x 3 Columns equally distributed
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DEFAULT_PRESETS.chunked(3).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowPresets.forEach { preset ->
                                val selected =
                                    !uiState.isCustomSelected && uiState.selectedPresetSeconds == preset.totalSeconds
                                PresetDurationChip(
                                    value = preset.value,
                                    unit = preset.unit,
                                    selected = selected,
                                    onClick = { onSelectPreset(preset.totalSeconds) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Duration Card with Min & Sec inputs (matching Design 1)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectCustom() },
                    shape = RoundedCornerShape(18.dp),
                    color = GlassSurface.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = if (uiState.isCustomSelected) 1.5.dp else 1.dp,
                        color = if (uiState.isCustomSelected) CyanGlowStart else GlassBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SmallHourglassIcon(
                            tint = if (uiState.isCustomSelected) CyanGlowStart else MutedText,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Duration",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text(
                                text = "Enter duration (min & sec)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CompactTimeInputBox(
                            value = uiState.customMinutesInput,
                            onValueChange = onCustomMinutesChange,
                            placeholder = "Min",
                            unit = "min",
                            focused = uiState.isCustomSelected,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        CompactTimeInputBox(
                            value = uiState.customSecondsInput,
                            onValueChange = onCustomSecondsChange,
                            placeholder = "Sec",
                            unit = "sec",
                            focused = uiState.isCustomSelected,
                        )
                    }
                }
            }

            // Bottom Start Dock (matching Design 1)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, top = 8.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 26.dp)
                        .height(82.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = GlassSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                    Text(
                        text = if (uiState.canStart) "Start" else "Enter time",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uiState.canStart) Color.White else MutedText,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
            }

            // Glowing Cyan Play Button overlapping top of dock
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .shadow(
                        elevation = if (uiState.canStart) 18.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = CyanGlowStart,
                        spotColor = CyanGlowStart,
                    )
                    .clip(CircleShape)
                    .background(
                        brush = if (uiState.canStart) {
                            Brush.verticalGradient(listOf(CyanGlowStart, CyanGlowEnd))
                        } else {
                            SolidColor(Color(0xFF26303D))
                        },
                    )
                    .border(1.5.dp, Color(0x88FFFFFF), CircleShape)
                    .clickable(enabled = uiState.canStart, onClick = onStartFocus),
                contentAlignment = Alignment.Center,
            ) {
                PlayTriangleIcon(
                    tint = if (uiState.canStart) Color(0xFF06131D) else MutedText,
                    modifier = Modifier
                        .size(22.dp)
                        .offset(x = 2.dp),
                )
            }
        }
            }
        }
    }
}

@Composable
private fun CompactTimeInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    unit: String,
    focused: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0B1016),
        border = BorderStroke(
            width = 1.dp,
            color = if (focused && value.isNotEmpty()) CyanGlowStart.copy(alpha = 0.7f) else GlassBorder,
        ),
        modifier = Modifier
            .width(66.dp)
            .height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(fontSize = 13.sp, color = MutedText),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    ),
                    cursorBrush = SolidColor(CyanGlowStart),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = unit,
                style = TextStyle(fontSize = 11.sp, color = MutedText),
            )
        }
    }
}

@Composable
private fun PresetDurationChip(
    value: Int,
    unit: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(64.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = CyanGlowStart,
                        spotColor = CyanGlowStart,
                    )
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = if (selected) {
                    Brush.verticalGradient(listOf(CyanGlowStart, CyanGlowEnd))
                } else {
                    SolidColor(GlassSurface)
                },
            )
            .border(
                width = 1.dp,
                color = if (selected) Color(0xAAFFFFFF) else GlassBorder,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color(0xFF06131D) else Color.White,
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color(0xFF06131D).copy(alpha = 0.8f) else MutedText,
            )
        }
    }
}

@Composable
private fun ActiveFocusScreen(
    uiState: FocusTimerUiState,
    onTogglePauseResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleOrientation: () -> Unit,
    onStopAndExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showControls by remember { mutableStateOf(true) }
    var touchCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(showControls, touchCounter, uiState.isFinished) {
        if (uiState.isFinished) {
            showControls = true
        } else if (showControls) {
            kotlinx.coroutines.delay(3000L)
            showControls = false
        }
    }

    val blinkAlpha = if (uiState.isFinished) {
        val blinkTransition = rememberInfiniteTransition(label = "finish_blink")
        val animAlpha by blinkTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "blink_alpha",
        )
        animAlpha
    } else {
        1f
    }

    val hudVisible = showControls || uiState.isFinished

    AtmosphericDarkBackground(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(pass = PointerEventPass.Initial)
                showControls = true
                touchCounter++
            }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            if (isLandscape) {
                // LANDSCAPE VIEW: 80-90% Airport Split-Flap Countdown + 3s Auto-hide HUD
                Box(modifier = Modifier.fillMaxSize()) {
                    AirportSplitFlapTimer(
                        formattedTime = formatCountdown(uiState.remainingMillis),
                        isRunning = uiState.isRunning,
                        isFinished = uiState.isFinished,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 20.dp)
                            .alpha(blinkAlpha),
                    )

                    AnimatedVisibility(
                        visible = hudVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        FocusStatusPill(
                            uiState = uiState,
                            modifier = Modifier.alpha(blinkAlpha),
                        )
                    }

                    // Floating bottom-right glass control pill
                    AnimatedVisibility(
                        visible = hudVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(32.dp),
                            color = GlassSurface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, GlassBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PrimaryActionCircle(
                                    isRunning = uiState.isRunning,
                                    isFinished = uiState.isFinished,
                                    onClick = if (uiState.isFinished) onRestart else onTogglePauseResume,
                                )
                                SecondaryIconCircle(
                                    onClick = onToggleOrientation,
                                ) {
                                    RotateDeviceIcon(
                                        tint = Color(0xFFD0DCE8),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                SecondaryIconCircle(
                                    onClick = onStopAndExit,
                                ) {
                                    StopSquareIcon(
                                        tint = Color(0xFFFF4D4F),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // PORTRAIT VIEW: 80-90% Hourglass + 3s Auto-hide HUD
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedHourglass(
                            progress = uiState.progress,
                            isRunning = uiState.isRunning && !uiState.isFinished,
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .aspectRatio(0.62f, matchHeightConstraintsFirst = true)
                                .alpha(blinkAlpha),
                        )
                    }

                    AnimatedVisibility(
                        visible = hudVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter),
                    ) {
                        FocusStatusPill(
                            uiState = uiState,
                            modifier = Modifier.alpha(blinkAlpha),
                        )
                    }

                    AnimatedVisibility(
                        visible = hudVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                        ) {
                            Text(
                                text = if (uiState.isFinished) {
                                    "Session Complete • Tap Repeat or End"
                                } else {
                                    "${uiState.sessionLabel} • ${formatCountdown(uiState.remainingMillis)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (uiState.isFinished) CyanGlowStart else MutedText,
                                modifier = Modifier.alpha(blinkAlpha),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { 1f - uiState.progress },
                                modifier = Modifier
                                    .fillMaxWidth(0.80f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .alpha(blinkAlpha),
                                color = CyanGlowStart,
                                trackColor = Color(0xFF1D2630),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PrimaryActionPill(
                                    isRunning = uiState.isRunning,
                                    isFinished = uiState.isFinished,
                                    onClick = if (uiState.isFinished) onRestart else onTogglePauseResume,
                                )
                                SecondaryIconPill(onClick = onToggleOrientation) {
                                    RotateDeviceIcon(
                                        tint = Color(0xFFD0DCE8),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                SecondaryIconPill(onClick = onStopAndExit) {
                                    StopSquareIcon(
                                        tint = Color(0xFFFF4D4F),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusStatusPill(
    uiState: FocusTimerUiState,
    modifier: Modifier = Modifier,
) {
    val statusText = when {
        uiState.isFinished -> "Focus Session Complete"
        !uiState.isRunning -> "Paused"
        uiState.isDndActive -> "Focus Mode • Notifications Silenced"
        else -> "Focus Mode • Notifications Silenced"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = GlassSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (uiState.isFinished) AmberSand else CyanGlowStart),
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFD6E2EE),
            )
        }
    }
}

@Composable
private fun PrimaryActionCircle(
    isRunning: Boolean,
    isFinished: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .shadow(10.dp, CircleShape, ambientColor = CyanGlowStart, spotColor = CyanGlowStart)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(CyanGlowStart, CyanGlowEnd)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isFinished) {
            RepeatArrowIcon(tint = Color.White, modifier = Modifier.size(20.dp))
        } else if (isRunning) {
            PauseBarsIcon(tint = Color.White, modifier = Modifier.size(16.dp))
        } else {
            PlayTriangleIcon(
                tint = Color.White,
                modifier = Modifier
                    .size(16.dp)
                    .offset(x = 1.dp),
            )
        }
    }
}

@Composable
private fun SecondaryIconCircle(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xFF1A222D))
            .border(1.dp, GlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PrimaryActionPill(
    isRunning: Boolean,
    isFinished: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(88.dp)
            .height(48.dp)
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = CyanGlowStart, spotColor = CyanGlowStart)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(CyanGlowStart, CyanGlowEnd)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isFinished) {
            RepeatArrowIcon(tint = Color.White, modifier = Modifier.size(22.dp))
        } else if (isRunning) {
            PauseBarsIcon(tint = Color.White, modifier = Modifier.size(18.dp))
        } else {
            PlayTriangleIcon(
                tint = Color.White,
                modifier = Modifier
                    .size(18.dp)
                    .offset(x = 1.dp),
            )
        }
    }
}

@Composable
private fun SecondaryIconPill(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(88.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(GlassSurface.copy(alpha = 0.9f))
            .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PlayTriangleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.1f)
            lineTo(size.width * 0.92f, size.height * 0.5f)
            lineTo(size.width * 0.15f, size.height * 0.9f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
private fun PauseBarsIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barWidth = size.width * 0.28f
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.14f, size.height * 0.1f),
            size = Size(barWidth, size.height * 0.8f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.58f, size.height * 0.1f),
            size = Size(barWidth, size.height * 0.8f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }
}

@Composable
private fun StopSquareIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRoundRect(
            color = tint,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(6f, 6f),
        )
    }
}

@Composable
private fun RepeatArrowIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.14f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val pad = strokeWidth
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2f, size.height - pad * 2f),
            style = stroke,
        )
        // Arrowhead at top-right of the arc
        val tipX = size.width * 0.80f
        val tipY = size.height * 0.22f
        val arrowSize = size.minDimension * 0.24f
        val arrowPath = Path().apply {
            moveTo(tipX, tipY)
            lineTo(tipX - arrowSize, tipY - arrowSize * 0.35f)
            lineTo(tipX - arrowSize * 0.2f, tipY + arrowSize * 0.75f)
            close()
        }
        drawPath(path = arrowPath, color = tint)
    }
}

@Composable
private fun RotateDeviceIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.1f, cap = StrokeCap.Round)
        // Portrait phone outline
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.15f, size.height * 0.22f),
            size = Size(size.width * 0.42f, size.height * 0.65f),
            cornerRadius = CornerRadius(5f, 5f),
            style = stroke,
        )
        // Landscape overlap outline
        drawRoundRect(
            color = tint.copy(alpha = 0.7f),
            topLeft = Offset(size.width * 0.35f, size.height * 0.46f),
            size = Size(size.width * 0.52f, size.height * 0.41f),
            cornerRadius = CornerRadius(5f, 5f),
            style = stroke,
        )
        // Curved rotation arrow
        drawArc(
            color = tint,
            startAngle = -80f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(size.width * 0.50f, size.height * 0.10f),
            size = Size(size.width * 0.38f, size.height * 0.38f),
            style = stroke,
        )
    }
}

@Composable
private fun SmallHourglassIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.09f, cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        drawLine(tint, Offset(w * 0.2f, h * 0.12f), Offset(w * 0.8f, h * 0.12f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.2f, h * 0.88f), Offset(w * 0.8f, h * 0.88f), stroke.width, StrokeCap.Round)
        val path = Path().apply {
            moveTo(w * 0.26f, h * 0.12f)
            lineTo(w * 0.74f, h * 0.12f)
            lineTo(w * 0.5f, h * 0.5f)
            lineTo(w * 0.74f, h * 0.88f)
            lineTo(w * 0.26f, h * 0.88f)
            lineTo(w * 0.5f, h * 0.5f)
            close()
        }
        drawPath(path, tint, style = stroke)
    }
}
