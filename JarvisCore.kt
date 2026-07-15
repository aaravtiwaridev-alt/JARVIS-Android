package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.AssistantState
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisCore(
    state: AssistantState,
    rms: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_infinite")

    // Slow pulse for Idle/Offline/Speaking states
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Constant slow rotation for the mid ring (as in the template: "Mid Ring with Rotation effect")
    val slowRotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rotation"
    )

    // Faster rotation for processing or active states
    val fastRotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_rotation"
    )

    // Glowing core state colors
    val coreColor = when (state) {
        AssistantState.IDLE -> JarvisCyan
        AssistantState.LISTENING -> JarvisCyan
        AssistantState.PROCESSING -> JarvisBlue
        AssistantState.SPEAKING -> JarvisGreen
        AssistantState.ERROR -> JarvisAmber
        AssistantState.OFFLINE -> JarvisDarkGray
    }

    val shadowColor = coreColor.copy(alpha = 0.2f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f) }

    Canvas(modifier = modifier.size(180.dp)) {
        val width = size.width
        val height = size.height
        val center = Offset(width / 2, height / 2)
        val outerRadius = size.minDimension / 2.1f

        // 1. Outer Ring (dashed border border-cyan-900/50)
        drawCircle(
            color = if (state == AssistantState.OFFLINE) JarvisDarkGray.copy(alpha = 0.2f) else JarvisCyan.copy(alpha = 0.15f),
            center = center,
            radius = outerRadius,
            style = Stroke(width = 2f, pathEffect = dashEffect)
        )

        // 2. Mid Ring with Rotation effect (border-cyan-500/30, top-cyan-400, right-transparent)
        val midRadius = outerRadius * 0.82f
        rotate(slowRotationAngle) {
            // Background arc (border-cyan-500/30)
            drawCircle(
                color = coreColor.copy(alpha = 0.18f),
                center = center,
                radius = midRadius,
                style = Stroke(width = 2.5f)
            )
            // Foreground partial highlight arc (border-t-cyan-400 border-r-transparent)
            drawArc(
                color = coreColor,
                startAngle = -90f,
                sweepAngle = 140f,
                useCenter = false,
                style = Stroke(width = 3.5f),
                topLeft = Offset(center.x - midRadius, center.y - midRadius),
                size = Size(midRadius * 2, midRadius * 2)
            )
        }

        // 3. Scanning Ring (border border-cyan-400/20)
        val scanRadius = outerRadius * 0.64f
        val scanPulse = if (state == AssistantState.PROCESSING) {
            scanRadius * (1f + 0.15f * sin(Math.toRadians(fastRotationAngle.toDouble())).toFloat())
        } else {
            scanRadius
        }
        drawCircle(
            color = coreColor.copy(alpha = 0.12f),
            center = center,
            radius = scanPulse,
            style = Stroke(width = 1.5f)
        )

        // 4. Central Core Pulse (w-28 h-28 rounded-full bg-cyan-950 border-cyan-400/40)
        val coreBaseRadius = outerRadius * 0.44f * if (state == AssistantState.LISTENING) {
            1f + (rms / 14f).coerceIn(0f, 0.35f)
        } else {
            pulseScale
        }

        // Deep shadow glow under the core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(shadowColor.copy(alpha = 0.35f), Color.Transparent),
                center = center,
                radius = coreBaseRadius * 2.2f
            ),
            center = center,
            radius = coreBaseRadius * 2.2f
        )

        // bg-cyan-950 filled base
        drawCircle(
            color = Color(0xFF083344), // cyan-950
            center = center,
            radius = coreBaseRadius
        )

        // border border-cyan-400/40
        drawCircle(
            color = coreColor.copy(alpha = 0.45f),
            center = center,
            radius = coreBaseRadius,
            style = Stroke(width = 2.5f)
        )

        // 5. Innermost High-Vibrancy Core Ball (bg-gradient-to-tr from-cyan-600 to-blue-400)
        val ballRadius = coreBaseRadius * 0.62f
        val gradientBrush = Brush.linearGradient(
            colors = when (state) {
                AssistantState.ERROR -> listOf(JarvisAmber, Color(0xFFEF4444))
                AssistantState.OFFLINE -> listOf(JarvisDarkGray, Color(0xFF475569))
                AssistantState.SPEAKING -> listOf(JarvisGreen, JarvisCyan)
                else -> listOf(Color(0xFF0891B2), coreColor) // cyan-600 to active coreColor
            },
            start = Offset(center.x - ballRadius, center.y + ballRadius),
            end = Offset(center.x + ballRadius, center.y - ballRadius)
        )

        drawCircle(
            brush = gradientBrush,
            center = center,
            radius = ballRadius
        )

        // Centered blur/highlight point (w-10 h-10 bg-white/20 blur)
        drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            center = Offset(center.x - ballRadius * 0.25f, center.y - ballRadius * 0.25f),
            radius = ballRadius * 0.45f
        )

        // 6. Action-specific visual accents inside canvas
        when (state) {
            AssistantState.LISTENING -> {
                // Outer listening wave nodes
                val wavesCount = 4
                for (w in 0 until wavesCount) {
                    val waveRadius = outerRadius + (w * 12f) + (rms * 1.5f)
                    drawCircle(
                        color = coreColor.copy(alpha = (0.08f / (w + 1))),
                        center = center,
                        radius = waveRadius,
                        style = Stroke(width = 2f)
                    )
                }
            }
            AssistantState.PROCESSING -> {
                // Scanning radar sweep line
                rotate(fastRotationAngle) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(coreColor, Color.Transparent),
                            start = center,
                            end = Offset(center.x + outerRadius, center.y)
                        ),
                        start = center,
                        end = Offset(center.x + outerRadius, center.y),
                        strokeWidth = 3.5f
                    )
                }
            }
            AssistantState.SPEAKING -> {
                // Sine-wave ring particles
                for (i in 0 until 360 step 15) {
                    val angleRad = Math.toRadians(i.toDouble())
                    val waveOffset = sin(angleRad * 8 + (slowRotationAngle * 0.15)) * 10f
                    val r = outerRadius + waveOffset.toFloat()
                    val x = (center.x + r * cos(angleRad)).toFloat()
                    val y = (center.y + r * sin(angleRad)).toFloat()
                    drawCircle(
                        color = coreColor.copy(alpha = 0.8f),
                        center = Offset(x, y),
                        radius = 2.5f
                    )
                }
            }
            AssistantState.ERROR -> {
                // Glitching cross indicators
                drawLine(
                    color = coreColor,
                    start = Offset(center.x - ballRadius * 0.5f, center.y - ballRadius * 0.5f),
                    end = Offset(center.x + ballRadius * 0.5f, center.y + ballRadius * 0.5f),
                    strokeWidth = 4f
                )
                drawLine(
                    color = coreColor,
                    start = Offset(center.x + ballRadius * 0.5f, center.y - ballRadius * 0.5f),
                    end = Offset(center.x - ballRadius * 0.5f, center.y + ballRadius * 0.5f),
                    strokeWidth = 4f
                )
            }
            else -> {}
        }
    }
}
