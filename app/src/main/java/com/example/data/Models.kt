package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

const val ADMIN_EMAIL = "sylvainkpete608@gmail.com"
const val SETTINGS_DOC_ID = "commissions"

val LOME_DISTRICTS = listOf(
    "Tokoin",
    "Agoè-Nyivé",
    "Adidogomé",
    "Bè",
    "Baguida",
    "Hédzranawoé",
    "Nukafu",
    "Dékon",
    "Kégué",
    "Nyékonakpoè",
    "Légbassito",
    "Djidjolé"
)

fun formatFcfa(amount: Long): String {
    val nf = NumberFormat.getIntegerInstance(Locale.FRANCE)
    return "${nf.format(amount).replace('\u00A0', ' ').replace('\u202F', ' ')} FCFA"
}

fun formatTimestampFr(ts: Timestamp?): String {
    if (ts == null) return "À l'instant"
    val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.FRENCH)
    return sdf.format(ts.toDate())
}

enum class ProductCategory(val code: String, val labelFr: String, val shortLabel: String) {
    CIMENT("ciment", "Ciment", "Ciment"),
    FER("fer", "Fer à béton", "Fer"),
    SABLE("sable", "Sable & Gravier", "Sable"),
    BRIQUES("briques", "Briques & Parpaings", "Briques"),
    TOLES("toles", "Tôles & Toiture", "Tôles"),
    PEINTURE("peinture", "Peinture", "Peinture"),
    CARRELAGE("carrelage", "Carrelage", "Carrelage"),
    PLOMBERIE("plomberie", "Plomberie", "Plomberie"),
    ELECTRICITE("electricite", "Électricité", "Électricité");

    companion object {
        fun fromCode(code: String): ProductCategory =
            entries.firstOrNull { it.code == code } ?: CIMENT
    }
}

enum class ServiceSpecialty(val code: String, val labelFr: String) {
    PLOMBERIE("plomberie", "Plomberie"),
    ELECTRICITE("electricite", "Électricité"),
    MACONNERIE("maconnerie", "Maçonnerie"),
    PEINTURE("peinture", "Peinture"),
    CARRELAGE("carrelage", "Carrelage"),
    MENUISERIE("menuiserie", "Menuiserie");

    companion object {
        fun fromCode(code: String): ServiceSpecialty =
            entries.firstOrNull { it.code == code } ?: PLOMBERIE
    }
}

enum class PaymentMethod(val code: String, val labelFr: String, val subtitleFr: String) {
    TMONEY("tmoney", "TMoney", "Paiement mobile Togocom"),
    FLOOZ("flooz", "Flooz", "Paiement mobile Moov Africa"),
    LIVRAISON("livraison", "À la livraison", "Espèces au déchargement");

    companion object {
        fun fromCode(code: String): PaymentMethod =
            entries.firstOrNull { it.code == code } ?: LIVRAISON
    }
}

enum class OrderStatus(val code: String, val labelFr: String, val stepIndex: Int) {
    EN_ATTENTE("en_attente", "En attente", 0),
    CONFIRMEE("confirmee", "Confirmée", 1),
    EN_PREPARATION("en_preparation", "En préparation", 2),
    EN_LIVRAISON("en_livraison", "En livraison", 3),
    LIVREE("livree", "Livrée", 4),
    ANNULEE("annulee", "Annulée", -1);

    companion object {
        fun fromCode(code: String): OrderStatus =
            entries.firstOrNull { it.code == code } ?: EN_ATTENTE
    }
}

enum class ServiceStatus(val code: String, val labelFr: String, val stepIndex: Int) {
    DEMANDEE("demandee", "Demandée", 0),
    DEVIS_ENVOYE("devis_envoye", "Devis envoyé", 1),
    ACCEPTEE("acceptee", "Devis accepté", 2),
    EN_COURS("en_cours", "En cours", 3),
    TERMINEE("terminee", "Terminée", 4),
    ANNULEE("annulee", "Annulée", -1);

    companion object {
        fun fromCode(code: String): ServiceStatus =
            entries.firstOrNull { it.code == code } ?: DEMANDEE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val district: String = "Tokoin",
    val address: String = "",
    val accountType: String = "client",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SellerProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val shopName: String = "",
    val district: String = "Tokoin",
    val description: String = "",
    val businessPhone: String = "",
    val rating: Double = 4.8,
    val ordersCount: Long = 0L,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerDistrict: String = "Tokoin",
    val name: String = "",
    val category: String = ProductCategory.CIMENT.code,
    val priceFcfa: Long = 0L,
    val unit: String = "Unité",
    val stockQty: Long = 0L,
    val description: String = "",
    val imageKey: String = "masonry",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val category: String = ProductCategory.CIMENT.code,
    val sellerId: String = "",
    val sellerName: String = "",
    val unit: String = "Unité",
    val unitPriceFcfa: Long = 0L,
    val quantity: Long = 1L,
    val imageKey: String = "masonry",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaterialOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val itemSummary: String = "",
    val itemCount: Long = 0L,
    val subtotalFcfa: Long = 0L,
    val deliveryFeeFcfa: Long = 0L,
    val commissionFcfa: Long = 0L,
    val totalFcfa: Long = 0L,
    val deliveryDistrict: String = "Tokoin",
    val deliveryAddress: String = "",
    val paymentMethod: String = PaymentMethod.TMONEY.code,
    val notes: String = "",
    val status: String = OrderStatus.EN_ATTENTE.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstallerProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val fullName: String = "",
    val specialty: String = ServiceSpecialty.PLOMBERIE.code,
    val district: String = "Tokoin",
    val experienceYears: Long = 0L,
    val hourlyRateFcfa: Long = 0L,
    val calloutFeeFcfa: Long = 0L,
    val bio: String = "",
    val businessPhone: String = "",
    val rating: Double = 4.9,
    val jobsDone: Long = 0L,
    val available: Boolean = true,
    val verified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceRequest(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val installerId: String = "",
    val installerName: String = "",
    val specialty: String = ServiceSpecialty.PLOMBERIE.code,
    val title: String = "",
    val description: String = "",
    val district: String = "Tokoin",
    val address: String = "",
    val preferredDate: String = "",
    val status: String = ServiceStatus.DEMANDEE.code,
    val quoteAmountFcfa: Long = 0L,
    val quoteNote: String = "",
    val commissionFcfa: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = SETTINGS_DOC_ID,
    val materialCommissionPct: Double = 5.0,
    val serviceCommissionPct: Double = 8.0,
    val baseDeliveryFeeFcfa: Long = 3500L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
