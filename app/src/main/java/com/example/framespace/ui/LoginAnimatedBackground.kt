package com.example.framespace.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 本地 Compose 动态背景（灵感来自开源 Animated Login / Aurora Background 方案），
 * 不请求网络，不占用服务器带宽。
 */
@Composable
fun LoginAnimatedBackground(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "login_bg")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_shift"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_pulse"
    )
    val particles = remember {
        List(36) {
            Particle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 2.2f + 0.6f,
                speed = Random.nextFloat() * 0.35f + 0.08f,
                phase = Random.nextFloat() * 6.28f
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070B16),
                        Color(0xFF10182B),
                        Color(0xFF1A1030)
                    )
                )
            )

            val w = size.width
            val h = size.height
            val orb1 = Offset(w * (0.25f + shift * 0.5f), h * (0.22f + sin(shift * 6.28f) * 0.05f))
            val orb2 = Offset(w * (0.78f - shift * 0.45f), h * (0.62f + cos(shift * 6.28f) * 0.06f))
            val orb3 = Offset(w * 0.5f, h * (0.88f - shift * 0.2f))

            drawGlowOrb(orb1, 220f * pulse, Color(0xFF4F46E5), 0.35f)
            drawGlowOrb(orb2, 260f * pulse, Color(0xFFDB2777), 0.28f)
            drawGlowOrb(orb3, 180f * pulse, Color(0xFF0EA5E9), 0.22f)

            particles.forEach { particle ->
                val px = (particle.x + shift * particle.speed) % 1f * w
                val py = (particle.y + sin(shift * 6.28f + particle.phase) * 0.03f) * h
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f + particle.radius * 0.08f),
                    radius = particle.radius * 2f,
                    center = Offset(px, py)
                )
            }

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF070B16).copy(alpha = 0.55f),
                        Color(0xFF070B16).copy(alpha = 0.92f)
                    ),
                    startY = h * 0.45f,
                    endY = h
                )
            )
        }
    }
}

private fun DrawScope.drawGlowOrb(center: Offset, radius: Float, color: Color, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private data class Particle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float,
)
