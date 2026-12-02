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
    val fcmToken: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val referredByCode: String = "",
    val referralCredits: Long = 0L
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

data class SavedAddress(
    val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val houseNo: String = "",
    val area: String = "",
    val landmark: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val label: String = "Home",
    val lat: Double = 0.0,
    val lng: Double = 0.0
) {
    fun toFormattedString(): String = buildString {
        if (houseNo.isNotBlank()) append(houseNo.trim())
        if (area.isNotBlank()) {
            if (isNotEmpty()) append(", ")
            append(area.trim())
        }
        if (landmark.isNotBlank()) {
            if (isNotEmpty()) append(", Near ")
            append(landmark.trim())
        }
        val cityState = listOfNotNull(
            city.trim().takeIf { it.isNotEmpty() },
            state.trim().takeIf { it.isNotEmpty() }
        ).joinToString(", ")
        if (cityState.isNotEmpty()) {
            if (isNotEmpty()) append(", ")
            append(cityState)
        }
        if (pincode.isNotBlank()) {
            if (isNotEmpty()) append(" - ")
            append(pincode.trim())
        }
    }
}

data class GeocodedAddress(
    val displayName: String = "",
    val area: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0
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
    val paymentMethod: String = "Online Payment (Razorpay)",
    val paymentStatus: String = "Paid",
    val orderStatus: String = "Placed",
    val deliveryAddress: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val walletCreditUsed: Long = 0L,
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
    val timeSlot: String = "",
    val issueReason: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val status: String = "Open",
    val createdAtMillis: Long = 0L
)

data class PushAlert(
    val title: String,
    val body: String,
    val routeTab: Int = -1
)

data class AdminPushNotification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "",
    val refId: String = "",
    val routeTab: Int = -1
)

data class ReferralRecord(
    val id: String = "",
    val referrerUid: String = "",
    val referrerName: String = "",
    val refereeUid: String = "",
    val refereeName: String = "",
    val codeUsed: String = "",
    val referrerReward: Long = 200L,
    val refereeReward: Long = 100L,
    val status: String = "Credited",
    val createdAtMillis: Long = 0L
)
