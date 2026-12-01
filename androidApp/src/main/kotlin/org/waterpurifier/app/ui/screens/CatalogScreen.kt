package org.waterpurifier.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import java.text.NumberFormat
import java.util.*

private val CATEGORIES = listOf("All", "Purifiers", "Dispensers", "Pumps", "Filters", "Spares")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(vm: AppViewModel, onProductClick: (Product) -> Unit) {
    var isSearchVisible by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = remember(vm.products, search, selectedCategory) {
        vm.products.filter { p ->
            (selectedCategory == "All" || p.category.equals(selectedCategory, ignoreCase = true)) &&
                (search.isBlank() || p.name.contains(search, ignoreCase = true) || p.brand.contains(search, ignoreCase = true))
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Branded Header
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WaterDrop, "Logo", tint = Color(0xFF0284C7), modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("AquaPure", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                Spacer(Modifier.width(4.dp))
                Text("Store", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Color(0xFF334155))
            }
            
            IconButton(
                onClick = { isSearchVisible = !isSearchVisible },
                modifier = Modifier.background(
                    if (isSearchVisible) Color(0xFFE0F2FE) else Color.Transparent,
                    CircleShape
                )
            ) {
                Icon(
                    if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = "Search",
                    tint = if (isSearchVisible) Color(0xFF0284C7) else Color(0xFF334155)
                )
            }
        }

        // Search Bar (Animated)
        AnimatedVisibility(
            visible = isSearchVisible,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                ) {
                    TextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search purifiers, filters...", fontSize = 14.sp, color = Color.Gray) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF0284C7)) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Surface(
                    onClick = { /* Sort Menu */ },
                    modifier = Modifier.size(50.dp),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Tune, null, tint = Color(0xFF475569))
                    }
                }
            }
        }

        // Category Pills
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CATEGORIES.forEach { cat ->
                CategoryPill(
                    label = cat,
                    isSelected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }

        // Product Grid
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No products found", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { product ->
                    val cartItem = vm.cart.find { it.product.id == product.id }
                    ProductCard(
                        product = product,
                        isApprovedDealer = vm.isApprovedDealer,
                        qtyInCart = cartItem?.qty ?: 0,
                        onClick = { onProductClick(product) },
                        onAdd = { vm.addToCart(product) },
                        onRemove = { vm.updateCartQty(product.id, -1) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPill(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(if (isSelected) Color(0xFF0C4A6E) else Color.White, label = "bg")
    val textColor by animateColorAsState(if (isSelected) Color.White else Color(0xFF475569), label = "text")
    val scale by animateFloatAsState(if (isSelected) 1.02f else 1f, label = "scale")

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = CircleShape,
        shadowElevation = if (isSelected) 4.dp else 1.dp,
        modifier = Modifier.height(42.dp).scale(scale),
        border = if (isSelected) null else BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Box(
            modifier = if (isSelected) Modifier.background(
                Brush.linearGradient(listOf(Color(0xFF0C4A6E), Color(0xFF0284C7)))
            ) else Modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 24.dp),
                color = textColor,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    isApprovedDealer: Boolean,
    qtyInCart: Int,
    onClick: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 } }
    
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(Modifier.fillMaxWidth().height(130.dp)) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.White.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                        Text(" ${product.rating}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    }
                }
            }
            
            Spacer(Modifier.height(10.dp))
            Text(
                product.category.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0284C7),
                letterSpacing = 0.8.sp
            )
            Text(
                product.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0F172A),
                maxLines = 2,
                minLines = 2,
                lineHeight = 18.sp,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val price = if (isApprovedDealer) product.wholesalePrice else product.retailPrice
                    Text(
                        currencyFormat.format(price),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    if (isApprovedDealer) {
                        Text(
                            currencyFormat.format(product.retailPrice),
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                AddToCartButton(
                    qty = qtyInCart,
                    onAdd = onAdd,
                    onRemove = onRemove
                )
            }
        }
    }
}

@Composable
private fun AddToCartButton(qty: Int, onAdd: () -> Unit, onRemove: () -> Unit) {
    AnimatedContent(
        targetState = qty > 0,
        transitionSpec = {
            fadeIn() + scaleIn() togetherWith fadeOut() + scaleOut()
        },
        label = "cartButton"
    ) { hasItems ->
        if (hasItems) {
            Surface(
                color = Color(0xFFE0F2FE),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(36.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Remove, null, tint = Color(0xFF0369A1), modifier = Modifier.size(16.dp))
                    }
                    Text("$qty", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1), modifier = Modifier.padding(horizontal = 4.dp))
                    IconButton(onClick = onAdd, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Add, null, tint = Color(0xFF0369A1), modifier = Modifier.size(16.dp))
                    }
                }
            }
        } else {
            val scale by animateFloatAsState(1f, label = "scale")
            Surface(
                onClick = onAdd,
                color = Color(0xFF0284C7),
                shape = CircleShape,
                modifier = Modifier.size(36.dp).scale(scale)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

