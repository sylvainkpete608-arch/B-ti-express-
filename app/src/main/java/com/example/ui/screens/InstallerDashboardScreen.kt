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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.material3.TextButton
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
import com.example.data.ServiceRequest
import com.example.data.ServiceSpecialty
import com.example.data.ServiceStatus
import com.example.data.formatFcfa
import com.example.ui.components.BatiContactFooter
import com.example.ui.components.BatiSubScreenTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LomeDistrictDropdown
import com.example.ui.components.MetricStatCard
import com.example.ui.components.ServiceStatusBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun InstallerDashboardScreen(
    installerProfile: InstallerProfile?,
    requests: List<ServiceRequest>,
    revenueFcfa: Long,
    defaultName: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (
        fullName: String,
        specialty: String,
        district: String,
        experienceYears: Long,
        hourlyRateFcfa: Long,
        calloutFeeFcfa: Long,
        bio: String,
        phone: String,
        available: Boolean
    ) -> Unit,
    onSendQuote: (requestId: String, amountFcfa: Long, note: String, onSuccess: () -> Unit) -> Unit,
    onUpdateStatus: (requestId: String, status: ServiceStatus) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var quoteTarget by remember { mutableStateOf<ServiceRequest?>(null) }

    Scaffold(
        topBar = {
            Column {
                BatiSubScreenTopBar(
                    title = "Espace Installateur",
                    subtitle = installerProfile?.let { ServiceSpecialty.fromCode(it.specialty).labelFr }
                        ?: "Configurez votre profil artisan",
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
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Missions (${requests.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Mon profil pro") })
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                MetricStatCard(
                    label = "Devis validés",
                    value = formatFcfa(revenueFcfa),
                    icon = Icons.Default.Payments,
                    accentColor = OrangeAccent,
                    modifier = Modifier.weight(1.25f)
                )
                MetricStatCard(
                    label = "En attente",
                    value = "${requests.count { it.status == ServiceStatus.DEMANDEE.code }}",
                    icon = Icons.Default.RequestQuote,
                    accentColor = NavyPrimary,
                    modifier = Modifier.weight(0.75f)
                )
            }

            when (selectedTab) {
                0 -> {
                    if (requests.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Build,
                            title = "Aucune demande d'intervention",
                            subtitle = "Complétez votre fiche métier pour recevoir des demandes de devis à Lomé.",
                            actionLabel = "Configurer mon profil",
                            onAction = { selectedTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(requests, key = { it.id }) { req ->
                                InstallerRequestCard(
                                    request = req,
                                    onQuoteClick = { quoteTarget = req },
                                    onAdvance = { status -> onUpdateStatus(req.id, status) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    InstallerProfileForm(
                        profile = installerProfile,
                        defaultName = defaultName,
                        isBusy = isBusy,
                        onSave = onSaveProfile,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    val target = quoteTarget
    if (target != null) {
        SendQuoteDialog(
            request = target,
            isBusy = isBusy,
            onDismiss = { quoteTarget = null },
            onSend = { amount, note ->
                onSendQuote(target.id, amount, note) { quoteTarget = null }
            }
        )
    }
}

@Composable
private fun InstallerRequestCard(
    request: ServiceRequest,
    onQuoteClick: () -> Unit,
    onAdvance: (ServiceStatus) -> Unit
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
                    Text(request.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Text(
                        "${request.customerName} · ${request.customerPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ServiceStatusBadge(request.status)
            }
            Text(request.description, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
            Text(
                "Chantier : ${request.district} · ${request.address} (${request.preferredDate})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (request.quoteAmountFcfa > 0L) {
                Text(
                    "Devis envoyé : ${formatFcfa(request.quoteAmountFcfa)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = OrangeAccent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (ServiceStatus.fromCode(request.status)) {
                    ServiceStatus.DEMANDEE -> {
                        Button(
                            onClick = onQuoteClick,
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Envoyer un devis")
                        }
                        OutlinedButton(
                            onClick = { onAdvance(ServiceStatus.ANNULEE) },
                            border = BorderStroke(1.dp, ErrorRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                        ) {
                            Text("Refuser")
                        }
                    }
                    ServiceStatus.ACCEPTEE -> {
                        Button(
                            onClick = { onAdvance(ServiceStatus.EN_COURS) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Démarrer les travaux")
                        }
                    }
                    ServiceStatus.EN_COURS -> {
                        Button(
                            onClick = { onAdvance(ServiceStatus.TERMINEE) },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Terminer le chantier")
                        }
                    }
                    else -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstallerProfileForm(
    profile: InstallerProfile?,
    defaultName: String,
    isBusy: Boolean,
    onSave: (String, String, String, Long, Long, Long, String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember(profile) { mutableStateOf(profile?.fullName?.ifBlank { defaultName } ?: defaultName) }
    var specialty by remember(profile) { mutableStateOf(profile?.specialty ?: ServiceSpecialty.PLOMBERIE.code) }
    var district by remember(profile) { mutableStateOf(profile?.district?.ifBlank { "Tokoin" } ?: "Tokoin") }
    var expStr by remember(profile) { mutableStateOf(profile?.experienceYears?.toString() ?: "5") }
    var hourlyStr by remember(profile) { mutableStateOf(profile?.hourlyRateFcfa?.toString() ?: "4500") }
    var calloutStr by remember(profile) { mutableStateOf(profile?.calloutFeeFcfa?.toString() ?: "5000") }
    var bio by remember(profile) { mutableStateOf(profile?.bio ?: "") }
    var phone by remember(profile) { mutableStateOf(profile?.businessPhone?.ifBlank { MON_NUMERO } ?: MON_NUMERO) }
    var available by remember(profile) { mutableStateOf(profile?.available ?: true) }
    var specExpanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (profile?.verified == true) {
            Surface(shape = RoundedCornerShape(12.dp), color = SuccessContainer, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("Artisan certifié BÂTI EXPRESS", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                }
            }
        }
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Nom complet / Entreprise") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        ExposedDropdownMenuBox(expanded = specExpanded, onExpandedChange = { specExpanded = !specExpanded }) {
            OutlinedTextField(
                value = ServiceSpecialty.fromCode(specialty).labelFr,
                onValueChange = {},
                readOnly = true,
                label = { Text("Spécialité") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = specExpanded) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = specExpanded, onDismissRequest = { specExpanded = false }) {
                ServiceSpecialty.entries.forEach { spec ->
                    DropdownMenuItem(
                        text = { Text(spec.labelFr) },
                        onClick = {
                            specialty = spec.code
                            specExpanded = false
                        }
                    )
                }
            }
        }
        LomeDistrictDropdown(selectedDistrict = district, onSelect = { district = it }, label = "Zone principale")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = expStr,
                onValueChange = { expStr = it.filter(Char::isDigit) },
                label = { Text("Expérience (ans)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = calloutStr,
                onValueChange = { calloutStr = it.filter(Char::isDigit) },
                label = { Text("Déplacement (FCFA)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = hourlyStr,
            onValueChange = { hourlyStr = it.filter(Char::isDigit) },
            label = { Text("Tarif horaire indicatif (FCFA/h)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Téléphone professionnel (+228)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            label = { Text("Présentation & compétences") },
            minLines = 3,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Disponible pour nouveaux chantiers", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
            Switch(checked = available, onCheckedChange = { available = it })
        }
        Button(
            onClick = {
                onSave(
                    fullName,
                    specialty,
                    district,
                    expStr.toLongOrNull() ?: 0L,
                    hourlyStr.toLongOrNull() ?: 0L,
                    calloutStr.toLongOrNull() ?: 0L,
                    bio,
                    phone,
                    available
                )
            },
            enabled = !isBusy && fullName.trim().length >= 2,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Enregistrer ma fiche pro", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun SendQuoteDialog(
    request: ServiceRequest,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSend: (Long, String) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("Inclut main d'œuvre et déplacement à Lomé.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Envoyer un devis", color = NavyPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(request.title, style = MaterialTheme.typography.titleSmall, color = OrangeAccent)
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter(Char::isDigit) },
                    label = { Text("Montant total (FCFA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Détails / délai") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(amountStr.toLongOrNull() ?: 0L, note) },
                enabled = !isBusy && (amountStr.toLongOrNull() ?: 0L) > 0L,
                colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent, contentColor = Color.White)
            ) {
                Text("Envoyer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
