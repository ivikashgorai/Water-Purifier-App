package org.waterpurifier.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.EmptyStateUI
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun WishlistScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onProductClick: (Product) -> Unit,
    onBrowseShop: () -> Unit,
    onGoToCart: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val items = vm.wishlistProducts
    val totalCartItems = vm.cart.sumOf { it.qty }
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
    ) {
        // Sticky Nordic Mineral Header
        Surface(
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 1.dp,
            border = BorderStroke(1.dp, scheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = scheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "My Wishlist",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                        Text(
                            "${items.size} saved ${if (items.size == 1) "item" else "items"}",
                            fontSize = 11.5.sp,
                            color = scheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    onClick = onGoToCart,
                    shape = CircleShape,
                    color = if (totalCartItems > 0) scheme.secondaryContainer else scheme.surfaceVariant,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, if (totalCartItems > 0) scheme.primary else scheme.outline),
                    modifier = Modifier.height(40.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.ShoppingCart,
                            contentDescription = "Cart",
                            tint = if (totalCartItems > 0) scheme.onSecondaryContainer else scheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (totalCartItems > 0) "$totalCartItems" else "Cart",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (totalCartItems > 0) scheme.onSecondaryContainer else scheme.onSurface
                        )
                    }
                }
            }
        }

        if (items.isEmpty()) {
            EmptyStateUI(
                icon = Icons.Default.FavoriteBorder,
                title = "Your wishlist is empty",
                subtitle = "Tap the heart icon on any purifier, filter, or spare part to save it for later.",
                onBrowseShop = onBrowseShop,
                showPills = false,
                ctaLabel = "Explore Products"
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.id }) { product ->
                    val inCartQty = vm.cart.find { it.product.id == product.id }?.qty ?: 0
                    WishlistItemCard(
                        product = product,
                        isApprovedDealer = vm.isApprovedDealer,
                        unitPrice = vm.unitPrice(product),
                        inCartQty = inCartQty,
                        currency = currency,
                        isDark = isDark,
                        onClick = { onProductClick(product) },
                        onRemoveFromWishlist = { vm.toggleWishlist(product) },
                        onMoveToCart = {
                            if (inCartQty == 0) {
                                vm.moveFromWishlistToCart(product)
                            } else {
                                vm.updateCartQty(product.id, 1)
                                vm.successMessage = "Added another ${product.name} to cart"
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WishlistItemCard(
    product: Product,
    isApprovedDealer: Boolean,
    unitPrice: Long,
    inCartQty: Int,
    currency: NumberFormat,
    isDark: Boolean,
    onClick: () -> Unit,
    onRemoveFromWishlist: () -> Unit,
    onMoveToCart: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val outOfStock = product.stock <= 0 || !product.isActive
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.7f),
        label = "wishScale"
    )
    val enterAnim = remember(product.id) { Animatable(0f) }
    LaunchedEffect(product.id) {
        enterAnim.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = scheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = enterAnim.value
                alpha = p
                val s = (0.95f + 0.05f * p) * pressScale
                scaleX = s
                scaleY = s
            }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Image Stage
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.surfaceVariant)
                    .border(1.dp, scheme.outline, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .alpha(if (outOfStock) 0.45f else 1f)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${product.category.uppercase()}${if (product.brand.isNotBlank()) " • ${product.brand}" else ""}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onRemoveFromWishlist,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = "Remove from wishlist",
                            tint = Color(0xFFE11D48),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        currency.format(unitPrice),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )
                    if (isApprovedDealer && product.retailPrice > product.wholesalePrice) {
                        Text(
                            currency.format(product.retailPrice),
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("${product.rating}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = scheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onMoveToCart,
                    enabled = !outOfStock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                ) {
                    Icon(
                        if (inCartQty > 0) Icons.Default.Add else Icons.Default.AddShoppingCart,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            outOfStock -> "Out of Stock"
                            inCartQty > 0 -> "In Cart ($inCartQty) • Add 1"
                            else -> "Move to Cart"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onPrimary
                    )
                }
            }
        }
    }
}
