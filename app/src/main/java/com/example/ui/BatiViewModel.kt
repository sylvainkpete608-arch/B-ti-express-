package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.BatiRepository
import com.example.data.CartItem
import com.example.data.CatalogSeedData
import com.example.data.InstallerProfile
import com.example.data.MaterialOrder
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PlatformSettings
import com.example.data.Product
import com.example.data.SellerProfile
import com.example.data.ServiceRequest
import com.example.data.ServiceStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyFrenchError
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BatiViewModel(
    private val repository: BatiRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isAdminUser: Boolean =
        currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists(
                userId = currentUserId,
                displayName = currentUserDisplayName,
                email = currentUserEmail
            )
        }
    }

    private fun <T> Flow<T>.toUiState(
        tag: String,
        fallback: T? = null
    ): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error [$tag]", rootError)
                if (fallback != null) {
                    emit(UiState.Success(fallback))
                } else {
                    emit(UiState.Error(friendlyFrenchError(rootError)))
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = if (fallback != null) UiState.Success(fallback) else UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("userProfile", null)

    val platformSettings: StateFlow<PlatformSettings> =
        repository.observePlatformSettings()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(PlatformSettings())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = PlatformSettings()
            )

    val firestoreProducts: StateFlow<List<Product>> =
        repository.observeProducts()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allProducts: StateFlow<List<Product>> =
        firestoreProducts
            .map { live ->
                val activeLive = live.filter { it.active }
                val liveIds = activeLive.map { it.id }.toSet()
                activeLive.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } +
                    CatalogSeedData.showcaseProducts.filter { it.id !in liveIds }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                CatalogSeedData.showcaseProducts
            )

    val firestoreSellers: StateFlow<List<SellerProfile>> =
        repository.observeSellers()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allSellers: StateFlow<List<SellerProfile>> =
        firestoreSellers
            .map { live ->
                val liveIds = live.map { it.id }.toSet()
                live + CatalogSeedData.showcaseSellers.filter { it.id !in liveIds }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                CatalogSeedData.showcaseSellers
            )

    val mySellerProfile: StateFlow<SellerProfile?> =
        firestoreSellers
            .map { list -> list.firstOrNull { it.ownerId == currentUserId || it.id == currentUserId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val myProducts: StateFlow<List<Product>> =
        firestoreProducts
            .map { list ->
                list.filter { it.sellerId == currentUserId }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val firestoreInstallers: StateFlow<List<InstallerProfile>> =
        repository.observeInstallers()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allInstallers: StateFlow<List<InstallerProfile>> =
        firestoreInstallers
            .map { live ->
                val liveIds = live.map { it.id }.toSet()
                live + CatalogSeedData.showcaseInstallers.filter { it.id !in liveIds }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                CatalogSeedData.showcaseInstallers
            )

    val myInstallerProfile: StateFlow<InstallerProfile?> =
        firestoreInstallers
            .map { list -> list.firstOrNull { it.ownerId == currentUserId || it.id == currentUserId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val cartItems: StateFlow<List<CartItem>> =
        repository.observeCart(currentUserId)
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val cartBadgeCount: StateFlow<Int> =
        cartItems.map { items -> items.sumOf { it.quantity }.toInt() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val customerOrders: StateFlow<List<MaterialOrder>> =
        repository.observeCustomerOrders(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val sellerOrders: StateFlow<List<MaterialOrder>> =
        repository.observeSellerOrders(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val customerServiceRequests: StateFlow<List<ServiceRequest>> =
        repository.observeCustomerServiceRequests(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val installerServiceRequests: StateFlow<List<ServiceRequest>> =
        repository.observeInstallerServiceRequests(currentUserId)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- ADMIN STREAMS (Only active for verified admin email) ---
    val adminUsers: StateFlow<List<UserProfile>> =
        (if (isAdminUser) repository.observeAllUsersAdmin() else flowOf(emptyList()))
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminOrders: StateFlow<List<MaterialOrder>> =
        (if (isAdminUser) repository.observeAllOrdersAdmin() else flowOf(emptyList()))
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminServiceRequests: StateFlow<List<ServiceRequest>> =
        (if (isAdminUser) repository.observeAllServiceRequestsAdmin() else flowOf(emptyList()))
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Summary stats helper for Seller
    val sellerRevenueFcfa: StateFlow<Long> = sellerOrders
        .map { list ->
            list.filter { it.status != OrderStatus.ANNULEE.code }
                .sumOf { it.subtotalFcfa }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    // Summary stats helper for Installer
    val installerRevenueFcfa: StateFlow<Long> = installerServiceRequests
        .map { list ->
            list.filter { it.status in listOf(ServiceStatus.ACCEPTEE.code, ServiceStatus.EN_COURS.code, ServiceStatus.TERMINEE.code) }
                .sumOf { it.quoteAmountFcfa }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    // Combined Admin Commissions
    val adminTotalCommissionFcfa: StateFlow<Long> = combine(adminOrders, adminServiceRequests) { orders, reqs ->
        orders.filter { it.status != OrderStatus.ANNULEE.code }.sumOf { it.commissionFcfa } +
            reqs.filter { it.status != ServiceStatus.ANNULEE.code }.sumOf { it.commissionFcfa }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    // --- ACTIONS ---
    private fun launchMutation(successMsg: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successMsg.isNotBlank()) _messages.emit(successMsg)
            }.onFailure { err ->
                _messages.emit(friendlyFrenchError(err))
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        district: String,
        address: String,
        accountType: String
    ) = launchMutation("Profil mis à jour avec succès.") {
        repository.updateUserProfile(currentUserId, fullName, phone, district, address, accountType)
    }

    fun addToCart(product: Product, qty: Long = 1L) =
        launchMutation(
            if (qty > 1L) "Produit ajouté (×$qty) : ${product.name}" else "Produit ajouté : ${product.name}"
        ) {
            repository.addToCart(currentUserId, product, qty)
        }

    fun updateCartQty(itemId: String, newQty: Long) =
        launchMutation("") {
            repository.updateCartQuantity(currentUserId, itemId, newQty)
        }

    fun removeCartItem(itemId: String) =
        launchMutation("Article retiré du panier.") {
            repository.removeFromCart(currentUserId, itemId)
        }

    fun checkoutCart(
        customerName: String,
        customerPhone: String,
        deliveryDistrict: String,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        notes: String,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.placeOrdersFromCart(
                userId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryDistrict = deliveryDistrict,
                deliveryAddress = deliveryAddress,
                paymentMethod = paymentMethod,
                notes = notes,
                cartItems = cartItems.value,
                settings = platformSettings.value
            )
            _isBusy.value = false
            res.onSuccess { (count, firstOrderId) ->
                val orderNumber = if (firstOrderId.isNotBlank()) {
                    "BX-${firstOrderId.take(6).uppercase()}"
                } else {
                    "BX-${(System.currentTimeMillis() % 900000L) + 100000L}"
                }
                onSuccess(orderNumber)
            }.onFailure { err ->
                _messages.emit(friendlyFrenchError(err))
            }
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) =
        launchMutation("Statut mis à jour : ${status.labelFr}.") {
            repository.updateOrderStatus(orderId, status)
        }

    fun createServiceRequest(
        customerName: String,
        customerPhone: String,
        installer: InstallerProfile,
        title: String,
        description: String,
        district: String,
        address: String,
        preferredDate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createServiceRequest(
                customerId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                installer = installer,
                title = title,
                description = description,
                district = district,
                address = address,
                preferredDate = preferredDate
            )
            _isBusy.value = false
            res.onSuccess {
                _messages.emit("Demande envoyée à ${installer.fullName} !")
                onSuccess()
            }.onFailure { err ->
                _messages.emit(friendlyFrenchError(err))
            }
        }
    }

    fun sendQuote(requestId: String, amountFcfa: Long, note: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendServiceQuote(
                requestId = requestId,
                quoteAmountFcfa = amountFcfa,
                quoteNote = note,
                commissionPct = platformSettings.value.serviceCommissionPct
            )
            _isBusy.value = false
            res.onSuccess {
                _messages.emit("Devis envoyé au client.")
                onSuccess()
            }.onFailure { err ->
                _messages.emit(friendlyFrenchError(err))
            }
        }
    }

    fun updateServiceStatus(requestId: String, status: ServiceStatus) =
        launchMutation("Demande mise à jour : ${status.labelFr}.") {
            repository.updateServiceStatus(requestId, status)
        }

    fun saveSellerStore(
        shopName: String,
        district: String,
        description: String,
        businessPhone: String
    ) = launchMutation("Boutique enregistrée !") {
        repository.saveSellerProfile(currentUserId, shopName, district, description, businessPhone)
    }

    fun saveProduct(
        productId: String?,
        name: String,
        category: String,
        priceFcfa: Long,
        unit: String,
        stockQty: Long,
        description: String,
        active: Boolean,
        onSuccess: () -> Unit
    ) {
        val store = mySellerProfile.value
        val sellerName = store?.shopName?.ifBlank { currentUserDisplayName } ?: currentUserDisplayName.ifBlank { "Boutique Lomé" }
        val sellerDistrict = store?.district ?: "Tokoin"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertProduct(
                productId = productId,
                sellerId = currentUserId,
                sellerName = sellerName,
                sellerDistrict = sellerDistrict,
                name = name,
                category = category,
                priceFcfa = priceFcfa,
                unit = unit,
                stockQty = stockQty,
                description = description,
                imageKey = category,
                active = active
            )
            _isBusy.value = false
            res.onSuccess {
                _messages.emit(if (productId == null) "Produit publié dans la boutique." else "Produit mis à jour.")
                onSuccess()
            }.onFailure { err ->
                _messages.emit(friendlyFrenchError(err))
            }
        }
    }

    fun deleteProduct(productId: String) =
        launchMutation("Produit supprimé.") {
            repository.deleteProduct(productId)
        }

    fun saveInstallerStore(
        fullName: String,
        specialty: String,
        district: String,
        experienceYears: Long,
        hourlyRateFcfa: Long,
        calloutFeeFcfa: Long,
        bio: String,
        businessPhone: String,
        available: Boolean
    ) = launchMutation("Profil installateur enregistré !") {
        repository.saveInstallerProfile(
            ownerId = currentUserId,
            fullName = fullName,
            specialty = specialty,
            district = district,
            experienceYears = experienceYears,
            hourlyRateFcfa = hourlyRateFcfa,
            calloutFeeFcfa = calloutFeeFcfa,
            bio = bio,
            businessPhone = businessPhone,
            available = available
        )
    }

    // --- ADMIN ACTIONS ---
    fun toggleSellerVerified(sellerId: String, verified: Boolean) =
        launchMutation(if (verified) "Vendeur certifié." else "Certification retirée.") {
            repository.setSellerVerified(sellerId, verified)
        }

    fun toggleInstallerVerified(installerId: String, verified: Boolean) =
        launchMutation(if (verified) "Installateur certifié." else "Certification retirée.") {
            repository.setInstallerVerified(installerId, verified)
        }

    fun toggleUserSuspended(userId: String, suspended: Boolean) =
        launchMutation(if (suspended) "Compte suspendu." else "Compte réactivé.") {
            repository.setUserSuspended(userId, suspended)
        }

    fun updateCommissionSettings(
        materialPct: Double,
        servicePct: Double,
        deliveryFee: Long
    ) = launchMutation("Paramètres de commissions enregistrés.") {
        repository.savePlatformSettings(materialPct, servicePct, deliveryFee)
    }

    companion object {
        private const val TAG = "BatiVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
