package org.waterpurifier.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.waterpurifier.app.fcm.AppMessagingService
import org.waterpurifier.app.model.Order
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.components.RazorpayLaunchRequest
import org.waterpurifier.app.ui.components.launchRazorpaySdkCheckout
import org.waterpurifier.app.ui.components.parseRazorpayError
import org.waterpurifier.app.ui.screens.*
import org.waterpurifier.app.ui.theme.AquaPureTheme
import org.waterpurifier.app.ui.theme.LocalIsDarkTheme

// Paste your Razorpay Key here
private const val RAZORPAY_KEY = "rzp_test_U6nWaKj7Ctxhj6"

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    private var pendingPaymentSuccess: ((String) -> Unit)? = null
    private var pendingPaymentError: ((String) -> Unit)? = null
    private var notificationNavTab by mutableIntStateOf(-1)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission granted or denied; AppMessagingService checks before notify() */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Checkout.preload(applicationContext)
        requestNotificationPermissionIfNeeded()
        handleNotificationIntent(intent)

        val vm = ViewModelProvider(this)[AppViewModel::class.java]
        lifecycleScope.launch {
            vm.pushAlerts.collect { alert ->
                AppMessagingService.showNotification(
                    context = this@MainActivity,
                    title = alert.title,
                    body = alert.body,
                    routeTab = alert.routeTab
                )
            }
        }

        setContent {
            var showSplash by remember { mutableStateOf(true) }

            AquaPureTheme(darkTheme = vm.darkMode) {
                val view = LocalView.current
                if (!view.isInEditMode) {
                    val isDarkTopChrome = vm.darkMode || showSplash || vm.currentUser == null
                    SideEffect {
                        val window = (view.context as ComponentActivity).window
                        window.statusBarColor = Color.Transparent.toArgb()
                        WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = !isDarkTopChrome
                    }
                }
                Crossfade(targetState = showSplash, animationSpec = tween(500), label = "splashTransition") { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        MainRoot(
                            vm = vm,
                            requestedTab = notificationNavTab,
                            onConsumeRequestedTab = { notificationNavTab = -1 },
                            onStartRazorpay = { req ->
                                pendingPaymentSuccess = req.onSuccess
                                pendingPaymentError = { msg -> vm.errorMessage = msg }
                                launchRazorpaySdkCheckout(
                                    activity = this@MainActivity,
                                    keyId = RAZORPAY_KEY,
                                    request = req,
                                    onSdkStartError = { err ->
                                        pendingPaymentSuccess = null
                                        pendingPaymentError = null
                                        vm.errorMessage = err
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val targetTab = intent?.getIntExtra(AppMessagingService.EXTRA_NAV_TAB, -1) ?: -1
        if (targetTab in 0..4) {
            notificationNavTab = targetTab
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        runOnUiThread {
            val finalId = razorpayPaymentId?.takeIf { it.isNotBlank() }
                ?: paymentData?.paymentId?.takeIf { it.isNotBlank() }
                ?: "pay_${System.currentTimeMillis()}"
            val onSuccess = pendingPaymentSuccess
            pendingPaymentSuccess = null
            pendingPaymentError = null
            onSuccess?.invoke(finalId)
        }
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        runOnUiThread {
            val msg = parseRazorpayError(code, response)
            val onError = pendingPaymentError
            pendingPaymentSuccess = null
            pendingPaymentError = null
            onError?.invoke(msg)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainRoot(
    vm: AppViewModel,
    requestedTab: Int = -1,
    onConsumeRequestedTab: () -> Unit = {},
    onStartRazorpay: (RazorpayLaunchRequest) -> Unit
) {
    if (vm.currentUser == null) {
        AuthScreen(vm)
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedOrder by remember { mutableStateOf<Order?>(null) }
    var showWishlist by remember { mutableStateOf(false) }
    var showCheckout by remember { mutableStateOf(false) }
    var showServiceHistory by remember { mutableStateOf(false) }
    var showUserInfo by remember { mutableStateOf(false) }
    var showSavedAddresses by remember { mutableStateOf(false) }
    var showReferral by remember { mutableStateOf(false) }
    var shopCategory by remember { mutableStateOf("All") }

    LaunchedEffect(requestedTab) {
        if (requestedTab in 0..4) {
            selectedProduct = null
            selectedOrder = null
            showWishlist = false
            showCheckout = false
            showServiceHistory = false
            showUserInfo = false
            showSavedAddresses = false
            showReferral = false
            tab = requestedTab
            onConsumeRequestedTab()
        }
    }

    val liveSelectedOrder = selectedOrder?.let { sel ->
        vm.orders.find { it.id == sel.id } ?: sel
    }

    var activeToast by remember { mutableStateOf<String?>(null) }
    var toastIsError by remember { mutableStateOf(false) }
    var toastVisible by remember { mutableStateOf(false) }
    var toastTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(vm.successMessage) {
        vm.successMessage?.let { msg ->
            activeToast = msg
            toastIsError = false
            toastVisible = true
            toastTick++
            vm.successMessage = null
        }
    }

    LaunchedEffect(vm.errorMessage) {
        vm.errorMessage?.let { msg ->
            activeToast = msg
            toastIsError = true
            toastVisible = true
            toastTick++
            vm.errorMessage = null
        }
    }

    LaunchedEffect(toastTick) {
        if (toastTick > 0) {
            delay(2300)
            toastVisible = false
        }
    }

    val showBottomBar = selectedProduct == null && liveSelectedOrder == null && !showWishlist && !showCheckout && !showServiceHistory && !showUserInfo && !showSavedAddresses && !showReferral
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (showBottomBar) {
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
            } else {
                WindowInsets(0, 0, 0, 0)
            },
            bottomBar = {
                FloatingAquaPureBottomBar(
                    visible = showBottomBar && !isImeVisible,
                    selectedTab = tab,
                    cartCount = vm.cart.size,
                    onSelectTab = { tab = it }
                )
            }
        ) { padding ->
        val contentModifier = if (showBottomBar) {
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        } else {
            Modifier.fillMaxSize()
        }
        Box(contentModifier) {
            when {
                selectedProduct != null -> {
                    ProductDetailScreen(
                        product = selectedProduct!!,
                        vm = vm,
                        onBack = { selectedProduct = null },
                        onGoToCart = {
                            selectedProduct = null
                            selectedOrder = null
                            showWishlist = false
                            showCheckout = false
                            tab = 1
                        }
                    )
                }
                liveSelectedOrder != null -> {
                    OrderDetailScreen(
                        order = liveSelectedOrder,
                        vm = vm,
                        onBack = { selectedOrder = null },
                        onProductClick = { selectedProduct = it }
                    )
                }
                showWishlist -> {
                    WishlistScreen(
                        vm = vm,
                        onBack = { showWishlist = false },
                        onProductClick = { selectedProduct = it },
                        onBrowseShop = {
                            showWishlist = false
                            showCheckout = false
                            showServiceHistory = false
                            tab = 0
                        },
                        onGoToCart = {
                            showWishlist = false
                            showCheckout = false
                            showServiceHistory = false
                            tab = 1
                        }
                    )
                }
                showServiceHistory -> {
                    ServiceHistoryScreen(
                        vm = vm,
                        onBack = { showServiceHistory = false },
                        onBookServiceClick = {
                            showServiceHistory = false
                            tab = 3
                        }
                    )
                }
                showUserInfo -> {
                    UserInfoScreen(
                        vm = vm,
                        onBack = { showUserInfo = false }
                    )
                }
                showSavedAddresses -> {
                    SavedAddressesScreen(
                        vm = vm,
                        onBack = { showSavedAddresses = false }
                    )
                }
                showReferral -> {
                    ReferralScreen(
                        vm = vm,
                        onBack = { showReferral = false }
                    )
                }
                showCheckout -> {
                    CheckoutScreen(
                        vm = vm,
                        onBack = { showCheckout = false },
                        onStartRazorpay = onStartRazorpay,
                        onOrderPlaced = {
                            showCheckout = false
                            selectedOrder = null
                            showServiceHistory = false
                            tab = 2
                        }
                    )
                }
                else -> {
                    when (tab) {
                        0 -> CatalogScreen(
                            vm = vm,
                            onProductClick = { selectedProduct = it },
                            onOpenWishlist = { showWishlist = true },
                            initialCategory = shopCategory
                        )
                        1 -> CartCheckoutScreen(
                            vm = vm,
                            onProceedToCheckout = { showCheckout = true },
                            onBrowseShop = {
                                shopCategory = "All"
                                tab = 0
                            },
                            onProductClick = { selectedProduct = it },
                            onOpenWishlist = { showWishlist = true },
                            onCategoryBrowse = { cat ->
                                shopCategory = cat
                                tab = 0
                            }
                        )
                        2 -> OrdersScreen(
                            vm = vm,
                            onBrowseShop = { tab = 0 },
                            onOrderClick = { selectedOrder = it }
                        )
                        3 -> ServiceScreen(
                            vm = vm,
                            onOpenHistory = { showServiceHistory = true }
                        )
                        4 -> ProfileScreen(
                            vm = vm,
                            onOpenOrders = { tab = 2 },
                            onOpenWishlist = { showWishlist = true },
                            onOpenServiceHistory = { showServiceHistory = true },
                            onOpenUserInfo = { showUserInfo = true },
                            onOpenSavedAddresses = { showSavedAddresses = true },
                            onOpenReferral = { showReferral = true }
                        )
                    }
                }
            }
        }
    }

        // Animated Floating Toast Card (Nordic Mineral)
        AnimatedFeedbackBanner(
            message = activeToast,
            isError = toastIsError,
            visible = toastVisible,
            toastTick = toastTick,
            isOnCartTab = selectedProduct == null && liveSelectedOrder == null && !showWishlist && !showCheckout && !showServiceHistory && !showUserInfo && !showSavedAddresses && tab == 1,
            isOnWishlistScreen = selectedProduct == null && liveSelectedOrder == null && !showServiceHistory && !showUserInfo && !showSavedAddresses && showWishlist,
            onViewCart = {
                toastVisible = false
                selectedProduct = null
                selectedOrder = null
                showWishlist = false
                showCheckout = false
                showServiceHistory = false
                showUserInfo = false
                showSavedAddresses = false
                tab = 1
            },
            onViewWishlist = {
                toastVisible = false
                selectedProduct = null
                selectedOrder = null
                showCheckout = false
                showServiceHistory = false
                showUserInfo = false
                showSavedAddresses = false
                showWishlist = true
            },
            onDismiss = { toastVisible = false },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun AnimatedFeedbackBanner(
    message: String?,
    isError: Boolean,
    visible: Boolean,
    toastTick: Int,
    isOnCartTab: Boolean,
    isOnWishlistScreen: Boolean,
    onViewCart: () -> Unit,
    onViewWishlist: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val iconScale = remember { Animatable(0.75f) }

    LaunchedEffect(toastTick) {
        if (toastTick > 0) {
            iconScale.snapTo(0.65f)
            iconScale.animateTo(
                1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    AnimatedVisibility(
        visible = visible && !message.isNullOrBlank(),
        enter = slideInVertically(
            initialOffsetY = { -it - 24 },
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(tween(200)) + scaleIn(initialScale = 0.94f),
        exit = slideOutVertically(
            targetOffsetY = { -it - 24 },
            animationSpec = tween(180)
        ) + fadeOut(tween(160)),
        modifier = modifier
    ) {
        val text = message ?: ""
        val isWishlistMsg = !isError && text.contains("wishlist", ignoreCase = true)
        val isCartMsg = !isError && text.contains("cart", ignoreCase = true)
        val isRemovedMsg = text.contains("removed", ignoreCase = true)

        val badgeBg = when {
            isError -> scheme.errorContainer
            isWishlistMsg && !isRemovedMsg -> Color(0xFFFFE4E6).copy(alpha = if (isDark) 0.2f else 1f)
            isCartMsg -> scheme.secondaryContainer
            else -> scheme.primaryContainer
        }
        val badgeTint = when {
            isError -> scheme.error
            isWishlistMsg && !isRemovedMsg -> Color(0xFFE11D48)
            isCartMsg -> scheme.onSecondaryContainer
            else -> scheme.onPrimaryContainer
        }
        val badgeIcon = when {
            isError -> Icons.Default.ErrorOutline
            isWishlistMsg -> Icons.Default.Favorite
            isCartMsg -> Icons.Default.ShoppingBag
            else -> Icons.Default.CheckCircle
        }

        Surface(
            onClick = onDismiss,
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 6.dp,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .scale(iconScale.value)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(17.dp)
                    )
                }

                AnimatedContent(
                    targetState = text,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    modifier = Modifier.weight(1f),
                    label = "toastText"
                ) { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }

                if (isCartMsg && !isOnCartTab) {
                    Surface(
                        onClick = onViewCart,
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.primary,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            "Cart",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else if (isWishlistMsg && !isRemovedMsg && !isOnWishlistScreen) {
                    Surface(
                        onClick = onViewWishlist,
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.secondaryContainer,
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            "View",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private data class NavTabMeta(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabMeta(0, "Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    NavTabMeta(1, "Cart", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    NavTabMeta(2, "Orders", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    NavTabMeta(3, "Service", Icons.Filled.HomeRepairService, Icons.Outlined.HomeRepairService),
    NavTabMeta(4, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
private fun FloatingAquaPureBottomBar(
    visible: Boolean,
    selectedTab: Int,
    cartCount: Int,
    onSelectTab: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it + 32 },
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { it + 32 },
            animationSpec = tween(160)
        ) + fadeOut(tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = scheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 10.dp,
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                @Suppress("DEPRECATION")
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    val slotWidth = maxWidth / NAV_TABS.size
                    val pillOffset by animateDpAsState(
                        targetValue = slotWidth * selectedTab,
                        animationSpec = spring(
                            dampingRatio = 0.74f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "floatingNavPillOffset"
                    )
                    val indicatorColor = if (isDark) Color(0xFF16324A) else Color(0xFFE0F2FE)

                    // Smooth sliding Nordic Mineral pill indicator
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        NAV_TABS.forEach { tabMeta ->
                            val isSelected = selectedTab == tabMeta.index
                            val itemTint by animateColorAsState(
                                targetValue = when {
                                    isSelected && isDark -> Color(0xFF38BDF8)
                                    isSelected -> Color(0xFF0F2942)
                                    isDark -> Color(0xFF94A3B8)
                                    else -> Color(0xFF64748B)
                                },
                                animationSpec = tween(200),
                                label = "navTint_${tabMeta.index}"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.12f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.52f,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "navScale_${tabMeta.index}"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelectTab(tabMeta.index) }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = if (isSelected) tabMeta.selectedIcon else tabMeta.unselectedIcon,
                                        contentDescription = tabMeta.label,
                                        tint = itemTint,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .scale(iconScale)
                                    )
                                    if (tabMeta.index == 1 && cartCount > 0) {
                                        val badgeBg = if (isDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
                                        val badgeFg = if (isDark) Color(0xFF082F49) else Color.White
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 7.dp, y = (-4).dp)
                                                .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                                .clip(CircleShape)
                                                .background(badgeBg)
                                                .padding(horizontal = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (cartCount > 9) "9+" else "$cartCount",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeFg,
                                                lineHeight = 9.sp
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(2.dp))

                                Text(
                                    text = tabMeta.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = itemTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
