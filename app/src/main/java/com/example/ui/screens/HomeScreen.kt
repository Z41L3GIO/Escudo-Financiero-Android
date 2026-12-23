package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import com.example.data.repository.EscudoRepository
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.LegalGoldBright
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianElevated
import com.example.ui.viewmodel.AppDestination

@Composable
fun HomeScreen(
    sipresList: List<SipresEntity>,
    loanApps: List<LoanAppRecord>,
    vaultCount: Int,
    onNavigate: (AppDestination, Int?) -> Unit,
    onOpenSipresSearch: (String) -> Unit,
    onOpenRadarSearch: (String) -> Unit,
    onShowLegalDialog: () -> Unit,
    onRequestPanicWipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickQuery by remember { mutableStateOf("") }

    val quickMatches = remember(quickQuery, sipresList, loanApps) {
        val norm = EscudoRepository.normalizeText(quickQuery)
        if (norm.length < 2) {
            Pair(emptyList<SipresEntity>(), emptyList<LoanAppRecord>())
        } else {
            val sMatches = sipresList.filter {
                EscudoRepository.normalizeText(it.displayName).contains(norm) ||
                    EscudoRepository.normalizeText(it.s).contains(norm) ||
                    it.f.contains(norm)
            }.take(3)
            val aMatches = loanApps.filter {
                EscudoRepository.normalizeText(it.app).contains(norm)
            }.take(3)
            Pair(sMatches, aMatches)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Executive Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ObsidianBase, ObsidianElevated, Color(0xFF1F2B44))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = "100% OFFLINE • PRIVACIDAD LOCAL",
                                containerColor = LegalGoldBright.copy(alpha = 0.18f),
                                contentColor = Color(0xFFFDE68A)
                            )
                        }
                        Text(
                            text = "Defensa Financiera Ciudadana",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Verifica instituciones en SIPRES, detecta apps montadeudas, audita el CAT real y genera escritos legales en PDF sin enviar tus datos a la nube.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroStatChip(
                                value = "${sipresList.size}",
                                label = "Entidades SIPRES",
                                accent = Color(0xFF6EE7B7),
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatChip(
                                value = "${loanApps.size}",
                                label = "Apps en Radar",
                                accent = Color(0xFFFDA4AF),
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatChip(
                                value = "$vaultCount",
                                label = "En Bóveda",
                                accent = Color(0xFFFDE68A),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Global Quick Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EscudoSearchField(
                        query = quickQuery,
                        onQueryChange = { quickQuery = it },
                        placeholder = "Buscar banco, SOFIPO o app de préstamo...",
                        testTag = "home_global_search"
                    )

                    if (quickQuery.trim().length >= 2) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (quickMatches.first.isEmpty() && quickMatches.second.isEmpty()) {
                                    Text(
                                        text = "Sin coincidencias directas para \"$quickQuery\". Precaución si te ofrecen un préstamo con anticipo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    if (quickMatches.first.isNotEmpty()) {
                                        Text(
                                            text = "DIRECTORIO SIPRES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LegalEmerald
                                        )
                                        quickMatches.first.forEach { ent ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onOpenSipresSearch(ent.displayName) }
                                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = ent.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Folio #${ent.f} • ${ent.t}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                StatusPill(
                                                    text = if (ent.isRegulated) "REGULADA" else ent.r,
                                                    containerColor = LegalEmerald.copy(alpha = 0.14f),
                                                    contentColor = LegalEmerald
                                                )
                                            }
                                        }
                                    }
                                    if (quickMatches.second.isNotEmpty()) {
                                        Text(
                                            text = "RADAR APPS DE PRÉSTAMO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AlertCrimson
                                        )
                                        quickMatches.second.forEach { app ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onOpenRadarSearch(app.app) }
                                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        text = app.app,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${formatNumber(app.reportes)} reportes • CONDUSEF: ${app.condusef}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                StatusPill(
                                                    text = app.riskLabel,
                                                    containerColor = AlertCrimson.copy(alpha = 0.12f),
                                                    contentColor = AlertCrimson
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

            // Modules Grid (2 columns)
            item {
                SectionHeader(
                    title = "Herramientas de Defensa",
                    subtitle = "Selecciona un módulo para comenzar"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleActionCard(
                            title = "Directorio SIPRES",
                            subtitle = "Valida 409 bancos, SOFIPOs, Fintechs y su UNE",
                            icon = Icons.Rounded.AccountBalance,
                            accent = LegalEmerald,
                            testTag = "home_card_sipres",
                            onClick = { onNavigate(AppDestination.SIPRES, null) },
                            modifier = Modifier.weight(1f)
                        )
                        ModuleActionCard(
                            title = "Radar Montadeudas",
                            subtitle = "Consulta 399 apps reportadas y estatus Play",
                            icon = Icons.Rounded.PhonelinkErase,
                            accent = AlertCrimson,
                            testTag = "home_card_radar",
                            onClick = { onNavigate(AppDestination.RADAR, null) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleActionCard(
                            title = "Auditor CAT y SCJN",
                            subtitle = "Calcula CAT real Banxico, usura y moratorios",
                            icon = Icons.Rounded.Calculate,
                            accent = LegalGold,
                            testTag = "home_card_auditor",
                            onClick = { onNavigate(AppDestination.AUDITOR, 0) },
                            modifier = Modifier.weight(1f)
                        )
                        ModuleActionCard(
                            title = "Plazos CNBV 26–28",
                            subtitle = "Vencimientos hábiles Art. 23, 50 Bis y 68",
                            icon = Icons.Rounded.CalendarMonth,
                            accent = InfoIndigo,
                            testTag = "home_card_calendario",
                            onClick = { onNavigate(AppDestination.AUDITOR, 2) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleActionCard(
                            title = "Generador PDF",
                            subtitle = "6 plantillas CONDUSEF/UNE/088 + CURP RENAPO",
                            icon = Icons.Rounded.Description,
                            accent = LegalGold,
                            testTag = "home_card_pdf",
                            onClick = { onNavigate(AppDestination.ESCRITOS, 0) },
                            modifier = Modifier.weight(1f)
                        )
                        ModuleActionCard(
                            title = "EscudoBot Forense",
                            subtitle = "Analiza mensajes sospechosos 100% offline",
                            icon = Icons.Rounded.Psychology,
                            accent = InfoIndigo,
                            testTag = "home_card_forense",
                            onClick = { onNavigate(AppDestination.ESCRITOS, 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Vault & Panic Wipe Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = LegalGold
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Bóveda Cifrada y Salida Segura",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Tus borradores se cifran localmente con AES-256-GCM y expiran en 7 días. Puedes eliminar todo rastro local al instante.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigate(AppDestination.ESCRITOS, 2) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_open_vault_btn")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bóveda ($vaultCount)")
                            }
                            Button(
                                onClick = onRequestPanicWipe,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlertCrimson,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_panic_wipe_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Borrado Rápido")
                            }
                        }
                    }
                }
            }

            // Civic Disclaimer Banner
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onShowLegalDialog)
                        .testTag("home_legal_disclaimer_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = LegalGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Deslinde de Responsabilidad (Safe Harbor)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.disclaimer_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroStatChip(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCBD5E1),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModuleActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
