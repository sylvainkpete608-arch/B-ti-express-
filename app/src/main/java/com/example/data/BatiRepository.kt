package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class BatiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Veuillez vous connecter avec Google pour continuer.")

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String? = null
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- USER PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) snapshot.toObject(UserProfile::class.java, est) else null
            }
            .logFirestoreErrors(OperationType.GET, "users/$userId", userId)

    suspend fun ensureUserProfileExists(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session utilisateur modifiée." }
            val ref = db.collection("users").document(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Client Lomé" }.take(100)
                val payload = mapOf(
                    "userId" to userId,
                    "fullName" to safeName,
                    "email" to email.trim().take(150),
                    "phone" to "",
                    "district" to "Tokoin",
                    "address" to "",
                    "accountType" to "client",
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        fullName: String,
        phone: String,
        district: String,
        address: String,
        accountType: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Modification non autorisée." }
            require(fullName.trim().isNotEmpty()) { "Le nom complet est requis." }
            val validType = if (accountType in listOf("client", "seller", "installer")) accountType else "client"
            db.collection("users").document(userId).update(
                mapOf(
                    "fullName" to fullName.trim().take(100),
                    "phone" to phone.trim().take(30),
                    "district" to district.trim().take(60),
                    "address" to address.trim().take(200),
                    "accountType" to validType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRODUCTS & SELLERS ---
    fun observeProducts(): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { it.toObjects(Product::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "products")

    fun observeSellers(): Flow<List<SellerProfile>> =
        db.collection("sellers")
            .snapshots()
            .map { it.toObjects(SellerProfile::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "sellers")

    suspend fun saveSellerProfile(
        ownerId: String,
        shopName: String,
        district: String,
        description: String,
        businessPhone: String
    ): Result<Unit> {
        val path = "sellers/$ownerId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "Action non autorisée." }
            require(shopName.trim().length >= 2) { "Nom de boutique trop court (min 2 caractères)." }
            val ref = db.collection("sellers").document(ownerId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "shopName" to shopName.trim().take(100),
                        "district" to district.trim().take(60),
                        "description" to description.trim().take(400),
                        "businessPhone" to businessPhone.trim().take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "ownerId" to ownerId,
                    "shopName" to shopName.trim().take(100),
                    "district" to district.trim().take(60),
                    "description" to description.trim().take(400),
                    "businessPhone" to businessPhone.trim().take(30),
                    "rating" to 4.8,
                    "ordersCount" to 0L,
                    "verified" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertProduct(
        productId: String?,
        sellerId: String,
        sellerName: String,
        sellerDistrict: String,
        name: String,
        category: String,
        priceFcfa: Long,
        unit: String,
        stockQty: Long,
        description: String,
        imageKey: String,
        active: Boolean
    ): Result<Unit> {
        val col = db.collection("products")
        val ref = if (productId.isNullOrBlank()) col.document() else col.document(productId)
        val path = ref.path
        return try {
            val uid = requireUserId()
            require(name.trim().length >= 2) { "Nom du produit requis (min 2 caractères)." }
            require(priceFcfa > 0L) { "Le prix doit être supérieur à 0 FCFA." }
            require(unit.trim().isNotEmpty()) { "Unité de vente requise." }
            require(stockQty >= 0L) { "Le stock ne peut pas être négatif." }

            if (productId.isNullOrBlank()) {
                val payload = mapOf(
                    "sellerId" to uid,
                    "sellerName" to sellerName.trim().ifBlank { "Boutique Bâti Express" }.take(100),
                    "sellerDistrict" to sellerDistrict.trim().ifBlank { "Tokoin" }.take(60),
                    "name" to name.trim().take(120),
                    "category" to category,
                    "priceFcfa" to priceFcfa,
                    "unit" to unit.trim().take(40),
                    "stockQty" to stockQty,
                    "description" to description.trim().take(600),
                    "imageKey" to imageKey.ifBlank { category }.take(50),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "sellerName" to sellerName.trim().ifBlank { "Boutique Bâti Express" }.take(100),
                        "sellerDistrict" to sellerDistrict.trim().ifBlank { "Tokoin" }.take(60),
                        "name" to name.trim().take(120),
                        "category" to category,
                        "priceFcfa" to priceFcfa,
                        "unit" to unit.trim().take(40),
                        "stockQty" to stockQty,
                        "description" to description.trim().take(600),
                        "imageKey" to imageKey.ifBlank { category }.take(50),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (productId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Produit invalide." }
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CART (USER SUBCOLLECTION) ---
    fun observeCart(userId: String): Flow<List<CartItem>> =
        db.collection("users").document(userId).collection("cart")
            .snapshots()
            .map { it.toObjects(CartItem::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "users/$userId/cart", userId)

    suspend fun addToCart(userId: String, product: Product, quantityToAdd: Long = 1L): Result<Unit> {
        val safeItemId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/$userId/cart/$safeItemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session invalide." }
            val ref = db.collection("users").document(userId).collection("cart").document(safeItemId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val currentQty = snap.getLong("quantity") ?: 0L
                val newQty = (currentQty + quantityToAdd).coerceIn(1L, 1000L)
                ref.update(
                    mapOf(
                        "quantity" to newQty,
                        "unitPriceFcfa" to product.priceFcfa,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "productId" to safeItemId,
                    "productName" to product.name.take(120),
                    "category" to product.category.take(30),
                    "sellerId" to product.sellerId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120),
                    "sellerName" to product.sellerName.take(100),
                    "unit" to product.unit.take(40),
                    "unitPriceFcfa" to product.priceFcfa.coerceAtLeast(1L),
                    "quantity" to quantityToAdd.coerceIn(1L, 1000L),
                    "imageKey" to product.imageKey.ifBlank { product.category }.take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, itemId: String, newQty: Long): Result<Unit> {
        val path = "users/$userId/cart/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session invalide." }
            val ref = db.collection("users").document(userId).collection("cart").document(itemId)
            if (newQty <= 0L) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to newQty.coerceAtMost(1000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(userId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/cart/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session invalide." }
            db.collection("users").document(userId).collection("cart").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---
    fun observeCustomerOrders(userId: String): Flow<List<MaterialOrder>> =
        db.collection("orders")
            .whereEqualTo("customerId", userId)
            .snapshots()
            .map { it.toObjects(MaterialOrder::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "orders?customerId=$userId", userId)

    fun observeSellerOrders(sellerId: String): Flow<List<MaterialOrder>> =
        db.collection("orders")
            .whereEqualTo("sellerId", sellerId)
            .snapshots()
            .map { it.toObjects(MaterialOrder::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "orders?sellerId=$sellerId", sellerId)

    suspend fun placeOrdersFromCart(
        userId: String,
        customerName: String,
        customerPhone: String,
        deliveryDistrict: String,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        notes: String,
        cartItems: List<CartItem>,
        settings: PlatformSettings
    ): Result<Pair<Int, String>> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session invalide." }
            require(cartItems.isNotEmpty()) { "Votre panier est vide." }
            require(customerPhone.filter { it.isDigit() }.length >= 8) { "Numéro de téléphone invalide." }
            val normalizedAddress = deliveryAddress.trim().ifBlank { "$deliveryDistrict, Lomé" }

            val grouped = cartItems.groupBy { it.sellerId }
            val batch = db.batch()
            var createdOrders = 0
            var firstOrderId = ""

            grouped.forEach { (sellerId, items) ->
                val sellerName = items.first().sellerName.ifBlank { "Vendeur Bâti Express" }
                val subtotal = items.sumOf { it.unitPriceFcfa * it.quantity }
                val deliveryFee = settings.baseDeliveryFeeFcfa.coerceAtLeast(0L)
                val commission = (subtotal * (settings.materialCommissionPct / 100.0)).roundToLong()
                val total = subtotal + deliveryFee
                val itemCount = items.sumOf { it.quantity }.coerceIn(1L, 500L)
                val summary = items.joinToString(", ") { "${it.quantity}× ${it.productName}" }.take(400)

                val orderRef = db.collection("orders").document()
                if (firstOrderId.isBlank()) firstOrderId = orderRef.id
                val payload = mapOf(
                    "customerId" to uid,
                    "customerName" to customerName.trim().ifBlank { "Client" }.take(100),
                    "customerPhone" to customerPhone.trim().take(30),
                    "sellerId" to sellerId.take(120),
                    "sellerName" to sellerName.take(100),
                    "itemSummary" to summary,
                    "itemCount" to itemCount,
                    "subtotalFcfa" to subtotal,
                    "deliveryFeeFcfa" to deliveryFee,
                    "commissionFcfa" to commission,
                    "totalFcfa" to total,
                    "deliveryDistrict" to deliveryDistrict.trim().take(60),
                    "deliveryAddress" to normalizedAddress.take(250),
                    "paymentMethod" to paymentMethod.code,
                    "notes" to notes.trim().take(300),
                    "status" to OrderStatus.EN_ATTENTE.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(orderRef, payload)
                createdOrders++
            }

            // Clear user cart in the same atomic batch
            cartItems.forEach { item ->
                if (item.id.isNotBlank()) {
                    val cartRef = db.collection("users").document(userId).collection("cart").document(item.id)
                    batch.delete(cartRef)
                }
            }

            batch.commit().await()
            Result.success(createdOrders to firstOrderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- INSTALLERS ---
    fun observeInstallers(): Flow<List<InstallerProfile>> =
        db.collection("installers")
            .snapshots()
            .map { it.toObjects(InstallerProfile::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "installers")

    suspend fun saveInstallerProfile(
        ownerId: String,
        fullName: String,
        specialty: String,
        district: String,
        experienceYears: Long,
        hourlyRateFcfa: Long,
        calloutFeeFcfa: Long,
        bio: String,
        businessPhone: String,
        available: Boolean
    ): Result<Unit> {
        val path = "installers/$ownerId"
        return try {
            val uid = requireUserId()
            check(uid == ownerId) { "Action non autorisée." }
            require(fullName.trim().length >= 2) { "Nom complet requis." }
            val ref = db.collection("installers").document(ownerId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "fullName" to fullName.trim().take(100),
                        "specialty" to specialty,
                        "district" to district.trim().take(60),
                        "experienceYears" to experienceYears.coerceIn(0L, 60L),
                        "hourlyRateFcfa" to hourlyRateFcfa.coerceIn(0L, 500000L),
                        "calloutFeeFcfa" to calloutFeeFcfa.coerceIn(0L, 200000L),
                        "bio" to bio.trim().take(500),
                        "businessPhone" to businessPhone.trim().take(30),
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "ownerId" to ownerId,
                    "fullName" to fullName.trim().take(100),
                    "specialty" to specialty,
                    "district" to district.trim().take(60),
                    "experienceYears" to experienceYears.coerceIn(0L, 60L),
                    "hourlyRateFcfa" to hourlyRateFcfa.coerceIn(0L, 500000L),
                    "calloutFeeFcfa" to calloutFeeFcfa.coerceIn(0L, 200000L),
                    "bio" to bio.trim().take(500),
                    "businessPhone" to businessPhone.trim().take(30),
                    "rating" to 4.9,
                    "jobsDone" to 0L,
                    "available" to available,
                    "verified" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SERVICE REQUESTS & QUOTATIONS ---
    fun observeCustomerServiceRequests(userId: String): Flow<List<ServiceRequest>> =
        db.collection("service_requests")
            .whereEqualTo("customerId", userId)
            .snapshots()
            .map { it.toObjects(ServiceRequest::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "service_requests?customerId=$userId", userId)

    fun observeInstallerServiceRequests(installerId: String): Flow<List<ServiceRequest>> =
        db.collection("service_requests")
            .whereEqualTo("installerId", installerId)
            .snapshots()
            .map { it.toObjects(ServiceRequest::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "service_requests?installerId=$installerId", installerId)

    suspend fun createServiceRequest(
        customerId: String,
        customerName: String,
        customerPhone: String,
        installer: InstallerProfile,
        title: String,
        description: String,
        district: String,
        address: String,
        preferredDate: String
    ): Result<Unit> {
        val ref = db.collection("service_requests").document()
        return try {
            val uid = requireUserId()
            check(uid == customerId) { "Session invalide." }
            require(title.trim().length >= 3) { "Titre du besoin trop court (min 3 caractères)." }
            require(description.trim().length >= 5) { "Décrivez brièvement les travaux (min 5 caractères)." }
            require(customerPhone.trim().length >= 4) { "Numéro de téléphone requis." }
            require(address.trim().length >= 4) { "Adresse du chantier requise." }

            val payload = mapOf(
                "customerId" to uid,
                "customerName" to customerName.trim().ifBlank { "Client" }.take(100),
                "customerPhone" to customerPhone.trim().take(30),
                "installerId" to installer.id.take(120),
                "installerName" to installer.fullName.take(100),
                "specialty" to installer.specialty,
                "title" to title.trim().take(120),
                "description" to description.trim().take(600),
                "district" to district.trim().take(60),
                "address" to address.trim().take(250),
                "preferredDate" to preferredDate.trim().ifBlank { "À convenir" }.take(40),
                "status" to ServiceStatus.DEMANDEE.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun sendServiceQuote(
        requestId: String,
        quoteAmountFcfa: Long,
        quoteNote: String,
        commissionPct: Double
    ): Result<Unit> {
        val path = "service_requests/$requestId"
        return try {
            requireUserId()
            require(quoteAmountFcfa > 0L) { "Montant du devis invalide." }
            val commission = (quoteAmountFcfa * (commissionPct / 100.0)).roundToLong()
            db.collection("service_requests").document(requestId).update(
                mapOf(
                    "status" to ServiceStatus.DEVIS_ENVOYE.code,
                    "quoteAmountFcfa" to quoteAmountFcfa,
                    "quoteNote" to quoteNote.trim().take(400),
                    "commissionFcfa" to commission,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateServiceStatus(requestId: String, status: ServiceStatus): Result<Unit> {
        val path = "service_requests/$requestId"
        return try {
            requireUserId()
            db.collection("service_requests").document(requestId).update(
                mapOf(
                    "status" to status.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PLATFORM SETTINGS ---
    fun observePlatformSettings(): Flow<PlatformSettings> =
        db.collection("platform_settings").document(SETTINGS_DOC_ID)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(PlatformSettings::class.java, est) ?: PlatformSettings()
                } else {
                    PlatformSettings()
                }
            }
            .logFirestoreErrors(OperationType.GET, "platform_settings/$SETTINGS_DOC_ID")

    // --- ADMIN OPERATIONS (Only invoked when user is verified Admin) ---
    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { it.toObjects(UserProfile::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "users")

    fun observeAllOrdersAdmin(): Flow<List<MaterialOrder>> =
        db.collection("orders")
            .snapshots()
            .map { it.toObjects(MaterialOrder::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "orders")

    fun observeAllServiceRequestsAdmin(): Flow<List<ServiceRequest>> =
        db.collection("service_requests")
            .snapshots()
            .map { it.toObjects(ServiceRequest::class.java, est) }
            .logFirestoreErrors(OperationType.LIST, "service_requests")

    suspend fun setSellerVerified(sellerId: String, verified: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("sellers").document(sellerId).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sellers/$sellerId")
            Result.failure(e)
        }

    suspend fun setInstallerVerified(installerId: String, verified: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("installers").document(installerId).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "installers/$installerId")
            Result.failure(e)
        }

    suspend fun setUserSuspended(targetUserId: String, suspended: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun savePlatformSettings(
        materialCommissionPct: Double,
        serviceCommissionPct: Double,
        baseDeliveryFeeFcfa: Long
    ): Result<Unit> =
        try {
            requireUserId()
            db.collection("platform_settings").document(SETTINGS_DOC_ID).set(
                mapOf(
                    "materialCommissionPct" to materialCommissionPct.coerceIn(0.0, 30.0),
                    "serviceCommissionPct" to serviceCommissionPct.coerceIn(0.0, 30.0),
                    "baseDeliveryFeeFcfa" to baseDeliveryFeeFcfa.coerceIn(0L, 50000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platform_settings/$SETTINGS_DOC_ID")
            Result.failure(e)
        }
}
