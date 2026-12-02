package org.waterpurifier.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import org.waterpurifier.app.model.CartItem
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.EmptyStateUI
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CartCheckoutScreen(
    vm: AppViewModel,
    onProceedToCheckout: () -> Unit,
    onBrowseShop: () -> Unit,
    onProductClick: (Product) -> Unit = {},
    onOpenWishlist: () -> Unit = {},
    onCategoryBrowse: ((String) -> Unit)? = null
) {
    var itemPendingRemoval by remember { mutableStateOf<Product?>(null) }
    val total = vm.cart.sumOf { vm.unitPrice(it.product) * it.qty }
    val totalUnits = vm.cart.sumOf { it.qty }
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }

    if (vm.cart.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.ShoppingCart,
            title = "Your cart is empty",
            subtitle = "Add genuine RO purifiers, dispensers, pumps or spares to get started.",
            onBrowseShop = onBrowseShop,
            showPills = true,
            onCategoryClick = onCategoryBrowse,
            secondaryContent = if (vm.wishlistProducts.isNotEmpty()) {
                {
                    Surface(
                        onClick = onOpenWishlist,
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surface,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        shadowElevation = if (isDark) 0.dp else 1.dp,
                        modifier = Modifier.fillMaxWidth(0.76f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "View Wishlist (${vm.wishlistProducts.size} saved)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            } else null
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Cart Header + Wishlist Quick Link
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Shopping Cart",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onBackground
                )
                Text(
                    "${vm.cart.size} ${if (vm.cart.size == 1) "item" else "items"} · $totalUnits ${if (totalUnits == 1) "unit" else "units"}",
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }

            Surface(
                onClick = onOpenWishlist,
                shape = CircleShape,
                color = scheme.surface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, scheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        if (vm.wishlistIds.isNotEmpty()) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Wishlist",
                        tint = if (vm.wishlistIds.isNotEmpty()) Color(0xFFE11D48) else scheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        if (vm.wishlistIds.isNotEmpty()) "Wishlist (${vm.wishlistIds.size})" else "Wishlist",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(vm.cart, key = { it.product.id }) { item ->
                val price = vm.unitPrice(item.product)
                val minQty = if (vm.isApprovedDealer) item.product.minBulkQty else 1
                CartProductCard(
                    item = item,
                    unitPrice = price,
                    minQty = minQty,
                    isApprovedDealer = vm.isApprovedDealer,
                    isWishlisted = vm.isInWishlist(item.product.id),
                    currency = currency,
                    isDark = isDark,
                    onClick = { onProductClick(item.product) },
                    onIncrement = {
                        if (item.product.stock <= 0 || item.qty < item.product.stock) {
                            vm.updateCartQty(item.product.id, 1)
                        }
                    },
                    onDecrement = {
                        if (item.qty <= minQty && !vm.isInWishlist(item.product.id)) {
                            itemPendingRemoval = item.product
                        } else {
                            vm.updateCartQty(item.product.id, -1)
                        }
                    },
                    onToggleWishlist = { vm.toggleWishlist(item.product) },
                    onDelete = {
                        if (!vm.isInWishlist(item.product.id)) {
                            itemPendingRemoval = item.product
                        } else {
                            vm.removeFromCart(item.product.id)
                            vm.successMessage = "${item.product.name} removed from cart"
                        }
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Clean Price Summary Card + Sticky Proceed to Checkout Button
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 1.dp,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtotal ($totalUnits units)", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                    Text(currency.format(total), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Delivery", fontSize = 13.sp, color = scheme.onSurfaceVariant)
                    Text("FREE", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = scheme.secondary)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(scheme.outline)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Total Payable",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    AnimatedContent(
                        targetState = total,
                        transitionSpec = {
                            (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { it / 2 } + fadeOut())
                        },
                        label = "cartTotalAnim"
                    ) { amount ->
                        Text(
                            currency.format(amount),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = onProceedToCheckout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        "Proceed to Checkout",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = scheme.onPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }

    itemPendingRemoval?.let { product ->
        RemoveFromCartWishlistDialog(
            product = product,
            unitPrice = vm.unitPrice(product),
            currency = currency,
            isDark = isDark,
            onMoveToWishlist = {
                vm.addToWishlist(product)
                vm.removeFromCart(product.id)
                itemPendingRemoval = null
            },
            onRemoveOnly = {
                vm.removeFromCart(product.id)
                vm.successMessage = "${product.name} removed from cart"
                itemPendingRemoval = null
            },
            onDismiss = { itemPendingRemoval = null }
        )
    }
}

@Composable
private fun CartProductCard(
    item: CartItem,
    unitPrice: Long,
    minQty: Int,
    isApprovedDealer: Boolean,
    isWishlisted: Boolean,
    currency: NumberFormat,
    isDark: Boolean,
    onClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onToggleWishlist: () -> Unit,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val product = item.product
    val lineTotal = unitPrice * item.qty
    val canIncrement = product.stock <= 0 || item.qty < product.stock

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.7f),
        label = "cartCardScale"
    )
    val enterAnim = remember(product.id) { Animatable(0f) }
    LaunchedEffect(product.id) {
        enterAnim.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
    }

    val heartScale by animateFloatAsState(
        targetValue = if (isWishlisted) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "cartHeart"
    )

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
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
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
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "${product.category.uppercase()}${if (product.brand.isNotBlank()) " • ${product.brand}" else ""}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = scheme.onSurface,
                        maxLines = 2,
                        lineHeight = 19.sp,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${currency.format(unitPrice)} each",
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        if (isApprovedDealer && product.retailPrice > product.wholesalePrice) {
                            Text(
                                currency.format(product.retailPrice),
                                fontSize = 11.sp,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = lineTotal,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "lineSubtotal"
                        ) { subtotal ->
                            Text(
                                currency.format(subtotal),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = scheme.onSurface
                            )
                        }
                        if (product.stock in 1..5) {
                            Text(
                                "Only ${product.stock} left",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(scheme.outline.copy(alpha = 0.7f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.secondaryContainer,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, scheme.outline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = onDecrement,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                if (item.qty <= minQty) Icons.Default.DeleteOutline else Icons.Default.Remove,
                                contentDescription = "Decrease quantity",
                                tint = if (item.qty <= minQty) scheme.error else scheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        AnimatedContent(
                            targetState = item.qty,
                            transitionSpec = {
                                (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                    (slideOutVertically { it / 2 } + fadeOut())
                            },
                            label = "cartQtyAnim"
                        ) { q ->
                            Text(
                                "$q",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = scheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                        IconButton(
                            onClick = onIncrement,
                            enabled = canIncrement,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Increase quantity",
                                tint = if (canIncrement) scheme.onSecondaryContainer else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onToggleWishlist,
                        shape = RoundedCornerShape(10.dp),
                        color = if (isWishlisted) Color(0xFFFFE4E6).copy(alpha = if (isDark) 0.16f else 1f) else scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, if (isWishlisted) Color(0xFFE11D48).copy(alpha = 0.4f) else scheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Add to wishlist",
                                tint = if (isWishlisted) Color(0xFFE11D48) else scheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(15.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale
                                        scaleY = heartScale
                                    }
                            )
                            Text(
                                if (isWishlisted) "Wishlisted" else "Wishlist",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isWishlisted) Color(0xFFE11D48) else scheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = onDelete,
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.errorContainer.copy(alpha = if (isDark) 0.45f else 0.7f),
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete from cart",
                                tint = scheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "Remove",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoveFromCartWishlistDialog(
    product: Product,
    unitPrice: Long,
    currency: NumberFormat,
    isDark: Boolean,
    onMoveToWishlist: () -> Unit,
    onRemoveOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val enterAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterAnim.animateTo(
            1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "dialogHeartPulse")
    val heartPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "pulse"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.65f else 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 12.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = enterAnim.value
                        alpha = p.coerceIn(0f, 1f)
                        val s = 0.88f + 0.12f * p
                        scaleX = s
                        scaleY = s
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .align(Alignment.Center)
                                .graphicsLayer {
                                    scaleX = heartPulse
                                    scaleY = heartPulse
                                }
                                .clip(CircleShape)
                                .background(Color(0xFFFFE4E6).copy(alpha = if (isDark) 0.18f else 1f))
                                .border(1.dp, Color(0xFFE11D48).copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = scheme.surfaceVariant,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Cancel",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Save to wishlist?",
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Move this item to your wishlist so you can find it easily later.",
                            fontSize = 12.5.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, scheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(scheme.surface)
                                    .border(1.dp, scheme.outline, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(5.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    product.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    currency.format(unitPrice),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = scheme.secondary
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onMoveToWishlist,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary
                        ),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Move to Wishlist",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.surfaceVariant,
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Keep",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                            }
                        }

                        Surface(
                            onClick = onRemoveOnly,
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.errorContainer.copy(alpha = if (isDark) 0.45f else 0.75f),
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = scheme.error,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Remove",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
