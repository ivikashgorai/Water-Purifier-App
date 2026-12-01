package org.waterpurifier.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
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
    var orders by mutableStateOf<List<Order>>(emptyList())
        private set
    var bookings by mutableStateOf<List<ServiceBooking>>(emptyList())
        private set
    var addressSuggestions by mutableStateOf<List<String>>(emptyList())
        private set

    private var profileReg: ListenerRegistration? = null
    private var productsReg: ListenerRegistration? = null
    private var ordersReg: ListenerRegistration? = null
    private var bookingsReg: ListenerRegistration? = null

    init {
        val uid = repo.currentUid()
        if (uid != null) {
            attachUserListeners(uid)
        }
    }

    val isApprovedDealer: Boolean
        get() = currentUser?.role == "dealer" && currentUser?.dealerStatus == "approved"

    fun unitPrice(p: Product): Long = if (isApprovedDealer) p.wholesalePrice else p.retailPrice

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            repo.signIn(email, password)
                .onSuccess { user -> attachUserListeners(user.uid) }
                .onFailure { errorMessage = it.localizedMessage ?: "Sign in failed" }
            isLoading = false
        }
    }

    fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        businessName: String,
        address: String
    ) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            repo.signUp(name, email, phone, password, role, businessName, address)
                .onSuccess { user -> attachUserListeners(user.uid) }
                .onFailure { errorMessage = it.localizedMessage ?: "Registration failed" }
            isLoading = false
        }
    }

    fun signOut() {
        profileReg?.remove()
        productsReg?.remove()
        ordersReg?.remove()
        bookingsReg?.remove()
        repo.signOut()
        currentUser = null
        cart = emptyList()
        orders = emptyList()
        bookings = emptyList()
    }

    private fun attachUserListeners(uid: String) {
        profileReg?.remove()
        productsReg?.remove()
        ordersReg?.remove()
        bookingsReg?.remove()

        profileReg = repo.listenUserProfile(uid) { currentUser = it }
        productsReg = repo.listenProducts { products = it }
        ordersReg = repo.listenUserOrders(uid) { orders = it }
        bookingsReg = repo.listenUserBookings(uid) { bookings = it }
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

    fun reverseGeocode(lat: Double, lon: Double, onResult: (String) -> Unit) {
        viewModelScope.launch {
            repo.reverseGeocode(lat, lon)?.let { onResult(it) }
        }
    }

    fun completeOrder(address: String, paymentId: String, onDone: () -> Unit) {
        val user = currentUser ?: return
        if (cart.isEmpty()) return
        viewModelScope.launch {
            isLoading = true
            repo.placeOrder(user, cart, isApprovedDealer, address, paymentId)
                .onSuccess { orderId ->
                    cart = emptyList()
                    successMessage = "Order $orderId placed!"
                    onDone()
                }
                .onFailure { errorMessage = it.localizedMessage ?: "Order failed" }
            isLoading = false
        }
    }

    fun bookService(type: String, model: String, date: String, address: String) {
        val user = currentUser ?: return
        viewModelScope.launch {
            isLoading = true
            repo.bookService(user, type, model, date, address)
                .onSuccess { id -> successMessage = "Service booked ($id)" }
                .onFailure { errorMessage = it.localizedMessage ?: "Booking failed" }
            isLoading = false
        }
    }

    override fun onCleared() {
        profileReg?.remove()
        productsReg?.remove()
        ordersReg?.remove()
        bookingsReg?.remove()
        super.onCleared()
    }
}
