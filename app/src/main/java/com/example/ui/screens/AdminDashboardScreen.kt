package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.InstallerProfile
import com.example.data.MON_NUMERO
import com.example.data.MaterialOrder
import com.example.data.OrderStatus
import com.example.data.PlatformSettings
import com.example.data.Product
import com.example.data.SellerProfile
import com.example.data.ServiceRequest
import com.example.data.ServiceSpecialty
import com.example.data.ServiceStatus
import com.example.data.UserProfile
import com.example.data.formatFcfa
import com.example.ui.components.BatiContactFooter
import com.example.ui.components.BatiSubScreenTopBar
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ServiceStatusBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    sellers: List<SellerProfile>,
    installers: List<InstallerProfile>,
    products: List<Product>,
    orders: List<MaterialOrder>,
    serviceRequests: List<ServiceRequest>,
    totalCommissionFcfa: Long,
    settings: PlatformSettings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleUserSuspended: (String, Boolean) -> Unit,
    onToggleSellerVerified: (String, Boolean) -> Unit,
    onToggleInstallerVerified: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdateServiceStatus: (String, ServiceStatus) -> Unit,
    onSaveSettings: (Double, Double, Long) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Synthèse", "Utilisateurs", "Partenaires", "Produits", "Commandes")

    Scaffold(
        topBar = {
            Column {
                BatiSubScreenTopBar(
                    title = "Administration",
                    subtitle = "Pilotage BÂTI EXPRESS · Lomé",
                    onBack = onBack
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 12.dp,
                    containerColor = NavyPrimary,
                    contentColor = Color.White,
                    indicator = { pos ->
                        SecondaryIndicator(Modifier.tabIndicatorOffset(pos[selectedTab]), color = OrangeAccent)
                    }
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label) }
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                BatiContactFooter(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 72.dp)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (selectedTab) {
            0 -> AdminOverviewTab(
                usersCount = users.size,
                sellersCount = sellers.size,
                productsCount = products.size,
                ordersCount = orders.size,
                totalVolumeFcfa = orders.filter { it.status != OrderStatus.ANNULEE.code }.sumOf { it.totalFcfa },
                totalCommissionFcfa = totalCommissionFcfa,
                settings = settings,
                isBusy = isBusy,
                onSaveSettings = onSaveSettings,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )

            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(users, key = { it.id.ifBlank { it.userId } }) { user ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(
                                    user.email.ifBlank { user.phone },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusBadge(
                                    label = if (user.suspended) "Suspendu" else user.accountType,
                                    containerColor = if (user.suspended) ErrorContainer else SuccessContainer,
                                    contentColor = if (user.suspended) ErrorRed else SuccessGreen
                                )
                            }
                            Switch(
                                checked = !user.suspended,
                                onCheckedChange = { active -> onToggleUserSuspended(user.id.ifBlank { user.userId }, !active) }
                            )
                        }
                    }
                }
            }

            2 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    Text("Vendeurs inscrits (${sellers.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
                items(sellers, key = { "s_${it.id}" }) { seller ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = NavyPrimary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(seller.shopName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text("${seller.district} · $MON_NUMERO", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { onToggleSellerVerified(seller.id, !seller.verified) }) {
                                Text(if (seller.verified) "Vérifié" else "Certifier")
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Installateurs inscrits (${installers.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
                items(installers, key = { "i_${it.id}" }) { pro ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = OrangeAccent)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pro.fullName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text("${ServiceSpecialty.fromCode(pro.specialty).labelFr} · ${pro.district}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { onToggleInstallerVerified(pro.id, !pro.verified) }) {
                                Text(if (pro.verified) "Vérifié" else "Certifier")
                            }
                        }
                    }
                }
            }

            3 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(products, key = { it.id }) { prod ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text("${prod.sellerName} · ${formatFcfa(prod.priceFcfa)}", style = MaterialTheme.typography.bodySmall, color = OrangeAccent)
                            }
                            IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = ErrorRed)
                            }
                        }
                    }
                }
            }

            4 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    Text("Commandes matériaux (${orders.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
                items(orders, key = { "o_${it.id}" }) { order ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(order.customerName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                OrderStatusBadge(order.status)
                            }
                            Text(order.itemSummary, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Total : ${formatFcfa(order.totalFcfa)} · Comm. : ${formatFcfa(order.commissionFcfa)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrangeAccent
                            )
                            if (order.status != OrderStatus.LIVREE.code) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onUpdateOrderStatus(order.id, OrderStatus.LIVREE) }) {
                                        Text("Marquer livrée")
                                    }
                                    OutlinedButton(onClick = { onUpdateOrderStatus(order.id, OrderStatus.ANNULEE) }) {
                                        Text("Annuler")
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Demandes de services (${serviceRequests.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
                items(serviceRequests, key = { "sr_${it.id}" }) { req ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(req.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                ServiceStatusBadge(req.status)
                            }
                            Text("${req.customerName} → ${req.installerName}", style = MaterialTheme.typography.bodySmall)
                            if (req.quoteAmountFcfa > 0L) {
                                Text(
                                    "Devis : ${formatFcfa(req.quoteAmountFcfa)} · Comm. : ${formatFcfa(req.commissionFcfa)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrangeAccent
                                )
                            }
                            if (req.status != ServiceStatus.TERMINEE.code) {
                                OutlinedButton(onClick = { onUpdateServiceStatus(req.id, ServiceStatus.TERMINEE) }) {
                                    Text("Clôturer")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    usersCount: Int,
    sellersCount: Int,
    productsCount: Int,
    ordersCount: Int,
    totalVolumeFcfa: Long,
    totalCommissionFcfa: Long,
    settings: PlatformSettings,
    isBusy: Boolean,
    onSaveSettings: (Double, Double, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var matPct by remember(settings) { mutableStateOf(settings.materialCommissionPct.toString()) }
    var svcPct by remember(settings) { mutableStateOf(settings.serviceCommissionPct.toString()) }
    var delFee by remember(settings) { mutableStateOf(settings.baseDeliveryFeeFcfa.toString()) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricStatCard("Commissions", formatFcfa(totalCommissionFcfa), Icons.Default.Payments, OrangeAccent, Modifier.weight(1f))
            MetricStatCard("Volume", formatFcfa(totalVolumeFcfa), Icons.Default.ReceiptLong, NavyPrimary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricStatCard("Utilisateurs", "$usersCount", Icons.Default.People, NavyPrimary, Modifier.weight(1f))
            MetricStatCard("Vendeurs", "$sellersCount", Icons.Default.Storefront, OrangeAccent, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricStatCard("Produits live", "$productsCount", Icons.Default.Inventory2, NavyPrimary, Modifier.weight(1f))
            MetricStatCard("Commandes", "$ordersCount", Icons.Default.AdminPanelSettings, OrangeAccent, Modifier.weight(1f))
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                Text("Commissions & frais de livraison", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = matPct,
                        onValueChange = { matPct = it },
                        label = { Text("Matériaux (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = svcPct,
                        onValueChange = { svcPct = it },
                        label = { Text("Services (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = delFee,
                    onValueChange = { delFee = it.filter(Char::isDigit) },
                    label = { Text("Frais de livraison standard Lomé (FCFA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveSettings(
                            matPct.replace(',', '.').toDoubleOrNull() ?: 5.0,
                            svcPct.replace(',', '.').toDoubleOrNull() ?: 8.0,
                            delFee.toLongOrNull() ?: 3500L
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Enregistrer les taux", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
