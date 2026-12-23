package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.domain.AuditAlertLevel
import com.example.domain.CalendarioCnbvEngine
import com.example.domain.CreditAuditResult
import com.example.domain.CreditProductType
import com.example.domain.DeadlinePreset
import com.example.domain.IvaRegimen
import com.example.domain.LenderVerificationStatus
import com.example.domain.MoratoriosResult
import com.example.domain.PaymentFrequency
import com.example.domain.RoadmapResult
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMxn
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CreditCalculatorUiState
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditorScreen(
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    creditState: CreditCalculatorUiState,
    creditResult: CreditAuditResult,
    moratoriosResult: MoratoriosResult,
    calendarState: CalendarUiState,
    calendarRoadmap: RoadmapResult,
    onUpdateCredit: ((CreditCalculatorUiState) -> CreditCalculatorUiState) -> Unit,
    onUpdateCalendar: ((CalendarUiState) -> CalendarUiState) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabTitles = listOf("CAT / SCJN", "Moratorios", "Plazos CNBV")

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabTitles.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = subTab == idx,
                        onClick = { onSubTabChange(idx) },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabTitles.size),
                        modifier = Modifier.testTag("auditor_subtab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            when (subTab) {
                0 -> CatAuditTab(creditState, creditResult, onUpdateCredit, Modifier.weight(1f))
                1 -> MoratoriosTab(creditState, moratoriosResult, onUpdateCredit, Modifier.weight(1f))
                else -> CalendarioCnbvTab(calendarState, calendarRoadmap, onUpdateCalendar, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CatAuditTab(
    state: CreditCalculatorUiState,
    result: CreditAuditResult,
    onUpdate: ((CreditCalculatorUiState) -> CreditCalculatorUiState) -> Unit,
    modifier: Modifier = Modifier
) {
    val alertColor = when (result.alertLevel) {
        AuditAlertLevel.FRAUDE, AuditAlertLevel.ROJO -> AlertCrimson
        AuditAlertLevel.AMARILLO -> LegalGold
        AuditAlertLevel.VERDE -> LegalEmerald
    }
    val alertLabel = when (result.alertLevel) {
        AuditAlertLevel.FRAUDE -> "ALERTA DE FRAUDE POR ANTICIPO"
        AuditAlertLevel.ROJO -> "RIESGO CRÍTICO / USURA"
        AuditAlertLevel.AMARILLO -> "PRECAUCIÓN FINANCIERA"
        AuditAlertLevel.VERDE -> "PARÁMETROS ORDINARIOS"
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Auditor de Crédito y CAT Real",
                subtitle = "Metodología Circular 21/2009 Banxico + Tesis SCJN",
                icon = Icons.Rounded.Calculate
            )
        }

        // Live CAT Result Banner
        item {
            Surface(
                color = alertColor.copy(alpha = 0.10f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, alertColor.copy(alpha = 0.45f)),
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
                        StatusPill(alertLabel, alertColor.copy(alpha = 0.16f), alertColor)
                        Text(
                            text = "x${"%.2f".format(result.multiplo)} capital",
                            style = MaterialTheme.typography.labelMedium,
                            color = alertColor
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = result.catDisplay,
                            style = MaterialTheme.typography.displaySmall,
                            color = alertColor
                        )
                        Text(
                            text = "CAT real anual estimado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricMiniCard("Neto recibido", formatMxn(result.netoRecibido), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        MetricMiniCard("Total a pagar", formatMxn(result.totalPagar), alertColor, Modifier.weight(1f))
                    }
                    Text(
                        text = "Ingreso mensual sugerido (<=30%): ${formatMxn(result.incomeProfile.minIngreso)} • ${result.incomeProfile.perfil}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Inputs Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Parámetros del Crédito", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputField(
                            value = state.monto,
                            onValueChange = { v -> onUpdate { it.copy(monto = v) } },
                            label = "Monto ($ MXN)",
                            testTag = "calc_monto_input",
                            modifier = Modifier.weight(1f)
                        )
                        NumberInputField(
                            value = state.pago,
                            onValueChange = { v -> onUpdate { it.copy(pago = v) } },
                            label = "Pago por periodo",
                            testTag = "calc_pago_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputField(
                            value = state.plazo,
                            onValueChange = { v -> onUpdate { it.copy(plazo = v) } },
                            label = "Núm. de pagos",
                            testTag = "calc_plazo_input",
                            modifier = Modifier.weight(1f)
                        )
                        NumberInputField(
                            value = state.comision,
                            onValueChange = { v -> onUpdate { it.copy(comision = v) } },
                            label = "Comisión retenida",
                            testTag = "calc_comision_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    NumberInputField(
                        value = state.catPrometido,
                        onValueChange = { v -> onUpdate { it.copy(catPrometido = v) } },
                        label = "CAT anunciado en publicidad (%) — opcional",
                        testTag = "calc_cat_prometido_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Frecuencia de pago", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = state.frecuencia == freq,
                                onClick = { onUpdate { it.copy(frecuencia = freq) } },
                                label = { Text(freq.label) }
                            )
                        }
                    }

                    Text("Segmento SCJN", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CreditProductType.entries) { prod ->
                            FilterChip(
                                selected = state.productType == prod,
                                onClick = { onUpdate { it.copy(productType = prod) } },
                                label = { Text(prod.label) }
                            )
                        }
                    }

                    Text("Estatus del oferente", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LenderVerificationStatus.entries) { st ->
                            FilterChip(
                                selected = state.verificationStatus == st,
                                onClick = { onUpdate { it.copy(verificationStatus = st) } },
                                label = { Text(st.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("¿Te piden depósito o anticipo previo?", style = MaterialTheme.typography.titleSmall)
                            Text("Seguro, fianza o comisión antes de depositarte", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.exigeAnticipo,
                            onCheckedChange = { checked -> onUpdate { it.copy(exigeAnticipo = checked) } },
                            modifier = Modifier.testTag("calc_anticipo_switch")
                        )
                    }
                    if (state.exigeAnticipo) {
                        NumberInputField(
                            value = state.anticipoMonto,
                            onValueChange = { v -> onUpdate { it.copy(anticipoMonto = v) } },
                            label = "Monto exigido como anticipo ($ MXN)",
                            testTag = "calc_anticipo_monto_input",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Benchmark Comparison
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Comparativa de Mercado (mismo capital y plazo)", style = MaterialTheme.typography.titleMedium)
                    BenchmarkRow("Banca tradicional (~38% anual)", formatMxn(result.totalBanco), LegalEmerald)
                    BenchmarkRow("SOFIPO / Fintech (~90% anual)", formatMxn(result.totalSofipo), LegalGold)
                    BenchmarkRow("Tu crédito auditado (${result.catDisplay})", formatMxn(result.totalPagar), alertColor)
                    BenchmarkRow("Referencia usura extrema (260%)", formatMxn(result.totalUsura), AlertCrimson)
                }
            }
        }

        // Legal Findings
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Hallazgos Jurídico-Financieros", style = MaterialTheme.typography.titleMedium)
                    result.findings.forEach { finding ->
                        val color = when (finding.severity) {
                            AuditAlertLevel.FRAUDE, AuditAlertLevel.ROJO -> AlertCrimson
                            AuditAlertLevel.AMARILLO -> LegalGold
                            AuditAlertLevel.VERDE -> LegalEmerald
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Gavel, null, tint = color, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(finding.title, style = MaterialTheme.typography.titleSmall, color = color)
                                Text(finding.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoratoriosTab(
    state: CreditCalculatorUiState,
    result: MoratoriosResult,
    onUpdate: ((CreditCalculatorUiState) -> CreditCalculatorUiState) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Moratorios y Detector de Anatocismo",
                subtitle = "Base comercial 360 días • Art. 363 C.Com. y Art. 2397 CCF",
                icon = Icons.Rounded.Gavel
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputField(
                            value = state.capitalVencido,
                            onValueChange = { v -> onUpdate { it.copy(capitalVencido = v) } },
                            label = "Capital vencido ($)",
                            testTag = "mora_capital_input",
                            modifier = Modifier.weight(1f)
                        )
                        NumberInputField(
                            value = state.diasMora,
                            onValueChange = { v -> onUpdate { it.copy(diasMora = v) } },
                            label = "Días en mora",
                            testTag = "mora_dias_input",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberInputField(
                            value = state.tasaOrdinaria,
                            onValueChange = { v -> onUpdate { it.copy(tasaOrdinaria = v) } },
                            label = "Tasa ordinaria (%)",
                            testTag = "mora_tasa_ord_input",
                            modifier = Modifier.weight(1f)
                        )
                        NumberInputField(
                            value = state.tasaMoratoria,
                            onValueChange = { v -> onUpdate { it.copy(tasaMoratoria = v) } },
                            label = "Tasa moratoria (%)",
                            testTag = "mora_tasa_mor_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Régimen de IVA (Art. 15 LIVA)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(IvaRegimen.entries) { reg ->
                            FilterChip(
                                selected = state.ivaRegimen == reg,
                                onClick = { onUpdate { it.copy(ivaRegimen = reg) } },
                                label = { Text(reg.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("¿Capitalizan intereses vencidos (anatocismo)?", style = MaterialTheme.typography.titleSmall)
                            Text("Cobro de interés sobre interés", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.capitalizaIntereses,
                            onCheckedChange = { checked -> onUpdate { it.copy(capitalizaIntereses = checked) } },
                            modifier = Modifier.testTag("mora_anatocismo_switch")
                        )
                    }

                    if (state.capitalizaIntereses) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("mensual" to "Mensual", "semanal" to "Semanal", "diaria" to "Diaria").forEach { (key, lbl) ->
                                FilterChip(
                                    selected = state.frecuenciaCapitalizacion == key,
                                    onClick = { onUpdate { it.copy(frecuenciaCapitalizacion = key) } },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            val accent = if (result.alertaUsuraMoratoria || result.montoAnatocismoEstimado > 0) AlertCrimson else LegalEmerald
            Surface(
                color = accent.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Resultado Moratorio", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            text = if (result.alertaUsuraMoratoria) "ALERTA USURA MORATORIA" else "PROPORCIÓN MODERADA",
                            containerColor = accent.copy(alpha = 0.14f),
                            contentColor = accent
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricMiniCard("Moratorio simple", formatMxn(result.moratorioSimple), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        MetricMiniCard("Sobrecosto anatocismo", formatMxn(result.montoAnatocismoEstimado), AlertCrimson, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricMiniCard("IVA moratorio", formatMxn(result.ivaMoratorio), LegalGold, Modifier.weight(1f))
                        MetricMiniCard("Total moratorio c/IVA", formatMxn(result.moratorioConIva), accent, Modifier.weight(1f))
                    }
                    Text(
                        text = "Relación moratoria / ordinaria: ${"%.2f".format(result.ratioMoratorioVsOrdinario)}x (Tesis 1a./J. 54/2016 SCJN alerta cuando supera 2.0x).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    result.fundamentos.forEach { fund ->
                        Text("• $fund", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarioCnbvTab(
    state: CalendarUiState,
    roadmap: RoadmapResult,
    onUpdate: ((CalendarUiState) -> CalendarUiState) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Calendario Legal CNBV (2026–2028)",
                subtitle = "Descuenta fines de semana y días inhábiles oficiales del DOF",
                icon = Icons.Rounded.CalendarMonth
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.entityName,
                        onValueChange = { v -> onUpdate { it.copy(entityName = v) } },
                        label = { Text("Institución financiera (opcional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_entity_input")
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_pick_date_btn")
                    ) {
                        Icon(Icons.Rounded.Event, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Fecha de acuse: ${CalendarioCnbvEngine.formatPrettyDate(state.startDate)}")
                    }

                    Text("Plazo procesal", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DeadlinePreset.entries) { preset ->
                            FilterChip(
                                selected = state.preset == preset,
                                onClick = { onUpdate { it.copy(preset = preset) } },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }
            }
        }

        // Deadline Summary Banner
        item {
            Surface(
                color = InfoIndigo.copy(alpha = 0.10f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, InfoIndigo.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = "${roadmap.preset.legalBasis} • ${roadmap.preset.days} días ${if (roadmap.preset.isNatural) "naturales" else "hábiles"}",
                        containerColor = InfoIndigo.copy(alpha = 0.15f),
                        contentColor = InfoIndigo
                    )
                    Text("Fecha límite legal estimada:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = CalendarioCnbvEngine.formatPrettyDate(roadmap.deadlineDate),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (roadmap.holidaysSkipped.isNotEmpty()) {
                        Text(
                            text = "Días inhábiles CNBV omitidos en este tramo: ${roadmap.holidaysSkipped.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LegalGold
                        )
                    }
                    if (roadmap.outOfCoverageYears.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, null, tint = LegalGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Aviso: año(s) ${roadmap.outOfCoverageYears.joinToString()} fuera de tabla DOF 2026–2028.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LegalGold
                            )
                        }
                    }
                }
            }
        }

        // Phases
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Hoja de Ruta y Hitos Clave", style = MaterialTheme.typography.titleMedium)
                    roadmap.keyMilestones.forEach { m ->
                        val dotColor = when (m.type) {
                            "deadline" -> AlertCrimson
                            "acuse" -> LegalEmerald
                            else -> LegalGold
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(10.dp)
                                    .background(dotColor, RoundedCornerShape(999.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(m.formattedDate, style = MaterialTheme.typography.labelMedium, color = dotColor)
                                Text(m.title, style = MaterialTheme.typography.titleSmall)
                                Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (roadmap.holidaysSkipped.isNotEmpty()) {
            item {
                Surface(
                    color = LegalGold.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Días Inhábiles CNBV Detectados", style = MaterialTheme.typography.titleSmall, color = LegalGold)
                        roadmap.holidaysSkipped.forEach { h ->
                            Text("• ${h.formattedDate}: ${h.title}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = state.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onUpdate { it.copy(startDate = picked) }
                    }
                    showDatePicker = false
                }) { Text("Aplicar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun NumberInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d*$"))) {
                onValueChange(raw)
            }
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.testTag(testTag)
    )
}

@Composable
private fun BenchmarkRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
    }
}
