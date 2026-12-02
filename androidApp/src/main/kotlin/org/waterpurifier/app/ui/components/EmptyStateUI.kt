package org.waterpurifier.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun EmptyStateUI(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onBrowseShop: () -> Unit,
    showPills: Boolean = false,
    ctaLabel: String = "Browse Catalog",
    onCategoryClick: ((String) -> Unit)? = null,
    secondaryContent: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val infiniteTransition = rememberInfiniteTransition(label = "emptyState")

    // Smoothly spaced concentric ripples starting at the outer edge of the emblem
    val ripple1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "r1"
    )
    val ripple2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, delayMillis = 1000, easing = LinearEasing), RepeatMode.Restart),
        label = "r2"
    )
    val ripple3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, delayMillis = 2000, easing = LinearEasing), RepeatMode.Restart),
        label = "r3"
    )

    // Smooth float (in dp), subtle breathing scale, and gentle icon tilt
    val floatDp by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "floatDp"
    )
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(2600, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "breathe"
    )
    val iconTilt by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(3200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "tilt"
    )
    val dropFloatDp by infiniteTransition.animateFloat(
        initialValue = 3f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(tween(2100, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "dropFloat"
    )

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 1. Smoothly Animated Emblem & Concentric Ripples
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startR = 52.dp.toPx()
                val endR = 102.dp.toPx()
                listOf(ripple1, ripple2, ripple3).forEach { progress ->
                    val smoothFade = sin(progress * PI).toFloat().coerceIn(0f, 1f)
                    val radius = startR + (endR - startR) * progress
                    drawCircle(
                        color = scheme.secondary,
                        radius = radius,
                        alpha = smoothFade * 0.24f,
                        style = Stroke(width = (2f - progress * 0.8f).dp.toPx())
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(106.dp)
                    .graphicsLayer {
                        val p = enterProgress.value
                        alpha = p
                        translationY = floatDp.dp.toPx()
                        val s = (0.82f + 0.18f * p) * breatheScale
                        scaleX = s
                        scaleY = s
                    },
                shape = CircleShape,
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 3.dp,
                border = BorderStroke(1.dp, scheme.outline)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    // Inner soft mineral halo ring
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .background(scheme.secondaryContainer.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer { rotationZ = iconTilt },
                            tint = scheme.onSecondaryContainer
                        )
                    }

                    // Floating mineral water-drop accent badge
                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer,
                        border = BorderStroke(1.dp, scheme.outline),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(24.dp)
                            .graphicsLayer { translationY = dropFloatDp.dp.toPx() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.WaterDrop,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = scheme.secondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 2. Typography & CTAs with Smooth Entrance
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                val p = enterProgress.value
                alpha = p
                translationY = (1f - p) * 24.dp.toPx()
            }
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(28.dp))

            Button(
                onClick = onBrowseShop,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(52.dp)
            ) {
                Text(
                    ctaLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimary
                )
            }

            if (secondaryContent != null) {
                Spacer(Modifier.height(14.dp))
                secondaryContent()
            }

            if (showPills) {
                Spacer(Modifier.height(26.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Purifiers", "Filters", "Spares").forEach { category ->
                        Surface(
                            onClick = {
                                if (onCategoryClick != null) onCategoryClick(category) else onBrowseShop()
                            },
                            shape = RoundedCornerShape(50),
                            color = scheme.surface,
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.dp, scheme.outline),
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                category,
                                modifier = Modifier.padding(vertical = 11.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
