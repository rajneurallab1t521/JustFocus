package com.focustimer.app.ui.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TopHalfShape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Rectangle(Rect(0f, 0f, size.width, size.height * 0.5f))
}

private val BottomHalfShape = object : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Rectangle(Rect(0f, size.height * 0.5f, size.width, size.height))
}

/**
 * Airport split-flap (Solari) countdown board that scales to fill ~85% of the landscape screen.
 */
@Composable
fun AirportSplitFlapTimer(
    formattedTime: String,
    isRunning: Boolean,
    isFinished: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = formattedTime.toList()
    val digitCount = tokens.count { it != ':' }
    val colonCount = tokens.count { it == ':' }

    val pulseTransition = rememberInfiniteTransition(label = "colon_pulse")
    val colonAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "colon_alpha",
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        // Target 86% of available width and up to 82% of available height
        val targetTotalWidth = maxWidth * 0.88f
        val targetMaxHeight = maxHeight * 0.82f

        val colonUnitWidth = if (digitCount <= 4) 36.dp else 24.dp
        val gapBetweenDigits = if (digitCount <= 4) 14.dp else 10.dp
        val totalSpacing = colonUnitWidth * colonCount + gapBetweenDigits * (digitCount + colonCount)
        val rawCardWidth = (targetTotalWidth - totalSpacing) / digitCount.coerceAtLeast(1)
        val maxCardWidthFromHeight = targetMaxHeight * 0.72f
        val cardWidth = minOf(rawCardWidth, maxCardWidthFromHeight).coerceAtLeast(48.dp)
        val cardHeight = minOf(cardWidth * 1.38f, targetMaxHeight)

        val fontSizeSp = with(density) { (cardHeight * 0.72f).toSp() }
        val digitColor = if (isFinished) Color(0xFFF5BC57) else Color(0xFFF8FAFC)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gapBetweenDigits, Alignment.CenterHorizontally),
        ) {
            tokens.forEach { ch ->
                if (ch == ':') {
                    ColonSeparator(
                        width = colonUnitWidth,
                        height = cardHeight,
                        alpha = if (isRunning && !isFinished) colonAlpha else 1f,
                        color = if (isFinished) Color(0xFFF5BC57) else Color(0xFF7DD8FF),
                    )
                } else {
                    SplitFlapDigitTile(
                        digit = ch,
                        width = cardWidth,
                        height = cardHeight,
                        fontSize = fontSizeSp,
                        digitColor = digitColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColonSeparator(
    width: Dp,
    height: Dp,
    alpha: Float,
    color: Color,
) {
    val dotSize = (width * 0.42f).coerceIn(10.dp, 20.dp)
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .alpha(alpha),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .shadow(10.dp, CircleShape, ambientColor = color, spotColor = color)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.height(height * 0.18f))
        Box(
            modifier = Modifier
                .size(dotSize)
                .shadow(10.dp, CircleShape, ambientColor = color, spotColor = color)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
private fun SplitFlapDigitTile(
    digit: Char,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
    digitColor: Color,
) {
    var previousDigit by remember { mutableStateOf(digit) }
    var currentDigit by remember { mutableStateOf(digit) }
    val flipAnim = remember { Animatable(1f) }

    LaunchedEffect(digit) {
        if (digit != currentDigit) {
            previousDigit = currentDigit
            currentDigit = digit
            flipAnim.snapTo(0f)
            flipAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
        }
    }

    val progress = flipAnim.value
    val cornerRadius = (width * 0.13f).coerceIn(12.dp, 26.dp)
    val tileShape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = Modifier
            .size(width, height)
            .shadow(
                elevation = 18.dp,
                shape = tileShape,
                ambientColor = Color(0xFF000000),
                spotColor = Color(0x5539A2EF),
            )
            .clip(tileShape)
            .border(1.dp, Color(0xFF2B3848), tileShape),
    ) {
        // Static top half: upcoming/current digit
        FlapHalfCard(
            digit = currentDigit,
            fontSize = fontSize,
            digitColor = digitColor,
            isTop = true,
            modifier = Modifier
                .fillMaxSize()
                .clip(TopHalfShape),
        )

        // Static bottom half: previous digit until flap crosses midpoint, then current digit
        FlapHalfCard(
            digit = if (progress < 0.5f) previousDigit else currentDigit,
            fontSize = fontSize,
            digitColor = digitColor,
            isTop = false,
            modifier = Modifier
                .fillMaxSize()
                .clip(BottomHalfShape),
        )

        // Animated 3D flipping flap
        if (progress < 1f) {
            if (progress < 0.5f) {
                val angle = -(progress * 2f) * 90f
                FlapHalfCard(
                    digit = previousDigit,
                    fontSize = fontSize,
                    digitColor = digitColor,
                    isTop = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationX = angle
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            cameraDistance = 14f * density
                        }
                        .clip(TopHalfShape),
                )
            } else {
                val angle = (1f - (progress - 0.5f) * 2f) * 90f
                FlapHalfCard(
                    digit = currentDigit,
                    fontSize = fontSize,
                    digitColor = digitColor,
                    isTop = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationX = angle
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                            cameraDistance = 14f * density
                        }
                        .clip(BottomHalfShape),
                )
            }
        }

        // Center mechanical split hinge line
        val hingeHeight = (height * 0.012f).coerceIn(3.dp, 6.dp)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(hingeHeight)
                .background(Color(0xFF05080C)),
        )
    }
}

@Composable
private fun FlapHalfCard(
    digit: Char,
    fontSize: TextUnit,
    digitColor: Color,
    isTop: Boolean,
    modifier: Modifier = Modifier,
) {
    val bgBrush = if (isTop) {
        Brush.verticalGradient(listOf(Color(0xFF1A232E), Color(0xFF121821)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF10161E), Color(0xFF17202B)))
    }

    Box(
        modifier = modifier.background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit.toString(),
            style = TextStyle(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                color = digitColor,
                lineHeight = fontSize,
            ),
        )
    }
}
