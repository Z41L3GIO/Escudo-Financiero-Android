package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LoanAppRecord
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.viewmodel.RadarFilter

@Composable
fun RadarScreen(
    apps: List<LoanAppRecord>,
    allAppsCount: Int,
    unregulatedCount: Int,
    totalReports: Int,
    query: String,
    selectedFilter: RadarFilter,
    onQueryChange: (String) -> Unit,
    onFilterChange: (RadarFilter) -> Unit,
    onStartComplaintForApp: (LoanAppRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var showProtocolDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            SectionHeader(
                title = "Radar de Apps de Préstamo",
                subtitle = "${apps.size} de $allAppsCount aplicaciones catalogadas",
                icon = Icons.Rounded.PhonelinkErase
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricMiniCard(
                    label = "Sin CONDUSEF",
                    value = "$unregulatedCount",
                    accent = AlertCrimson,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = "Reportes Totales",
                    value = formatNumber(totalReports),
                    accent = LegalGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            EscudoSearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = "Buscar app (ej. Prestamax, Mexicash)...",
                testTag = "radar_search_input"
            )

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(RadarFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("radar_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { showProtocolDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("radar_protocol_btn")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Protocolo Anti-Montadeudas (4 pasos)")
            }

            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron apps con ese filtro. Aun si no aparece aquí, valida siempre en SIPRES antes de solicitar crédito.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(apps, key = { it.num }) { app ->
                        LoanAppCard(
                            app = app,
                            onAction = { onStartComplaintForApp(app) }
                        )
                    }
                }
            }
        }
    }

    if (showProtocolDialog) {
        AlertDialog(
            onDismissRequest = { showProtocolDialog = false },
            icon = { Icon(Icons.Rounded.ReportProblem, null, tint = AlertCrimson) },
            title = { Text("Protocolo Anti-Montadeudas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Revoca permisos de Contactos, Almacenamiento y Teléfono en Ajustes > Aplicaciones y desinstala la app.", style = MaterialTheme.typography.bodySmall)
                    Text("2. No cedas a chantajes ni envíes dinero adicional para 'borrar tus datos'.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Avisa a tus contactos cercanos para que bloqueen y reporten números desconocidos.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Recopila capturas completas con número telefónico y levanta reporte ante Policía Cibernética (088) y Ministerio Público (Art. 284 Bis CPF).", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showProtocolDialog = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun LoanAppCard(
    app: LoanAppRecord,
    onAction: () -> Unit
) {
    val riskColor = if (!app.isRegisteredCondusef) AlertCrimson else LegalGold
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("radar_app_${app.num}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "#${app.num}  ${app.app}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatNumber(app.reportes)} reportes ciudadanos registrados",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = app.riskLabel,
                    containerColor = riskColor.copy(alpha = 0.14f),
                    contentColor = riskColor
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "CONDUSEF: ${app.condusef}",
                    containerColor = (if (app.isRegisteredCondusef) LegalEmerald else AlertCrimson).copy(alpha = 0.12f),
                    contentColor = if (app.isRegisteredCondusef) LegalEmerald else AlertCrimson
                )
                StatusPill(
                    text = "Play: ${app.googlePlay}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = "APK: ${app.apk}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (app.isRegisteredCondusef) "Generar Queja CONDUSEF" else "Preparar Denuncia 088 / MP")
            }
        }
    }
}
