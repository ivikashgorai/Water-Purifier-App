package org.waterpurifier.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class BubbleSpec(
    val xFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phaseOffset: Float,
    val alpha: Float
)

private val SPLASH_BUBBLES = listOf(
    BubbleSpec(0.14f, 6f, 1.0f, 0.10f, 0.20f),
    BubbleSpec(0.28f, 10f, 0.8f, 0.45f, 0.14f),
    BubbleSpec(0.42f, 5f, 1.2f, 0.72f, 0.22f),
    BubbleSpec(0.60f, 8f, 0.9f, 0.25f, 0.16f),
    BubbleSpec(0.76f, 12f, 0.7f, 0.60f, 0.12f),
    BubbleSpec(0.88f, 6f, 1.1f, 0.88f, 0.18f)
)

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "splashLoop")

    // Staggered concentric water ripples
    val ripple1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple1"
    )
    val ripple2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, delayMillis = 800, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple2"
    )
    val ripple3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, delayMillis = 1600, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple3"
    )

    // Continuous wave & bubble motion
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val bubbleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing), RepeatMode.Restart),
        label = "bubbles"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseGlow"
    )

    // Choreographed entrance animations
    val dropOffsetY = remember { Animatable(-80f) }
    val logoScale = remember { Animatable(0.35f) }
    val logoAlpha = remember { Animatable(0f) }
    val liquidFill = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(28f) }
    val badgeAlpha = remember { Animatable(0f) }
    val progressFill = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Stage 1: Drop falls into center & badge pops with elastic bounce
        launch { logoAlpha.animateTo(1f, tween(450)) }
        launch { dropOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
        launch { logoScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }

        delay(220)
        // Stage 2: Liquid fills inside emblem + smooth loading progress
        launch { liquidFill.animateTo(0.62f, tween(1300, easing = FastOutSlowInEasing)) }
        launch { progressFill.animateTo(1f, tween(1950, easing = FastOutSlowInEasing)) }

        delay(200)
        // Stage 3: Brand wordmark & tagline slide up
        launch { titleAlpha.animateTo(1f, tween(650)) }
        launch { titleOffsetY.animateTo(0f, tween(650, easing = FastOutSlowInEasing)) }

        delay(260)
        launch { badgeAlpha.animateTo(1f, tween(550)) }

        delay(1500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF062338),
                        Color(0xFF0C4A6E),
                        Color(0xFF0284C7),
                        Color(0xFF38BDF8)
                    )
                )
            )
    ) {
        // 1. Ambient rising bubbles & radial glow backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.40f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF7DD3FC).copy(alpha = 0.28f),
                        Color(0xFF0284C7).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = 240.dp.toPx() * pulseGlow
                ),
                radius = 240.dp.toPx() * pulseGlow,
                center = center
            )

            SPLASH_BUBBLES.forEach { b ->
                val t = (bubbleProgress * b.speedFactor + b.phaseOffset) % 1f
                val y = size.height * (1f - t)
                val drift = sin(t * 2.0 * PI + b.phaseOffset * 10.0).toFloat() * 14.dp.toPx()
                val x = size.width * b.xFraction + drift
                val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = Color.White.copy(alpha = b.alpha * fade),
                    radius = b.radiusDp.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }

        // 2. Centered Emblem + Brand Identity (responsive across all screen sizes)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(280.dp)
            ) {
                // Expanding water ripple rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ripples = listOf(ripple1, ripple2, ripple3)
                    ripples.forEach { progress ->
                        val maxRadius = size.minDimension / 2f
                        drawCircle(
                            color = Color.White,
                            radius = 58.dp.toPx() + progress * (maxRadius - 58.dp.toPx()),
                            alpha = (1f - progress) * 0.35f,
                            style = Stroke(width = (2.5f - progress * 1.5f).dp.toPx())
                        )
                    }
                }

                // Frosted outer halo + animated water-filled circular emblem
                Surface(
                    modifier = Modifier
                        .offset { IntOffset(0, dropOffsetY.value.dp.roundToPx()) }
                        .size(128.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .shadow(20.dp, CircleShape, ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF062338)),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(3.dp, Color.White.copy(alpha = 0.65f))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        // Animated rising water wave inside the emblem
                        Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                            val fillTop = size.height * (1f - liquidFill.value)
                            val amp = 5.dp.toPx()
                            val wavePath = Path().apply {
                                moveTo(0f, size.height)
                                lineTo(0f, fillTop)
                                var x = 0f
                                while (x <= size.width) {
                                    val y = fillTop + sin(x * 0.045f + wavePhase * 1.6f) * amp
                                    lineTo(x, y)
                                    x += 6f
                                }
                                lineTo(size.width, size.height)
                                close()
                            }
                            drawPath(
                                path = wavePath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF38BDF8).copy(alpha = 0.22f),
                                        Color(0xFF0284C7).copy(alpha = 0.32f)
                                    )
                                )
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = "AquaPure Logo",
                            modifier = Modifier.size(62.dp),
                            tint = Color(0xFF0284C7)
                        )
                    }
                }
            }

            // Brand Name & Tagline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset { IntOffset(0, titleOffsetY.value.dp.roundToPx()) }
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Aqua",
                        color = Color.White,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Pure",
                        color = Color(0xFFBAE6FD),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Pure Water • Smart Living",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp
                )

                Spacer(Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.alpha(badgeAlpha.value),
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "RO • UV • TDS SMART STORE",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3. Layered Animated Ocean Waves at Bottom
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(135.dp)
        ) {
            val w = size.width
            val h = size.height

            fun drawWave(baseY: Float, amp: Float, freq: Float, phaseShift: Float, color: Color) {
                val path = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w) {
                        val y = baseY + sin(x * freq + wavePhase + phaseShift) * amp
                        lineTo(x, y)
                        x += 6f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path, color)
            }

            drawWave(h - 68.dp.toPx(), 16.dp.toPx(), 0.008f, 0f, Color.White.copy(alpha = 0.10f))
            drawWave(h - 50.dp.toPx(), 14.dp.toPx(), 0.011f, 1.8f, Color.White.copy(alpha = 0.16f))
            drawWave(h - 32.dp.toPx(), 10.dp.toPx(), 0.014f, 3.4f, Color.White.copy(alpha = 0.24f))
        }

        // 4. Smooth Animated Progress Pill & Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFill.value)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFBAE6FD), Color.White)
                            )
                        )
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Preparing pure water catalog...",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                modifier = Modifier.alpha(badgeAlpha.value)
            )
        }
    }
}
