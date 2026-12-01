package org.waterpurifier.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import org.waterpurifier.app.model.Product
import org.waterpurifier.app.ui.AppViewModel
import org.waterpurifier.app.ui.screens.*
import org.waterpurifier.app.ui.theme.AquaPureTheme

// Paste your Razorpay Test Key here
private const val RAZORPAY_TEST_KEY = "rzp_test_U6nWaKj7Ctxhj6"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val vm: AppViewModel = viewModel()
            var showSplash by remember { mutableStateOf(true) }

            AquaPureTheme(darkTheme = vm.darkMode) {
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as ComponentActivity).window
                        window.statusBarColor = Color.Transparent.toArgb()
                        WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = !vm.darkMode
                    }
                }
                Crossfade(targetState = showSplash, animationSpec = tween(500), label = "splashTransition") { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        MainRoot(vm = vm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainRoot(vm: AppViewModel) {
    if (vm.currentUser == null) {
        AuthScreen(vm)
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var razorpayRequest by remember { mutableStateOf<Pair<Int, (String) -> Unit>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm.successMessage) {
        vm.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.successMessage = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (selectedProduct == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        icon = { Icon(Icons.Default.Store, null) },
                        label = { Text("Shop") }
                    )
                    NavigationBarItem(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        icon = {
                            BadgedBox(badge = { if (vm.cart.isNotEmpty()) Badge { Text("${vm.cart.size}") } }) {
                                Icon(Icons.Default.ShoppingCart, null)
                            }
                        },
                        label = { Text("Cart") }
                    )
                    NavigationBarItem(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, null) },
                        label = { Text("Orders") }
                    )
                    NavigationBarItem(
                        selected = tab == 3,
                        onClick = { tab = 3 },
                        icon = { Icon(Icons.Default.Build, null) },
                        label = { Text("Service") }
                    )
                    NavigationBarItem(
                        selected = tab == 4,
                        onClick = { tab = 4 },
                        icon = { Icon(Icons.Default.Person, null) },
                        label = { Text("Profile") }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(if (selectedProduct == null) padding else PaddingValues(0.dp))) {
            if (selectedProduct != null) {
                ProductDetailScreen(
                    product = selectedProduct!!,
                    vm = vm,
                    onBack = { selectedProduct = null },
                    onGoToCart = {
                        selectedProduct = null
                        tab = 1
                    }
                )
            } else {
                when (tab) {
                    0 -> CatalogScreen(vm, onProductClick = { selectedProduct = it })
                    1 -> CartCheckoutScreen(
                        vm = vm,
                        onStartRazorpay = { amountPaise, onSuccess ->
                            razorpayRequest = amountPaise to onSuccess
                        },
                        onOrderPlaced = { tab = 2 }, // Switch to Orders tab
                        onBrowseShop = { tab = 0 }
                    )
                    2 -> OrdersScreen(vm, onBrowseShop = { tab = 0 })
                    3 -> ServiceScreen(vm)
                    4 -> ProfileScreen(vm)
                }
            }
        }
    }

    razorpayRequest?.let { (amountPaise, onSuccess) ->
        RazorpayWebViewDialog(
            keyId = RAZORPAY_TEST_KEY,
            amountPaise = amountPaise,
            email = vm.currentUser?.email ?: "",
            phone = vm.currentUser?.phone ?: "",
            onSuccess = { paymentId ->
                razorpayRequest = null
                onSuccess(paymentId)
            },
            onDismiss = { razorpayRequest = null }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RazorpayWebViewDialog(
    keyId: String,
    amountPaise: Int,
    email: String,
    phone: String,
    onSuccess: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize().padding(12.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel Payment") }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            addJavascriptInterface(object {
                                @JavascriptInterface
                                fun onPaymentSuccess(paymentId: String) {
                                    post { onSuccess(paymentId) }
                                }
                                @JavascriptInterface
                                fun onPaymentDismiss() {
                                    post { onDismiss() }
                                }
                            }, "AndroidBridge")

                            val html = """
                                <!DOCTYPE html>
                                <html>
                                <head><meta name="viewport" content="width=device-width, initial-scale=1.0"></head>
                                <body>
                                <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
                                <script>
                                  var options = {
                                    key: "$keyId",
                                    amount: $amountPaise,
                                    currency: "INR",
                                    name: "AquaPure Store",
                                    description: "Water Purifier Order",
                                    prefill: { email: "$email", contact: "$phone" },
                                    handler: function (response) {
                                      AndroidBridge.onPaymentSuccess(response.razorpay_payment_id);
                                    },
                                    modal: {
                                      ondismiss: function () {
                                        AndroidBridge.onPaymentDismiss();
                                      }
                                    }
                                  };
                                  var rzp = new Razorpay(options);
                                  rzp.open();
                                </script>
                                </body>
                                </html>
                            """.trimIndent()
                            loadDataWithBaseURL("https://checkout.razorpay.com", html, "text/html", "UTF-8", null)
                        }
                    }
                )
            }
        }
    }
}
