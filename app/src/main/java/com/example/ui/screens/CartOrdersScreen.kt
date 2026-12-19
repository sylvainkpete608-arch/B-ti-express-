package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.MaterialOrder
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PlatformSettings
import com.example.data.ServiceRequest
import com.example.data.ServiceSpecialty
import com.example.data.ServiceStatus
import com.example.data.UserProfile
import com.example.data.formatFcfa
import com.example.data.formatTimestampFr
import com.example.ui.components.BatiContactFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HeaderPhoneChip
import com.example.ui.components.LocalWhatsAppFabBottomOffset
import com.example.ui.components.LomeDistrictDropdown
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderStepTracker
import com.example.ui.components.ProductVisual
import com.example.ui.components.ServiceStatusBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

private data class OrderConfirmationData(
    val orderNumber: String,
    val totalFcfa: Long,
    val deliveryDistrict: String,
    val deliveryAddress: String,
    val paymentMethod: PaymentMethod,
    val isGuestLocal: Boolean
)

@Composable
fun CartOrdersScreen(
    cartItems: List<CartItem>,
    orders: List<MaterialOrder>,
    serviceRequests: List<ServiceRequest>,
    userProfile: UserProfile?,
    fallbackName: String,
    settings: PlatformSettings,
    isBusy: Boolean,
    initialTab: Int = 0,
    isGuestMode: Boolean = false,
    onUpdateQty: (String, Long) -> Unit,
    onRemoveCartItem: (String) -> Unit,
    onCheckout: (
        customerName: String,
        customerPhone: String,
        deliveryDistrict: String,
        deliveryAddress: String,
        paymentMethod: PaymentMethod,
        notes: String,
        onSuccess: (String) -> Unit
    ) -> Unit,
    onCancelOrder: (String) -> Unit,
    onAcceptQuote: (String) -> Unit,
    onCancelServiceRequest: (String) -> Unit,
    onGoToShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showCheckoutScreen by remember { mutableStateOf(false) }
    var confirmedOrder by remember { mutableStateOf<OrderConfirmationData?>(null) }

    val subtotalFcfa = remember(cartItems) { cartItems.sumOf { it.unitPriceFcfa * it.quantity } }
    val sellerCount = remember(cartItems) { cartItems.map { it.sellerId }.distinct().size.coerceAtLeast(1) }
    val deliveryFeeFcfa = remember(cartItems, settings) {
        if (cartItems.isEmpty()) 0L else settings.baseDeliveryFeeFcfa * sellerCount
    }

    val confirmation = confirmedOrder
    if (confirmation != null) {
        OrderConfirmationScreen(
            data = confirmation,
            onReturnHome = {
                confirmedOrder = null
                selectedTab = 0
                onGoToShop()
            },
            onViewOrders = {
                confirmedOrder = null
                selectedTab = 1
            },
            modifier = modifier
        )
        return
    }

    if (showCheckoutScreen) {
        CheckoutScreen(
            subtotalFcfa = subtotalFcfa,
            deliveryFeeFcfa = deliveryFeeFcfa,
            userProfile = userProfile,
            fallbackName = fallbackName,
            isBusy = isBusy,
            onBack = { showCheckoutScreen = false },
            onConfirm = { name, phone, district, address, method, notes ->
                val expectedTotal = subtotalFcfa + deliveryFeeFcfa
                val normalizedAddress = address.trim().ifBlank { "$district, Lomé" }
                onCheckout(name, phone, district, normalizedAddress, method, notes) { orderNumber ->
                    showCheckoutScreen = false
                    confirmedOrder = OrderConfirmationData(
                        orderNumber = orderNumber,
                        totalFcfa = expectedTotal,
                        deliveryDistrict = district,
                        deliveryAddress = normalizedAddress,
                        paymentMethod = method,
                        isGuestLocal = isGuestMode
                    )
                }
            },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = NavyPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Panier & Suivi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    HeaderPhoneChip()
                }
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = NavyPrimary,
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = OrangeAccent
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Panier (${cartItems.sumOf { it.quantity }})", maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Commandes (${orders.size})", maxLines = 1) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Devis (${serviceRequests.size})", maxLines = 1) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (cartItems.isEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        EmptyStateView(
                            icon = Icons.Default.ShoppingCart,
                            title = "Votre panier est vide",
                            subtitle = "Ajoutez du ciment, fer, briques ou matériaux de finition pour commander.",
                            actionLabel = "Parcourir la boutique",
                            onAction = onGoToShop,
                            modifier = Modifier.weight(1f)
                        )
                        BatiContactFooter()
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(cartItems, key = { it.id.ifBlank { it.productId } }) { item ->
                            CartItemCard(
                                item = item,
                                onDecrement = { onUpdateQty(item.id, item.quantity - 1L) },
                                onIncrement = { onUpdateQty(item.id, item.quantity + 1L) },
                                onRemove = { onRemoveCartItem(item.id) }
                            )
                        }

                        // Summary card
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = "Récapitulatif",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NavyPrimary
                                    )
                                    SummaryRow("Sous-total matériaux", formatFcfa(subtotalFcfa))
                                    SummaryRow(
                                        "Livraison Lomé ($sellerCount dépôt${if (sellerCount > 1) "s" else ""})",
                                        formatFcfa(deliveryFeeFcfa)
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Total TTC",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NavyPrimary
                                        )
                                        Text(
                                            text = formatFcfa(subtotalFcfa + deliveryFeeFcfa),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = OrangeAccent
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = { showCheckoutScreen = true },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = OrangeAccent,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("checkout_button")
                                    ) {
                                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Commander & choisir l'adresse",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            BatiContactFooter()
                        }
                    }
                }
            }

            1 -> {
                if (orders.isEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        EmptyStateView(
                            icon = Icons.Default.ReceiptLong,
                            title = "Aucune commande",
                            subtitle = "Vos commandes de matériaux et leur suivi de livraison à Lomé apparaîtront ici.",
                            actionLabel = "Aller à la boutique",
                            onAction = onGoToShop,
                            modifier = Modifier.weight(1f)
                        )
                        BatiContactFooter()
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(orders, key = { it.id }) { order ->
                            CustomerOrderCard(
                                order = order,
                                onCancel = { onCancelOrder(order.id) }
                            )
                        }
                        item {
                            BatiContactFooter()
                        }
                    }
                }
            }

            2 -> {
                if (serviceRequests.isEmpty()) {
                    Column(modifier = Modifier.weight(1f)) {
                        EmptyStateView(
                            icon = Icons.Default.RequestQuote,
                            title = "Aucune demande de service",
                            subtitle = "Demandez un devis à un plombier, électricien, maçon ou peintre depuis l'onglet Services.",
                            modifier = Modifier.weight(1f)
                        )
                        BatiContactFooter()
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(serviceRequests, key = { it.id }) { req ->
                            CustomerServiceRequestCard(
                                request = req,
                                onAcceptQuote = { onAcceptQuote(req.id) },
                                onCancel = { onCancelServiceRequest(req.id) }
                            )
                        }
                        item {
                            BatiContactFooter()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItem,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            ProductVisual(
                category = item.category,
                showBadge = false,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.productName,
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Retirer ${item.productName}",
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "${item.sellerName} · ${item.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatFcfa(item.unitPriceFcfa * item.quantity),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OrangeAccent
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    ) {
                        IconButton(onClick = onDecrement) {
                            Icon(Icons.Default.Remove, contentDescription = "Moins", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${item.quantity}",
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyPrimary
                        )
                        IconButton(onClick = onIncrement) {
                            Icon(Icons.Default.Add, contentDescription = "Plus", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
    }
}

private fun displayOrderNumber(orderId: String): String {
    if (orderId.startsWith("BX-", ignoreCase = true)) return orderId.uppercase()
    if (orderId.isBlank()) return "BX-COMMANDE"
    return "BX-${orderId.take(6).uppercase()}"
}

@Composable
private fun CustomerOrderCard(
    order: MaterialOrder,
    onCancel: () -> Unit
) {
    val orderNumber = remember(order.id) { displayOrderNumber(order.id) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_$orderNumber")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "N° $orderNumber",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = OrangeAccent,
                        modifier = Modifier.testTag("order_number_$orderNumber")
                    )
                    Text(
                        text = order.sellerName,
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary
                    )
                    Text(
                        text = formatTimestampFr(order.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusBadge(order.status)
            }

            Text(
                text = order.itemSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OrderStepTracker(statusCode = order.status)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NavySoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${order.deliveryDistrict} · ${order.deliveryAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = formatFcfa(order.totalFcfa),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OrangeAccent
                    )
                    Text(
                        text = PaymentMethod.fromCode(order.paymentMethod).labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (order.status == OrderStatus.EN_ATTENTE.code || order.status == OrderStatus.EN_PREPARATION.code) {
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, ErrorRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                    ) {
                        Text("Annuler")
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerServiceRequestCard(
    request: ServiceRequest,
    onAcceptQuote: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary
                    )
                    Text(
                        text = "${ServiceSpecialty.fromCode(request.specialty).labelFr} · ${request.installerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrangeAccent
                    )
                }
                ServiceStatusBadge(request.status)
            }
            Text(
                text = request.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Lieu : ${request.district} · ${request.address} (${request.preferredDate})",
                style = MaterialTheme.typography.bodySmall,
                color = NavyPrimary
            )

            if (request.quoteAmountFcfa > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (request.status == ServiceStatus.ACCEPTEE.code || request.status == ServiceStatus.TERMINEE.code) SuccessContainer else OrangeContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Devis proposé : ${formatFcfa(request.quoteAmountFcfa)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (request.status == ServiceStatus.ACCEPTEE.code || request.status == ServiceStatus.TERMINEE.code) SuccessGreen else NavyPrimary
                        )
                        if (request.quoteNote.isNotBlank()) {
                            Text(
                                text = request.quoteNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = NavyPrimary
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (request.status == ServiceStatus.DEVIS_ENVOYE.code) {
                    Button(
                        onClick = onAcceptQuote,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Accepter le devis")
                    }
                }
                if (request.status in listOf(ServiceStatus.DEMANDEE.code, ServiceStatus.DEVIS_ENVOYE.code)) {
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, ErrorRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                    ) {
                        Text("Annuler")
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutScreen(
    subtotalFcfa: Long,
    deliveryFeeFcfa: Long,
    userProfile: UserProfile?,
    fallbackName: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConfirm: (String, String, String, String, PaymentMethod, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val setFabOffset = LocalWhatsAppFabBottomOffset.current
    DisposableEffect(setFabOffset) {
        setFabOffset(90.dp)
        onDispose { setFabOffset(0.dp) }
    }
    var name by remember { mutableStateOf(userProfile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var phone by remember { mutableStateOf(userProfile?.phone?.ifBlank { "+228 " } ?: "+228 ") }
    var district by remember { mutableStateOf(userProfile?.district?.ifBlank { "Tokoin" } ?: "Tokoin") }
    var address by remember { mutableStateOf(userProfile?.address ?: "") }
    var notes by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.TMONEY) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalFcfa = subtotalFcfa + deliveryFeeFcfa

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("checkout_screen")
    ) {
        // Navy Top Bar
        Surface(
            color = NavyPrimary,
            contentColor = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("checkout_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour au panier",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finaliser la commande",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Livraison à Lomé · ${formatFcfa(totalFcfa)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    HeaderPhoneChip()
                }
            }
        }

        // Scrollable Form
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Nom du destinataire") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = {
                    phone = it
                    validationError = null
                },
                label = { Text("Téléphone de livraison (+228)") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_phone_input")
            )
            LomeDistrictDropdown(
                selectedDistrict = district,
                onSelect = { district = it },
                label = "Quartier de livraison (Lomé)"
            )
            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    validationError = null
                },
                label = { Text("Adresse / Repère chantier (optionnel)") },
                placeholder = { Text("Ex : Rue des Cocotiers, face station Total") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_address_input")
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Instructions de déchargement (optionnel)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Payment, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Mode de paiement",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = NavyPrimary
                )
            }
            PaymentMethod.entries.forEach { method ->
                val selected = paymentMethod == method
                Surface(
                    onClick = { paymentMethod = method },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) OrangeContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) OrangeAccent else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_method_${method.code}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { paymentMethod = method },
                            colors = RadioButtonDefaults.colors(selectedColor = OrangeAccent)
                        )
                        Column {
                            Text(method.labelFr, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text(method.subtitleFr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            BatiContactFooter()
        }

        // Sticky Bottom Confirm Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ErrorRed,
                        modifier = Modifier.testTag("checkout_validation_error")
                    )
                }
                Button(
                    onClick = {
                        val digitsCount = phone.count { it.isDigit() }
                        val err = when {
                            name.trim().length < 2 -> "Veuillez renseigner le nom du destinataire."
                            digitsCount < 8 -> "Veuillez renseigner un numéro de téléphone valide."
                            else -> null
                        }
                        if (err != null) {
                            validationError = err
                        } else {
                            validationError = null
                            onConfirm(name.trim(), phone.trim(), district, address.trim(), paymentMethod, notes.trim())
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangeAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("confirm_order_button")
                ) {
                    Text(
                        text = if (isBusy) "Validation…" else "Confirmer · ${formatFcfa(totalFcfa)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderConfirmationScreen(
    data: OrderConfirmationData,
    onReturnHome: () -> Unit,
    onViewOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onReturnHome)
    val setFabOffset = LocalWhatsAppFabBottomOffset.current
    DisposableEffect(setFabOffset) {
        setFabOffset(148.dp)
        onDispose { setFabOffset(0.dp) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("order_confirmation_screen")
    ) {
        Surface(
            color = NavyPrimary,
            contentColor = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "BÂTI EXPRESS",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                HeaderPhoneChip()
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(SuccessContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Commande confirmée",
                    tint = SuccessGreen,
                    modifier = Modifier.size(52.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Commande confirmée !",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = NavyPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Merci pour votre commande. Notre équipe à Lomé prépare votre livraison.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    ConfirmationDetailRow(
                        label = "Numéro de commande",
                        value = data.orderNumber,
                        valueTag = "confirmed_order_number"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ConfirmationDetailRow(
                        label = "Total",
                        value = formatFcfa(data.totalFcfa),
                        valueColor = OrangeAccent,
                        valueTag = "confirmed_order_total"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ConfirmationDetailRow(
                        label = "Quartier de livraison",
                        value = "${data.deliveryDistrict}, Lomé",
                        valueTag = "confirmed_order_district"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ConfirmationDetailRow(
                        label = "Mode de paiement",
                        value = data.paymentMethod.labelFr,
                        valueTag = "confirmed_order_payment"
                    )
                }
            }

            if (data.isGuestLocal) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavySoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Commande enregistrée localement (mode invité). Connectez-vous avec Google pour la synchroniser en ligne.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            BatiContactFooter()
        }

        // Fixed bottom action area so both buttons are always immediately visible and clickable
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onReturnHome,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangeAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("return_home_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Retour à l'accueil",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onViewOrders,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, NavyPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("view_orders_button")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Voir mes commandes",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmationDetailRow(
    label: String,
    value: String,
    valueColor: Color = NavyPrimary,
    valueTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            modifier = Modifier.testTag(valueTag)
        )
    }
}
