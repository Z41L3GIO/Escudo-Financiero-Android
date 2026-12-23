package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SipresEntity
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.WebModuleHeader
import com.example.ui.components.WebMonoBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertRose
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk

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
    comparedEntities: List<SipresEntity> = emptyList(),
    onToggleCompare: (SipresEntity) -> Unit = {},
    onOpenComparator: () -> Unit = {},
    onStartReusComplaint: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedEntity by remember { mutableStateOf<SipresEntity?>(null) }
    var isTableView by remember { mutableStateOf(false) }
    var reusScenario by remember { mutableIntStateOf(-1) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editorial Web Module Header + Cuadrícula / Tabla de Auditoría switcher
            item {
                WebModuleHeader(
                    eyebrow = "Registro Oficial de Entidades Financieras",
                    title = "Directorio SIPRES & CNBV",
                    description = "${entities.size} de $totalCount instituciones formalmente reguladas en México. Consulta folios de registro, estatus operativo, compara entidades y genera quejas oficiales.",
                    icon = Icons.Rounded.AccountBalance,
                    trailingContent = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Vista:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    ViewModeChip(
                                        label = "Cuadrícula",
                                        icon = Icons.Rounded.GridView,
                                        selected = !isTableView,
                                        onClick = { isTableView = false }
                                    )
                                    ViewModeChip(
                                        label = "Tabla",
                                        icon = Icons.Rounded.TableRows,
                                        selected = isTableView,
                                        onClick = { isTableView = true }
                                    )
                                }
                            }
                            if (comparedEntities.isNotEmpty()) {
                                Surface(
                                    color = LegalGold.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenComparator)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, tint = LegalGold, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Comparar (${comparedEntities.size}/3)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = LegalGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }

            // Search + Sector Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EscudoSearchField(
                        query = query,
                        onQueryChange = onQueryChange,
                        placeholder = "Filtrar por nombre comercial, razón social o folio SIPRES (ej. BBVA, Nu, 40012)...",
                        testTag = "sipres_search_input"
                    )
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
                                sector == "TODOS" -> "Todas ($totalCount)"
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
                }
            }

            if (entities.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = LegalGold, modifier = Modifier.size(40.dp))
                            Text("Sin resultados en SIPRES", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Si una empresa te ofrece préstamos y no figura en SIPRES, verifica el Radar de Apps y nunca pagues anticipos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (isTableView) {
                // Tabla de Auditoría Responsiva (mirrors commit 302ed04)
                item {
                    SipresAuditTableHeader()
                }
                items(entities.take(80), key = { "tbl_${it.f}_${it.s}" }) { entity ->
                    val isCompared = comparedEntities.any { it.f == entity.f && it.s == entity.s }
                    SipresAuditTableRow(
                        entity = entity,
                        isCompared = isCompared,
                        onOpen = { selectedEntity = entity },
                        onToggleCompare = { onToggleCompare(entity) }
                    )
                }
            } else {
                items(entities.take(80), key = { "${it.f}_${it.s}" }) { entity ->
                    val isCompared = comparedEntities.any { it.f == entity.f && it.s == entity.s }
                    SipresEntityCard(
                        entity = entity,
                        isCompared = isCompared,
                        onClick = { selectedEntity = entity },
                        onToggleCompare = { onToggleCompare(entity) },
                        onStartComplaint = { onStartComplaint(entity) }
                    )
                }
            }

            // Asistente REUS: Bloquea Llamadas y Publicidad Bancaria (exact match to web module-directorio bottom)
            item {
                Spacer(Modifier.height(4.dp))
                ReusAssistantCard(
                    selectedScenario = reusScenario,
                    onSelectScenario = { reusScenario = it },
                    onStartReusComplaint = onStartReusComplaint
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    selectedEntity?.let { entity ->
        val isCompared = comparedEntities.any { it.f == entity.f && it.s == entity.s }
        ModalBottomSheet(
            onDismissRequest = { selectedEntity = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            SipresDetailSheetContent(
                entity = entity,
                isCompared = isCompared,
                onToggleCompare = { onToggleCompare(entity) },
                onStartComplaint = {
                    selectedEntity = null
                    onStartComplaint(entity)
                }
            )
        }
    }
}

@Composable
private fun ViewModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) SlateInk else Color.Transparent,
        contentColor = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(7.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun SipresAuditTableHeader() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("FOLIO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(62.dp))
            Text("INSTITUCIÓN / SECTOR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
            Text("ESTATUS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun SipresAuditTableRow(
    entity: SipresEntity,
    isCompared: Boolean,
    onOpen: () -> Unit,
    onToggleCompare: () -> Unit
) {
    val badgeColor = when {
        entity.activa && entity.isRegulated -> LegalEmerald
        !entity.activa -> LegalGold
        else -> AlertCrimson
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isCompared) LegalGold else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "#${entity.f}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = LegalGold,
                modifier = Modifier.width(58.dp),
                maxLines = 1
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entity.t,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = if (entity.activa) "ACTIVA" else "HIST.",
                containerColor = badgeColor.copy(alpha = 0.14f),
                contentColor = badgeColor
            )
            Surface(
                color = if (isCompared) LegalGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleCompare)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                    contentDescription = "Comparar",
                    tint = if (isCompared) LegalGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(6.dp).size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun SipresEntityCard(
    entity: SipresEntity,
    isCompared: Boolean,
    onClick: () -> Unit,
    onToggleCompare: () -> Unit,
    onStartComplaint: () -> Unit
) {
    val badgeColor = when {
        entity.activa && entity.isRegulated -> LegalEmerald
        !entity.activa -> LegalGold
        else -> AlertCrimson
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isCompared) 1.5.dp else 1.dp, if (isCompared) LegalGold else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("sipres_card_${entity.f}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                WebMonoBadge(
                    text = "SIPRES #${entity.f}",
                    containerColor = LegalGold.copy(alpha = 0.14f),
                    contentColor = LegalGold
                )
                StatusPill(
                    text = if (entity.activa) entity.r else "HISTÓRICA",
                    containerColor = badgeColor.copy(alpha = 0.14f),
                    contentColor = badgeColor
                )
            }
            Text(
                text = entity.displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entity.s,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WebMonoBadge(
                    text = entity.t.take(28),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entity.garantiaDepositos?.aplicaIpab == true) {
                    WebMonoBadge(
                        text = "IPAB",
                        containerColor = LegalEmerald.copy(alpha = 0.12f),
                        contentColor = LegalEmerald
                    )
                }
                if (entity.quejaElectronicaHabilitada) {
                    WebMonoBadge(
                        text = "QUEJA EN LÍNEA",
                        containerColor = InfoIndigo.copy(alpha = 0.12f),
                        contentColor = InfoIndigo
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleCompare,
                    border = BorderStroke(1.dp, if (isCompared) LegalGold else MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.CompareArrows,
                        null,
                        tint = if (isCompared) LegalGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (isCompared) "En comparador" else "Comparar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCompared) LegalGold else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onStartComplaint,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SlateInk,
                        contentColor = PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Description, null, modifier = Modifier.size(15.dp), tint = LegalGold)
                    Spacer(Modifier.width(4.dp))
                    Text("Iniciar Queja", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ReusAssistantCard(
    selectedScenario: Int,
    onSelectScenario: (Int) -> Unit,
    onStartReusComplaint: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.PhoneDisabled, null, tint = LegalGold, modifier = Modifier.size(20.dp))
                Text(
                    text = "Asistente REUS: Bloquea Llamadas y Publicidad Bancaria",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = "El Registro Público de Usuarios (REUS) bloquea llamadas comerciales de bancos y aseguradoras por 2 años (Art. 8 LPDUSF). Selecciona tu situación:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val options = listOf(
                0 to "Me ofrecen tarjetas, créditos o seguros (Publicidad)",
                1 to "Me cobran una deuda o amenazan despachos",
                2 to "Es una app montadeudas / extorsiona a mis contactos"
            )
            options.forEach { (idx, text) ->
                val active = selectedScenario == idx
                Surface(
                    color = if (active) LegalGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) LegalGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectScenario(idx) }
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (selectedScenario >= 0) {
                val (adviceTitle, adviceBody, accent) = when (selectedScenario) {
                    0 -> Triple(
                        "Aplica REUS (45 días naturales de activación • vigencia 2 años)",
                        "Inscríbete gratis en el portal REUS de CONDUSEF o genera tu escrito formal de oposición publicitaria (Art. 8 LPDUSF) para exigir el cese inmediato.",
                        LegalEmerald
                    )
                    1 -> Triple(
                        "REUS NO bloquea cobranza legítima — usa REDECO (5 días hábiles)",
                        "Si un despacho regulado llama fuera de horario (7:00 a 22:00), amenaza o contacta terceros, levanta queja ante REDECO desde el generador PDF.",
                        LegalGold
                    )
                    else -> Triple(
                        "No es entidad regulada — usa Protocolo Anti-Montadeudas + 088",
                        "Las apps montadeudas operan fuera de CONDUSEF. Revoca permisos, avisa a tus contactos y genera tu Acta de Hechos MP / Policía Cibernética (088).",
                        AlertRose
                    )
                }
                Surface(
                    color = accent.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(adviceTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                        Text(adviceBody, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Button(
                onClick = onStartReusComplaint,
                colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Description, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Generar Escrito Formal REUS en Quejas")
            }
        }
    }
}

@Composable
private fun SipresDetailSheetContent(
    entity: SipresEntity,
    isCompared: Boolean,
    onToggleCompare: () -> Unit,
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

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onToggleCompare,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isCompared) "Quitar" else "Comparar")
            }
            Button(
                onClick = onStartComplaint,
                colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("sipres_start_complaint_btn")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Iniciar Queja PDF")
            }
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
