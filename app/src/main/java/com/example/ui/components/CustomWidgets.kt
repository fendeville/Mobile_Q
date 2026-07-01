package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassyCard(
    modifier: Modifier = Modifier,
    borderBrush: Brush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.05f))
    ),
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = Color.White.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(bgColor)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(32.dp)
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun TicketProgressRing(
    position: Int,
    maxPosition: Int,
    modifier: Modifier = Modifier
) {
    val targetSweep = if (position <= 0) 360f else {
        val safeMax = if (maxPosition <= 0) 1 else maxPosition
        val ratio = (safeMax - position).toFloat() / safeMax.toFloat()
        (ratio * 360f).coerceIn(15f, 360f)
    }

    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "SweepAnimation"
    )

    // Infinite breathing glow scale for when "Your Turn!"
    val infiniteTransition = rememberInfiniteTransition(label = "Pulsing")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ScalePulse"
    )

    val currentStrokeColor = if (position <= 0) GoldAccent else EmeraldPrimary

    Box(
        modifier = modifier
            .size(170.dp)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Pulse ring background
        if (position <= 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            color = GoldAccent.copy(alpha = 0.15f),
                            radius = (size.minDimension / 2f) * pulseScale
                        )
                    }
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeftX = (size.width - diameter) / 2f
            val topLeftY = (size.height - diameter) / 2f

            // Background circle track
            drawCircle(
                color = currentStrokeColor.copy(alpha = 0.1f),
                radius = diameter / 2f,
                style = Stroke(width = strokeWidth)
            )

            // Progress arc
            drawArc(
                color = currentStrokeColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = androidx.compose.ui.geometry.Offset(topLeftX, topLeftY),
                size = androidx.compose.ui.geometry.Size(diameter, diameter)
            )
        }

        // Central text info
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            if (position <= 0) {
                Text(
                    text = "ACTIVE",
                    color = GoldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "YOUR\nTURN",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "POSITION",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "#$position",
                    color = EmeraldPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(2.dp))
                val waitTime = position * 5
                Text(
                    text = "~$waitTime mins",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun LaserQrCode(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Laser")
    val laserYRatio by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LaserAnimation"
    )

    Box(
        modifier = modifier
            .size(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(2.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Draw Mock QR Blocks using Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rows = 9
            val cols = 9
            val blockWidth = size.width / cols
            val blockHeight = size.height / rows

            // Deterministic pseudo-random matrix for nice QR looking blocks
            val qrMap = listOf(
                listOf(1, 1, 1, 1, 1, 1, 1, 0, 1),
                listOf(1, 0, 0, 0, 0, 0, 1, 0, 0),
                listOf(1, 0, 1, 1, 1, 0, 1, 1, 1),
                listOf(1, 0, 1, 1, 1, 0, 1, 0, 1),
                listOf(1, 0, 1, 1, 1, 0, 1, 0, 0),
                listOf(1, 0, 0, 0, 0, 0, 1, 1, 1),
                listOf(1, 1, 1, 1, 1, 1, 1, 0, 1),
                listOf(0, 0, 0, 0, 0, 0, 0, 1, 0),
                listOf(1, 1, 0, 1, 1, 1, 0, 1, 1)
            )

            // Draw primary grid blocks
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val drawBlock = if (r < 4 && c < 4) {
                        // Top-left finder pattern
                        r == 0 || r == 3 || c == 0 || c == 3 || (r == 1.5.toInt() && c == 1.5.toInt())
                    } else if (r < 4 && c >= cols - 4) {
                        // Top-right finder pattern
                        val nc = c - (cols - 4)
                        r == 0 || r == 3 || nc == 0 || nc == 3 || (r == 1.5.toInt() && nc == 1.5.toInt())
                    } else if (r >= rows - 4 && c < 4) {
                        // Bottom-left finder pattern
                        val nr = r - (rows - 4)
                        nr == 0 || nr == 3 || c == 0 || c == 3 || (nr == 1.5.toInt() && c == 1.5.toInt())
                    } else {
                        qrMap[r % qrMap.size][c % qrMap[0].size] == 1
                    }

                    if (drawBlock) {
                        drawRect(
                            color = Color(0xFF0F1A15),
                            topLeft = androidx.compose.ui.geometry.Offset(c * blockWidth + 2f, r * blockHeight + 2f),
                            size = androidx.compose.ui.geometry.Size(blockWidth - 4f, blockHeight - 4f)
                        )
                    }
                }
            }

            // Laser line
            val scanY = laserYRatio * size.height
            drawLine(
                color = GoldAccent,
                start = androidx.compose.ui.geometry.Offset(0f, scanY),
                end = androidx.compose.ui.geometry.Offset(size.width, scanY),
                strokeWidth = 3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
        }
    }
}

@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ButtonGlow")
    val glowProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowProgress"
    )

    val scale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.95f,
        label = "ButtonScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GoldAccent.copy(alpha = glowProgress),
                        EmeraldPrimary.copy(alpha = 1f - glowProgress)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .background(
                brush = Brush.linearGradient(
                    colors = if (enabled) {
                        listOf(EmeraldPrimary, Color(0xFF1E3A8A))
                    } else {
                        listOf(Color.Gray.copy(alpha = 0.5f), Color.DarkGray.copy(alpha = 0.5f))
                    }
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .drawBehind {
                if (enabled) {
                    drawCircle(
                        color = GoldAccent.copy(alpha = 0.15f * glowProgress),
                        radius = size.width * glowProgress,
                        center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                    )
                }
            }
    ) {
        androidx.compose.material3.Button(
            onClick = onClick,
            enabled = enabled,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                contentColor = Color.White,
                disabledContentColor = Color.White.copy(alpha = 0.6f)
            ),
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
