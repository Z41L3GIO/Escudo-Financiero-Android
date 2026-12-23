package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AuditAlertLevel
import com.example.domain.CalendarioCnbvEngine
import com.example.domain.CreditAuditResult
import com.example.domain.CreditProductType
import com.example.domain.CreditoAuditEngine
import com.example.domain.DeadlinePreset
import com.example.domain.IvaRegimen
import com.example.domain.LenderVerificationStatus
import com.example.domain.MoratoriosResult
import com.example.domain.PaymentFrequency
import com.example.domain.RoadmapResult
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WebModuleHeader
import com.example.ui.components.WebMonoBadge
import com.example.ui.components.formatMxn
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertRose
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.viewmodel.CalendarUiState
import com.example.ui.viewmodel.CreditCalculatorUiState
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.abs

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
    onStartComplaintFromCredit: (String) -> Unit = {},
    onOpenForense: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Web app separates "Medidor de Crédito" (module-credito) and "Plazos & Calendario" (module-calendario)
    // as two completely standalone editorial modules — no generic merged segmented tab bar!
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (subTab == 2) {
            CalendarioLegalStandalone(
                state = calendarState,
                roadmap = calendarRoadmap,
                onUpdate = onUpdateCalendar,
                onShowToast = onShowToast,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            )
        } else {
            MedidorCreditoStandalone(
                state = creditState,
                result = creditResult,
                moratoriosResult = moratoriosResult,
                initiallyExpandMoratorios = subTab == 1,
                onUpdate = onUpdateCredit,
                onStartComplaint = onStartComplaintFromCredit,
                onOpenForense = onOpenForense,
                onShowToast = onShowToast,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            )
        }
    }
}

@Composable
private fun MedidorCreditoStandalone(
    state: CreditCalculatorUiState,
    result: CreditAuditResult,
    moratoriosResult: MoratoriosResult,
    initiallyExpandMoratorios: Boolean,
    onUpdate: ((CreditCalculatorUiState) -> CreditCalculatorUiState) -> Unit,
    onStartComplaint: (String) -> Unit,
    onOpenForense: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var compareMode by remember { mutableStateOf(false) } // false = Evaluar 1 Crédito, true = Comparar A vs B
    var moratoriosExpanded by remember { mutableStateOf(initiallyExpandMoratorios) }
    var showAmortization by remember { mutableStateOf(false) }

    // State for Oferta A vs Oferta B comparison
    var montoA by remember { mutableStateOf("15000") }
    var pagoA by remember { mutableStateOf("1650") }
    var plazoA by remember { mutableStateOf("12") }
    var freqA by remember { mutableStateOf(PaymentFrequency.MENSUAL) }

    var montoB by remember { mutableStateOf("15000") }
    var pagoB by remember { mutableStateOf("2150") }
    var plazoB by remember { mutableStateOf("12") }
    var freqB by remember { mutableStateOf(PaymentFrequency.MENSUAL) }

    val alertColor = when (result.alertLevel) {
        AuditAlertLevel.FRAUDE, AuditAlertLevel.ROJO -> AlertCrimson
        AuditAlertLevel.AMARILLO -> LegalGold
        AuditAlertLevel.VERDE -> LegalEmerald
    }
    val alertLabel = when (result.alertLevel) {
        AuditAlertLevel.FRAUDE -> "ALERTA DE FRAUDE POR ANTICIPO"
        AuditAlertLevel.ROJO -> "RIESGO CRÍTICO / USURA"
        AuditAlertLevel.AMARILLO -> "PRECAUCIÓN FINANCIERA"
        AuditAlertLevel.VERDE -> "OFERTA REGULADA Y COSTO COMPETITIVO"
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Web Editorial Header + 4 One-Click Presets
        item {
            WebModuleHeader(
                eyebrow = "Auditoría Actuarial México • Circular 21/2009 Banxico & SCJN",
                title = "Medidor de Crédito",
                description = "Calcula el CAT real que terminarás pagando, detecta usura con parámetros SCJN, audita moratorios base 360 y compara dos ofertas lado a lado.",
                icon = Icons.Rounded.Speed,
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
                            CreditPresetChip("Bancario", LegalEmerald) {
                                compareMode = false
                                onUpdate {
                                    it.copy(
                                        monto = "20000", frecuencia = PaymentFrequency.MENSUAL, plazo = "12",
                                        pago = "2010", comision = "0", catPrometido = "38",
                                        exigeAnticipo = false, anticipoMonto = "0",
                                        verificationStatus = LenderVerificationStatus.REGULADA_SIPRES,
                                        productType = CreditProductType.CREDITO_PERSONAL
                                    )
                                }
                            }
                            CreditPresetChip("CAT Oculto", LegalGold) {
                                compareMode = false
                                onUpdate {
                                    it.copy(
                                        monto = "10000", frecuencia = PaymentFrequency.QUINCENAL, plazo = "24",
                                        pago = "690", comision = "1200", catPrometido = "49",
                                        exigeAnticipo = false, anticipoMonto = "0",
                                        verificationStatus = LenderVerificationStatus.REGULADA_SIPRES,
                                        productType = CreditProductType.MICROCREDITO_SOFIPO
                                    )
                                }
                            }
                            CreditPresetChip("Montadeudas", AlertRose) {
                                compareMode = false
                                onUpdate {
                                    it.copy(
                                        monto = "3000", frecuencia = PaymentFrequency.SEMANAL, plazo = "1",
                                        pago = "3100", comision = "950", catPrometido = "25",
                                        exigeAnticipo = false, anticipoMonto = "0",
                                        verificationStatus = LenderVerificationStatus.APP_MONTADEUDAS,
                                        productType = CreditProductType.MICROCREDITO_SOFIPO
                                    )
                                }
                            }
                            CreditPresetChip("Anticipo Ilegal", SlateInk, isDarkPill = true) {
                                compareMode = false
                                onUpdate {
                                    it.copy(
                                        monto = "50000", frecuencia = PaymentFrequency.MENSUAL, plazo = "24",
                                        pago = "2500", comision = "0", catPrometido = "18",
                                        exigeAnticipo = true, anticipoMonto = "2800",
                                        verificationStatus = LenderVerificationStatus.NO_VERIFICADA,
                                        productType = CreditProductType.CREDITO_PERSONAL
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }

        // Sub-mode switcher: Evaluar 1 Crédito vs Comparar 2 Ofertas (A vs B)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ModePillTab(
                        label = "Evaluar 1 Crédito",
                        badge = null,
                        selected = !compareMode,
                        onClick = { compareMode = false },
                        modifier = Modifier.weight(1f)
                    )
                    ModePillTab(
                        label = "Comparar A vs B",
                        badge = "NUEVO",
                        selected = compareMode,
                        onClick = { compareMode = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (compareMode) {
            item {
                val resA = CreditoAuditEngine.auditCredit(
                    montoA.toDoubleOrNull() ?: 15000.0, freqA, plazoA.toIntOrNull() ?: 12,
                    pagoA.toDoubleOrNull() ?: 1650.0, 0.0, null, false, 0.0,
                    LenderVerificationStatus.REGULADA_SIPRES, CreditProductType.CREDITO_PERSONAL, IvaRegimen.GRAVADO_16
                )
                val resB = CreditoAuditEngine.auditCredit(
                    montoB.toDoubleOrNull() ?: 15000.0, freqB, plazoB.toIntOrNull() ?: 12,
                    pagoB.toDoubleOrNull() ?: 2150.0, 0.0, null, false, 0.0,
                    LenderVerificationStatus.REGULADA_SIPRES, CreditProductType.CREDITO_PERSONAL, IvaRegimen.GRAVADO_16
                )
                val aWins = resA.totalPagar <= resB.totalPagar
                val diff = abs(resA.totalPagar - resB.totalPagar)

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Winner Banner
                    Surface(
                        color = LegalEmerald.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, LegalEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (aWins) "Conviene más Oferta A: ahorras ${formatMxn(diff)}"
                                    else "Conviene más Oferta B: ahorras ${formatMxn(diff)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LegalEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    val tmpM = montoA; val tmpP = pagoA; val tmpPl = plazoA; val tmpF = freqA
                                    montoA = montoB; pagoA = pagoB; plazoA = plazoB; freqA = freqB
                                    montoB = tmpM; pagoB = tmpP; plazoB = tmpPl; freqB = tmpF
                                }) {
                                    Text("A ⇄ B", color = LegalGold, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricMiniCard("CAT Oferta A", resA.catDisplay, if (aWins) LegalEmerald else AlertCrimson, Modifier.weight(1f))
                                MetricMiniCard("CAT Oferta B", resB.catDisplay, if (!aWins) LegalEmerald else AlertCrimson, Modifier.weight(1f))
                            }
                        }
                    }

                    // Oferta A Card
                    CompareOfferCard(
                        title = "Oferta A",
                        accent = if (aWins) LegalEmerald else LegalGold,
                        monto = montoA, onMonto = { montoA = it },
                        pago = pagoA, onPago = { pagoA = it },
                        plazo = plazoA, onPlazo = { plazoA = it },
                        freq = freqA, onFreq = { freqA = it },
                        totalPagar = resA.totalPagar,
                        catDisplay = resA.catDisplay,
                        onImportEvaluator = {
                            montoA = state.monto; pagoA = state.pago; plazoA = state.plazo; freqA = state.frecuencia
                        }
                    )

                    // Oferta B Card
                    CompareOfferCard(
                        title = "Oferta B",
                        accent = if (!aWins) LegalEmerald else InfoIndigo,
                        monto = montoB, onMonto = { montoB = it },
                        pago = pagoB, onPago = { pagoB = it },
                        plazo = plazoB, onPlazo = { plazoB = it },
                        freq = freqB, onFreq = { freqB = it },
                        totalPagar = resB.totalPagar,
                        catDisplay = resB.catDisplay,
                        onImportEvaluator = {
                            montoB = state.monto; pagoB = state.pago; plazoB = state.plazo; freqB = state.frecuencia
                        }
                    )
                }
            }
        } else {
            // SINGLE CREDIT EVALUATION MODE
            // Live Diagnostic Card
            item {
                Surface(
                    color = alertColor.copy(alpha = 0.09f),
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
                            Text(result.catDisplay, style = MaterialTheme.typography.displaySmall, color = alertColor)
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onStartComplaint(
                                        "Auditoría actuarial de crédito: monto ${formatMxn(result.monto)}, CAT real estimado ${result.catDisplay}, total a pagar ${formatMxn(result.totalPagar)} (${result.usuryEval.label})."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Iniciar Queja", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            OutlinedButton(
                                onClick = {
                                    val summary = "Cédula Medidor de Crédito (Escudo Financiero Pro): Monto ${formatMxn(result.monto)} | Neto ${formatMxn(result.netoRecibido)} | Total ${formatMxn(result.totalPagar)} | CAT Real ${result.catDisplay} | Dictamen: $alertLabel."
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Cédula CAT", summary))
                                    onShowToast("Cédula de diagnóstico copiada al portapapeles.")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Copiar Cédula", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }

            // Explicit Advance-Fee Warning Card (exact web buttons: NO / SÍ me exigen depósito previo)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (state.exigeAnticipo) AlertCrimson else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Verificador de Anticipo Ilegal y Estatus",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                color = if (!state.exigeAnticipo) LegalEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (!state.exigeAnticipo) LegalEmerald else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdate { it.copy(exigeAnticipo = false, anticipoMonto = "0") } }
                                    .testTag("calc_no_anticipo_btn")
                            ) {
                                Text(
                                    text = "NO me piden pago previo",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (!state.exigeAnticipo) LegalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                            Surface(
                                color = if (state.exigeAnticipo) AlertCrimson.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (state.exigeAnticipo) AlertCrimson else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdate { it.copy(exigeAnticipo = true) } }
                                    .testTag("calc_anticipo_switch")
                            ) {
                                Text(
                                    text = "SÍ exigen depósito previo",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.exigeAnticipo) AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        if (state.exigeAnticipo) {
                            NumberInputField(
                                value = state.anticipoMonto,
                                onValueChange = { v -> onUpdate { it.copy(anticipoMonto = v) } },
                                label = "Monto exigido como anticipo ($ MXN)",
                                testTag = "calc_anticipo_monto_input",
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextButton(onClick = onOpenForense) {
                                Text("Auditar mensaje o cuenta en Laboratorio Heurístico →", color = AlertCrimson)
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
                    }
                }
            }

            // Simulador Actuarial de Flujos y Pagos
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
                        Text("Simulador Actuarial de Flujos y Pagos", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberInputField(state.monto, { v -> onUpdate { it.copy(monto = v) } }, "Monto ($ MXN)", "calc_monto_input", Modifier.weight(1f))
                            NumberInputField(state.pago, { v -> onUpdate { it.copy(pago = v) } }, "Pago por periodo", "calc_pago_input", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberInputField(state.plazo, { v -> onUpdate { it.copy(plazo = v) } }, "Núm. de pagos", "calc_plazo_input", Modifier.weight(1f))
                            NumberInputField(state.comision, { v -> onUpdate { it.copy(comision = v) } }, "Comisión retenida", "calc_comision_input", Modifier.weight(1f))
                        }
                        NumberInputField(state.catPrometido, { v -> onUpdate { it.copy(catPrometido = v) } }, "CAT anunciado en publicidad (%) — opcional", "calc_cat_prometido_input", Modifier.fillMaxWidth())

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
                    }
                }
            }

            // Collapsible Accordion: Auditoría de Moratorios (Base 360 d) y Anatocismo (exact web <details> inside Medidor de Crédito!)
            item {
                val moraAccent = if (moratoriosResult.alertaUsuraMoratoria || moratoriosResult.montoAnatocismoEstimado > 0) AlertCrimson else LegalEmerald
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { moratoriosExpanded = !moratoriosExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Gavel, null, tint = LegalGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Auditoría de Moratorios (Base 360 d) y Anatocismo (SCJN 1a./J. 54/2016)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Icon(if (moratoriosExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = LegalGold)
                        }

                        AnimatedVisibility(visible = moratoriosExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider()
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumberInputField(state.capitalVencido, { v -> onUpdate { it.copy(capitalVencido = v) } }, "Capital vencido ($)", "mora_capital_input", Modifier.weight(1f))
                                    NumberInputField(state.diasMora, { v -> onUpdate { it.copy(diasMora = v) } }, "Días en mora", "mora_dias_input", Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumberInputField(state.tasaOrdinaria, { v -> onUpdate { it.copy(tasaOrdinaria = v) } }, "Tasa ordinaria (%)", "mora_tasa_ord_input", Modifier.weight(1f))
                                    NumberInputField(state.tasaMoratoria, { v -> onUpdate { it.copy(tasaMoratoria = v) } }, "Tasa moratoria (%)", "mora_tasa_mor_input", Modifier.weight(1f))
                                }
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
                                    Text("¿Capitalizan intereses vencidos (anatocismo)?", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = state.capitalizaIntereses,
                                        onCheckedChange = { checked -> onUpdate { it.copy(capitalizaIntereses = checked) } },
                                        modifier = Modifier.testTag("mora_anatocismo_switch")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricMiniCard("Moratorio simple", formatMxn(moratoriosResult.moratorioSimple), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                    MetricMiniCard("Sobrecosto anatocismo", formatMxn(moratoriosResult.montoAnatocismoEstimado), AlertCrimson, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricMiniCard("IVA moratorio", formatMxn(moratoriosResult.ivaMoratorio), LegalGold, Modifier.weight(1f))
                                    MetricMiniCard("Total moratorio c/IVA", formatMxn(moratoriosResult.moratorioConIva), moraAccent, Modifier.weight(1f))
                                }
                                Text(
                                    text = "Relación moratoria / ordinaria: ${"%.2f".format(moratoriosResult.ratioMoratorioVsOrdinario)}x (SCJN 1a./J. 54/2016 alerta > 2.0x).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = moraAccent
                                )
                            }
                        }
                    }
                }
            }

            // Market Comparison
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("¿Cuánto pagarías en el mercado por este mismo plazo?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        BenchmarkRow("Banca tradicional (~38% anual)", formatMxn(result.totalBanco), LegalEmerald)
                        BenchmarkRow("SOFIPO / Fintech (~90% anual)", formatMxn(result.totalSofipo), LegalGold)
                        BenchmarkRow("Tu crédito auditado (${result.catDisplay})", formatMxn(result.totalPagar), alertColor)
                        BenchmarkRow("Referencia usura extrema (260%)", formatMxn(result.totalUsura), AlertCrimson)
                    }
                }
            }

            // Collapsible Tabla de Amortización sobre Saldo Insoluto
            item {
                val periods = (state.plazo.toIntOrNull() ?: 12).coerceIn(1, 24)
                val periodicRate = (result.tasaPeriodicaPct / 100.0).coerceAtLeast(0.0)
                val pagoNum = state.pago.toDoubleOrNull() ?: 1950.0
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAmortization = !showAmortization },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tabla de Amortización sobre Saldo Insoluto", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Icon(if (showAmortization) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = LegalGold)
                        }
                        AnimatedVisibility(visible = showAmortization) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                HorizontalDivider()
                                Row(Modifier.fillMaxWidth()) {
                                    Text("#", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
                                    Text("Pago", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    Text("Interés", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    Text("Saldo", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                }
                                var balance = result.netoRecibido.coerceAtLeast(0.0)
                                for (p in 1..periods) {
                                    val interest = balance * periodicRate
                                    val principal = (pagoNum - interest).coerceAtLeast(0.0)
                                    balance = (balance - principal).coerceAtLeast(0.0)
                                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                        Text("$p", style = MaterialTheme.typography.labelSmall, color = LegalGold, modifier = Modifier.width(28.dp))
                                        Text(formatMxn(pagoNum), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), modifier = Modifier.weight(1f))
                                        Text(formatMxn(interest), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = AlertCrimson, modifier = Modifier.weight(1f))
                                        Text(formatMxn(balance), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                    }
                                }
                            }
                        }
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
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Hallazgos Jurídico-Financieros", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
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

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CreditPresetChip(label: String, accent: Color, isDarkPill: Boolean = false, onClick: () -> Unit) {
    Surface(
        color = if (isDarkPill) SlateInk else accent.copy(alpha = 0.12f),
        contentColor = if (isDarkPill) PureWhite else accent,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun ModePillTab(
    label: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shape = RoundedCornerShape(9.dp),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (badge != null) {
                Spacer(Modifier.width(5.dp))
                WebMonoBadge(badge, LegalGold.copy(alpha = 0.18f), LegalGold)
            }
        }
    }
}

@Composable
private fun CompareOfferCard(
    title: String,
    accent: Color,
    monto: String, onMonto: (String) -> Unit,
    pago: String, onPago: (String) -> Unit,
    plazo: String, onPlazo: (String) -> Unit,
    freq: PaymentFrequency, onFreq: (PaymentFrequency) -> Unit,
    totalPagar: Double,
    catDisplay: String,
    onImportEvaluator: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
                TextButton(onClick = onImportEvaluator) {
                    Text("Traer del evaluador", style = MaterialTheme.typography.labelSmall, color = LegalGold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInputField(monto, onMonto, "Monto ($)", "${title}_monto", Modifier.weight(1f))
                NumberInputField(pago, onPago, "Pago", "${title}_pago", Modifier.weight(1f))
                NumberInputField(plazo, onPlazo, "Pagos", "${title}_plazo", Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentFrequency.entries.forEach { f ->
                    FilterChip(selected = freq == f, onClick = { onFreq(f) }, label = { Text(f.label) })
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total a pagar: ${formatMxn(totalPagar)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                WebMonoBadge("CAT $catDisplay", accent.copy(alpha = 0.14f), accent)
            }
        }
    }
}

// ============================================================================
// STANDALONE WEB MODULE 6: PLAZOS LEGALES & CALENDARIO BANCARIO CNBV 2026-2028
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarioLegalStandalone(
    state: CalendarUiState,
    roadmap: RoadmapResult,
    onUpdate: ((CalendarUiState) -> CalendarUiState) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var visibleMonth by remember(state.startDate) { mutableStateOf(YearMonth.from(state.startDate)) }

    // Calculadora de Prescripción Legal state (Arts. 65 y 66 LPDUSF, LTOSF, LSCS)
    var prescTypeIdx by remember { mutableIntStateOf(0) }
    var prescDaysAgo by remember { mutableStateOf("45") }

    val holidayDates = remember(roadmap.holidaysSkipped) { roadmap.holidaysSkipped.map { it.date }.toSet() }
    val monthNamesEs = remember {
        listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre")
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Web Module Header + Live DOF Badge
        item {
            WebModuleHeader(
                eyebrow = "Cómputo Procesal Oficial CNBV / CONDUSEF 2026–2028",
                title = "Plazos Legales & Calendario Bancario",
                description = "Calcula plazos CONDUSEF (20d, Art. 68), UNE (30d, Art. 50 Bis) y REDECO (5d), excluye inhábiles del DOF 2026–2028, sigue el Semáforo de Fases y verifica prescripción.",
                icon = Icons.Rounded.CalendarMonth,
                trailingContent = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(LegalEmerald, CircleShape))
                            Text("Calendario Oficial DOF 2026–2028 Activo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            )
        }

        // Barra de Simulación del Caso
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.entityName,
                        onValueChange = { v -> onUpdate { it.copy(entityName = v) } },
                        label = { Text("Institución Reclamada (ej. BBVA, Nu, Banorte)") },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalance, null, tint = LegalEmerald) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("calendar_entity_input")
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth().testTag("calendar_pick_date_btn")
                    ) {
                        Icon(Icons.Rounded.Event, null, tint = LegalGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Fecha de Acuse: ${CalendarioCnbvEngine.formatPrettyDate(state.startDate)}")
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

        // Visual Monthly Calendar Grid (exact replica of web visual bank calendar!)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mes anterior")
                        }
                        Text(
                            text = "${monthNamesEs[visibleMonth.monthValue - 1]} ${visibleMonth.year}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Mes siguiente")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { visibleMonth = YearMonth.now() }) {
                            Text("Hoy", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { visibleMonth = YearMonth.from(roadmap.deadlineDate) }) {
                            Text("Vencimiento →", color = LegalGold, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val firstOfMonth = visibleMonth.atDay(1)
                    val leadingEmpty = firstOfMonth.dayOfWeek.value - 1
                    val daysInMonth = visibleMonth.lengthOfMonth()
                    val totalCells = leadingEmpty + daysInMonth
                    val rows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - leadingEmpty + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val d = visibleMonth.atDay(dayNum)
                                        val isStart = d == roadmap.startDate
                                        val isDeadline = d == roadmap.deadlineDate
                                        val isHoliday = d in holidayDates
                                        val inSpan = d.isAfter(roadmap.startDate) && d.isBefore(roadmap.deadlineDate)
                                        val isWeekend = c >= 5

                                        val bg = when {
                                            isDeadline -> AlertCrimson
                                            isStart -> InfoIndigo
                                            isHoliday -> LegalGold.copy(alpha = 0.28f)
                                            inSpan && !isWeekend -> LegalEmerald.copy(alpha = 0.14f)
                                            else -> Color.Transparent
                                        }
                                        val fg = when {
                                            isDeadline || isStart -> PureWhite
                                            isHoliday -> LegalGold
                                            isWeekend -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bg)
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isDeadline || isStart || isHoliday) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = fg
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LegendDot("Acuse", InfoIndigo)
                        LegendDot("Días hábiles", LegalEmerald)
                        LegendDot("Inhábil DOF", LegalGold)
                        LegendDot("Vencimiento", AlertCrimson)
                    }
                }
            }
        }

        // Deadline Summary + Copy Reminder
        item {
            Surface(
                color = InfoIndigo.copy(alpha = 0.10f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, InfoIndigo.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = "${roadmap.preset.legalBasis} • ${roadmap.preset.days} días ${if (roadmap.preset.isNatural) "naturales" else "hábiles"}",
                        containerColor = InfoIndigo.copy(alpha = 0.15f),
                        contentColor = InfoIndigo
                    )
                    Text("Fecha límite legal estimada:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(CalendarioCnbvEngine.formatPrettyDate(roadmap.deadlineDate), style = MaterialTheme.typography.headlineSmall)
                    if (roadmap.holidaysSkipped.isNotEmpty()) {
                        Text(
                            text = "Días inhábiles CNBV omitidos en este tramo: ${roadmap.holidaysSkipped.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LegalGold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val reminder = "Recordatorio Legal (Escudo Financiero Pro): ${roadmap.preset.label} ante ${roadmap.entityName}. Acuse: ${CalendarioCnbvEngine.formatPrettyDate(roadmap.startDate)} | Vencimiento legal estimado: ${CalendarioCnbvEngine.formatPrettyDate(roadmap.deadlineDate)} (${roadmap.preset.legalBasis})."
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Recordatorio CNBV", reminder))
                            onShowToast("Recordatorio legal copiado al portapapeles.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar Recordatorio Seguro al Portapapeles")
                    }
                }
            }
        }

        // Semáforo de Fases del Caso
        item {
            val today = LocalDate.now()
            val daysLeft = ChronoUnit.DAYS.between(today, roadmap.deadlineDate)
            val (phaseTitle, phaseAccent) = when {
                daysLeft < 0 -> "Plazo vencido hace ${abs(daysLeft)} días — Escalar de inmediato" to AlertCrimson
                daysLeft <= 3 -> "Fase Crítica: faltan $daysLeft días para el vencimiento" to LegalGold
                else -> "En término legal: faltan $daysLeft días calendario" to LegalEmerald
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Semáforo de Fases del Caso", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Box(modifier = Modifier.size(10.dp).background(phaseAccent, CircleShape))
                    }
                    StatusPill(phaseTitle, phaseAccent.copy(alpha = 0.14f), phaseAccent)
                    roadmap.keyMilestones.forEach { m ->
                        val dotColor = when (m.type) {
                            "deadline" -> AlertCrimson
                            "acuse" -> LegalEmerald
                            else -> LegalGold
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Box(modifier = Modifier.padding(top = 5.dp).size(9.dp).background(dotColor, CircleShape))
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

        // Calculadora de Prescripción Legal (Arts. 65 y 66 LPDUSF, LTOSF, LSCS)
        item {
            val prescSpecs = listOf(
                Triple("Cargo no reconocido (Art. 23 LTOSF)", 90, "90 días naturales desde el corte o cargo."),
                Triple("Reclamación CONDUSEF (Art. 65 LPDUSF)", 730, "2 años a partir de que ocurrió el hecho."),
                Triple("Seguro daños / auto (Art. 81 LSCS)", 730, "2 años desde el siniestro."),
                Triple("Seguro de vida (Art. 81 LSCS)", 1825, "5 años desde el fallecimiento/exigibilidad.")
            )
            val (specLabel, maxDays, specNote) = prescSpecs[prescTypeIdx]
            val elapsed = prescDaysAgo.toIntOrNull() ?: 0
            val inTime = elapsed <= maxDays
            val remaining = (maxDays - elapsed).coerceAtLeast(0)

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Calculadora de Prescripción Legal", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(prescSpecs.indices.toList()) { idx ->
                            FilterChip(
                                selected = prescTypeIdx == idx,
                                onClick = { prescTypeIdx = idx },
                                label = { Text(prescSpecs[idx].first.substringBefore(" (")) }
                            )
                        }
                    }
                    NumberInputField(
                        value = prescDaysAgo,
                        onValueChange = { prescDaysAgo = it },
                        label = "Días transcurridos desde el incidente",
                        testTag = "presc_days_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        color = (if (inTime) LegalEmerald else AlertCrimson).copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, (if (inTime) LegalEmerald else AlertCrimson).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (inTime) "EN TIEMPO LEGAL (restan ~$remaining días)" else "POSIBLE PRESCRIPCIÓN EXCEDIDA",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (inTime) LegalEmerald else AlertCrimson
                            )
                            Text("$specLabel • $specNote", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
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
                        visibleMonth = YearMonth.from(picked)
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
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
