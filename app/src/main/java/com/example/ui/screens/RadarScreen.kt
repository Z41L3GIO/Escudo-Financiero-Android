package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.sp
import com.example.data.model.LoanAppRecord
import com.example.ui.components.AbmClabeDecoder
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.WebKpiCard
import com.example.ui.components.WebModuleHeader
import com.example.ui.components.WebMonoBadge
import com.example.ui.components.formatNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertRose
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateInk
import com.example.ui.viewmodel.RadarFilter

private data class CommunityReport(
    val id: String,
    val category: String,
    val title: String,
    val state: String,
    val summary: String,
    val amount: String
)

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
    onStartGeneralDenuncia: () -> Unit = {},
    onStartRedecoComplaint: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSubTab by remember { mutableIntStateOf(0) } // 0=Catálogo, 1=Muro & ABM, 2=Kit 4 Pasos
    var showNewReportDialog by remember { mutableStateOf(false) }
    var clabeInput by remember { mutableStateOf("") }
    var wallCategory by remember { mutableStateOf("Todos") }

    val activePlayCount = remember(apps, allAppsCount) {
        apps.count { it.googlePlay.equals("ACTIVA", ignoreCase = true) }
    }

    val checklistDone = remember { mutableStateListOf(false, false, false, false) }

    val reports = remember {
        mutableStateListOf(
            CommunityReport(
                "r1", "Cobro de Anticipos", "Falso crédito 'Sin Buró' por WhatsApp", "CDMX",
                "Solicitan depósito previo de \$1,800 por concepto de 'seguro de fianza' a cuenta STP antes de liberar supuesto préstamo.", "\$1,800 MXN"
            ),
            CommunityReport(
                "r2", "Apps Montadeudas", "Cobranza a contactos al día 5", "Estado de México",
                "App no registrada en CONDUSEF depositó menos de la mitad del monto solicitado y envió mensajes difamatorios a familiares.", "\$4,500 MXN"
            ),
            CommunityReport(
                "r3", "Suplantación Bancaria", "Llamada falsa de 'Área de Fraudes'", "Jalisco",
                "Suplantan número telefónico bancario para pedir código OTP de supuesta cancelación de compra en línea.", "\$18,500 MXN"
            ),
            CommunityReport(
                "r4", "Phishing / SMS", "SMS de 'Bloqueo preventivo de tarjeta'", "Nuevo León",
                "Enlace acortado que redirige a clon de banca móvil solicitando NIP y fotografía de INE.", "Preventivo"
            ),
            CommunityReport(
                "r5", "Apps Montadeudas", "Préstamo automático sin autorización", "Puebla",
                "Solo al consultar cotización dentro de la APK realizaron depósito unilateral exigiendo 65% de interés en 7 días.", "\$2,400 MXN"
            )
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editorial Web Module Header + Quick Actions Bar
            item {
                WebModuleHeader(
                    eyebrow = "Inteligencia Colectiva • Defensa contra Fraudes y Extorsión",
                    title = "Radar Comunitario de Estafas & $allAppsCount Apps",
                    description = "Base de datos viva de $allAppsCount aplicaciones de préstamo móvil monitoreadas, muro ciudadano de reportes verificados y decodificador algorítmico Banxico ABM.",
                    icon = Icons.Rounded.PhonelinkErase,
                    trailingContent = {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RadarActionButton(
                                    label = "Registrar Reporte",
                                    icon = Icons.Rounded.Add,
                                    bg = AlertCrimson.copy(alpha = 0.12f),
                                    fg = AlertCrimson,
                                    onClick = { showNewReportDialog = true }
                                )
                                RadarActionButton(
                                    label = "Kit Anti-Extorsión",
                                    icon = Icons.Rounded.HealthAndSafety,
                                    bg = LegalGold.copy(alpha = 0.12f),
                                    fg = LegalGold,
                                    onClick = { activeSubTab = 2 }
                                )
                                RadarActionButton(
                                    label = "Decodificador ABM",
                                    icon = Icons.Rounded.AccountBalance,
                                    bg = SkyAccent.copy(alpha = 0.12f),
                                    fg = SkyAccent,
                                    onClick = { activeSubTab = 1 }
                                )
                            }
                        }
                    }
                )
            }

            // 4 Executive KPI Cards (2x2 matching web xl:grid-cols-4)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WebKpiCard(
                            label = "Apps Monitoreadas",
                            value = "$allAppsCount",
                            subtitle = "Base offline actualizada",
                            accent = MaterialTheme.colorScheme.onSurface,
                            icon = Icons.Rounded.Smartphone,
                            modifier = Modifier.weight(1f)
                        )
                        WebKpiCard(
                            label = "Sin CONDUSEF",
                            value = "$unregulatedCount",
                            subtitle = "Fuera del padrón SIPRES",
                            accent = AlertRose,
                            icon = Icons.Rounded.Warning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WebKpiCard(
                            label = "Activas en Play",
                            value = "$activePlayCount",
                            subtitle = "Coinciden con filtro actual",
                            accent = LegalGold,
                            icon = Icons.Rounded.Shield,
                            modifier = Modifier.weight(1f)
                        )
                        WebKpiCard(
                            label = "Reportes Totales",
                            value = formatNumber(totalReports),
                            subtitle = "Incidencias ciudadanas",
                            accent = AlertCrimson,
                            icon = Icons.Rounded.ReportProblem,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3 Exact Web Subtabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RadarSubtabPill(
                        label = "Catálogo $allAppsCount Apps",
                        badge = "$allAppsCount",
                        selected = activeSubTab == 0,
                        onClick = { activeSubTab = 0 }
                    )
                    RadarSubtabPill(
                        label = "Muro & Decodificador ABM",
                        badge = "${reports.size}",
                        selected = activeSubTab == 1,
                        onClick = { activeSubTab = 1 }
                    )
                    RadarSubtabPill(
                        label = "Kit Anti-Montadeudas",
                        badge = "4 Pasos",
                        selected = activeSubTab == 2,
                        onClick = { activeSubTab = 2 }
                    )
                }
            }

            when (activeSubTab) {
                0 -> {
                    // Subtab 0: Catálogo 399 Apps
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            EscudoSearchField(
                                query = query,
                                onQueryChange = onQueryChange,
                                placeholder = "Buscar app (ej. Prestamax, Mexicash, José Cash)...",
                                testTag = "radar_search_input"
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    }

                    if (apps.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No se encontraron apps con ese filtro. Aun si no aparece aquí, valida siempre en SIPRES antes de solicitar crédito.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(apps.take(80), key = { it.num }) { app ->
                            LoanAppCard(
                                app = app,
                                onAction = { onStartComplaintForApp(app) }
                            )
                        }
                    }
                }

                1 -> {
                    // Subtab 1: Decodificador ABM / Banxico + Muro Ciudadano
                    item {
                        AbmDecoderCard(
                            clabeInput = clabeInput,
                            onClabeChange = { clabeInput = it.filter { ch -> ch.isDigit() || ch == ' ' }.take(22) }
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Muro Ciudadano de Alertas",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                TextButton(onClick = { showNewReportDialog = true }) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp), tint = AlertCrimson)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Nuevo Reporte", color = AlertCrimson, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Todos", "Suplantación Bancaria", "Apps Montadeudas", "Cobro de Anticipos", "Phishing / SMS").forEach { cat ->
                                    FilterChip(
                                        selected = wallCategory == cat,
                                        onClick = { wallCategory = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }
                    }

                    val filteredReports = if (wallCategory == "Todos") reports else reports.filter { it.category == wallCategory }
                    items(filteredReports, key = { it.id }) { rep ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(rep.category, AlertRose.copy(alpha = 0.12f), AlertRose)
                                    WebMonoBadge(rep.state, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(rep.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(rep.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Monto referido: ${rep.amount}", style = MaterialTheme.typography.labelSmall, color = LegalGold)
                            }
                        }
                    }
                }

                else -> {
                    // Subtab 2: Kit de Blindaje Anti-Montadeudas (4 Pasos + Aviso WhatsApp)
                    item {
                        val completedCount = checklistDone.count { it }
                        val steps = listOf(
                            "1. Revocar permisos y desinstalar la app" to "Ve a Ajustes > Aplicaciones > Permisos y retira acceso a Contactos, Almacenamiento, Cámara y Teléfono antes de desinstalar.",
                            "2. No pagar extorsiones ni 'renovaciones'" to "Ninguna transferencia garantiza que borren tus datos. Corta comunicación y activa bloqueo de llamadas desconocidas.",
                            "3. Enviar Aviso Preventivo a tus contactos" to "Anticípate a la difamación usando los mensajes seguros de WhatsApp de abajo para avisar a familia y trabajo.",
                            "4. Recopilar evidencias y denunciar al 088 / MP" to "Guarda capturas completas con número telefónico visible, comprobantes SPEI y radica denuncia por Art. 284 Bis CPF."
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Protocolo de Neutralización en 4 Pasos",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        text = "$completedCount/4 completados",
                                        containerColor = if (completedCount == 4) LegalEmerald.copy(alpha = 0.14f) else LegalGold.copy(alpha = 0.14f),
                                        contentColor = if (completedCount == 4) LegalEmerald else LegalGold
                                    )
                                }
                                steps.forEachIndexed { idx, (title, desc) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { checklistDone[idx] = !checklistDone[idx] }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Checkbox(
                                            checked = checklistDone[idx],
                                            onCheckedChange = { checklistDone[idx] = it },
                                            colors = CheckboxDefaults.colors(checkedColor = LegalEmerald)
                                        )
                                        Column(modifier = Modifier.padding(top = 6.dp)) {
                                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val familyMsg = "Hola, te aviso preventivamente que fui víctima de robo de contactos por una aplicación fraudulenta de préstamos (montadeudas). Si recibes mensajes o llamadas de números desconocidos mencionando mi nombre o enviando imágenes alteradas, por favor NO respondas, bloquéalos y repórtalos como spam. Ya está levantado el reporte ante Policía Cibernética (088). Gracias por tu apoyo."
                        val workMsg = "Estimado equipo / Recursos Humanos: informo preventivamente de un incidente de ciberseguridad (extracción ilícita de contactos por una app fraudulenta). En caso de recibir comunicaciones apócrifas de terceros no identificados relacionadas con mi persona, solicito ignorarlas y reportarlas conforme a protocolo, ya que se encuentra en trámite la denuncia formal conforme al Art. 284 Bis del Código Penal Federal."

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Generador de Aviso Preventivo para WhatsApp (1 Clic)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Copia el texto adecuado y envíalo a tus contactos antes de que los acosadores intenten intimidarlos:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Aviso Familia", familyMsg))
                                            onShowToast("Aviso preventivo para Familia/Amigos copiado.")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = LegalEmerald, contentColor = PureWhite),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Familia/Amigos", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Aviso Trabajo", workMsg))
                                            onShowToast("Aviso preventivo para Trabajo/RRHH copiado.")
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Trabajo/RRHH", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                                HorizontalDivider()
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = onStartGeneralDenuncia,
                                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = PureWhite),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Denuncia 088 / MP", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    OutlinedButton(
                                        onClick = onStartRedecoComplaint,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Queja REDECO", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showNewReportDialog) {
        var rTitle by remember { mutableStateOf("") }
        var rState by remember { mutableStateOf("CDMX") }
        var rCat by remember { mutableStateOf("Apps Montadeudas") }
        var rSummary by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewReportDialog = false },
            icon = { Icon(Icons.Rounded.ReportProblem, null, tint = AlertCrimson) },
            title = { Text("Registrar Reporte Local") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tu reporte se guarda únicamente en este dispositivo para documentar tu expediente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rTitle,
                        onValueChange = { rTitle = it },
                        label = { Text("App o entidad reportada") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rState,
                        onValueChange = { rState = it },
                        label = { Text("Entidad federativa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rSummary,
                        onValueChange = { rSummary = it },
                        label = { Text("Descripción breve del incidente") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = rTitle.isNotBlank() && rSummary.isNotBlank(),
                    onClick = {
                        reports.add(
                            0,
                            CommunityReport(
                                id = "local_${System.currentTimeMillis()}",
                                category = rCat,
                                title = rTitle.trim(),
                                state = rState.trim().ifBlank { "México" },
                                summary = rSummary.trim(),
                                amount = "Reporte local"
                            )
                        )
                        activeSubTab = 1
                        showNewReportDialog = false
                        onShowToast("Reporte agregado al muro local.")
                    }
                ) { Text("Guardar", color = LegalGold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewReportDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun RadarActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

@Composable
private fun RadarSubtabPill(
    label: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) SlateInk else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) LegalGold else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), maxLines = 1)
            WebMonoBadge(
                text = badge,
                containerColor = if (selected) LegalGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AbmDecoderCard(
    clabeInput: String,
    onClabeChange: (String) -> Unit
) {
    val decoded = remember(clabeInput) { AbmClabeDecoder.decode(clabeInput) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AccountBalance, null, tint = SkyAccent, modifier = Modifier.size(20.dp))
                Text(
                    text = "Decodificador Bancario Oficial ABM / Banxico",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = "Ingresa los 18 dígitos de una cuenta CLABE receptora (o los primeros 3 dígitos ABM) para identificar el banco o agregador SPEI real antes de transferir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = clabeInput,
                onValueChange = onClabeChange,
                label = { Text("Cuenta CLABE (18 dígitos) — ej. 646180... o 012180...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            decoded?.let { res ->
                val accent = when {
                    res.isFintechOrAggregator -> LegalGold
                    res.digits.length == 18 && !res.isChecksumValid -> AlertCrimson
                    res.isKnownBank -> LegalEmerald
                    else -> InfoIndigo
                }
                Surface(
                    color = accent.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WebMonoBadge("ABM ${res.bankCode}", accent.copy(alpha = 0.18f), accent)
                            if (res.digits.length == 18) {
                                StatusPill(
                                    text = if (res.isChecksumValid) "DÍGITO VERIFICADOR VÁLIDO" else "CLABE INVÁLIDA",
                                    containerColor = (if (res.isChecksumValid) LegalEmerald else AlertCrimson).copy(alpha = 0.14f),
                                    contentColor = if (res.isChecksumValid) LegalEmerald else AlertCrimson
                                )
                            }
                        }
                        Text(res.bankName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        res.warning?.let { w ->
                            Text(w, style = MaterialTheme.typography.bodySmall, color = accent)
                        } ?: Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = LegalEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                "Estructura CLABE válida. Verifica que el beneficiario coincida con la razón social en SIPRES.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LegalEmerald
                            )
                        }
                    }
                }
            }
        }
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
                modifier = Modifier.horizontalScroll(rememberScrollState()),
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
