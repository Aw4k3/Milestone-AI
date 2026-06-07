package com.example.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberIndigo
import com.example.ui.theme.MidnightDark
import kotlin.random.Random

/**
 * Beautiful semi-transparent frosted GlassCard with glowing neon borders
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.15f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp), // Matches rounded-3xl from HTML design
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f) // Frosted white/10 fill
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f),
                            borderColor.copy(alpha = 0.15f),
                            Color.White.copy(alpha = 0.05f)
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(20.dp) // Matches p-5 from HTML design guidelines
        ) {
            content()
        }
    }
}

/**
 * Custom Canvas Progress Ring with dynamic gradients and interactive glow animation
 */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 8.dp,
    ringColorStart: Color = CyberIndigo,
    ringColorEnd: Color = CyberCyan,
    centerContent: @Composable (BoxScope.() -> Unit)? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "RingProgress"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val size = this.size
            val strokeWidthPx = strokeWidth.toPx()
            val diameter = size.minDimension - strokeWidthPx
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Inner track
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidthPx)
            )

            // Active Sweep Progress
            val sweepAngle = animatedProgress * 360f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(ringColorStart, ringColorEnd, ringColorStart),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )
        }

        if (centerContent != null) {
            Box(
                modifier = Modifier.padding(strokeWidth + 4.dp),
                contentAlignment = Alignment.Center,
                content = centerContent
            )
        }
    }
}

/**
 * Star particle background drawn using InfiniteTransition
 */
@Composable
fun ParticleBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "Particles")
    
    // Animate a simple offset clock
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(40000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Tick"
    )

    // Generate fixed randomized stars once
    val particles = remember {
        List(40) {
            Particle(
                xRatio = Random.nextFloat(),
                yRatio = Random.nextFloat(),
                size = Random.nextFloat() * 3f + 1f,
                speed = Random.nextFloat() * 50f + 10f,
                color = if (Random.nextBoolean()) CyberCyan.copy(alpha = 0.6f) else CyberIndigo.copy(alpha = 0.6f)
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightDark)
    ) {
        val width = size.width
        val height = size.height

        // Top-left Violet/Indigo Mesh Blob (opacities matching HTML design)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CyberIndigo.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(0.05f * width, 0.05f * height),
                radius = 0.65f * width
            ),
            center = Offset(0.05f * width, 0.05f * height),
            radius = 0.65f * width
        )

        // Bottom-right Cyan Mesh Blob (opacities matching HTML design)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CyberCyan.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(0.95f * width, 0.90f * height),
                radius = 0.60f * width
            ),
            center = Offset(0.95f * width, 0.90f * height),
            radius = 0.60f * width
        )

        particles.forEach { particle ->
            // Shift position based on tick, wrapping around edges
            val currentY = (particle.yRatio * height - (tick * (particle.speed / 40f))) % height
            val finalY = if (currentY < 0) currentY + height else currentY
            val finalX = particle.xRatio * width

            drawCircle(
                color = particle.color,
                radius = particle.size,
                center = Offset(finalX, finalY)
            )
        }
    }
}

private data class Particle(
    val xRatio: Float,
    val yRatio: Float,
    val size: Float,
    val speed: Float,
    val color: Color
)
