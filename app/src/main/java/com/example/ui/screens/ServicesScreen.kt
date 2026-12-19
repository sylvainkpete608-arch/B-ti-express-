package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InstallerProfile
import com.example.data.MON_NUMERO
import com.example.data.ServiceSpecialty
import com.example.data.UserProfile
import com.example.data.dialPhone
import com.example.data.formatFcfa
import com.example.ui.components.BatiContactFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HeaderPhoneChip
import com.example.ui.components.InstallerAvatar
import com.example.ui.components.LomeDistrictDropdown
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.specialtyIcon
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun ServicesScreen(
    installers: List<InstallerProfile>,
    userProfile: UserProfile?,
    fallbackName: String,
    isBusy: Boolean,
    onCreateServiceRequest: (
        customerName: String,
        customerPhone: String,
        installer: InstallerProfile,
        title: String,
        description: String,
        district: String,
        address: String,
        preferredDate: String,
        onSuccess: () -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSpecialty by remember { mutableStateOf<String?>(null) }
    var selectedInstaller by remember { mutableStateOf<InstallerProfile?>(null) }

    val filtered = remember(installers, selectedSpecialty) {
        if (selectedSpecialty == null) installers
        else installers.filter { it.specialty == selectedSpecialty }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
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
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Engineering,
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Services d'installation",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Artisans vérifiés & devis rapides à Lomé",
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

        // 6 Trade filter chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Corps de métier",
                    actionText = if (selectedSpecialty != null) "Tous" else null,
                    onAction = { selectedSpecialty = null },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedSpecialty == null,
                            onClick = { selectedSpecialty = null },
                            label = { Text("Tous (${installers.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(ServiceSpecialty.entries) { spec ->
                        val active = selectedSpecialty == spec.code
                        FilterChip(
                            selected = active,
                            onClick = { selectedSpecialty = if (active) null else spec.code },
                            leadingIcon = {
                                Icon(
                                    imageVector = specialtyIcon(spec.code),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (active) Color.White else OrangeAccent
                                )
                            },
                            label = { Text(spec.labelFr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrangeAccent,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("spec_chip_${spec.code}")
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Default.Build,
                    title = "Aucun artisan disponible",
                    subtitle = "Choisissez une autre spécialité pour voir nos professionnels à Lomé.",
                    actionLabel = "Voir tous les artisans",
                    onAction = { selectedSpecialty = null }
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.ownerId } }) { installer ->
                InstallerCard(
                    installer = installer,
                    onRequestQuote = { selectedInstaller = installer },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item {
            BatiContactFooter()
        }
    }

    val chosen = selectedInstaller
    if (chosen != null) {
        ServiceRequestSheet(
            installer = chosen,
            userProfile = userProfile,
            fallbackName = fallbackName,
            isBusy = isBusy,
            onDismiss = { selectedInstaller = null },
            onSubmit = { name, phone, title, desc, district, addr, date ->
                onCreateServiceRequest(
                    name, phone, chosen, title, desc, district, addr, date
                ) {
                    selectedInstaller = null
                }
            }
        )
    }
}

@Composable
private fun InstallerCard(
    installer: InstallerProfile,
    onRequestQuote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = ServiceSpecialty.fromCode(installer.specialty)
    Surface(
        onClick = onRequestQuote,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("installer_card_${installer.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                InstallerAvatar(
                    specialty = installer.specialty,
                    size = 60.dp,
                    verified = installer.verified
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = installer.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        StatusBadge(
                            label = if (installer.available) "Disponible" else "Occupé",
                            containerColor = if (installer.available) SuccessContainer else OrangeContainer,
                            contentColor = if (installer.available) SuccessGreen else OrangeAccent
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = specialtyIcon(installer.specialty),
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = spec.labelFr,
                            style = MaterialTheme.typography.labelMedium,
                            color = OrangeAccent
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${installer.district}, Lomé",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = String.format(java.util.Locale.FRANCE, "%.1f", installer.rating),
                                style = MaterialTheme.typography.labelMedium,
                                color = NavyPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.WorkHistory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${installer.experienceYears} ans · ${installer.jobsDone} chantiers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (installer.bio.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = installer.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Déplacement : ${formatFcfa(installer.calloutFeeFcfa)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyPrimary
                    )
                    Text(
                        text = "Tarif indicatif : ${formatFcfa(installer.hourlyRateFcfa)}/h",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onRequestQuote,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("request_quote_${installer.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.RequestQuote,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Demander un devis")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServiceRequestSheet(
    installer: InstallerProfile,
    userProfile: UserProfile?,
    fallbackName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customerName by remember { mutableStateOf(userProfile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var customerPhone by remember { mutableStateOf(userProfile?.phone?.ifBlank { "+228 " } ?: "+228 ") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var district by remember { mutableStateOf(userProfile?.district?.ifBlank { "Tokoin" } ?: "Tokoin") }
    var address by remember { mutableStateOf(userProfile?.address ?: "") }
    var preferredDate by remember { mutableStateOf("Sous 48 heures") }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                InstallerAvatar(specialty = installer.specialty, size = 48.dp, verified = installer.verified)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Devis · ${installer.fullName}",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyPrimary
                    )
                    Text(
                        text = "${ServiceSpecialty.fromCode(installer.specialty).labelFr} · ${installer.district}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OrangeAccent
                    )
                }
            }

            val context = LocalContext.current
            Surface(
                onClick = { dialPhone(context) },
                shape = RoundedCornerShape(10.dp),
                color = NavySoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Contact direct : $MON_NUMERO",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyPrimary
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Objet de l'intervention") },
                placeholder = { Text("Ex : Installation tableau électrique villa") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description des travaux") },
                placeholder = { Text("Précisez la surface, le matériel déjà acheté, l'urgence…") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_desc_input")
            )

            LomeDistrictDropdown(
                selectedDistrict = district,
                onSelect = { district = it },
                label = "Quartier du chantier"
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Repère / Adresse exacte") },
                placeholder = { Text("Ex : Près du carrefour Limousine, villa portail gris") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_address_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Votre nom") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = preferredDate,
                    onValueChange = { preferredDate = it },
                    label = { Text("Date souhaitée") },
                    leadingIcon = {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it },
                label = { Text("Téléphone (+228)") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_phone_input")
            )

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val err = when {
                        title.trim().length < 3 -> "Indiquez un titre d'au moins 3 caractères."
                        description.trim().length < 5 -> "Décrivez votre besoin (au moins 5 caractères)."
                        address.trim().length < 4 -> "Indiquez l'adresse ou un repère à Lomé."
                        customerPhone.trim().length < 4 -> "Renseignez un numéro de téléphone valide."
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        validationError = null
                        onSubmit(customerName, customerPhone, title, description, district, address, preferredDate)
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
                    .height(52.dp)
                    .testTag("submit_service_request_button")
            ) {
                Text(
                    text = if (isBusy) "Envoi en cours…" else "Envoyer la demande de devis",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
