package com.focustimer.app.ui.main

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.focustimer.app.R
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Layered animated Digital Blue hourglass:
 * - Pure smooth Canvas radial gradients for magic glow (no rectangular image patches)
 * - Fine, natural sand stream extending from the neck behind the settled bottom sand pile
 */
@Composable
fun AnimatedHourglass(
    progress: Float,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val elapsedFraction = 1f - clampedProgress

    val infiniteTransition = rememberInfiniteTransition(label = "hourglass_fx")
    val fallPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sand_fall_phase",
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_pulse",
    )

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val totalW = maxWidth
        val totalH = maxHeight

        // 07 | Smooth Digital Blue Magic Aura & Transparent Particle FX
        Canvas(modifier = Modifier.fillMaxSize()) {
            val activeGlowAlpha = if (isRunning && clampedProgress > 0.005f) {
                0.42f * glowPulse
            } else {
                0.18f
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF39A2EF).copy(alpha = activeGlowAlpha),
                        Color(0xFF7DD8FF).copy(alpha = activeGlowAlpha * 0.38f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.52f),
                    radius = size.width * 0.74f,
                ),
                radius = size.width * 0.74f,
                center = Offset(size.width * 0.5f, size.height * 0.52f),
            )
        }
        Image(
            painter = painterResource(id = R.drawable.asset_particle_fx),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize(0.92f)
                .alpha(if (isRunning && clampedProgress > 0.005f) glowPulse else 0.35f),
        )

        // 04 | Top Sand Reservoir (drains smoothly into the neck)
        if (clampedProgress > 0.005f) {
            val scaleFactor = (0.22f + 0.78f * clampedProgress).coerceIn(0f, 1f)
            Image(
                painter = painterResource(id = R.drawable.asset_sand_top),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = totalH * 0.215f)
                    .width(totalW * 0.67f)
                    .height(totalH * 0.275f)
                    .graphicsLayer {
                        scaleX = scaleFactor
                        scaleY = scaleFactor
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .alpha((clampedProgress * 6f).coerceIn(0f, 1f)),
            )
        }

        // 05 | Natural Fine Sand Stream & Magic Mist (drawn BEFORE bottom sand so it hides behind the pile)
        if (isRunning && clampedProgress > 0.005f) {
            // Stream extends from neck (48%) all the way down into the bottom sand (88%)
            Image(
                painter = painterResource(id = R.drawable.asset_sand_stream),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = totalH * 0.475f)
                    .width(totalW * 0.13f)
                    .height(totalH * 0.41f)
                    .alpha(0.82f + 0.18f * sin(fallPhase * 6.28f)),
            )

            // Fine microscopic falling sand grains + soft magic glow at neck & impact
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = totalH * 0.48f)
                    .width(totalW * 0.26f)
                    .height(totalH * 0.40f),
            ) {
                val cx = size.width / 2f

                // Soft magic glow at the neck & impact zone
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9BE8FF).copy(alpha = 0.36f * glowPulse),
                            Color(0xFF39A2EF).copy(alpha = 0.14f * glowPulse),
                            Color.Transparent,
                        ),
                        center = Offset(cx, size.height * 0.12f),
                        radius = size.width * 0.48f,
                    ),
                    radius = size.width * 0.48f,
                    center = Offset(cx, size.height * 0.12f),
                )

                // Fine sand dust & micro-grains (1.2px - 2.5px) falling naturally along the stream
                for (i in 0 until 28) {
                    val p = (fallPhase + i * 0.0357f) % 1f
                    val gy = size.height * p
                    val jitterSeed = ((i * 73 + 19) % 11) - 5
                    val spread = if (i % 4 == 0) 0.045f else 0.015f
                    val gx = cx + jitterSeed * (size.width * spread * 0.25f)
                    val grainAlpha = (0.35f + 0.55f * sin(p * 3.14f)).coerceIn(0f, 0.9f)
                    drawCircle(
                        color = if (i % 3 == 0) {
                            Color(0xFFD9F7FF).copy(alpha = grainAlpha)
                        } else {
                            Color(0xFF66CCFF).copy(alpha = grainAlpha)
                        },
                        radius = size.width * (if (i % 5 == 0) 0.012f else 0.0075f),
                        center = Offset(gx, gy),
                    )
                }
            }
        }

        // 06 | Bottom Sand Pile (drawn AFTER stream so flowing sand hides naturally behind the pile)
        if (elapsedFraction > 0.002f) {
            val visualProgress = sqrt(elapsedFraction.toDouble()).toFloat()
            val bottomScaleY = (0.24f + 0.76f * visualProgress).coerceIn(0f, 1f)
            val bottomScaleX = (0.68f + 0.32f * visualProgress).coerceIn(0f, 1f)
            Image(
                painter = painterResource(id = R.drawable.asset_sand_bottom),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -totalH * 0.095f)
                    .width(totalW * 0.74f)
                    .height(totalH * 0.27f)
                    .graphicsLayer {
                        scaleX = bottomScaleX
                        scaleY = bottomScaleY
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .alpha((elapsedFraction * 20f).coerceIn(0f, 1f)),
            )
        }

        // 01 | Glass Vessel / Body (drawn over sand for glossy reflections)
        Image(
            painter = painterResource(id = R.drawable.asset_glass_body),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.Center)
                .width(totalW * 0.84f)
                .height(totalH * 0.86f),
        )

        // 02 | Top Metallic Cap
        Image(
            painter = painterResource(id = R.drawable.asset_cap_top),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(totalW * 0.94f)
                .height(totalH * 0.095f),
        )

        // 03 | Bottom Metallic Base
        Image(
            painter = painterResource(id = R.drawable.asset_base_bottom),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(totalW * 0.94f)
                .height(totalH * 0.095f),
        )
    }
}
