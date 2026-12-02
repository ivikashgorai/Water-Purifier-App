package org.waterpurifier.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme
import java.text.NumberFormat
import java.util.*

private data class CategoryMeta(
    val name: String,
    val icon: ImageVector
)

private val CATEGORY_ITEMS = listOf(
    CategoryMeta("All", Icons.Default.GridView),
    CategoryMeta("Purifiers", Icons.Default.WaterDrop),
    CategoryMeta("Dispensers", Icons.Default.LocalDrink),
    CategoryMeta("Pumps", Icons.Default.ElectricBolt),
    CategoryMeta("Filters", Icons.Default.FilterAlt),
    CategoryMeta("Spares", Icons.Default.Build)
)

private enum class PriceBracket(
    val label: String,
    val shortLabel: String,
    val min: Long?,
    val max: Long?
) {
    ALL("Any Price", "Any", null, null),
    UNDER_1K("Under ₹1,000", "< ₹1K", 0L, 999L),
    RANGE_1K_5K("₹1,000 – ₹5,000", "₹1K–5K", 1000L, 5000L),
    RANGE_5K_15K("₹5,000 – ₹15,000", "₹5K–15K", 5001L, 15000L),
    ABOVE_15K("Above ₹15,000", "₹15K+", 15001L, null),
    CUSTOM("Custom", "Custom", null, null)
}

private enum class SortOption(val label: String, val icon: ImageVector) {
    FEATURED("Featured", Icons.Default.AutoAwesome),
    PRICE_LOW_HIGH("Price: Low → High", Icons.Default.ArrowUpward),
    PRICE_HIGH_LOW("Price: High → Low", Icons.Default.ArrowDownward),
    RATING_HIGH_LOW("Top Rated", Icons.Default.Star),
    NAME_AZ("Name: A – Z", Icons.AutoMirrored.Filled.Sort)
}

private data class CatalogFilterState(
    val category: String = "All",
    val priceBracket: PriceBracket = PriceBracket.ALL,
    val customMin: String = "",
    val customMax: String = "",
    val selectedBrands: Set<String> = emptySet(),
    val minRating: Double = 0.0,
    val inStockOnly: Boolean = false,
    val sortOption: SortOption = SortOption.FEATURED
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (category != "All") count++
            if (priceBracket != PriceBracket.ALL) count++
            if (selectedBrands.isNotEmpty()) count += selectedBrands.size
            if (minRating > 0.0) count++
            if (inStockOnly) count++
            if (sortOption != SortOption.FEATURED) count++
            return count
        }

    val hasAnyFilter: Boolean
        get() = activeFilterCount > 0
}

private data class ShopColors(
    val isDark: Boolean,
    val background: Color,
    val headerSurface: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val imageStageTop: Color,
    val imageStageBottom: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val accentContainer: Color,
    val accentOnContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val heroGradient: List<Color>,
    val sheetSurface: Color,
    val successText: Color,
    val successContainer: Color,
    val warningText: Color,
    val warningContainer: Color
)

@Composable
private fun rememberShopColors(): ShopColors {
    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val animSpec = tween<Color>(durationMillis = 280, easing = FastOutSlowInEasing)

    val bg by animateColorAsState(scheme.background, animSpec, label = "bg")
    val header by animateColorAsState(scheme.surface, animSpec, label = "header")
    val card by animateColorAsState(scheme.surface, animSpec, label = "card")
    val elevated by animateColorAsState(scheme.surfaceVariant, animSpec, label = "elev")
    val stageTop by animateColorAsState(if (isDark) Color(0xFF1A232E) else Color(0xFFF8FAFC), animSpec, label = "stageT")
    val stageBottom by animateColorAsState(if (isDark) Color(0xFF1E2936) else Color(0xFFEFF3F7), animSpec, label = "stageB")
    val border by animateColorAsState(scheme.outline, animSpec, label = "border")
    val borderStrong by animateColorAsState(scheme.primary, animSpec, label = "borderS")
    val textPri by animateColorAsState(scheme.onSurface, animSpec, label = "txtP")
    val textSec by animateColorAsState(scheme.onSurfaceVariant, animSpec, label = "txtS")
    val primary by animateColorAsState(scheme.primary, animSpec, label = "primary")
    val onPrimary by animateColorAsState(scheme.onPrimary, animSpec, label = "onPrimary")
    val accent by animateColorAsState(scheme.secondary, animSpec, label = "accent")
    val accentContainer by animateColorAsState(scheme.primaryContainer, animSpec, label = "accentCont")
    val accentOnContainer by animateColorAsState(scheme.onPrimaryContainer, animSpec, label = "accentOnC")
    val secondaryContainer by animateColorAsState(scheme.secondaryContainer, animSpec, label = "secCont")
    val onSecondaryContainer by animateColorAsState(scheme.onSecondaryContainer, animSpec, label = "onSecCont")
    val sheetSurface by animateColorAsState(scheme.surface, animSpec, label = "sheetBg")
    val successTxt by animateColorAsState(if (isDark) Color(0xFF4ADE80) else Color(0xFF0E7490), animSpec, label = "succTxt")
    val successCont by animateColorAsState(if (isDark) Color(0xFF13313B) else Color(0xFFECFEFF), animSpec, label = "succCont")
    val warnTxt by animateColorAsState(if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309), animSpec, label = "warnTxt")
    val warnCont by animateColorAsState(if (isDark) Color(0xFF3B280D) else Color(0xFFFEF3C7), animSpec, label = "warnCont")

    return ShopColors(
        isDark = isDark,
        background = bg,
        headerSurface = header,
        cardSurface = card,
        cardElevated = elevated,
        imageStageTop = stageTop,
        imageStageBottom = stageBottom,
        border = border,
        borderStrong = borderStrong,
        textPrimary = textPri,
        textSecondary = textSec,
        primary = primary,
        onPrimary = onPrimary,
        accent = accent,
        accentContainer = accentContainer,
        accentOnContainer = accentOnContainer,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        heroGradient = listOf(Color(0xFF0F2942), Color(0xFF164E63)),
        sheetSurface = sheetSurface,
        successText = successTxt,
        successContainer = successCont,
        warningText = warnTxt,
        warningContainer = warnCont
    )
}

private fun applyFilters(
    products: List<Product>,
    search: String,
    filters: CatalogFilterState,
    unitPrice: (Product) -> Long
): List<Product> {
    val minCustom = filters.customMin.toLongOrNull()
    val maxCustom = filters.customMax.toLongOrNull()

    val filtered = products.filter { p ->
        val matchesCategory = filters.category == "All" ||
            p.category.equals(filters.category, ignoreCase = true)

        val matchesSearch = search.isBlank() ||
            p.name.contains(search, ignoreCase = true) ||
            p.brand.contains(search, ignoreCase = true) ||
            p.category.contains(search, ignoreCase = true)

        val price = unitPrice(p)
        val matchesPrice = when (filters.priceBracket) {
            PriceBracket.ALL -> true
            PriceBracket.CUSTOM -> {
                (minCustom == null || price >= minCustom) &&
                    (maxCustom == null || price <= maxCustom)
            }
            else -> {
                val minOk = filters.priceBracket.min?.let { price >= it } ?: true
                val maxOk = filters.priceBracket.max?.let { price <= it } ?: true
                minOk && maxOk
            }
        }

        val matchesBrand = filters.selectedBrands.isEmpty() ||
            filters.selectedBrands.any { it.equals(p.brand, ignoreCase = true) }

        val matchesRating = p.rating >= filters.minRating
        val matchesStock = !filters.inStockOnly || p.stock > 0

        matchesCategory && matchesSearch && matchesPrice && matchesBrand && matchesRating && matchesStock
    }

    return when (filters.sortOption) {
        SortOption.FEATURED -> filtered
        SortOption.PRICE_LOW_HIGH -> filtered.sortedBy { unitPrice(it) }
        SortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { unitPrice(it) }
        SortOption.RATING_HIGH_LOW -> filtered.sortedByDescending { it.rating }
        SortOption.NAME_AZ -> filtered.sortedBy { it.name.lowercase() }
    }
}

@Composable
fun CatalogScreen(
    vm: AppViewModel,
    onProductClick: (Product) -> Unit,
    onOpenWishlist: () -> Unit = {},
    initialCategory: String = "All"
) {
    val colors = rememberShopColors()
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    var isSearchVisible by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var filterState by remember { mutableStateOf(CatalogFilterState(category = initialCategory)) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showQuickFilters by remember { mutableStateOf(false) }

    LaunchedEffect(initialCategory) {
        if (initialCategory != "All") {
            filterState = filterState.copy(category = initialCategory)
        }
    }

    LaunchedEffect(isSearchVisible) {
        if (isSearchVisible) {
            delay(120)
            runCatching { searchFocusRequester.requestFocus() }
        } else {
            focusManager.clearFocus()
        }
    }

    val availableBrands = remember(vm.products) {
        vm.products
            .mapNotNull { it.brand.takeIf { b -> b.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }
    }

    val categoryCounts = remember(vm.products) {
        val grouped = vm.products.groupingBy { it.category }.eachCount()
        mapOf("All" to vm.products.size) + grouped
    }

    val filteredProducts = remember(vm.products, search, filterState, vm.isApprovedDealer) {
        applyFilters(vm.products, search, filterState) { vm.unitPrice(it) }
    }

    val showScrollToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Concise Seamless Header + Sleek Capsule Search Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)
            ) {
                ShopTopHeader(
                    colors = colors,
                    isApprovedDealer = vm.isApprovedDealer,
                    isSearchVisible = isSearchVisible,
                    hasActiveSearch = search.isNotBlank(),
                    wishlistCount = vm.wishlistIds.size,
                    onOpenWishlist = onOpenWishlist,
                    onToggleSearch = { isSearchVisible = !isSearchVisible }
                )

                AnimatedVisibility(
                    visible = isSearchVisible,
                    enter = expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(200)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeOut(tween(150))
                ) {
                    Box(modifier = Modifier.padding(top = 8.dp)) {
                        ExpandableSearchBox(
                            search = search,
                            onSearchChange = { search = it },
                            colors = colors,
                            focusRequester = searchFocusRequester
                        )
                    }
                }
            }

            // Product Grid with Single Compact Filter Bar + Expandable Categories & Price
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 84.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Unified Concise Filter Row + Expandable Categories & Price Panel
                item(key = "quick_filter_hub", span = { GridItemSpan(2) }) {
                    CompactFilterSection(
                        colors = colors,
                        filterState = filterState,
                        categoryCounts = categoryCounts,
                        expanded = showQuickFilters,
                        hasSearchOrFilters = filterState.hasAnyFilter || search.isNotBlank(),
                        onToggleExpanded = { showQuickFilters = !showQuickFilters },
                        onSelectCategory = { cat ->
                            filterState = filterState.copy(category = cat)
                        },
                        onSelectPriceBracket = { bracket ->
                            filterState = filterState.copy(
                                priceBracket = if (filterState.priceBracket == bracket && bracket != PriceBracket.ALL) {
                                    PriceBracket.ALL
                                } else {
                                    bracket
                                },
                                customMin = "",
                                customMax = ""
                            )
                        },
                        onOpenFilters = { showFilterSheet = true },
                        onResetAll = {
                            search = ""
                            filterState = CatalogFilterState()
                        }
                    )
                }

                if (filteredProducts.isEmpty()) {
                    item(key = "empty_catalog", span = { GridItemSpan(2) }) {
                        CatalogEmptyState(
                            colors = colors,
                            hasFilters = filterState.hasAnyFilter || search.isNotBlank(),
                            onReset = {
                                search = ""
                                filterState = CatalogFilterState()
                            }
                        )
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        val cartItem = vm.cart.find { it.product.id == product.id }
                        ProductCard(
                            product = product,
                            colors = colors,
                            isApprovedDealer = vm.isApprovedDealer,
                            qtyInCart = cartItem?.qty ?: 0,
                            isWishlisted = vm.isInWishlist(product.id),
                            onClick = { onProductClick(product) },
                            onToggleWishlist = { vm.toggleWishlist(product) },
                            onAdd = { vm.addToCart(product) },
                            onRemove = { vm.updateCartQty(product.id, -1) }
                        )
                    }
                }
            }
        }

        // Scroll-to-Top Floating Pill
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn() + scaleIn(initialScale = 0.85f) + slideInVertically { it / 2 },
            exit = fadeOut() + scaleOut(targetScale = 0.85f) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
        ) {
            Surface(
                onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                shape = CircleShape,
                tonalElevation = 0.dp,
                shadowElevation = 2.dp,
                color = colors.primary,
                modifier = Modifier.height(42.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top", tint = colors.onPrimary, modifier = Modifier.size(18.dp))
                    Text("Top", color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterAndSortBottomSheet(
            initialState = filterState,
            products = vm.products,
            availableBrands = availableBrands,
            unitPrice = { vm.unitPrice(it) },
            searchQuery = search,
            colors = colors,
            onApply = { updated ->
                filterState = updated
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun ShopTopHeader(
    colors: ShopColors,
    isApprovedDealer: Boolean,
    isSearchVisible: Boolean,
    hasActiveSearch: Boolean,
    wishlistCount: Int,
    onOpenWishlist: () -> Unit,
    onToggleSearch: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "logoPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "pulse"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .scale(pulseScale)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(colors.heroGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.WaterDrop,
                    contentDescription = "AquaPure Logo",
                    tint = Color(0xFFECFEFF),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "AquaPure",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Store",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (isApprovedDealer) "Wholesale Partner Catalog" else "Smart Hydration & Spares",
                        fontSize = 10.5.sp,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isApprovedDealer) {
                        Surface(
                            color = colors.accentContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "DEALER",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accentOnContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        // Top-Right Action Cluster: Wishlist + Search Toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box {
                Surface(
                    onClick = onOpenWishlist,
                    shape = CircleShape,
                    color = if (wishlistCount > 0) colors.secondaryContainer else colors.cardSurface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, if (wishlistCount > 0) colors.primary.copy(alpha = 0.45f) else colors.border),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (wishlistCount > 0) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (wishlistCount > 0) Color(0xFFE11D48) else colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (wishlistCount > 0) {
                    Surface(
                        color = colors.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                    ) {
                        Text(
                            "$wishlistCount",
                            color = colors.onPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Top-Right Animated Search Toggle
            val searchBtnBg by animateColorAsState(
                targetValue = if (isSearchVisible) colors.secondaryContainer else colors.cardSurface,
                animationSpec = tween(220),
                label = "searchToggleBg"
            )
            val searchBtnBorder by animateColorAsState(
                targetValue = if (isSearchVisible || hasActiveSearch) colors.primary else colors.border,
                animationSpec = tween(220),
                label = "searchToggleBorder"
            )
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val btnScale by animateFloatAsState(
                targetValue = if (isPressed) 0.90f else 1f,
                animationSpec = spring(dampingRatio = 0.6f),
                label = "searchToggleScale"
            )

            Box(modifier = Modifier.scale(btnScale)) {
                Surface(
                    onClick = onToggleSearch,
                    interactionSource = interactionSource,
                    shape = CircleShape,
                    color = searchBtnBg,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, searchBtnBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = isSearchVisible,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.65f) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(targetScale = 0.65f) + fadeOut(tween(140)))
                            },
                            label = "searchIconMorph"
                        ) { open ->
                            Icon(
                                imageVector = if (open) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (open) "Close search" else "Open search",
                                tint = if (open || hasActiveSearch) colors.primary else colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (!isSearchVisible && hasActiveSearch) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(9.dp)
                            .background(colors.accent, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableSearchBox(
    search: String,
    onSearchChange: (String) -> Unit,
    colors: ShopColors,
    focusRequester: FocusRequester
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.borderStrong else colors.border,
        animationSpec = tween(220),
        label = "searchBorder"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        shape = CircleShape,
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        border = BorderStroke(if (isFocused) 1.4.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = "Search",
                tint = if (isFocused) colors.accent else colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (search.isEmpty()) {
                    Text(
                        "Search purifiers, brands, spares...",
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = search,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            AnimatedVisibility(
                visible = search.isNotEmpty(),
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                IconButton(
                    onClick = { onSearchChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactFilterSection(
    colors: ShopColors,
    filterState: CatalogFilterState,
    categoryCounts: Map<String, Int>,
    expanded: Boolean,
    hasSearchOrFilters: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectPriceBracket: (PriceBracket) -> Unit,
    onOpenFilters: () -> Unit,
    onResetAll: () -> Unit
) {
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "chevronRot"
    )
    val priceTag = if (filterState.priceBracket == PriceBracket.CUSTOM) {
        formatCustomRangeLabel(filterState.customMin, filterState.customMax)
    } else {
        filterState.priceBracket.shortLabel
    }
    val hasQuickSelection = filterState.category != "All" || filterState.priceBracket != PriceBracket.ALL
    val activeFilterCount = filterState.activeFilterCount

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Single Compact Control Row (Zero extra whitespace, no "52 Products" clutter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onToggleExpanded,
                shape = RoundedCornerShape(12.dp),
                color = if (expanded || hasQuickSelection) colors.secondaryContainer else colors.cardSurface,
                tonalElevation = 0.dp,
                shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                border = BorderStroke(
                    1.dp,
                    if (expanded || hasQuickSelection) colors.primary.copy(alpha = 0.45f) else colors.border
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Category,
                        contentDescription = null,
                        tint = if (expanded || hasQuickSelection) colors.onSecondaryContainer else colors.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        if (hasQuickSelection) "${filterState.category} • $priceTag" else "Categories & Price",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (expanded || hasQuickSelection) colors.onSecondaryContainer else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle categories & price",
                        tint = if (expanded || hasQuickSelection) colors.onSecondaryContainer else colors.textSecondary,
                        modifier = Modifier.size(16.dp).rotate(chevronRot)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(
                    visible = hasSearchOrFilters,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Text(
                        "Reset",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetAll)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                val hasActiveFilters = activeFilterCount > 0
                Surface(
                    onClick = onOpenFilters,
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasActiveFilters) colors.secondaryContainer else colors.cardSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                    border = BorderStroke(1.dp, if (hasActiveFilters) colors.primary else colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Filter and sort",
                            tint = if (hasActiveFilters) colors.onSecondaryContainer else colors.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            if (hasActiveFilters) "Filter ($activeFilterCount)" else "Filter & Sort",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasActiveFilters) colors.onSecondaryContainer else colors.textPrimary
                        )
                    }
                }
            }
        }

        // Expandable Category & Price Panel (hidden by default)
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.85f)) + fadeIn(),
            exit = shrinkVertically(spring(dampingRatio = 0.85f)) + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.cardSurface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 3x2 Category Bento Grid (counts kept inside category filter)
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        CATEGORY_ITEMS.chunked(3).forEach { rowCategories ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                rowCategories.forEach { meta ->
                                    val count = categoryCounts[meta.name] ?: 0
                                    CategoryBentoCard(
                                        meta = meta,
                                        count = count,
                                        isSelected = filterState.category == meta.name,
                                        colors = colors,
                                        onClick = { onSelectCategory(meta.name) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.border.copy(alpha = 0.7f))
                    )

                    // Wrapped Price Brackets (no sliding)
                    WrapRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalGap = 7.dp,
                        verticalGap = 7.dp
                    ) {
                        PriceBracket.entries.filter { it != PriceBracket.CUSTOM }.forEach { bracket ->
                            PriceBracketPill(
                                label = bracket.shortLabel,
                                isSelected = filterState.priceBracket == bracket,
                                colors = colors,
                                onClick = { onSelectPriceBracket(bracket) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBentoCard(
    meta: CategoryMeta,
    count: Int,
    isSelected: Boolean,
    colors: ShopColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isSelected -> 1.02f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "catScale"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) colors.onPrimary else colors.accent,
        animationSpec = tween(220),
        label = "catIconColor"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) colors.onPrimary else colors.textPrimary,
        animationSpec = tween(220),
        label = "catLabelColor"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) colors.primary else colors.cardElevated,
        tonalElevation = 0.dp,
        border = if (isSelected) null else BorderStroke(1.dp, colors.border),
        shadowElevation = if (isSelected && !colors.isDark) 2.dp else 0.dp,
        modifier = modifier
            .height(60.dp)
            .scale(scale)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = meta.icon,
                        contentDescription = meta.name,
                        tint = iconColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) colors.onPrimary.copy(alpha = 0.2f) else colors.accentContainer
                    ) {
                        Text(
                            "$count",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.onPrimary else colors.accentOnContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = meta.name,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PriceBracketPill(
    label: String,
    isSelected: Boolean,
    colors: ShopColors,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "priceScale"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) colors.onPrimary else colors.textPrimary,
        label = "priceText"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isSelected) colors.primary else colors.cardElevated,
        tonalElevation = 0.dp,
        border = if (isSelected) null else BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .height(33.dp)
            .scale(scale)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    colors: ShopColors,
    isApprovedDealer: Boolean,
    qtyInCart: Int,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "cardScale"
    )
    val outOfStock = product.stock <= 0
    val enterProgress = remember(product.id) { Animatable(0f) }
    LaunchedEffect(product.id) {
        enterProgress.animateTo(1f, animationSpec = tween(240, easing = FastOutSlowInEasing))
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = colors.cardSurface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, if (qtyInCart > 0) colors.primary.copy(alpha = 0.55f) else colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = enterProgress.value
                alpha = p
                val s = (0.94f + 0.06f * p) * cardScale
                scaleX = s
                scaleY = s
            }
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(listOf(colors.imageStageTop, colors.imageStageBottom))
                    )
            ) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .alpha(if (outOfStock) 0.45f else 1f)
                )

                if (outOfStock) {
                    Surface(
                        color = colors.warningContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    ) {
                        Text(
                            "OUT OF STOCK",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.warningText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                } else if (isApprovedDealer && product.retailPrice > product.wholesalePrice) {
                    val offPct = (((product.retailPrice - product.wholesalePrice).toDouble() / product.retailPrice) * 100).toInt()
                    Surface(
                        color = colors.successContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    ) {
                        Text(
                            "-$offPct%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.successText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                } else if (product.stock in 1..5) {
                    Surface(
                        color = colors.warningContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    ) {
                        Text(
                            "${product.stock} left",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.warningText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    color = if (colors.isDark) Color(0xFF090F1D).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.5.dp, colors.border),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            "${product.rating}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                }

                // Bottom-Right Wishlist Heart Toggle
                val heartScale by animateFloatAsState(
                    targetValue = if (isWishlisted) 1.15f else 1f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                    label = "cardHeartScale"
                )
                Surface(
                    onClick = onToggleWishlist,
                    shape = CircleShape,
                    color = if (colors.isDark) Color(0xFF090F1D).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.94f),
                    tonalElevation = 0.dp,
                    border = BorderStroke(
                        0.8.dp,
                        if (isWishlisted) Color(0xFFE11D48).copy(alpha = 0.5f) else colors.border
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .scale(heartScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle wishlist",
                            tint = if (isWishlisted) Color(0xFFE11D48) else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.category.uppercase(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.accent,
                    letterSpacing = 0.7.sp,
                    maxLines = 1
                )
                if (product.brand.isNotBlank()) {
                    Text("•", fontSize = 9.sp, color = colors.textSecondary)
                    Text(
                        text = product.brand,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(3.dp))
            Text(
                text = product.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 2,
                minLines = 2,
                lineHeight = 18.sp,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    val price = if (isApprovedDealer) product.wholesalePrice else product.retailPrice
                    Text(
                        currencyFormat.format(price),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                    if (isApprovedDealer && product.retailPrice > product.wholesalePrice) {
                        Text(
                            currencyFormat.format(product.retailPrice),
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                AddToCartButton(
                    qty = qtyInCart,
                    enabled = !outOfStock,
                    colors = colors,
                    onAdd = onAdd,
                    onRemove = onRemove
                )
            }
        }
    }
}

@Composable
private fun AddToCartButton(
    qty: Int,
    enabled: Boolean,
    colors: ShopColors,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    AnimatedContent(
        targetState = qty > 0,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f)) togetherWith
                (fadeOut(tween(150)) + scaleOut(targetScale = 0.8f))
        },
        label = "cartButton"
    ) { hasItems ->
        if (hasItems) {
            Surface(
                color = colors.secondaryContainer,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                modifier = Modifier.height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 3.dp)
                ) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Remove one",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    AnimatedContent(
                        targetState = qty,
                        transitionSpec = {
                            (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { it / 2 } + fadeOut())
                        },
                        label = "qtyNum"
                    ) { count ->
                        Text(
                            "$count",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    IconButton(onClick = onAdd, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add one",
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                onClick = { if (enabled) onAdd() },
                enabled = enabled,
                color = colors.primary,
                tonalElevation = 0.dp,
                shape = CircleShape,
                modifier = Modifier
                    .size(34.dp)
                    .alpha(if (enabled) 1f else 0.4f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add to cart",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogEmptyState(
    colors: ShopColors,
    hasFilters: Boolean,
    onReset: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "emptyCatalog")
    val ripple by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple"
    )
    val floatY by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "float"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(130.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = colors.accent,
                    radius = ripple * 60.dp.toPx(),
                    alpha = (1f - ripple) * 0.3f,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Surface(
                shape = CircleShape,
                color = colors.cardSurface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer { translationY = floatY }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "No matching products",
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (hasFilters) {
                "Try adjusting your price bracket, brand selection, or clearing active filters."
            } else {
                "Products will appear here once catalog sync finishes."
            },
            fontSize = 13.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )

        if (hasFilters) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onReset,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier.height(44.dp)
            ) {
                Icon(Icons.Default.Refresh, null, tint = colors.onPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset All Filters", color = colors.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun FilterAndSortBottomSheet(
    initialState: CatalogFilterState,
    products: List<Product>,
    availableBrands: List<Pair<String, Int>>,
    unitPrice: (Product) -> Long,
    searchQuery: String,
    colors: ShopColors,
    onApply: (CatalogFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(initialState) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    val previewCount = remember(products, searchQuery, draft) {
        applyFilters(products, searchQuery, draft, unitPrice).size
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(200)),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(150))
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = colors.sheetSurface,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = if (colors.isDark) 0.dp else 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .fillMaxHeight(0.86f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.border)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Tune, null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(
                                        "Filter & Sort",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        "$previewCount matching items",
                                        fontSize = 12.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }

                            AnimatedVisibility(visible = draft.hasAnyFilter) {
                                TextButton(onClick = { draft = CatalogFilterState() }) {
                                    Text("Reset All", color = colors.accent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.border.copy(alpha = 0.7f))
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            SheetSectionTitle("Category", colors)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CATEGORY_ITEMS.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { cat ->
                                            val selected = draft.category == cat.name
                                            SheetSelectPill(
                                                label = cat.name,
                                                icon = cat.icon,
                                                selected = selected,
                                                colors = colors,
                                                onClick = { draft = draft.copy(category = cat.name) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            SheetSectionTitle("Price Range", colors)
                            WrapRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalGap = 8.dp,
                                verticalGap = 8.dp
                            ) {
                                PriceBracket.entries.filter { it != PriceBracket.CUSTOM }.forEach { bracket ->
                                    PriceBracketPill(
                                        label = bracket.label,
                                        isSelected = draft.priceBracket == bracket,
                                        colors = colors,
                                        onClick = {
                                            draft = draft.copy(
                                                priceBracket = bracket,
                                                customMin = "",
                                                customMax = ""
                                            )
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PriceInputField(
                                    label = "Min ₹",
                                    placeholder = "e.g. 500",
                                    value = draft.customMin,
                                    onValueChange = { value ->
                                        val clean = value.filter { it.isDigit() }
                                        val nextBracket = if (clean.isNotEmpty() || draft.customMax.isNotEmpty()) {
                                            PriceBracket.CUSTOM
                                        } else {
                                            PriceBracket.ALL
                                        }
                                        draft = draft.copy(customMin = clean, priceBracket = nextBracket)
                                    },
                                    colors = colors,
                                    modifier = Modifier.weight(1f)
                                )
                                PriceInputField(
                                    label = "Max ₹",
                                    placeholder = "e.g. 15000",
                                    value = draft.customMax,
                                    onValueChange = { value ->
                                        val clean = value.filter { it.isDigit() }
                                        val nextBracket = if (clean.isNotEmpty() || draft.customMin.isNotEmpty()) {
                                            PriceBracket.CUSTOM
                                        } else {
                                            PriceBracket.ALL
                                        }
                                        draft = draft.copy(customMax = clean, priceBracket = nextBracket)
                                    },
                                    colors = colors,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (availableBrands.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SheetSectionTitle("Brand", colors)
                                    if (draft.selectedBrands.isNotEmpty()) {
                                        Text(
                                            "Clear (${draft.selectedBrands.size})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.accent,
                                            modifier = Modifier.clickable { draft = draft.copy(selectedBrands = emptySet()) }
                                        )
                                    }
                                }
                                WrapRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalGap = 8.dp,
                                    verticalGap = 8.dp
                                ) {
                                    availableBrands.forEach { (brand, count) ->
                                        val selected = brand in draft.selectedBrands
                                        PriceBracketPill(
                                            label = "$brand ($count)",
                                            isSelected = selected,
                                            colors = colors,
                                            onClick = {
                                                val updated = if (selected) {
                                                    draft.selectedBrands - brand
                                                } else {
                                                    draft.selectedBrands + brand
                                                }
                                                draft = draft.copy(selectedBrands = updated)
                                            }
                                        )
                                    }
                                }
                            }

                            SheetSectionTitle("Minimum Rating", colors)
                            val ratingOptions = listOf(0.0 to "Any", 4.3 to "4.3★+", 4.5 to "4.5★+", 4.7 to "4.7★+")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ratingOptions.forEach { (value, label) ->
                                    val selected = draft.minRating == value
                                    SheetSelectPill(
                                        label = label,
                                        icon = if (value > 0.0) Icons.Default.Star else Icons.Default.AllInclusive,
                                        selected = selected,
                                        colors = colors,
                                        onClick = { draft = draft.copy(minRating = value) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            SheetSectionTitle("Sort Order", colors)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SortOption.entries.chunked(2).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { opt ->
                                            SheetSelectPill(
                                                label = opt.label,
                                                icon = opt.icon,
                                                selected = draft.sortOption == opt,
                                                colors = colors,
                                                onClick = { draft = draft.copy(sortOption = opt) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { draft = draft.copy(inStockOnly = !draft.inStockOnly) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "In Stock Only",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            "Hide currently unavailable items",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Switch(
                                        checked = draft.inStockOnly,
                                        onCheckedChange = { draft = draft.copy(inStockOnly = it) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.border.copy(alpha = 0.7f))
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text("Cancel", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                            }

                            Button(
                                onClick = { onApply(draft) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                AnimatedContent(
                                    targetState = previewCount,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "applyCount"
                                ) { count ->
                                    Text(
                                        "Show $count ${if (count == 1) "Product" else "Products"}",
                                        color = colors.onPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceInputField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    colors: ShopColors,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.accent else colors.border,
        animationSpec = tween(200),
        label = "priceInputBorder"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardElevated,
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) colors.accent else colors.textSecondary
            )
            Spacer(Modifier.height(2.dp))
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 14.sp, color = colors.textSecondary.copy(alpha = 0.7f))
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
        }
    }
}

@Composable
private fun WrapRow(
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 8.dp,
    verticalGap: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val hGapPx = horizontalGap.roundToPx()
        val vGapPx = verticalGap.roundToPx()
        val maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE

        val rows = mutableListOf<List<Placeable>>()
        val rowWidths = mutableListOf<Int>()
        val rowHeights = mutableListOf<Int>()

        var currentRow = mutableListOf<Placeable>()
        var currentWidth = 0
        var currentHeight = 0

        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        measurables.forEach { measurable ->
            val placeable = measurable.measure(childConstraints)
            val neededWidth = if (currentRow.isEmpty()) placeable.width else currentWidth + hGapPx + placeable.width
            if (currentRow.isNotEmpty() && neededWidth > maxWidth) {
                rows.add(currentRow)
                rowWidths.add(currentWidth)
                rowHeights.add(currentHeight)
                currentRow = mutableListOf(placeable)
                currentWidth = placeable.width
                currentHeight = placeable.height
            } else {
                currentRow.add(placeable)
                currentWidth = neededWidth
                currentHeight = maxOf(currentHeight, placeable.height)
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            rowWidths.add(currentWidth)
            rowHeights.add(currentHeight)
        }

        val totalWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else (rowWidths.maxOrNull() ?: 0)
        val totalHeight = if (rows.isEmpty()) 0 else rowHeights.sum() + vGapPx * (rows.size - 1)

        layout(
            width = totalWidth.coerceIn(constraints.minWidth, constraints.maxWidth),
            height = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
        ) {
            var y = 0
            rows.forEachIndexed { index, row ->
                var x = 0
                row.forEach { placeable ->
                    placeable.placeRelative(x, y)
                    x += placeable.width + hGapPx
                }
                y += rowHeights[index] + vGapPx
            }
        }
    }
}

@Composable
private fun SheetSectionTitle(title: String, colors: ShopColors) {
    Text(
        title,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        color = colors.textPrimary,
        letterSpacing = 0.3.sp
    )
}

@Composable
private fun SheetSelectPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    colors: ShopColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "sheetPillScale"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.primary else colors.cardElevated,
        tonalElevation = 0.dp,
        border = if (selected) null else BorderStroke(1.dp, colors.border),
        modifier = modifier
            .height(42.dp)
            .scale(scale)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) colors.onPrimary else colors.accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.onPrimary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCustomRangeLabel(min: String, max: String): String {
    return when {
        min.isNotBlank() && max.isNotBlank() -> "₹$min – ₹$max"
        min.isNotBlank() -> "₹$min+"
        max.isNotBlank() -> "Up to ₹$max"
        else -> "Custom ₹"
    }
}
