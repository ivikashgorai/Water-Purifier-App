package org.waterpurifier.app.model

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "customer", // "customer" or "dealer"
    val dealerStatus: String = "none", // "none", "pending", "approved", "rejected"
    val businessName: String = "",
    val address: String = "",
    val fcmToken: String = ""
)

data class Product(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val brand: String = "",
    val description: String = "",
    val specs: Map<String, String> = emptyMap(),
    val retailPrice: Long = 0,
    val wholesalePrice: Long = 0,
    val minBulkQty: Int = 5,
    val stock: Int = 0,
    val imageUrl: String = "",
    val rating: Double = 4.5,
    val isActive: Boolean = true
)

data class CartItem(
    val product: Product,
    val qty: Int
)

data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val qty: Int = 1,
    val unitPrice: Long = 0,
    val imageUrl: String = ""
)

data class Order(
    val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val userRole: String = "customer",
    val items: List<OrderItem> = emptyList(),
    val totalAmount: Long = 0,
    val paymentId: String = "",
    val paymentStatus: String = "Paid (Test)",
    val orderStatus: String = "Placed",
    val deliveryAddress: String = "",
    val createdAtMillis: Long = 0L
)

data class ServiceBooking(
    val id: String = "",
    val bookingId: String = "",
    val userId: String = "",
    val userName: String = "",
    val phone: String = "",
    val serviceType: String = "Installation",
    val purifierModel: String = "",
    val preferredDate: String = "",
    val address: String = "",
    val status: String = "Open",
    val createdAtMillis: Long = 0L
)
