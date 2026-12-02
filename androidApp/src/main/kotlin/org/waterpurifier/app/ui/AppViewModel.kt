package org.waterpurifier.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import org.waterpurifier.app.data.FirebaseRepository
import org.waterpurifier.app.model.*

class AppViewModel : ViewModel() {
    private val repo = FirebaseRepository()

    var currentUser by mutableStateOf<UserProfile?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
    var successMessage by mutableStateOf<String?>(null)
    var darkMode by mutableStateOf(false)

    var products by mutableStateOf<List<Product>>(emptyList())
        private set
    var cart by mutableStateOf<List<CartItem>>(emptyList())
        private set
    var wishlistIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var savedAddresses by mutableStateOf<List<SavedAddress>>(emptyList())
        private set
    var selectedAddressId by mutableStateOf<String?>(null)
    var orders by mutableStateOf<List<Order>>(emptyList())
        private set
    var bookings by mutableStateOf<List<ServiceBooking>>(emptyList())
        private set
    var referrals by mutableStateOf<List<ReferralRecord>>(emptyList())
        private set
    var addressSuggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var mapSearchResults by mutableStateOf<List<GeocodedAddress>>(emptyList())
        private set

    private val _pushAlerts = MutableSharedFlow<PushAlert>(extraBufferCapacity = 32)
    val pushAlerts: SharedFlow<PushAlert> = _pushAlerts.asSharedFlow()

    private var profileReg: ListenerRegistration? = null
    private var wishlistReg: ListenerRegistration? = null
    private var addressesReg: ListenerRegistration? = null
    private var productsReg: ListenerRegistration? = null
    private var ordersReg: ListenerRegistration? = null
    private var bookingsReg: ListenerRegistration? = null
    private var notificationsReg: ListenerRegistration? = null
    private var referralsReg: ListenerRegistration? = null

    private var profileBaselineLoaded = false
    private var knownDealerStatus: String? = null
    private var knownUserRole: String? = null
    private var knownReferralCredits: Long? = null

    private var ordersBaselineLoaded = false
    private val knownOrderStatuses = mutableMapOf<String, String>()
    private val knownOrderPaymentStatuses = mutableMapOf<String, String>()

    private var bookingsBaselineLoaded = false
    private val knownBookingStatuses = mutableMapOf<String, String>()

    private val deliveredNotificationIds = mutableSetOf<String>()

    init {
        val uid = repo.currentUid()
        if (uid != null) {
            attachUserListeners(uid)
        }
    }

    val isApprovedDealer: Boolean
        get() = currentUser?.role == "dealer" && currentUser?.dealerStatus == "approved"

    val wishlistProducts: List<Product>
        get() = products.filter { it.id in wishlistIds }

    val selectedAddress: SavedAddress?
        get() = savedAddresses.find { it.id == selectedAddressId } ?: savedAddresses.firstOrNull()

    fun isInWishlist(productId: String): Boolean = productId in wishlistIds

    fun unitPrice(p: Product): Long = if (isApprovedDealer) p.wholesalePrice else p.retailPrice

    fun signIn(email: String, password: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMessage = "Please enter a valid email address."
            return
        }
        if (password.isBlank()) {
            errorMessage = "Please enter your password."
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            successMessage = null
            repo.signIn(cleanEmail, password)
                .onSuccess { user -> attachUserListeners(user.uid) }
                .onFailure { errorMessage = it.localizedMessage ?: "Sign in failed" }
            isLoading = false
        }
    }

    fun sendPasswordReset(email: String, onSent: () -> Unit = {}) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMessage = "Please enter a valid email address to reset your password."
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            successMessage = null
            repo.sendPasswordResetEmail(cleanEmail)
                .onSuccess {
                    successMessage = "Password reset link sent to $cleanEmail. Check your inbox or spam folder."
                    onSent()
                }
                .onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Could not send password reset email."
                }
            isLoading = false
        }
    }

    fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        businessName: String = "",
        referralCode: String = ""
    ) {
        val digitsOnlyPhone = phone.filter { it.isDigit() }
        val validationError = when {
            name.isBlank() -> "Please enter your full name."
            digitsOnlyPhone.length < 10 -> "Please enter a valid 10-digit phone number."
            role == "dealer" && businessName.isBlank() -> "Please enter your business name."
            password.length < 6 -> "Password must be at least 6 characters."
            else -> null
        }
        if (validationError != null) {
            errorMessage = validationError
            return
        }

        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            val emailCheck = repo.validateEmailForSignUp(email)
            val validEmail = emailCheck.getOrElse { err ->
                errorMessage = err.message ?: "Please enter a valid email address."
                isLoading = false
                return@launch
            }
            repo.signUp(
                name = name,
                email = validEmail,
                phone = digitsOnlyPhone.takeLast(10),
                password = password,
                role = role,
                businessName = businessName,
                address = "",
                referralCodeInput = referralCode
            )
                .onSuccess { user ->
                    successMessage = if (user.referralCredits > 0L) {
                        "Account created! ₹${user.referralCredits} referral bonus added!"
                    } else {
                        "Account created!"
                    }
                    attachUserListeners(user.uid)
                    if (user.referralCredits > 0L) {
                        _pushAlerts.tryEmit(
                            PushAlert(
                                title = "Welcome! ₹${user.referralCredits} Bonus Credited",
                                body = "Referral code ${user.referredByCode} applied. Use your wallet credit at checkout!",
                                routeTab = 4
                            )
                        )
                    } else if (role == "dealer") {
                        _pushAlerts.tryEmit(
                            PushAlert(
                                title = "Dealer Application Submitted",
                                body = "Your wholesale dealer request for ${businessName.trim()} is pending admin approval.",
                                routeTab = 4
                            )
                        )
                    } else {
                        _pushAlerts.tryEmit(
                            PushAlert(
                                title = "Welcome to AquaPure!",
                                body = "Your account is active. Share your referral code (${user.referralCode}) to earn ₹200!",
                                routeTab = 0
                            )
                        )
                    }
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Registration failed" }
            isLoading = false
        }
    }

    fun signOut() {
        removeAllListeners()
        resetAlertBaselines()
        repo.signOut()
        currentUser = null
        cart = emptyList()
        wishlistIds = emptySet()
        savedAddresses = emptyList()
        selectedAddressId = null
        orders = emptyList()
        bookings = emptyList()
        referrals = emptyList()
    }

    private fun removeAllListeners() {
        profileReg?.remove()
        wishlistReg?.remove()
        addressesReg?.remove()
        productsReg?.remove()
        ordersReg?.remove()
        bookingsReg?.remove()
        notificationsReg?.remove()
        referralsReg?.remove()
    }

    private fun resetAlertBaselines() {
        profileBaselineLoaded = false
        knownDealerStatus = null
        knownUserRole = null
        knownReferralCredits = null
        ordersBaselineLoaded = false
        knownOrderStatuses.clear()
        knownOrderPaymentStatuses.clear()
        bookingsBaselineLoaded = false
        knownBookingStatuses.clear()
        deliveredNotificationIds.clear()
    }

    private fun attachUserListeners(uid: String) {
        removeAllListeners()
        resetAlertBaselines()
        repo.syncFcmToken(uid)

        profileReg = repo.listenUserProfile(uid) { profile ->
            if (!profileBaselineLoaded) {
                knownDealerStatus = profile.dealerStatus
                knownUserRole = profile.role
                knownReferralCredits = profile.referralCredits
                profileBaselineLoaded = true
            } else {
                val prevCredits = knownReferralCredits ?: 0L
                if (profile.referralCredits > prevCredits) {
                    val gained = profile.referralCredits - prevCredits
                    _pushAlerts.tryEmit(
                        PushAlert(
                            title = "Referral Wallet Credited! +₹$gained",
                            body = "Your AquaPure referral balance is now ₹${profile.referralCredits}.",
                            routeTab = 4
                        )
                    )
                }
                knownReferralCredits = profile.referralCredits
                if (profile.dealerStatus != knownDealerStatus) {
                    val newStatus = profile.dealerStatus
                    knownDealerStatus = newStatus
                    val biz = profile.businessName.ifBlank { profile.name.ifBlank { "Your business" } }
                    val (title, body, tab) = when (newStatus.lowercase()) {
                        "approved" -> Triple(
                            "Dealer Account Approved!",
                            "Welcome $biz! Wholesale dealer pricing is now unlocked in the Shop.",
                            0
                        )
                        "rejected" -> Triple(
                            "Dealer Application Update",
                            "Your dealer application for $biz was rejected. Please contact support for details.",
                            4
                        )
                        "pending" -> Triple(
                            "Dealer Status Updated",
                            "Your dealer verification for $biz is under review.",
                            4
                        )
                        else -> Triple(
                            "Dealer Status Updated",
                            "Your dealer account status is now $newStatus.",
                            4
                        )
                    }
                    _pushAlerts.tryEmit(PushAlert(title, body, tab))
                }
                if (profile.role != knownUserRole) {
                    knownUserRole = profile.role
                    _pushAlerts.tryEmit(
                        PushAlert(
                            title = "Account Role Updated",
                            body = "Your AquaPure account role is now ${profile.role}.",
                            routeTab = 4
                        )
                    )
                }
            }
            currentUser = profile
        }

        wishlistReg = repo.listenWishlistIds(uid) { wishlistIds = it }
        addressesReg = repo.listenSavedAddresses(uid) { list ->
            savedAddresses = list
            if (selectedAddressId == null || list.none { it.id == selectedAddressId }) {
                selectedAddressId = list.firstOrNull()?.id
            }
        }
        productsReg = repo.listenProducts { products = it }

        ordersReg = repo.listenUserOrders(uid) { list ->
            if (!ordersBaselineLoaded) {
                list.forEach { o ->
                    knownOrderStatuses[o.id] = o.orderStatus
                    knownOrderPaymentStatuses[o.id] = o.paymentStatus
                }
                ordersBaselineLoaded = true
            } else {
                list.forEach { o ->
                    val prevStatus = knownOrderStatuses[o.id]
                    val prevPayment = knownOrderPaymentStatuses[o.id]
                    if (prevStatus != null && prevStatus != o.orderStatus) {
                        val (title, body) = when (o.orderStatus.lowercase()) {
                            "confirmed" -> "Order ${o.orderId} Confirmed" to
                                "Your order status is now Confirmed and is being prepared for dispatch."
                            "shipped" -> "Order ${o.orderId} Shipped" to
                                "Your AquaPure order has been shipped and is on its way to you!"
                            "delivered" -> "Order ${o.orderId} Delivered" to
                                "Your order ${o.orderId} has been delivered. Thank you for choosing AquaPure!"
                            "cancelled" -> "Order ${o.orderId} Cancelled" to
                                "Your order ${o.orderId} was cancelled. Contact support if you have questions."
                            else -> "Order ${o.orderId} Updated" to
                                "Your order status is now ${o.orderStatus}!"
                        }
                        _pushAlerts.tryEmit(PushAlert(title, body, routeTab = 2))
                    }
                    if (prevPayment != null && prevPayment != o.paymentStatus) {
                        _pushAlerts.tryEmit(
                            PushAlert(
                                title = "Payment Update (${o.orderId})",
                                body = "Payment status for order ${o.orderId} is now ${o.paymentStatus}.",
                                routeTab = 2
                            )
                        )
                    }
                    knownOrderStatuses[o.id] = o.orderStatus
                    knownOrderPaymentStatuses[o.id] = o.paymentStatus
                }
            }
            orders = list
        }

        bookingsReg = repo.listenUserBookings(uid) { list ->
            if (!bookingsBaselineLoaded) {
                list.forEach { b -> knownBookingStatuses[b.id] = b.status }
                bookingsBaselineLoaded = true
            } else {
                list.forEach { b ->
                    val prevStatus = knownBookingStatuses[b.id]
                    if (prevStatus != null && prevStatus != b.status) {
                        val slot = if (b.timeSlot.isNotBlank()) " · ${b.timeSlot}" else ""
                        val (title, body) = when (b.status.lowercase()) {
                            "assigned" -> "Technician Assigned (${b.bookingId})" to
                                "A certified technician has been assigned for your ${b.serviceType} (${b.preferredDate}$slot)."
                            "completed" -> "Service Completed (${b.bookingId})" to
                                "Your ${b.serviceType} service for ${b.purifierModel} is now Completed!"
                            else -> "Service ${b.bookingId} Updated" to
                                "Your ${b.serviceType} request status is now ${b.status}."
                        }
                        _pushAlerts.tryEmit(PushAlert(title, body, routeTab = 3))
                    }
                    knownBookingStatuses[b.id] = b.status
                }
            }
            bookings = list
        }

        notificationsReg = repo.listenUserNotifications(uid) { items ->
            val fresh = items.filter { it.id !in deliveredNotificationIds }
            if (fresh.isNotEmpty()) {
                val freshIds = fresh.map { it.id }
                deliveredNotificationIds.addAll(freshIds)
                fresh.forEach { item ->
                    _pushAlerts.tryEmit(
                        PushAlert(
                            title = item.title,
                            body = item.body,
                            routeTab = item.routeTab
                        )
                    )
                }
                viewModelScope.launch {
                    repo.markNotificationsDelivered(uid, freshIds)
                }
            }
        }
        referralsReg = repo.listenUserReferrals(uid) { referrals = it }
    }

    fun saveAddress(address: SavedAddress, onDone: (SavedAddress) -> Unit = {}) {
        val uid = currentUser?.uid ?: return
        viewModelScope.launch {
            isLoading = true
            repo.saveAddress(uid, address)
                .onSuccess { id ->
                    selectedAddressId = id
                    val saved = address.copy(id = id)
                    successMessage = "Delivery address saved"
                    onDone(saved)
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Failed to save address" }
            isLoading = false
        }
    }

    fun deleteAddress(addressId: String) {
        val uid = currentUser?.uid ?: return
        viewModelScope.launch {
            repo.deleteAddress(uid, addressId)
                .onSuccess {
                    if (selectedAddressId == addressId) {
                        selectedAddressId = savedAddresses.firstOrNull { it.id != addressId }?.id
                    }
                    successMessage = "Address deleted"
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Failed to delete address" }
        }
    }

    fun toggleWishlist(product: Product) {
        val added = product.id !in wishlistIds
        val updated = if (added) wishlistIds + product.id else wishlistIds - product.id
        wishlistIds = updated
        successMessage = if (added) "${product.name} added to wishlist" else "${product.name} removed from wishlist"
        currentUser?.uid?.let { uid ->
            viewModelScope.launch { repo.saveWishlistIds(uid, updated) }
        }
    }

    fun addToWishlist(product: Product) {
        if (product.id in wishlistIds) {
            successMessage = "${product.name} is already in wishlist"
            return
        }
        val updated = wishlistIds + product.id
        wishlistIds = updated
        successMessage = "${product.name} added to wishlist"
        currentUser?.uid?.let { uid ->
            viewModelScope.launch { repo.saveWishlistIds(uid, updated) }
        }
    }

    fun moveFromWishlistToCart(product: Product) {
        addToCart(product)
        val updated = wishlistIds - product.id
        wishlistIds = updated
        currentUser?.uid?.let { uid ->
            viewModelScope.launch { repo.saveWishlistIds(uid, updated) }
        }
    }

    fun addToCart(product: Product, qty: Int = -1) {
        val defaultMin = if (isApprovedDealer) product.minBulkQty else 1
        val finalQty = if (qty > 0) qty else defaultMin

        val existing = cart.find { it.product.id == product.id }
        cart = if (existing == null) {
            cart + CartItem(product, finalQty)
        } else {
            cart.map { if (it.product.id == product.id) it.copy(qty = it.qty + (if (qty > 0) qty else 1)) else it }
        }
        successMessage = "${product.name} added to cart"
    }

    fun updateCartQty(productId: String, delta: Int) {
        cart = cart.mapNotNull { item ->
            if (item.product.id != productId) return@mapNotNull item
            val minQty = if (isApprovedDealer) item.product.minBulkQty else 1
            val next = item.qty + delta
            if (next < minQty && delta < 0) null else item.copy(qty = next.coerceAtLeast(minQty))
        }
    }

    fun removeFromCart(productId: String) {
        cart = cart.filterNot { it.product.id == productId }
    }

    fun searchAddress(query: String) {
        viewModelScope.launch {
            addressSuggestions = repo.searchAddress(query)
        }
    }

    fun clearAddressSuggestions() {
        addressSuggestions = emptyList()
    }

    fun searchMapLocations(query: String) {
        viewModelScope.launch {
            mapSearchResults = repo.searchLocations(query)
        }
    }

    fun clearMapSearchResults() {
        mapSearchResults = emptyList()
    }

    fun reverseGeocode(lat: Double, lon: Double, onResult: (String) -> Unit) {
        viewModelScope.launch {
            repo.reverseGeocode(lat, lon)?.let { onResult(it) }
        }
    }

    fun reverseGeocodeDetailed(lat: Double, lng: Double, onResult: (GeocodedAddress?) -> Unit) {
        viewModelScope.launch {
            onResult(repo.reverseGeocodeDetailed(lat, lng))
        }
    }

    fun completeOrder(
        address: String,
        paymentId: String,
        lat: Double = 0.0,
        lng: Double = 0.0,
        walletCreditUsed: Long = 0L,
        onDone: () -> Unit
    ) {
        val user = currentUser ?: return
        if (cart.isEmpty()) return
        viewModelScope.launch {
            isLoading = true
            repo.placeOrder(user, cart, isApprovedDealer, address, paymentId, lat, lng, walletCreditUsed)
                .onSuccess { resultPayload ->
                    val parts = resultPayload.split("|", limit = 2)
                    val orderId = parts[0]
                    val emailNote = parts.getOrNull(1)
                    cart = emptyList()
                    successMessage = if (!emailNote.isNullOrBlank()) {
                        "Order $orderId placed! ($emailNote)"
                    } else {
                        "Order $orderId placed!"
                    }
                    _pushAlerts.tryEmit(
                        PushAlert(
                            title = "Order $orderId Placed!",
                            body = "Payment received ($paymentId). Track live delivery updates in the Orders tab.",
                            routeTab = 2
                        )
                    )
                    onDone()
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Order failed" }
            isLoading = false
        }
    }

    fun bookService(
        type: String,
        model: String,
        date: String,
        address: String,
        timeSlot: String = "",
        issueReason: String = "",
        lat: Double = 0.0,
        lng: Double = 0.0,
        onBooked: (String) -> Unit = {}
    ) {
        val user = currentUser ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            repo.bookService(
                user = user,
                serviceType = type,
                purifierModel = model,
                preferredDate = date,
                address = address,
                timeSlot = timeSlot,
                issueReason = issueReason,
                lat = lat,
                lng = lng
            )
                .onSuccess { id ->
                    successMessage = "Service booked ($id)"
                    val slotText = if (timeSlot.isNotBlank()) " ($timeSlot)" else ""
                    _pushAlerts.tryEmit(
                        PushAlert(
                            title = "Service Request Booked ($id)",
                            body = "$type for $model scheduled on $date$slotText. We'll notify you once a technician is assigned.",
                            routeTab = 3
                        )
                    )
                    onBooked(id)
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Booking failed" }
            isLoading = false
        }
    }

    fun updateUserProfile(name: String, phone: String, onDone: () -> Unit = {}) {
        val user = currentUser ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            repo.updateUserProfile(user.uid, name, phone)
                .onSuccess {
                    currentUser = user.copy(name = name.trim(), phone = phone.trim())
                    successMessage = "Profile details updated"
                    onDone()
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Could not update profile" }
            isLoading = false
        }
    }

    override fun onCleared() {
        removeAllListeners()
        super.onCleared()
    }
}
