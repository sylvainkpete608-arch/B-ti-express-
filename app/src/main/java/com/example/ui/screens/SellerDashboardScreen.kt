package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MON_NUMERO
import com.example.data.MaterialOrder
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.SellerProfile
import com.example.data.formatFcfa
import com.example.data.formatTimestampFr
import com.example.ui.components.BatiContactFooter
import com.example.ui.components.BatiSubScreenTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LomeDistrictDropdown
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ProductVisual
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun SellerDashboardScreen(
    sellerProfile: SellerProfile?,
    myProducts: List<Product>,
    sellerOrders: List<MaterialOrder>,
    revenueFcfa: Long,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveStore: (shopName: String, district: String, description: String, phone: String) -> Unit,
    onSaveProduct: (
        productId: String?,
        name: String,
        category: String,
        priceFcfa: Long,
        unit: String,
        stockQty: Long,
        description: String,
        active: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                BatiSubScreenTopBar(
                    title = "Espace Vendeur",
                    subtitle = sellerProfile?.shopName?.ifBlank { "Configurez votre boutique" } ?: "Gérez produits & commandes",
                    onBack = onBack
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = NavyPrimary,
                    contentColor = Color.White,
                    indicator = { pos ->
                        SecondaryIndicator(Modifier.tabIndicatorOffset(pos[selectedTab]), color = OrangeAccent)
                    }
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Produits (${myProducts.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Commandes (${sellerOrders.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Ma boutique") })
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showProductSheet = true
                    },
                    containerColor = OrangeAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Ajouter un produit")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // KPI Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                MetricStatCard(
                    label = "Chiffre d'affaires",
                    value = formatFcfa(revenueFcfa),
                    icon = Icons.Default.Payments,
                    accentColor = OrangeAccent,
                    modifier = Modifier.weight(1.25f)
                )
                MetricStatCard(
                    label = "Actives",
                    value = "${sellerOrders.count { it.status !in listOf(OrderStatus.LIVREE.code, OrderStatus.ANNULEE.code) }}",
                    icon = Icons.Default.ReceiptLong,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(0.75f)
                )
            }

            when (selectedTab) {
                0 -> {
                    if (myProducts.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Inventory2,
                            title = "Aucun produit publié",
                            subtitle = "Ajoutez vos sacs de ciment, fers à béton, tôles ou peintures pour vendre à Lomé.",
                            actionLabel = "Ajouter un matériau",
                            onAction = {
                                editingProduct = null
                                showProductSheet = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(myProducts, key = { it.id }) { prod ->
                                SellerProductRow(
                                    product = prod,
                                    onEdit = {
                                        editingProduct = prod
                                        showProductSheet = true
                                    },
                                    onDelete = { onDeleteProduct(prod.id) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (sellerOrders.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.ReceiptLong,
                            title = "Aucune commande reçue",
                            subtitle = "Les commandes clients contenant vos matériaux apparaîtront ici en temps réel.",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(sellerOrders, key = { it.id }) { order ->
                                SellerOrderCard(
                                    order = order,
                                    onAdvance = { next -> onUpdateOrderStatus(order.id, next) }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    SellerStoreForm(
                        sellerProfile = sellerProfile,
                        isBusy = isBusy,
                        onSave = onSaveStore,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showProductSheet) {
        ProductEditorSheet(
            product = editingProduct,
            isBusy = isBusy,
            onDismiss = { showProductSheet = false },
            onSave = { name, category, price, unit, stock, desc, active ->
                onSaveProduct(editingProduct?.id, name, category, price, unit, stock, desc, active) {
                    showProductSheet = false
                }
            }
        )
    }
}

@Composable
private fun SellerProductRow(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            ProductVisual(
                category = product.category,
                showBadge = false,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                Text(
                    text = "${formatFcfa(product.priceFcfa)} / ${product.unit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = OrangeAccent
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Stock : ${product.stockQty}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!product.active) {
                        StatusBadge("Masqué", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Modifier", tint = NavyPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = ErrorRed)
            }
        }
    }
}

@Composable
private fun SellerOrderCard(
    order: MaterialOrder,
    onAdvance: (OrderStatus) -> Unit
) {
    val st = OrderStatus.fromCode(order.status)
    val nextStatus = when (st) {
        OrderStatus.EN_ATTENTE -> OrderStatus.CONFIRMEE to "Confirmer"
        OrderStatus.CONFIRMEE -> OrderStatus.EN_PREPARATION to "Préparer"
        OrderStatus.EN_PREPARATION -> OrderStatus.EN_LIVRAISON to "Expédier"
        OrderStatus.EN_LIVRAISON -> OrderStatus.LIVREE to "Marquer livrée"
        else -> null
    }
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
                    Text(order.customerName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Text(
                        "${order.customerPhone} · ${formatTimestampFr(order.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusBadge(order.status)
            }
            Text(order.itemSummary, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
            Text(
                "Livraison : ${order.deliveryDistrict} · ${order.deliveryAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Sous-total : ${formatFcfa(order.subtotalFcfa)} (Commission : ${formatFcfa(order.commissionFcfa)})",
                style = MaterialTheme.typography.labelMedium,
                color = OrangeAccent
            )
            if (nextStatus != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAdvance(nextStatus.first) },
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(nextStatus.second)
                    }
                    OutlinedButton(
                        onClick = { onAdvance(OrderStatus.ANNULEE) },
                        border = BorderStroke(1.dp, ErrorRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                    ) {
                        Text("Refuser")
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerStoreForm(
    sellerProfile: SellerProfile?,
    isBusy: Boolean,
    onSave: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var shopName by remember(sellerProfile) { mutableStateOf(sellerProfile?.shopName ?: "") }
    var district by remember(sellerProfile) { mutableStateOf(sellerProfile?.district?.ifBlank { "Tokoin" } ?: "Tokoin") }
    var phone by remember(sellerProfile) { mutableStateOf(sellerProfile?.businessPhone?.ifBlank { MON_NUMERO } ?: MON_NUMERO) }
    var description by remember(sellerProfile) { mutableStateOf(sellerProfile?.description ?: "") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (sellerProfile?.verified == true) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SuccessContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Boutique certifiée BÂTI EXPRESS", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                }
            }
        }
        OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it },
            label = { Text("Nom commercial de votre boutique") },
            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        LomeDistrictDropdown(selectedDistrict = district, onSelect = { district = it }, label = "Quartier du dépôt")
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Téléphone professionnel (+228)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Présentation & conditions de livraison") },
            minLines = 3,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onSave(shopName, district, description, phone) },
            enabled = !isBusy && shopName.trim().length >= 2,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Enregistrer ma boutique", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    product: Product?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, Long, String, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(product?.name ?: "") }
    var category by remember { mutableStateOf(product?.category ?: ProductCategory.CIMENT.code) }
    var priceStr by remember { mutableStateOf(product?.priceFcfa?.toString() ?: "") }
    var unit by remember { mutableStateOf(product?.unit ?: "Sac de 50 kg") }
    var stockStr by remember { mutableStateOf(product?.stockQty?.toString() ?: "100") }
    var description by remember { mutableStateOf(product?.description ?: "") }
    var active by remember { mutableStateOf(product?.active ?: true) }
    var catExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (product == null) "Nouveau matériau" else "Modifier le produit",
                style = MaterialTheme.typography.headlineSmall,
                color = NavyPrimary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom du matériau") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            ExposedDropdownMenuBox(
                expanded = catExpanded,
                onExpandedChange = { catExpanded = !catExpanded }
            ) {
                OutlinedTextField(
                    value = ProductCategory.fromCode(category).labelFr,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Catégorie") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    ProductCategory.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.labelFr) },
                            onClick = {
                                category = cat.code
                                catExpanded = false
                            }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prix (FCFA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stockStr,
                    onValueChange = { stockStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stock") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }
            OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text("Unité (ex : Sac 50 kg, Barre 12 m)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Visible en boutique", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                Switch(checked = active, onCheckedChange = { active = it })
            }
            Button(
                onClick = {
                    val price = priceStr.toLongOrNull() ?: 0L
                    val stock = stockStr.toLongOrNull() ?: 0L
                    onSave(name, category, price, unit, stock, description, active)
                },
                enabled = !isBusy && name.trim().length >= 2 && (priceStr.toLongOrNull() ?: 0L) > 0L,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (product == null) "Publier le matériau" else "Enregistrer")
            }
        }
    }
}
