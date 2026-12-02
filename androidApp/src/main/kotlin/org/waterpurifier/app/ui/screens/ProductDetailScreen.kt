package org.waterpurifier.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.util.*

private data class DetailColors(
    val isDark: Boolean,
    val background: Color,
    val barSurface: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val stageTop: Color,
    val stageBottom: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val accentContainer: Color,
    val accentOnContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val successText: Color,
    val successContainer: Color,
    val warningText: Color,
    val warningContainer: Color,
    val dangerText: Color,
    val dangerContainer: Color
)

@Composable
private fun rememberDetailColors(): DetailColors {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val anim = tween<Color>(260, easing = FastOutSlowInEasing)

    val bg by animateColorAsState(scheme.background, anim, label = "dBg")
    val bar by animateColorAsState(scheme.surface, anim, label = "dBar")
    val card by animateColorAsState(scheme.surface, anim, label = "dCard")
    val elev by animateColorAsState(scheme.surfaceVariant, anim, label = "dElev")
    val stTop by animateColorAsState(if (isDark) Color(0xFF1A232E) else Color(0xFFF8FAFC), anim, label = "dStT")
    val stBot by animateColorAsState(if (isDark) Color(0xFF1E2936) else Color(0xFFEFF3F7), anim, label = "dStB")
    val border by animateColorAsState(scheme.outline, anim, label = "dBorder")
    val txtP by animateColorAsState(scheme.onSurface, anim, label = "dTxtP")
    val txtS by animateColorAsState(scheme.onSurfaceVariant, anim, label = "dTxtS")
    val primary by animateColorAsState(scheme.primary, anim, label = "dPri")
    val onPrimary by animateColorAsState(scheme.onPrimary, anim, label = "dOnPri")
    val accent by animateColorAsState(scheme.secondary, anim, label = "dAcc")
    val accCont by animateColorAsState(scheme.primaryContainer, anim, label = "dAccC")
    val accOnC by animateColorAsState(scheme.onPrimaryContainer, anim, label = "dAccOn")
    val secCont by animateColorAsState(scheme.secondaryContainer, anim, label = "dSecC")
    val onSecC by animateColorAsState(scheme.onSecondaryContainer, anim, label = "dOnSec")
    val succT by animateColorAsState(if (isDark) Color(0xFF4ADE80) else Color(0xFF0E7490), anim, label = "dSucT")
    val succC by animateColorAsState(if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF), anim, label = "dSucC")
    val warnT by animateColorAsState(if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309), anim, label = "dWarnT")
    val warnC by animateColorAsState(if (isDark) Color(0xFF3B280D) else Color(0xFFFEF3C7), anim, label = "dWarnC")
    val dangT by animateColorAsState(scheme.error, anim, label = "dDanT")
    val dangC by animateColorAsState(scheme.errorContainer, anim, label = "dDanC")

    return DetailColors(
        isDark = isDark,
        background = bg,
        barSurface = bar,
        cardSurface = card,
        cardElevated = elev,
        stageTop = stTop,
        stageBottom = stBot,
        border = border,
        textPrimary = txtP,
        textSecondary = txtS,
        primary = primary,
        onPrimary = onPrimary,
        accent = accent,
        accentContainer = accCont,
        accentOnContainer = accOnC,
        secondaryContainer = secCont,
        onSecondaryContainer = onSecC,
        successText = succT,
        successContainer = succC,
        warningText = warnT,
        warningContainer = warnC,
        dangerText = dangT,
        dangerContainer = dangC
    )
}

@Composable
fun ProductDetailScreen(
    product: Product,
    vm: AppViewModel,
    onBack: () -> Unit,
    onGoToCart: () -> Unit
) {
    val colors = rememberDetailColors()
    val currencyFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }

    var showZoom by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(product.id) {
        visible = false
        delay(30)
        visible = true
    }

    val cartItem = vm.cart.find { it.product.id == product.id }
    val cartQty = cartItem?.qty ?: 0
    val totalCartItems = vm.cart.sumOf { it.qty }
    val outOfStock = product.stock <= 0 || !product.isActive
    val minQtyForUser = if (vm.isApprovedDealer) product.minBulkQty else 1
    val isWishlisted = vm.isInWishlist(product.id)

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        DetailTopBar(
            category = product.category,
            cartItemCount = totalCartItems,
            isWishlisted = isWishlisted,
            colors = colors,
            onBack = onBack,
            onToggleWishlist = { vm.toggleWishlist(product) },
            onGoToCart = onGoToCart
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Compact Hero Image Showcase
            HeroImageStage(
                product = product,
                isApprovedDealer = vm.isApprovedDealer,
                outOfStock = outOfStock,
                colors = colors,
                onZoom = { showZoom = true }
            )

            // 2. Concise Title, Brand, Rating, Stock & Pricing Card
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(260)) + slideInVertically(initialOffsetY = { 20 }, animationSpec = tween(260))
            ) {
                ProductHeaderAndPriceCard(
                    product = product,
                    isApprovedDealer = vm.isApprovedDealer,
                    outOfStock = outOfStock,
                    cartQty = cartQty,
                    currencyFormat = currencyFormat,
                    colors = colors
                )
            }

            // 3. Slim Unified Key Highlights Bar (3 compact segments, zero big separate boxes)
            val specs = product.specs
            if (specs.isNotEmpty()) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(300, delayMillis = 40)) + slideInVertically(initialOffsetY = { 18 }, animationSpec = tween(300, delayMillis = 40))
                ) {
                    KeyHighlightsBar(
                        specs = specs,
                        colors = colors
                    )
                }
            }

            // 4. Compact About Card (auto-collapses long text with Read more/less)
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(340, delayMillis = 70)) + slideInVertically(initialOffsetY = { 18 }, animationSpec = tween(320, delayMillis = 70))
            ) {
                AboutProductCard(
                    description = product.description,
                    colors = colors
                )
            }

            // 5. Collapsible Technical Specifications (compressed by default, expands on tap)
            if (specs.isNotEmpty()) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(380, delayMillis = 100)) + slideInVertically(initialOffsetY = { 18 }, animationSpec = tween(340, delayMillis = 100))
                ) {
                    ExpandableSpecificationsCard(
                        specs = specs,
                        colors = colors
                    )
                }
            }

            // 6. Collapsible Product Details & Availability (compressed by default, expands on tap)
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(420, delayMillis = 120)) + slideInVertically(initialOffsetY = { 16 }, animationSpec = tween(360, delayMillis = 120))
            ) {
                ExpandableProductInfoCard(
                    product = product,
                    isApprovedDealer = vm.isApprovedDealer,
                    currencyFormat = currencyFormat,
                    colors = colors
                )
            }

            // 7. Slim Inline Trust Strip
            TrustAssuranceStrip(colors = colors)

            Spacer(Modifier.height(2.dp))
        }

        // Concise Amazon/Flipkart-Style Sticky Bottom Action Bar
        DetailBottomActionBar(
            product = product,
            cartQty = cartQty,
            minQtyForUser = minQtyForUser,
            outOfStock = outOfStock,
            unitPrice = vm.unitPrice(product),
            currencyFormat = currencyFormat,
            colors = colors,
            onAddToCart = { vm.addToCart(product) },
            onIncrement = {
                if (product.stock <= 0 || cartQty < product.stock) {
                    vm.updateCartQty(product.id, 1)
                }
            },
            onDecrement = { vm.updateCartQty(product.id, -1) },
            onBuyNowOrGoToCart = {
                if (cartQty == 0) {
                    vm.addToCart(product)
                }
                onGoToCart()
            }
        )
    }

    if (showZoom) {
        ZoomImageDialog(
            product = product,
            colors = colors,
            onDismiss = { showZoom = false }
        )
    }
}

@Composable
private fun DetailTopBar(
    category: String,
    cartItemCount: Int,
    isWishlisted: Boolean,
    colors: DetailColors,
    onBack: () -> Unit,
    onToggleWishlist: () -> Unit,
    onGoToCart: () -> Unit
) {
    val heartScale by animateFloatAsState(
        targetValue = if (isWishlisted) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "detailHeartScale"
    )
    Surface(
        color = colors.barSurface,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = colors.cardElevated,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        category.ifBlank { "Product Details" },
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "AquaPure Verified",
                        fontSize = 10.5.sp,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onToggleWishlist,
                    shape = CircleShape,
                    color = if (isWishlisted) Color(0xFFFFE4E6).copy(alpha = if (colors.isDark) 0.16f else 1f) else colors.cardElevated,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, if (isWishlisted) Color(0xFFE11D48).copy(alpha = 0.45f) else colors.border),
                    modifier = Modifier
                        .size(36.dp)
                        .scale(heartScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle wishlist",
                            tint = if (isWishlisted) Color(0xFFE11D48) else colors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Surface(
                    onClick = onGoToCart,
                    shape = CircleShape,
                    color = if (cartItemCount > 0) colors.secondaryContainer else colors.cardElevated,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, if (cartItemCount > 0) colors.primary else colors.border),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = "Cart",
                            tint = if (cartItemCount > 0) colors.onSecondaryContainer else colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        AnimatedContent(
                            targetState = cartItemCount,
                            transitionSpec = {
                                (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut())
                            },
                            label = "topCartCount"
                        ) { count ->
                            Text(
                                if (count > 0) "$count" else "Cart",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (cartItemCount > 0) colors.onSecondaryContainer else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroImageStage(
    product: Product,
    isApprovedDealer: Boolean,
    outOfStock: Boolean,
    colors: DetailColors,
    onZoom: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "heroGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.26f,
        animationSpec = infiniteRepeatable(tween(2400, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val imgScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "heroScale"
    )

    Surface(
        onClick = onZoom,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .scale(imgScale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.stageTop, colors.stageBottom)))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.accent.copy(alpha = glowAlpha), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.45f
                )
            }

            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .alpha(if (outOfStock) 0.45f else 1f)
            )

            if (isApprovedDealer && product.retailPrice > product.wholesalePrice) {
                val savings = (((product.retailPrice - product.wholesalePrice).toDouble() / product.retailPrice) * 100).toInt()
                Surface(
                    color = colors.successContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        "SAVE $savings%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.successText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else if (product.rating >= 4.6) {
                Surface(
                    color = colors.accentContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.Verified, null, tint = colors.accentOnContainer, modifier = Modifier.size(11.dp))
                        Text(
                            "Top Rated",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentOnContainer
                        )
                    }
                }
            }

            Surface(
                color = if (colors.isDark) Color(0xFF090F1D).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.94f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "${product.rating}",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp
                    )
                }
            }

            Surface(
                color = if (colors.isDark) Color(0xFF090F1D).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ZoomIn, null, tint = colors.accent, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Zoom", color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ProductHeaderAndPriceCard(
    product: Product,
    isApprovedDealer: Boolean,
    outOfStock: Boolean,
    cartQty: Int,
    currencyFormat: NumberFormat,
    colors: DetailColors
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (product.brand.isNotBlank()) {
                        Surface(color = colors.accentContainer, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                product.brand,
                                color = colors.accentOnContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Surface(
                        color = colors.cardElevated,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            product.category,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                val (stockBg, stockFg, stockText) = when {
                    outOfStock -> Triple(colors.dangerContainer, colors.dangerText, "Out of Stock")
                    product.stock <= 5 -> Triple(colors.warningContainer, colors.warningText, "Only ${product.stock} left")
                    else -> Triple(colors.successContainer, colors.successText, "In Stock (${product.stock})")
                }
                Surface(color = stockBg, shape = RoundedCornerShape(50)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.size(6.dp).background(stockFg, CircleShape))
                        Text(stockText, color = stockFg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(
                text = product.name,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                lineHeight = 23.sp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border.copy(alpha = 0.6f))
            )

            if (isApprovedDealer) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            currencyFormat.format(product.wholesalePrice),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        Surface(color = colors.accentContainer, shape = RoundedCornerShape(5.dp)) {
                            Text(
                                "WHOLESALE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accentOnContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (product.retailPrice > product.wholesalePrice) {
                            val savings = (((product.retailPrice - product.wholesalePrice).toDouble() / product.retailPrice) * 100).toInt()
                            Text(
                                "MRP ${currencyFormat.format(product.retailPrice)}",
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                "$savings% OFF",
                                color = colors.successText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Text(
                        "Min bulk order: ${product.minBulkQty} units",
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                currencyFormat.format(product.retailPrice),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = colors.textPrimary
                            )
                            Text(
                                "Incl. of all taxes",
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = cartQty > 0,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut()
                        ) {
                            Surface(
                                color = colors.successContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, null, tint = colors.successText, modifier = Modifier.size(12.dp))
                                    Text(
                                        "$cartQty in Cart",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.successText
                                    )
                                }
                            }
                        }
                    }

                    if (product.wholesalePrice in 1 until product.retailPrice) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.cardElevated)
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Storefront, null, tint = colors.accent, modifier = Modifier.size(13.dp))
                            Text(
                                "Dealer bulk: ${currencyFormat.format(product.wholesalePrice)}/unit (min ${product.minBulkQty})",
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyHighlightsBar(
    specs: Map<String, String>,
    colors: DetailColors
) {
    val priorityOrder = listOf(
        "capacity", "stages", "purification", "warranty",
        "type", "cooling", "taps", "flowRate", "power", "voltage", "pressure", "life", "material", "compatibility"
    )
    val ordered = remember(specs) {
        val prioritized = priorityOrder.mapNotNull { key ->
            specs.entries.find { it.key.equals(key, ignoreCase = true) }
        }
        val remaining = specs.entries.filter { entry ->
            prioritized.none { it.key == entry.key }
        }
        (prioritized + remaining).take(3)
    }

    if (ordered.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ordered.forEachIndexed { index, (key, value) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            specIconForKey(key),
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            formatSpecKey(key),
                            fontSize = 10.sp,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        value,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                if (index < ordered.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .background(colors.border)
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutProductCard(
    description: String,
    colors: DetailColors
) {
    val text = description.ifBlank {
        "High-quality water purification component engineered for pure hydration and long-term reliability."
    }
    var expanded by remember { mutableStateOf(false) }
    val showToggle = text.length > 95

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Info, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(
                        "About this product",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                if (showToggle) {
                    Text(
                        if (expanded) "Less" else "More",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { expanded = !expanded }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = text,
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpandableSpecificationsCard(
    specs: Map<String, String>,
    colors: DetailColors
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "specChevron"
    )
    val specList = specs.entries.toList()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Tune, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(
                        "Technical Specifications",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Surface(
                        color = colors.accentContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            "${specList.size}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentOnContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand specifications",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp).rotate(chevronRot)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    specList.chunked(2).forEach { rowSpecs ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowSpecs.forEach { (key, value) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = colors.cardElevated,
                                    tonalElevation = 0.dp,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            specIconForKey(key),
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Column {
                                            Text(
                                                formatSpecKey(key),
                                                fontSize = 9.5.sp,
                                                color = colors.textSecondary,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                value,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowSpecs.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableProductInfoCard(
    product: Product,
    isApprovedDealer: Boolean,
    currencyFormat: NumberFormat,
    colors: DetailColors
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "infoChevron"
    )

    val rows = buildList {
        if (product.id.isNotBlank()) add("Model / SKU" to product.id.uppercase())
        if (product.brand.isNotBlank()) add("Brand" to product.brand)
        if (product.category.isNotBlank()) add("Category" to product.category)
        add("Availability" to if (product.stock > 0) "${product.stock} units in stock" else "Out of stock")
        add("Rating" to "${product.rating} / 5.0")
        if (isApprovedDealer || product.minBulkQty > 1) {
            add("Min Bulk Order" to "${product.minBulkQty} units")
        }
        if (isApprovedDealer) {
            add("Retail MRP" to currencyFormat.format(product.retailPrice))
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Inventory2, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(
                        "Product Details",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    if (!expanded && product.id.isNotBlank()) {
                        Surface(
                            color = colors.cardElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                product.id.uppercase(),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand product details",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp).rotate(chevronRot)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    rows.forEachIndexed { index, (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontSize = 11.5.sp, color = colors.textSecondary, fontWeight = FontWeight.Medium)
                            Text(value, fontSize = 11.5.sp, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        if (index < rows.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.border.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustAssuranceStrip(colors: DetailColors) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrustItem(Icons.Default.Verified, "Genuine", colors)
            TrustItem(Icons.Default.LocalShipping, "Fast Delivery", colors)
            TrustItem(Icons.Default.SupportAgent, "24/7 Support", colors)
        }
    }
}

@Composable
private fun TrustItem(icon: ImageVector, text: String, colors: DetailColors) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = colors.accent, modifier = Modifier.size(14.dp))
        Text(text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
    }
}

@Composable
private fun DetailBottomActionBar(
    product: Product,
    cartQty: Int,
    minQtyForUser: Int,
    outOfStock: Boolean,
    unitPrice: Long,
    currencyFormat: NumberFormat,
    colors: DetailColors,
    onAddToCart: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onBuyNowOrGoToCart: () -> Unit
) {
    val canIncrement = product.stock <= 0 || cartQty < product.stock

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.barSurface,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Action: "Add to Cart" when 0; morphs smoothly into - [qty] + stepper when added
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = cartQty > 0,
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(initialScale = 0.92f)) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.92f))
                    },
                    label = "detailCartStepper"
                ) { inCart ->
                    if (inCart) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = colors.secondaryContainer,
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.2.dp, colors.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    onClick = onDecrement,
                                    shape = RoundedCornerShape(9.dp),
                                    color = colors.cardSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (cartQty <= minQtyForUser) Icons.Default.DeleteOutline else Icons.Default.Remove,
                                            contentDescription = "Decrease quantity",
                                            tint = if (cartQty <= minQtyForUser) colors.dangerText else colors.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedContent(
                                        targetState = cartQty,
                                        transitionSpec = {
                                            (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                                (slideOutVertically { it / 2 } + fadeOut())
                                        },
                                        label = "bottomQtyDigit"
                                    ) { q ->
                                        Text(
                                            "$q",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        currencyFormat.format(unitPrice * cartQty),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }

                                Surface(
                                    onClick = { if (canIncrement) onIncrement() },
                                    enabled = canIncrement,
                                    shape = RoundedCornerShape(9.dp),
                                    color = colors.primary,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .alpha(if (canIncrement) 1f else 0.45f)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Increase quantity",
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onAddToCart,
                            enabled = !outOfStock,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.3.dp, if (outOfStock) colors.border else colors.primary)
                        ) {
                            Icon(
                                Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                tint = if (outOfStock) colors.textSecondary else colors.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (outOfStock) "Unavailable" else "Add to Cart",
                                color = if (outOfStock) colors.textSecondary else colors.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Right Action: Concise Solid Deep Navy "Buy Now" / "Go to Cart"
            val rightEnabled = !outOfStock || cartQty > 0
            Button(
                onClick = onBuyNowOrGoToCart,
                enabled = rightEnabled,
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledContainerColor = colors.border,
                    disabledContentColor = colors.textSecondary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(13.dp)
            ) {
                AnimatedContent(
                    targetState = cartQty > 0,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "buyOrCartLabel"
                ) { inCart ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            if (inCart) "Go to Cart" else "Buy Now",
                            color = if (rightEnabled) colors.onPrimary else colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                        Icon(
                            if (inCart) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = if (rightEnabled) colors.onPrimary else colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomImageDialog(
    product: Product,
    colors: DetailColors,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050A14).copy(alpha = 0.96f))
                .clickable { onDismiss() }
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            )
            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = colors.cardSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Close zoom", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                color = colors.cardSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    product.name,
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}

private fun formatSpecKey(raw: String): String {
    return when (raw) {
        "maxTDS" -> "Max TDS"
        "pHBoost" -> "pH Boost"
        "oRings" -> "O-Rings"
        else -> raw
            .replaceFirstChar { it.uppercase() }
            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .trim()
    }
}

private fun specIconForKey(raw: String): ImageVector {
    return when (raw.lowercase()) {
        "capacity", "purification", "cooling", "taps" -> Icons.Default.WaterDrop
        "stages", "media", "poresize", "micron", "rejection" -> Icons.Default.Layers
        "warranty", "protection" -> Icons.Default.VerifiedUser
        "power", "voltage", "wattage", "battery", "charging" -> Icons.Default.Bolt
        "flow", "flowrate", "pressure", "lift" -> Icons.Default.Speed
        "life" -> Icons.Default.Schedule
        "compatibility", "fit", "fittings", "connector", "thread", "port", "portsize" -> Icons.Default.Build
        "material", "body", "size", "diameter", "length", "wirelength" -> Icons.Default.Straighten
        else -> Icons.Default.CheckCircleOutline
    }
}
