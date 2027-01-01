package com.tkofficial.videodownloder.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tkofficial.videodownloder.ui.themes.LocalVaTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 1. Morphing Blob Loader
 * Smooth, organic liquid morphing where edges undulate fluidly across layered translucent lobes.
 */
@Composable
fun MorphingBlobLoader(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent,
    tertiaryColor: Color = LocalVaTokens.current.tertiaryAccent
) {
    val reduceMotion = LocalVaTokens.current.reduceMotion
    val phase = if (reduceMotion) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "morphing_blob_loader")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "morphing_blob_phase"
        )
        value
    }

    val blobPathOuter = remember { Path() }
    val blobPathMid = remember { Path() }
    val blobPathInner = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val baseRadius = this.size.minDimension * 0.34f

        // Soft outer halo disc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.24f),
                    primaryColor.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = center,
                radius = this.size.minDimension * 0.50f
            ),
            radius = this.size.minDimension * 0.50f,
            center = center
        )

        // Far horizontal ghost lobe (organic liquid drift)
        buildOrganicBlobPath(
            path = blobPathOuter,
            cx = center.x + sin(phase) * (baseRadius * 0.14f),
            cy = center.y + cos(phase * 1.1f) * (baseRadius * 0.04f),
            baseRadius = baseRadius * 1.06f,
            amplitude = baseRadius * 0.15f,
            lobes = 6,
            phase = phase * 1.3f,
            stretchX = 1.24f,
            stretchY = 0.72f
        )
        drawPath(
            path = blobPathOuter,
            brush = Brush.linearGradient(
                colors = listOf(primaryColor.copy(alpha = 0.26f), tertiaryColor.copy(alpha = 0.18f)),
                start = Offset(0f, center.y),
                end = Offset(this.size.width, center.y)
            )
        )

        // Mid undulating layer
        buildOrganicBlobPath(
            path = blobPathMid,
            cx = center.x - cos(phase * 0.9f) * (baseRadius * 0.08f),
            cy = center.y + sin(phase * 0.8f) * (baseRadius * 0.05f),
            baseRadius = baseRadius * 0.96f,
            amplitude = baseRadius * 0.13f,
            lobes = 7,
            phase = -phase * 1.1f + 0.9f,
            stretchX = 1.12f,
            stretchY = 0.86f
        )
        drawPath(
            path = blobPathMid,
            brush = Brush.linearGradient(
                colors = listOf(primaryColor.copy(alpha = 0.45f), secondaryColor.copy(alpha = 0.40f)),
                start = Offset(center.x - baseRadius, center.y - baseRadius),
                end = Offset(center.x + baseRadius, center.y + baseRadius)
            )
        )

        // Foreground bright morphing core
        buildOrganicBlobPath(
            path = blobPathInner,
            cx = center.x,
            cy = center.y,
            baseRadius = baseRadius * 0.80f,
            amplitude = baseRadius * 0.12f,
            lobes = 6,
            phase = phase * 1.5f + 0.3f,
            stretchX = 1.0f + sin(phase) * 0.06f,
            stretchY = 1.0f + cos(phase) * 0.06f
        )
        drawPath(
            path = blobPathInner,
            brush = Brush.linearGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.95f),
                    secondaryColor.copy(alpha = 0.92f)
                ),
                start = Offset(center.x - baseRadius, center.y - baseRadius),
                end = Offset(center.x + baseRadius, center.y + baseRadius)
            )
        )
        drawPath(
            path = blobPathInner,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), primaryColor.copy(alpha = 0.2f)),
                start = Offset(center.x - baseRadius * 0.8f, center.y - baseRadius * 0.8f),
                end = Offset(center.x + baseRadius * 0.8f, center.y + baseRadius * 0.8f)
            ),
            style = Stroke(width = (this.size.minDimension * 0.025f).coerceAtLeast(1.2f))
        )
    }
}

/**
 * 2. Pulsing / Expanding Ripple Loader
 * Circular pulse radiating outwards in soft, expanding concentric wave rings.
 */
@Composable
fun PulsingRippleLoader(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent
) {
    val reduceMotion = LocalVaTokens.current.reduceMotion
    val progress = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "pulsing_ripple_loader")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulsing_ripple_progress"
        )
        value
    }

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val maxRadius = this.size.minDimension * 0.48f
        val minRadius = this.size.minDimension * 0.16f

        val ringCount = 3
        for (i in 0 until ringCount) {
            val wave = (progress + i.toFloat() / ringCount) % 1f
            val eased = 1f - (1f - wave) * (1f - wave)
            val radius = minRadius + (maxRadius - minRadius) * eased
            val alpha = (1f - eased).coerceIn(0f, 1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = alpha * 0.28f),
                        primaryColor.copy(alpha = alpha * 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = alpha * 0.85f),
                        secondaryColor.copy(alpha = alpha * 0.7f)
                    )
                ),
                radius = radius,
                center = center,
                style = Stroke(width = (this.size.minDimension * 0.04f).coerceAtLeast(1.2f))
            )
        }

        // Center glowing orb
        val orbPulse = if (reduceMotion) 1f else (0.94f + sin(progress * 2f * PI).toFloat() * 0.08f)
        val orbRadius = minRadius * orbPulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f),
                    primaryColor,
                    secondaryColor
                ),
                center = Offset(center.x - orbRadius * 0.22f, center.y - orbRadius * 0.22f),
                radius = orbRadius * 1.4f
            ),
            radius = orbRadius,
            center = center
        )
    }
}

/**
 * 2b. Orbital Aurora Loader
 * Sleek, zero-allocation GPU-accelerated dual counter-rotating arcs with a soft glowing bead
 * and gentle pulsing core dot. Designed for silky 60fps splash and active loading states.
 */
@Composable
fun OrbitalAuroraLoader(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent,
    tertiaryColor: Color = LocalVaTokens.current.tertiaryAccent
) {
    val reduceMotion = LocalVaTokens.current.reduceMotion
    val angleDeg: Float
    val pulse: Float
    if (reduceMotion) {
        angleDeg = 35f
        pulse = 1f
    } else {
        val transition = rememberInfiniteTransition(label = "orbital_aurora_loader")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbital_aurora_rot"
        )
        val breathe by transition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orbital_aurora_pulse"
        )
        angleDeg = rot
        pulse = breathe
    }

    val outerBrush = remember(primaryColor, secondaryColor, tertiaryColor) {
        Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                primaryColor.copy(alpha = 0.18f),
                primaryColor,
                tertiaryColor,
                Color.Transparent
            )
        )
    }
    val innerBrush = remember(secondaryColor, tertiaryColor) {
        Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                secondaryColor.copy(alpha = 0.2f),
                secondaryColor,
                tertiaryColor.copy(alpha = 0.9f),
                Color.Transparent
            )
        )
    }

    Canvas(modifier = modifier.size(size)) {
        val minDim = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = minDim * 0.42f
        val innerR = minDim * 0.28f
        val outerStroke = (minDim * 0.068f).coerceAtLeast(2.4f)
        val innerStroke = (minDim * 0.052f).coerceAtLeast(2f)

        // Subtle static track ring
        drawCircle(
            color = primaryColor.copy(alpha = 0.12f),
            radius = outerR,
            center = center,
            style = Stroke(width = outerStroke * 0.75f)
        )

        // Outer forward-rotating glowing arc + leading bead
        rotate(degrees = angleDeg, pivot = center) {
            drawArc(
                brush = outerBrush,
                startAngle = 0f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(center.x - outerR, center.y - outerR),
                size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            // Head beacon at 240°
            val headRad = (240.0 * PI / 180.0)
            val hx = center.x + cos(headRad).toFloat() * outerR
            val hy = center.y + sin(headRad).toFloat() * outerR
            drawCircle(
                color = tertiaryColor.copy(alpha = 0.35f),
                radius = outerStroke * 1.45f,
                center = Offset(hx, hy)
            )
            drawCircle(
                color = Color.White,
                radius = outerStroke * 0.62f,
                center = Offset(hx, hy)
            )
        }

        // Inner counter-rotating aurora arc
        rotate(degrees = -angleDeg * 1.35f, pivot = center) {
            drawArc(
                brush = innerBrush,
                startAngle = 40f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(center.x - innerR, center.y - innerR),
                size = androidx.compose.ui.geometry.Size(innerR * 2f, innerR * 2f),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
        }

        // Soft pulsing center core
        val coreR = minDim * 0.085f * pulse
        drawCircle(
            color = primaryColor.copy(alpha = 0.28f),
            radius = coreR * 1.9f,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = coreR,
            center = center
        )
    }
}

/**
 * 3. Rotating Scalloped / Starburst Loader
 * Rhythmic spinning of a scalloped, wavy rosette or gear ring with inner cutout.
 */
@Composable
fun ScallopedStarburstLoader(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent,
    tertiaryColor: Color = LocalVaTokens.current.tertiaryAccent
) {
    val reduceMotion = LocalVaTokens.current.reduceMotion
    val rotationDeg = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "scalloped_starburst_loader")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scalloped_starburst_rotation"
        )
        value
    }

    val rosettePath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = this.size.minDimension * 0.42f
        val innerR = this.size.minDimension * 0.19f
        val teeth = 14

        // Soft ambient glow behind the rosette
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.24f),
                    primaryColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = center,
                radius = this.size.minDimension * 0.50f
            ),
            radius = this.size.minDimension * 0.50f,
            center = center
        )

        rotate(degrees = rotationDeg, pivot = center) {
            rosettePath.reset()
            rosettePath.fillType = PathFillType.EvenOdd

            appendScallopedRing(
                path = rosettePath,
                cx = center.x,
                cy = center.y,
                baseRadius = outerR,
                amplitude = outerR * 0.105f,
                lobes = teeth,
                phase = 0f
            )
            appendScallopedRing(
                path = rosettePath,
                cx = center.x,
                cy = center.y,
                baseRadius = innerR,
                amplitude = innerR * 0.09f,
                lobes = teeth,
                phase = (PI / teeth).toFloat()
            )

            drawPath(
                path = rosettePath,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryColor,
                        secondaryColor,
                        tertiaryColor,
                        primaryColor
                    ),
                    center = center
                )
            )
            drawPath(
                path = rosettePath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.52f),
                        secondaryColor.copy(alpha = 0.35f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                style = Stroke(width = (this.size.minDimension * 0.025f).coerceAtLeast(1.2f))
            )
        }
    }
}

/**
 * 4. Liquid Wave Fill Loader
 * Wave-like liquid filling smoothly inside a circular progress boundary with crest droplets & % badge.
 */
@Composable
fun LiquidWaveFillLoader(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    showPercentBadge: Boolean = true,
    indeterminate: Boolean = false,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent,
    trackColor: Color = LocalVaTokens.current.elevatedSurface
) {
    val reduceMotion = LocalVaTokens.current.reduceMotion
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = if (indeterminate) 0.52f else clampedProgress,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 420, easing = FastOutSlowInEasing),
        label = "liquid_fill_level"
    )

    val wavePhase = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "liquid_wave_loader")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "liquid_wave_phase"
        )
        value
    }

    val ringSweep by animateFloatAsState(
        targetValue = if (indeterminate) 110f else animatedFill * 360f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 360),
        label = "liquid_ring_sweep"
    )

    val clipCircle = remember { Path() }
    val frontWave = remember { Path() }
    val backWave = remember { Path() }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = (this.size.minDimension * 0.068f).coerceIn(2.5f, 8f)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension * 0.44f
            val innerRadius = outerRadius - strokePx * 0.85f

            // Background disc inside ring
            drawCircle(
                color = trackColor.copy(alpha = 0.65f),
                radius = innerRadius,
                center = center
            )

            // Outer ring track
            drawCircle(
                color = secondaryColor.copy(alpha = 0.24f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = strokePx)
            )

            // Clipped rising liquid wave
            clipCircle.reset()
            clipCircle.addOval(
                Rect(
                    left = center.x - innerRadius,
                    top = center.y - innerRadius,
                    right = center.x + innerRadius,
                    bottom = center.y + innerRadius
                )
            )

            val level = animatedFill.coerceIn(0.06f, 0.96f)
            val waterTopY = center.y + innerRadius - (innerRadius * 2f * level)
            val waveAmp = (innerRadius * 0.14f) * (1f - (level - 0.5f).let { it * it * 1.4f }).coerceAtLeast(0.35f)
            val startX = center.x - innerRadius - 2f
            val endX = center.x + innerRadius + 2f
            val width = endX - startX
            val steps = 32

            clipPath(clipCircle) {
                // Back secondary wave
                backWave.reset()
                backWave.moveTo(startX, center.y + innerRadius + 4f)
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val x = startX + width * t
                    val y = waterTopY + sin(t * 2f * PI.toFloat() + wavePhase + 1.6f) * (waveAmp * 0.85f)
                    backWave.lineTo(x, y)
                }
                backWave.lineTo(endX, center.y + innerRadius + 4f)
                backWave.close()
                drawPath(
                    path = backWave,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            secondaryColor.copy(alpha = 0.72f),
                            primaryColor.copy(alpha = 0.65f)
                        ),
                        startY = waterTopY - waveAmp,
                        endY = center.y + innerRadius
                    )
                )

                // Front primary bright wave
                frontWave.reset()
                frontWave.moveTo(startX, center.y + innerRadius + 4f)
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val x = startX + width * t
                    val y = waterTopY + sin(t * 2.2f * PI.toFloat() - wavePhase) * waveAmp
                    frontWave.lineTo(x, y)
                }
                frontWave.lineTo(endX, center.y + innerRadius + 4f)
                frontWave.close()
                drawPath(
                    path = frontWave,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            primaryColor.copy(alpha = 0.92f),
                            secondaryColor.copy(alpha = 0.95f)
                        ),
                        startY = waterTopY - waveAmp,
                        endY = center.y + innerRadius
                    )
                )

                // Small crest droplets inside liquid dome
                if (level in 0.16f..0.84f) {
                    val dropletOffset = sin(wavePhase * 1.4f) * (innerRadius * 0.08f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = (innerRadius * 0.065f).coerceAtLeast(1.4f),
                        center = Offset(
                            center.x + innerRadius * 0.18f + dropletOffset,
                            waterTopY - waveAmp * 1.15f
                        )
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.85f),
                        radius = (innerRadius * 0.045f).coerceAtLeast(1.1f),
                        center = Offset(
                            center.x - innerRadius * 0.22f - dropletOffset * 0.7f,
                            waterTopY - waveAmp * 0.8f
                        )
                    )
                }
            }

            // Active progress ring arc
            val arcStart = if (indeterminate) (wavePhase * 180f / PI.toFloat()) - 90f else -90f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(primaryColor, secondaryColor, primaryColor),
                    center = center
                ),
                startAngle = arcStart,
                sweepAngle = ringSweep,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        if (showPercentBadge && !indeterminate) {
            val pct = (animatedFill * 100f).roundToInt().coerceIn(0, 100)
            if (size >= 76.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(50)
                        )
                        .border(
                            width = 1.dp,
                            color = secondaryColor.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (size >= 52.dp) 11.sp else 9.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

private fun buildOrganicBlobPath(
    path: Path,
    cx: Float,
    cy: Float,
    baseRadius: Float,
    amplitude: Float,
    lobes: Int,
    phase: Float,
    stretchX: Float = 1f,
    stretchY: Float = 1f
) {
    path.reset()
    val segments = 36
    val step = (2.0 * PI) / segments
    var firstX = 0f
    var firstY = 0f
    var prevX = 0f
    var prevY = 0f
    var startMidX = 0f
    var startMidY = 0f

    for (idx in 0 until segments) {
        val angle = idx * step
        val wave = sin(angle * lobes + phase) * amplitude +
            cos(angle * (lobes - 2) - phase * 0.7) * (amplitude * 0.35)
        val r = baseRadius + wave.toFloat()
        val x = cx + cos(angle).toFloat() * r * stretchX
        val y = cy + sin(angle).toFloat() * r * stretchY
        if (idx == 0) {
            firstX = x
            firstY = y
            val lastAngle = (segments - 1) * step
            val lastWave = sin(lastAngle * lobes + phase) * amplitude +
                cos(lastAngle * (lobes - 2) - phase * 0.7) * (amplitude * 0.35)
            val lastR = baseRadius + lastWave.toFloat()
            val lastX = cx + cos(lastAngle).toFloat() * lastR * stretchX
            val lastY = cy + sin(lastAngle).toFloat() * lastR * stretchY
            startMidX = (lastX + firstX) / 2f
            startMidY = (lastY + firstY) / 2f
            path.moveTo(startMidX, startMidY)
        } else {
            val midX = (prevX + x) / 2f
            val midY = (prevY + y) / 2f
            path.quadraticTo(prevX, prevY, midX, midY)
        }
        prevX = x
        prevY = y
    }
    path.quadraticTo(prevX, prevY, startMidX, startMidY)
    path.close()
}

private fun appendScallopedRing(
    path: Path,
    cx: Float,
    cy: Float,
    baseRadius: Float,
    amplitude: Float,
    lobes: Int,
    phase: Float
) {
    val segments = 56
    val step = (2.0 * PI) / segments
    for (idx in 0 until segments) {
        val angle = idx * step
        val r = baseRadius + sin(angle * lobes + phase).toFloat() * amplitude
        val x = cx + cos(angle).toFloat() * r
        val y = cy + sin(angle).toFloat() * r
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

/**
 * 5. Dual-Engine Wave Line Analysis Loader
 * Features an animated scalloped emblem on the left edge, a continuously rippling dual sine wave
 * progress line in the middle, and a crisp live percentage badge on the right.
 */
@Composable
fun WaveLineAnalysisLoader(
    progress: Float,
    statusText: String,
    modifier: Modifier = Modifier,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent,
    tertiaryColor: Color = LocalVaTokens.current.tertiaryAccent,
    trackColor: Color = LocalVaTokens.current.elevatedSurface
) {
    val tokens = LocalVaTokens.current
    val reduceMotion = tokens.reduceMotion
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "wave_line_progress"
    )
    val wavePhase = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "wave_line_analysis_loader")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_line_phase"
        )
        value
    }

    val pct = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val frontPath = remember { Path() }
    val backPath = remember { Path() }
    val trackPath = remember { Path() }

    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .background(
                color = trackColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = primaryColor.copy(alpha = 0.28f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left edge animated logo emblem (zero-allocation Orbital Aurora loader)
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
            OrbitalAuroraLoader(
                size = 40.dp,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                tertiaryColor = tertiaryColor
            )
        }

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(start = 10.dp))

        // Center: Status label + continuous rippling horizontal wave line progress bar
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(start = 8.dp))
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        ),
                        color = Color.White
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .height(22.dp)
            ) {
                val w = this.size.width
                val h = this.size.height
                val midY = h / 2f
                val amp = h * 0.28f
                val steps = 28
                val fillX = (w * animatedProgress.coerceAtLeast(0.06f)).coerceIn(0f, w)

                // Background undulating guide wave
                trackPath.reset()
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = w * t
                    val y = midY + sin(t * 6f * PI.toFloat() - wavePhase * 0.8f) * (amp * 0.55f)
                    if (i == 0) trackPath.moveTo(x, y) else trackPath.lineTo(x, y)
                }
                drawPath(
                    path = trackPath,
                    color = primaryColor.copy(alpha = 0.22f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Secondary soft rippling wave across filled progress
                backPath.reset()
                val fillSteps = (steps * (fillX / w).coerceAtLeast(0.08f)).toInt().coerceAtLeast(8)
                for (i in 0..fillSteps) {
                    val t = i.toFloat() / fillSteps
                    val x = fillX * t
                    val normX = if (w > 0f) x / w else 0f
                    val y = midY + sin(normX * 6.5f * PI.toFloat() - wavePhase * 1.4f + 1.4f) * (amp * 0.82f)
                    if (i == 0) backPath.moveTo(x, y) else backPath.lineTo(x, y)
                }
                drawPath(
                    path = backPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(secondaryColor.copy(alpha = 0.5f), tertiaryColor.copy(alpha = 0.45f)),
                        startX = 0f,
                        endX = fillX.coerceAtLeast(1f)
                    ),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Primary bright rippling wave across filled progress
                frontPath.reset()
                var headY = midY
                for (i in 0..fillSteps) {
                    val t = i.toFloat() / fillSteps
                    val x = fillX * t
                    val normX = if (w > 0f) x / w else 0f
                    val y = midY + sin(normX * 6.5f * PI.toFloat() - wavePhase * 1.8f) * amp
                    if (i == 0) frontPath.moveTo(x, y) else frontPath.lineTo(x, y)
                    if (i == fillSteps) headY = y
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(primaryColor, secondaryColor, tertiaryColor),
                        startX = 0f,
                        endX = fillX.coerceAtLeast(1f)
                    ),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Glowing wave crest head dot at progress tip
                drawCircle(
                    color = primaryColor.copy(alpha = 0.32f),
                    radius = 7.dp.toPx(),
                    center = Offset(fillX, headY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.6.dp.toPx(),
                    center = Offset(fillX, headY)
                )
                drawCircle(
                    color = secondaryColor,
                    radius = 2.dp.toPx(),
                    center = Offset(fillX, headY)
                )
            }
        }
    }
}

/**
 * 6. Compact Horizontal Wave Progress Bar
 * Continuously rippling dual sine wave line used on active/queued download cards.
 */
@Composable
fun WaveLineProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    primaryColor: Color = LocalVaTokens.current.primaryAccent,
    secondaryColor: Color = LocalVaTokens.current.secondaryAccent,
    tertiaryColor: Color = LocalVaTokens.current.tertiaryAccent
) {
    val reduceMotion = LocalVaTokens.current.reduceMotion
    val clamped = progress.coerceIn(0f, 1f)
    val smoothProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280, easing = FastOutSlowInEasing),
        label = "dl_wave_progress"
    )
    val phase = if (reduceMotion || !animated) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "dl_wave_bar")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dl_wave_phase"
        )
        value
    }

    val trackPath = remember { Path() }
    val fillPath = remember { Path() }
    val echoPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxWidth().height(16.dp)) {
        val w = this.size.width
        val h = this.size.height
        val midY = h / 2f
        val amp = h * 0.28f
        val steps = 24
        val fillX = (w * smoothProgress.coerceAtLeast(0.03f)).coerceIn(0f, w)

        trackPath.reset()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = w * t
            val y = midY + sin(t * 5.5f * PI.toFloat() - phase * 0.6f) * (amp * 0.45f)
            if (i == 0) trackPath.moveTo(x, y) else trackPath.lineTo(x, y)
        }
        drawPath(
            path = trackPath,
            color = primaryColor.copy(alpha = 0.20f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        val fillSteps = (steps * (fillX / w).coerceAtLeast(0.08f)).toInt().coerceAtLeast(6)
        echoPath.reset()
        for (i in 0..fillSteps) {
            val t = i.toFloat() / fillSteps
            val x = fillX * t
            val normX = if (w > 0f) x / w else 0f
            val y = midY + sin(normX * 6f * PI.toFloat() - phase * 1.2f + 1.5f) * (amp * 0.72f)
            if (i == 0) echoPath.moveTo(x, y) else echoPath.lineTo(x, y)
        }
        drawPath(
            path = echoPath,
            brush = Brush.horizontalGradient(
                colors = listOf(secondaryColor.copy(alpha = 0.45f), tertiaryColor.copy(alpha = 0.40f)),
                startX = 0f,
                endX = fillX.coerceAtLeast(1f)
            ),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )

        fillPath.reset()
        var headY = midY
        for (i in 0..fillSteps) {
            val t = i.toFloat() / fillSteps
            val x = fillX * t
            val normX = if (w > 0f) x / w else 0f
            val y = midY + sin(normX * 6f * PI.toFloat() - phase * 1.6f) * amp
            if (i == 0) fillPath.moveTo(x, y) else fillPath.lineTo(x, y)
            if (i == fillSteps) headY = y
        }
        drawPath(
            path = fillPath,
            brush = Brush.horizontalGradient(
                colors = listOf(primaryColor, secondaryColor, tertiaryColor),
                startX = 0f,
                endX = fillX.coerceAtLeast(1f)
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        if (animated) {
            drawCircle(
                color = primaryColor.copy(alpha = 0.35f),
                radius = 6.dp.toPx(),
                center = Offset(fillX, headY)
            )
            drawCircle(
                color = Color.White,
                radius = 2.8.dp.toPx(),
                center = Offset(fillX, headY)
            )
        }
    }
}


