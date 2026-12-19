package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.onGoogleSignInClicked
import com.example.auth.performSignOut
import com.example.data.BatiRepository
import com.example.data.CartItem
import com.example.data.CatalogSeedData
import com.example.data.MON_NUMERO
import com.example.data.MaterialOrder
import com.example.data.OrderStatus
import com.example.data.PlatformSettings
import com.example.data.UiState
import com.google.firebase.Timestamp
import kotlin.math.roundToLong
import com.example.ui.BatiViewModel
import com.example.ui.components.BatiContactFooter
import com.example.ui.components.HeaderPhoneChip
import com.example.ui.components.LocalWhatsAppFabBottomOffset
import com.example.ui.components.WhatsAppFab
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartOrdersScreen
import com.example.ui.screens.InstallerDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SellerDashboardScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.BatiExpressTheme
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BatiExpressTheme {
                BatiExpressRoot()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BOUTIQUE("Boutique", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    SERVICES("Services", Icons.Filled.Build, Icons.Outlined.Build),
    PANIER("Panier", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    PROFIL("Profil", Icons.Filled.Person, Icons.Outlined.Person)
}

private enum class SubScreen {
    NONE,
    SELLER_DASHBOARD,
    INSTALLER_DASHBOARD,
    ADMIN_DASHBOARD
}

@Composable
private fun BatiExpressRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    var skipAutoSignIn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedBatiApp(
                    currentUserId = user.uid,
                    currentUserEmail = user.email ?: "",
                    currentUserDisplayName = user.displayName ?: "",
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
        isGuestMode -> {
            GuestBatiApp(
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onReturnToAuth = {
                    skipAutoSignIn = true
                    isGuestMode = false
                }
            )
        }
        else -> {
            Box(modifier = Modifier.fillMaxSize()) {
                AuthScreen(
                    onAuthSuccess = {
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onContinueAsGuest = {
                        isGuestMode = true
                    },
                    skipAutoSignIn = skipAutoSignIn
                )
                WhatsAppFab(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun GuestBatiApp(
    onAuthSuccess: () -> Unit,
    onReturnToAuth: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(MainTab.BOUTIQUE) }
    var cartInitialTab by remember { mutableIntStateOf(0) }
    var guestCart by remember { mutableStateOf<List<CartItem>>(emptyList()) }
    var guestOrders by remember { mutableStateOf<List<MaterialOrder>>(emptyList()) }
    var signInPromptReason by remember { mutableStateOf<String?>(null) }
    var fabBottomOffset by remember { mutableStateOf(0.dp) }

    val cartBadge = remember(guestCart) { guestCart.sumOf { it.quantity }.toInt() }

    CompositionLocalProvider(LocalWhatsAppFabBottomOffset provides { fabBottomOffset = it }) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NavyPrimary,
                        contentColor = Color.White,
                        actionColor = OrangeAccent
                    )
                }
            },
            floatingActionButton = {
                WhatsAppFab(
                    bottomOffset = fabBottomOffset,
                    onUnavailable = {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("WhatsApp indisponible. Contactez le $MON_NUMERO")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.PANIER) cartInitialTab = 0
                                    currentTab = tab
                                },
                                icon = {
                                    if (tab == MainTab.PANIER && cartBadge > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = OrangeAccent, contentColor = Color.White) {
                                                    Text("$cartBadge")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = OrangeAccent,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = OrangeContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = Color.White) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.PANIER) cartInitialTab = 0
                                    currentTab = tab
                                },
                                icon = {
                                    if (tab == MainTab.PANIER && cartBadge > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = OrangeAccent, contentColor = Color.White) {
                                                    Text("$cartBadge")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = OrangeAccent,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = OrangeContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        MainTab.BOUTIQUE -> ShopScreen(
                            products = CatalogSeedData.showcaseProducts,
                            sellers = CatalogSeedData.showcaseSellers,
                            userDistrict = "Tokoin",
                            cartCount = cartBadge,
                            onAddToCart = { product, qty ->
                                val existing = guestCart.firstOrNull { it.productId == product.id }
                                guestCart = if (existing != null) {
                                    guestCart.map {
                                        if (it.productId == product.id) {
                                            it.copy(quantity = (it.quantity + qty).coerceAtMost(1000L))
                                        } else it
                                    }
                                } else {
                                    guestCart + CartItem(
                                        id = product.id,
                                        productId = product.id,
                                        productName = product.name,
                                        category = product.category,
                                        sellerId = product.sellerId,
                                        sellerName = product.sellerName,
                                        unit = product.unit,
                                        unitPriceFcfa = product.priceFcfa,
                                        quantity = qty.coerceIn(1L, 1000L),
                                        imageKey = product.imageKey
                                    )
                                }
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val label = if (qty > 1L) "Produit ajouté (×$qty) : ${product.name}" else "Produit ajouté : ${product.name}"
                                    snackbarHostState.showSnackbar(label)
                                }
                            },
                            onOpenCart = {
                                cartInitialTab = 0
                                currentTab = MainTab.PANIER
                            },
                            onOpenServices = { currentTab = MainTab.SERVICES }
                        )

                        MainTab.SERVICES -> ServicesScreen(
                            installers = CatalogSeedData.showcaseInstallers,
                            userProfile = null,
                            fallbackName = "",
                            isBusy = false,
                            onCreateServiceRequest = { _, _, installer, _, _, _, _, _, _ ->
                                signInPromptReason = "Connectez-vous avec Google pour envoyer votre demande de devis à ${installer.fullName}."
                            }
                        )

                        MainTab.PANIER -> CartOrdersScreen(
                            cartItems = guestCart,
                            orders = guestOrders,
                            serviceRequests = emptyList(),
                            userProfile = null,
                            fallbackName = "",
                            settings = PlatformSettings(),
                            isBusy = false,
                            initialTab = cartInitialTab,
                            isGuestMode = true,
                            onUpdateQty = { itemId, newQty ->
                                guestCart = if (newQty <= 0L) {
                                    guestCart.filterNot { it.id == itemId }
                                } else {
                                    guestCart.map {
                                        if (it.id == itemId) it.copy(quantity = newQty.coerceAtMost(1000L)) else it
                                    }
                                }
                            },
                            onRemoveCartItem = { itemId ->
                                guestCart = guestCart.filterNot { it.id == itemId }
                            },
                            onCheckout = { name, phone, district, address, method, notes, onSuccess ->
                                val orderCode = "BX-${(System.currentTimeMillis() % 900000L) + 100000L}"
                                val normalizedAddress = address.trim().ifBlank { "$district, Lomé" }
                                val settings = PlatformSettings()
                                val grouped = guestCart.groupBy { it.sellerId }
                                val created = grouped.entries.mapIndexed { idx, (sellerId, items) ->
                                    val subtotal = items.sumOf { it.unitPriceFcfa * it.quantity }
                                    val deliveryFee = settings.baseDeliveryFeeFcfa.coerceAtLeast(0L)
                                    val commission = (subtotal * (settings.materialCommissionPct / 100.0)).roundToLong()
                                    MaterialOrder(
                                        id = if (idx == 0) orderCode else "$orderCode-${idx + 1}",
                                        customerId = "guest",
                                        customerName = name.trim(),
                                        customerPhone = phone.trim(),
                                        sellerId = sellerId,
                                        sellerName = items.first().sellerName.ifBlank { "Vendeur Bâti Express" },
                                        itemSummary = items.joinToString(", ") { "${it.quantity}× ${it.productName}" },
                                        itemCount = items.sumOf { it.quantity },
                                        subtotalFcfa = subtotal,
                                        deliveryFeeFcfa = deliveryFee,
                                        commissionFcfa = commission,
                                        totalFcfa = subtotal + deliveryFee,
                                        deliveryDistrict = district.trim(),
                                        deliveryAddress = normalizedAddress,
                                        paymentMethod = method.code,
                                        notes = notes.trim(),
                                        status = OrderStatus.EN_PREPARATION.code,
                                        createdAt = Timestamp.now(),
                                        updatedAt = Timestamp.now()
                                    )
                                }
                                guestOrders = created + guestOrders
                                guestCart = emptyList()
                                snackbarHostState.currentSnackbarData?.dismiss()
                                onSuccess(orderCode)
                            },
                            onCancelOrder = { orderId ->
                                guestOrders = guestOrders.map {
                                    if (it.id == orderId) it.copy(status = OrderStatus.ANNULEE.code) else it
                                }
                            },
                            onAcceptQuote = {},
                            onCancelServiceRequest = {},
                            onGoToShop = { currentTab = MainTab.BOUTIQUE }
                        )

                        MainTab.PROFIL -> GuestProfileScreen(
                            cartCount = cartBadge,
                            onSignInClick = {
                                signInPromptReason = "Connectez-vous avec Google pour sauvegarder vos commandes, devis et espaces professionnels."
                            },
                            onReturnToAuth = onReturnToAuth
                        )
                    }
                }
            }
        }
    }
    }

    val reason = signInPromptReason
    if (reason != null) {
        GuestSignInPromptDialog(
            reason = reason,
            context = context,
            credentialManager = credentialManager,
            onDismiss = { signInPromptReason = null },
            onAuthSuccess = {
                signInPromptReason = null
                onAuthSuccess()
            }
        )
    }
}

@Composable
private fun GuestProfileScreen(
    cartCount: Int,
    onSignInClick: () -> Unit,
    onReturnToAuth: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Surface(
                color = NavyPrimary,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(OrangeAccent)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode invité",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Visite libre · Lomé, Togo",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(Modifier.height(6.dp))
                            HeaderPhoneChip()
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = "Profitez de toutes les fonctionnalités",
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary
                    )
                    Text(
                        text = "Vous explorez actuellement le catalogue ($cartCount article${if (cartCount > 1) "s" else ""} dans votre panier local). Connectez-vous pour passer commande, suivre vos livraisons à Lomé, demander des devis ou ouvrir un espace Vendeur / Installateur.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSignInClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangeAccent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("guest_profile_sign_in_button")
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Continuer avec Google",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    OutlinedButton(
                        onClick = onReturnToAuth,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Retour à l'écran d'accueil")
                    }
                }
            }
        }

        item {
            BatiContactFooter()
        }
    }
}

@Composable
private fun GuestSignInPromptDialog(
    reason: String,
    context: android.content.Context,
    credentialManager: CredentialManager,
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Connexion requise", color = NavyPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangeAccent,
                    contentColor = Color.White
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("Continuer avec Google")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Continuer la visite")
            }
        }
    )
}

@Composable
private fun AuthenticatedBatiApp(
    currentUserId: String,
    currentUserEmail: String,
    currentUserDisplayName: String,
    isEmailVerified: Boolean
) {
    val vm: BatiViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                BatiViewModel(
                    repository = BatiRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    currentUserDisplayName = currentUserDisplayName,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val userProfile = (profileState as? UiState.Success)?.data
    val products by vm.allProducts.collectAsStateWithLifecycle()
    val sellers by vm.allSellers.collectAsStateWithLifecycle()
    val liveSellers by vm.firestoreSellers.collectAsStateWithLifecycle()
    val liveProducts by vm.firestoreProducts.collectAsStateWithLifecycle()
    val mySellerProfile by vm.mySellerProfile.collectAsStateWithLifecycle()
    val myProducts by vm.myProducts.collectAsStateWithLifecycle()
    val installers by vm.allInstallers.collectAsStateWithLifecycle()
    val liveInstallers by vm.firestoreInstallers.collectAsStateWithLifecycle()
    val myInstallerProfile by vm.myInstallerProfile.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val cartBadge by vm.cartBadgeCount.collectAsStateWithLifecycle()
    val customerOrders by vm.customerOrders.collectAsStateWithLifecycle()
    val sellerOrders by vm.sellerOrders.collectAsStateWithLifecycle()
    val customerRequests by vm.customerServiceRequests.collectAsStateWithLifecycle()
    val installerRequests by vm.installerServiceRequests.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val sellerRevenue by vm.sellerRevenueFcfa.collectAsStateWithLifecycle()
    val installerRevenue by vm.installerRevenueFcfa.collectAsStateWithLifecycle()

    // Admin streams
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminOrders by vm.adminOrders.collectAsStateWithLifecycle()
    val adminServiceRequests by vm.adminServiceRequests.collectAsStateWithLifecycle()
    val adminCommission by vm.adminTotalCommissionFcfa.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.BOUTIQUE) }
    var cartInitialTab by remember { mutableIntStateOf(0) }
    var activeSubScreen by remember { mutableStateOf(SubScreen.NONE) }
    var fabBottomOffset by remember { mutableStateOf(0.dp) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        when (activeSubScreen) {
            SubScreen.SELLER_DASHBOARD -> {
                SellerDashboardScreen(
                    sellerProfile = mySellerProfile,
                    myProducts = myProducts,
                    sellerOrders = sellerOrders,
                    revenueFcfa = sellerRevenue,
                    isBusy = isBusy,
                    onBack = { activeSubScreen = SubScreen.NONE },
                    onSaveStore = vm::saveSellerStore,
                    onSaveProduct = vm::saveProduct,
                    onDeleteProduct = vm::deleteProduct,
                    onUpdateOrderStatus = vm::updateOrderStatus
                )
                WhatsAppFab(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }

            SubScreen.INSTALLER_DASHBOARD -> {
                InstallerDashboardScreen(
                    installerProfile = myInstallerProfile,
                    requests = installerRequests,
                    revenueFcfa = installerRevenue,
                    defaultName = currentUserDisplayName,
                    isBusy = isBusy,
                    onBack = { activeSubScreen = SubScreen.NONE },
                    onSaveProfile = vm::saveInstallerStore,
                    onSendQuote = vm::sendQuote,
                    onUpdateStatus = vm::updateServiceStatus
                )
                WhatsAppFab(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }

            SubScreen.ADMIN_DASHBOARD -> {
                AdminDashboardScreen(
                    users = adminUsers,
                    sellers = liveSellers,
                    installers = liveInstallers,
                    products = liveProducts,
                    orders = adminOrders,
                    serviceRequests = adminServiceRequests,
                    totalCommissionFcfa = adminCommission,
                    settings = settings,
                    isBusy = isBusy,
                    onBack = { activeSubScreen = SubScreen.NONE },
                    onToggleUserSuspended = vm::toggleUserSuspended,
                    onToggleSellerVerified = vm::toggleSellerVerified,
                    onToggleInstallerVerified = vm::toggleInstallerVerified,
                    onDeleteProduct = vm::deleteProduct,
                    onUpdateOrderStatus = vm::updateOrderStatus,
                    onUpdateServiceStatus = vm::updateServiceStatus,
                    onSaveSettings = vm::updateCommissionSettings
                )
                WhatsAppFab(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }

            SubScreen.NONE -> {
                CompositionLocalProvider(LocalWhatsAppFabBottomOffset provides { fabBottomOffset = it }) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = NavyPrimary,
                                    contentColor = Color.White,
                                    actionColor = OrangeAccent
                                )
                            }
                        },
                        floatingActionButton = {
                            WhatsAppFab(
                                bottomOffset = fabBottomOffset,
                                onUnavailable = {
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("WhatsApp indisponible. Contactez le $MON_NUMERO")
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = Color.White,
                                    tonalElevation = 4.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                if (tab == MainTab.PANIER) cartInitialTab = 0
                                                currentTab = tab
                                            },
                                            icon = {
                                                if (tab == MainTab.PANIER && cartBadge > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(containerColor = OrangeAccent, contentColor = Color.White) {
                                                                Text("$cartBadge")
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.label
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                }
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = OrangeAccent,
                                                selectedTextColor = NavyPrimary,
                                                indicatorColor = OrangeContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavRail) {
                                NavigationRail(containerColor = Color.White) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                if (tab == MainTab.PANIER) cartInitialTab = 0
                                                currentTab = tab
                                            },
                                            icon = {
                                                if (tab == MainTab.PANIER && cartBadge > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(containerColor = OrangeAccent, contentColor = Color.White) {
                                                                Text("$cartBadge")
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.label
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                }
                                            },
                                            label = { Text(tab.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = OrangeAccent,
                                                selectedTextColor = NavyPrimary,
                                                indicatorColor = OrangeContainer
                                            )
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    MainTab.BOUTIQUE -> ShopScreen(
                                        products = products,
                                        sellers = sellers,
                                        userDistrict = userProfile?.district?.ifBlank { "Tokoin" } ?: "Tokoin",
                                        cartCount = cartBadge,
                                        onAddToCart = vm::addToCart,
                                        onOpenCart = {
                                            cartInitialTab = 0
                                            currentTab = MainTab.PANIER
                                        },
                                        onOpenServices = { currentTab = MainTab.SERVICES }
                                    )

                                    MainTab.SERVICES -> ServicesScreen(
                                        installers = installers,
                                        userProfile = userProfile,
                                        fallbackName = currentUserDisplayName,
                                        isBusy = isBusy,
                                        onCreateServiceRequest = { name, phone, installer, title, desc, dist, addr, date, onOk ->
                                            vm.createServiceRequest(
                                                name, phone, installer, title, desc, dist, addr, date
                                            ) {
                                                onOk()
                                                cartInitialTab = 2
                                                currentTab = MainTab.PANIER
                                            }
                                        }
                                    )

                                    MainTab.PANIER -> CartOrdersScreen(
                                        cartItems = cartItems,
                                        orders = customerOrders,
                                        serviceRequests = customerRequests,
                                        userProfile = userProfile,
                                        fallbackName = currentUserDisplayName,
                                        settings = settings,
                                        isBusy = isBusy,
                                        initialTab = cartInitialTab,
                                        onUpdateQty = vm::updateCartQty,
                                        onRemoveCartItem = vm::removeCartItem,
                                        onCheckout = vm::checkoutCart,
                                        onCancelOrder = { id ->
                                            vm.updateOrderStatus(id, com.example.data.OrderStatus.ANNULEE)
                                        },
                                        onAcceptQuote = { id ->
                                            vm.updateServiceStatus(id, com.example.data.ServiceStatus.ACCEPTEE)
                                        },
                                        onCancelServiceRequest = { id ->
                                            vm.updateServiceStatus(id, com.example.data.ServiceStatus.ANNULEE)
                                        },
                                        onGoToShop = { currentTab = MainTab.BOUTIQUE }
                                    )

                                    MainTab.PROFIL -> ProfileScreen(
                                        userProfile = userProfile,
                                        displayName = currentUserDisplayName,
                                        email = currentUserEmail,
                                        isAdminUser = vm.isAdminUser,
                                        ordersCount = customerOrders.size,
                                        requestsCount = customerRequests.size,
                                        sellerOrdersCount = sellerOrders.size,
                                        installerRequestsCount = installerRequests.size,
                                        onSaveProfile = vm::updateProfile,
                                        onOpenSellerDashboard = { activeSubScreen = SubScreen.SELLER_DASHBOARD },
                                        onOpenInstallerDashboard = { activeSubScreen = SubScreen.INSTALLER_DASHBOARD },
                                        onOpenAdminDashboard = { activeSubScreen = SubScreen.ADMIN_DASHBOARD },
                                        onSignOut = {
                                            performSignOut(credentialManager, scope)
                                        }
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
}
