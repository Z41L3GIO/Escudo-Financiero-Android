package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SipresEntity
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SipresScreen(
    entities: List<SipresEntity>,
    totalCount: Int,
    query: String,
    sectors: List<String>,
    selectedSector: String,
    onlyActive: Boolean,
    onQueryChange: (String) -> Unit,
    onSectorSelected: (String) -> Unit,
    onToggleOnlyActive: () -> Unit,
    onStartComplaint: (SipresEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedEntity by remember { mutableStateOf<SipresEntity?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            SectionHeader(
                title = "Directorio SIPRES",
                subtitle = "${entities.size} de $totalCount instituciones mostradas (100% offline)",
                icon = Icons.Rounded.AccountBalance
            )
            Spacer(Modifier.height(12.dp))
            EscudoSearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = "Nombre, razón social o folio SIPRES...",
                testTag = "sipres_search_input"
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = onlyActive,
                        onClick = onToggleOnlyActive,
                        label = { Text(if (onlyActive) "Solo en operación" else "Incluir históricas") },
                        modifier = Modifier.testTag("sipres_active_chip")
                    )
                }
                items(sectors) { sector ->
                    val shortLabel = when {
                        sector == "TODOS" -> "Todos los sectores"
                        sector.length > 26 -> sector.take(24) + "…"
                        else -> sector
                    }
                    FilterChip(
                        selected = selectedSector == sector,
                        onClick = { onSectorSelected(sector) },
                        label = { Text(shortLabel) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (entities.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = LegalGold,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Sin resultados en SIPRES",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Si una empresa te ofrece préstamos y no figura en SIPRES, verifica el Radar de Apps y nunca pagues anticipos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(entities, key = { "${it.f}_${it.s}" }) { entity ->
                        SipresEntityCard(
                            entity = entity,
                            onClick = { selectedEntity = entity }
                        )
                    }
                }
            }
        }
    }

    selectedEntity?.let { entity ->
        ModalBottomSheet(
            onDismissRequest = { selectedEntity = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            SipresDetailSheetContent(
                entity = entity,
                onStartComplaint = {
                    selectedEntity = null
                    onStartComplaint(entity)
                }
            )
        }
    }
}

@Composable
private fun SipresEntityCard(
    entity: SipresEntity,
    onClick: () -> Unit
) {
    val badgeColor = when {
        entity.activa && entity.isRegulated -> LegalEmerald
        !entity.activa -> LegalGold
        else -> AlertCrimson
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("sipres_card_${entity.f}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = entity.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = if (entity.activa) entity.r else "HISTÓRICA",
                    containerColor = badgeColor.copy(alpha = 0.14f),
                    contentColor = badgeColor
                )
            }
            Text(
                text = entity.s,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Folio #${entity.f}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LegalGold
                )
                Text(
                    text = "• ${entity.t}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SipresDetailSheetContent(
    entity: SipresEntity,
    onStartComplaint: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = "FOLIO SIPRES #${entity.f}",
                containerColor = LegalGold.copy(alpha = 0.15f),
                contentColor = LegalGold
            )
            StatusPill(
                text = entity.e.ifBlank { entity.r },
                containerColor = (if (entity.activa) LegalEmerald else LegalGold).copy(alpha = 0.15f),
                contentColor = if (entity.activa) LegalEmerald else LegalGold
            )
        }

        Text(text = entity.displayName, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = entity.s,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider()

        DetailRow(Icons.Rounded.AccountBalance, "Sector", "${entity.t} (${entity.d})")

        entity.garantiaDepositos?.let { g ->
            val desc = g.fondoAlterno.ifBlank {
                if (g.aplicaIpab) "IPAB (hasta 400,000 UDIS)" else "Sin seguro IPAB de depósitos"
            }
            DetailRow(Icons.Rounded.Shield, "Garantía de Depósitos", desc)
        }

        entity.une?.let { une ->
            if (une.email.isNotBlank()) DetailRow(Icons.Rounded.Email, "Correo UNE", une.email)
            if (une.telefono.isNotBlank()) DetailRow(Icons.Rounded.Phone, "Teléfono UNE / CONDUSEF", une.telefono)
            if (une.web.isNotBlank()) DetailRow(Icons.Rounded.Language, "Sitio oficial", une.web)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (entity.quejaElectronicaHabilitada) {
                StatusPill("Queja Electrónica", LegalEmerald.copy(alpha = 0.14f), LegalEmerald)
            }
            if (entity.redecoSujeto) {
                StatusPill("Sujeta a REDECO", LegalGold.copy(alpha = 0.14f), LegalGold)
            }
            if (entity.reusAplica) {
                StatusPill("Aplica REUS", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        if (!entity.notaRegulatoria.isNullOrBlank()) {
            Surface(
                color = LegalGold.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = LegalGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text = entity.notaRegulatoria, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!entity.entidadSucesoraNombre.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Entidad sucesora: ${entity.entidadSucesoraNombre} (Folio #${entity.entidadSucesoraFolio.orEmpty()})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = onStartComplaint,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sipres_start_complaint_btn")
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Iniciar Escrito / Queja PDF")
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LegalGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
