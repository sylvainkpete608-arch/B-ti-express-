package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Foundation
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Roofing
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LOME_DISTRICTS
import com.example.data.MON_NUMERO
import com.example.data.OrderStatus
import com.example.data.ProductCategory
import com.example.data.SellerProfile
import com.example.data.ServiceSpecialty
import com.example.data.ServiceStatus
import com.example.data.dialPhone
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

fun categoryIcon(code: String): ImageVector = when (code) {
    ProductCategory.CIMENT.code -> Icons.Default.Foundation
    ProductCategory.FER.code -> Icons.Default.Hardware
    ProductCategory.SABLE.code -> Icons.Default.Layers
    ProductCategory.BRIQUES.code -> Icons.Default.ViewAgenda
    ProductCategory.TOLES.code -> Icons.Default.Roofing
    ProductCategory.PEINTURE.code -> Icons.Default.FormatPaint
    ProductCategory.CARRELAGE.code -> Icons.Default.GridView
    ProductCategory.PLOMBERIE.code -> Icons.Default.Plumbing
    ProductCategory.ELECTRICITE.code -> Icons.Default.Bolt
    else -> Icons.Default.HomeRepairService
}

fun specialtyIcon(code: String): ImageVector = when (code) {
    ServiceSpecialty.PLOMBERIE.code -> Icons.Default.Plumbing
    ServiceSpecialty.ELECTRICITE.code -> Icons.Default.Bolt
    ServiceSpecialty.MACONNERIE.code -> Icons.Default.Foundation
    ServiceSpecialty.PEINTURE.code -> Icons.Default.FormatPaint
    ServiceSpecialty.CARRELAGE.code -> Icons.Default.GridView
    ServiceSpecialty.MENUISERIE.code -> Icons.Default.Carpenter
    else -> Icons.Default.Build
}

fun categoryDrawableRes(code: String): Int = when (code) {
    ProductCategory.CIMENT.code,
    ProductCategory.SABLE.code,
    ProductCategory.BRIQUES.code -> R.drawable.img_materials_masonry
    else -> R.drawable.img_materials_finishing
}

@Composable
fun ProductVisual(
    category: String,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true
) {
    val cat = ProductCategory.fromCode(category)
    val accentColor = when (cat) {
        ProductCategory.CIMENT, ProductCategory.BRIQUES -> NavyPrimary
        ProductCategory.FER, ProductCategory.TOLES -> NavyContainer
        ProductCategory.SABLE -> Color(0xFFB45309)
        ProductCategory.PEINTURE -> OrangeAccent
        ProductCategory.CARRELAGE -> Color(0xFF0F766E)
        ProductCategory.PLOMBERIE -> InfoBlue
        ProductCategory.ELECTRICITE -> Color(0xFFD97706)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NavySoft)
    ) {
        Image(
            painter = painterResource(id = categoryDrawableRes(category)),
            contentDescription = cat.labelFr,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.45f))
                    )
                )
        )
        if (showBadge) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = cat.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun InstallerAvatar(
    specialty: String,
    size: Dp = 58.dp,
    verified: Boolean = false
) {
    Box(modifier = Modifier.size(size)) {
        Image(
            painter = painterResource(id = R.drawable.img_installer_pro),
            contentDescription = ServiceSpecialty.fromCode(specialty).labelFr,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(2.dp, OrangeAccent.copy(alpha = 0.85f), CircleShape)
        )
        if (verified) {
            Surface(
                shape = CircleShape,
                color = NavyPrimary,
                border = BorderStroke(1.5.dp, Color.White),
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = "Artisan certifié",
                    tint = OrangeAccent,
                    modifier = Modifier.padding(2.dp)
                )
            }
        }
    }
}

@Composable
fun StatusBadge(label: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun OrderStatusBadge(statusCode: String) {
    val st = OrderStatus.fromCode(statusCode)
    val (bg, fg) = when (st) {
        OrderStatus.EN_ATTENTE -> WarningContainer to WarningAmber
        OrderStatus.CONFIRMEE -> InfoContainer to InfoBlue
        OrderStatus.EN_PREPARATION -> OrangeContainer to Color(0xFFC2410C)
        OrderStatus.EN_LIVRAISON -> NavySoft to NavyPrimary
        OrderStatus.LIVREE -> SuccessContainer to SuccessGreen
        OrderStatus.ANNULEE -> ErrorContainer to ErrorRed
    }
    StatusBadge(label = st.labelFr, containerColor = bg, contentColor = fg)
}

@Composable
fun ServiceStatusBadge(statusCode: String) {
    val st = ServiceStatus.fromCode(statusCode)
    val (bg, fg) = when (st) {
        ServiceStatus.DEMANDEE -> WarningContainer to WarningAmber
        ServiceStatus.DEVIS_ENVOYE -> OrangeContainer to Color(0xFFC2410C)
        ServiceStatus.ACCEPTEE -> InfoContainer to InfoBlue
        ServiceStatus.EN_COURS -> NavySoft to NavyPrimary
        ServiceStatus.TERMINEE -> SuccessContainer to SuccessGreen
        ServiceStatus.ANNULEE -> ErrorContainer to ErrorRed
    }
    StatusBadge(label = st.labelFr, containerColor = bg, contentColor = fg)
}

@Composable
fun OrderStepTracker(statusCode: String, modifier: Modifier = Modifier) {
    val st = OrderStatus.fromCode(statusCode)
    if (st == OrderStatus.ANNULEE) {
        Surface(
            color = ErrorContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = "Commande annulée",
                style = MaterialTheme.typography.labelMedium,
                color = ErrorRed,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        return
    }
    val steps = listOf("Reçue", "Confirmée", "Préparée", "En route", "Livrée")
    val activeIdx = st.stepIndex.coerceIn(0, 4)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, label ->
            val done = idx <= activeIdx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(0.5f)
                                .height(3.dp)
                                .background(if (idx <= activeIdx) OrangeAccent else MaterialTheme.colorScheme.outline)
                        )
                    }
                    if (idx < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxWidth(0.5f)
                                .height(3.dp)
                                .background(if (idx < activeIdx) OrangeAccent else MaterialTheme.colorScheme.outline)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (done) OrangeAccent else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.5.dp,
                                if (done) OrangeAccent else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                    ) {
                        if (done) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) NavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (idx == activeIdx) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BatiSubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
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
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour",
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                HeaderPhoneChip(modifier = Modifier.padding(end = 4.dp))
            }
        }
    }
}

@Composable
fun HeaderPhoneChip(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White.copy(alpha = 0.16f),
    contentColor: Color = Color.White,
    iconTint: Color = OrangeAccent
) {
    val context = LocalContext.current
    Surface(
        onClick = { dialPhone(context) },
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = modifier.testTag("header_phone_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = "Appeler $MON_NUMERO",
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = MON_NUMERO,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BatiContactFooter(
    modifier: Modifier = Modifier,
    darkBackground: Boolean = false
) {
    val context = LocalContext.current
    val titleColor = if (darkBackground) Color.White else NavyPrimary
    val subtitleColor = if (darkBackground) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = if (darkBackground) Color.White.copy(alpha = 0.14f) else OrangeContainer
    val pillText = if (darkBackground) Color.White else NavyPrimary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("app_contact_footer")
    ) {
        Text(
            text = "BÂTI EXPRESS · Lomé, Togo",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = titleColor,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Construisez mieux, achetez vite, installez facilement.",
            style = MaterialTheme.typography.bodySmall,
            color = subtitleColor,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(2.dp))
        Surface(
            onClick = { dialPhone(context) },
            shape = RoundedCornerShape(999.dp),
            color = pillBg,
            modifier = Modifier.testTag("footer_phone_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Appeler BÂTI EXPRESS",
                    tint = OrangeAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = MON_NUMERO,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = pillText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = OrangeAccent,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = NavyPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SellerMiniCard(
    seller: SellerProfile,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavySoft)
            ) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = NavyPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = seller.shopName,
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (seller.verified) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Vendeur vérifié",
                            tint = OrangeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${seller.district}, Lomé",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = String.format(java.util.Locale.FRANCE, "%.1f", seller.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyPrimary
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = OrangeAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = MON_NUMERO,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = NavyPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = modifier
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = modifier
        ) {
            content()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = NavyPrimary
        )
        if (!actionText.isNullOrBlank() && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = OrangeAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(OrangeContainer)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OrangeAccent,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = NavyPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.Button(
                onClick = onAction,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = OrangeAccent,
                    contentColor = Color.White
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LomeDistrictDropdown(
    selectedDistrict: String,
    onSelect: (String) -> Unit,
    label: String = "Quartier à Lomé",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedDistrict,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = OrangeAccent)
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LOME_DISTRICTS.forEach { district ->
                DropdownMenuItem(
                    text = { Text(district) },
                    onClick = {
                        onSelect(district)
                        expanded = false
                    }
                )
            }
        }
    }
}
