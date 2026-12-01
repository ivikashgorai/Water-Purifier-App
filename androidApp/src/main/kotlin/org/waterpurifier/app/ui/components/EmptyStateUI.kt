package org.waterpurifier.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmptyStateUI(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onBrowseShop: () -> Unit,
    showPills: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "emptyState")
    
    // Ripple animations (using same logic as SplashScreen for consistency/smoothness)
    val ripple1 = infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart), label = "r1"
    )
    val ripple2 = infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, delayMillis = 1000, easing = LinearEasing), RepeatMode.Restart), label = "r2"
    )

    // Floating icon animation
    val floatAnim = infiniteTransition.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2500, easing = EaseInOutSine), RepeatMode.Reverse), label = "float"
    )

    // Entry animation state
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { startAnim = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 1. Animated Concentric Ripples & Floating Icon
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ripples = listOf(ripple1.value, ripple2.value)
                ripples.forEach { progress ->
                    if (progress > 0f) {
                        drawCircle(
                            color = Color(0xFF0284C7),
                            radius = progress * 110.dp.toPx(),
                            alpha = (1f - progress) * 0.25f,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer {
                        translationY = floatAnim.value
                    }
                    .shadow(16.dp, CircleShape)
                    .background(Color.White, CircleShape),
                shape = CircleShape,
                color = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = Color(0xFF0284C7)
                    )
                    
                    // Small floating badge
                    Icon(
                        Icons.Default.WaterDrop,
                        contentDescription = null,
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = (-12).dp, y = 12.dp)
                            .alpha(0.7f),
                        tint = Color(0xFF38BDF8)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 2. Typography & Entry Animation
        AnimatedVisibility(
            visible = startAnim,
            enter = fadeIn(tween(800)) + slideInVertically(initialOffsetY = { 60 }, animationSpec = tween(800))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                
                Spacer(Modifier.height(48.dp))

                // 3. High-Polish Gradient CTA
                Button(
                    onClick = onBrowseShop,
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(58.dp)
                        .shadow(12.dp, RoundedCornerShape(50), ambientColor = Color(0xFF0284C7))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Browse Catalog",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (showPills) {
                    Spacer(Modifier.height(40.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Purifiers", "Filters", "Spares").forEach { category ->
                            Surface(
                                onClick = onBrowseShop,
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF1F5F9)),
                                shadowElevation = 2.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    category,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
