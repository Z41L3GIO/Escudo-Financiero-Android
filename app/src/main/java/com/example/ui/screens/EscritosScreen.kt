package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ComplaintDraft
import com.example.data.model.LegalProcedureType
import com.example.data.model.SipresEntity
import com.example.data.model.VaultMetadata
import com.example.data.repository.EscudoRepository
import com.example.domain.CurpValidationResult
import com.example.domain.ForenseAnalysisResult
import com.example.domain.GeneratedPdfInfo
import com.example.ui.components.AbmClabeDecoder
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WebKpiCard
import com.example.ui.components.WebModuleHeader
import com.example.ui.components.WebMonoBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertRose
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.LegalGoldBadgeText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ShieldGoldStroke
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscritosScreen(
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    draft: ComplaintDraft,
    curpResult: CurpValidationResult,
    sipresAll: List<SipresEntity>,
    generatedPdf: GeneratedPdfInfo?,
    isGeneratingPdf: Boolean,
    forenseInput: String,
    forenseResult: ForenseAnalysisResult?,
    vaultItems: List<VaultMetadata>,
    onUpdateDraft: ((ComplaintDraft) -> ComplaintDraft) -> Unit,
    onGeneratePdf: () -> Unit,
    onForenseInputChange: (String) -> Unit,
    onRunForense: (String?) -> Unit,
    onApplyForense: (ForenseAnalysisResult) -> Unit,
    onSaveToVault: (String, String) -> Unit,
    onLoadFromVault: (String, String, () -> Unit) -> Unit,
    onDeleteVaultItem: (String) -> Unit,
    onRequestPanicWipe: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Web app separates Quejas PDF (module-quejas) and Laboratorio Heurístico (module-forense)
    // as completely standalone modules; Bóveda AES-256 opens directly via modal or subTab 2.
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (subTab) {
            1 -> ForenseLabStandalone(
                input = forenseInput,
                result = forenseResult,
                onInputChange = onForenseInputChange,
                onRunAnalysis = onRunForense,
                onApplyToComplaint = onApplyForense,
                onShowToast = onShowToast,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            )
            2 -> VaultTab(
                items = vaultItems,
                onUnlock = onLoadFromVault,
                onDelete = onDeleteVaultItem,
                onRequestPanicWipe = onRequestPanicWipe,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .padding(horizontal = 16.dp)
            )
            else -> QuejasGeneratorStandalone(
                draft = draft,
                curpResult = curpResult,
                sipresAll = sipresAll,
                generatedPdf = generatedPdf,
                isGeneratingPdf = isGeneratingPdf,
                vaultItems = vaultItems,
                onUpdateDraft = onUpdateDraft,
                onGeneratePdf = onGeneratePdf,
                onSaveToVault = onSaveToVault,
                onLoadFromVault = onLoadFromVault,
                onDeleteVaultItem = onDeleteVaultItem,
                onOpenCalendar = onOpenCalendar,
                onShowToast = onShowToast,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            )
        }
    }
}

private fun computeCivicScore(draft: ComplaintDraft, curpResult: CurpValidationResult): Int {
    var score = 0
    if (draft.nombre.trim().length >= 5) score += 15
    if (curpResult.valid) score += 20 else if (draft.curp.isNotBlank()) score += 5
    if (draft.email.contains("@") || draft.telefono.filter { it.isDigit() }.length >= 10) score += 10
    if (draft.entidadNombre.trim().length >= 2) score += 15
    if (draft.causa.trim().length >= 6) score += 10
    if (draft.narrativaHechos.trim().length >= 30) score += 20 else if (draft.narrativaHechos.isNotBlank()) score += 8
    if (draft.pretension.trim().length >= 15) score += 10
    return score.coerceIn(0, 100)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuejasGeneratorStandalone(
    draft: ComplaintDraft,
    curpResult: CurpValidationResult,
    sipresAll: List<SipresEntity>,
    generatedPdf: GeneratedPdfInfo?,
    isGeneratingPdf: Boolean,
    vaultItems: List<VaultMetadata>,
    onUpdateDraft: ((ComplaintDraft) -> ComplaintDraft) -> Unit,
    onGeneratePdf: () -> Unit,
    onSaveToVault: (String, String) -> Unit,
    onLoadFromVault: (String, String, () -> Unit) -> Unit,
    onDeleteVaultItem: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showEntityPicker by remember { mutableStateOf(false) }
    var showSaveVaultDialog by remember { mutableStateOf(false) }
    var showVaultListDialog by remember { mutableStateOf(false) }

    // Exact web controls: Modo Asistente vs Modo Experto, 5-step wizard, unified Formulario/Vista Previa PDF
    var isAssistantMode by remember { mutableStateOf(true) }
    var wizardStep by remember { mutableIntStateOf(1) } // 1..5
    var viewMode by remember { mutableIntStateOf(0) }   // 0=Editar Formulario, 1=Vista Previa PDF

    val selectedProc = remember(draft.procedureId) {
        LegalProcedureType.entries.firstOrNull { it.id == draft.procedureId } ?: LegalProcedureType.entries.first()
    }
    val civicScore = remember(draft, curpResult) { computeCivicScore(draft, curpResult) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Editorial Web Module Header
        item {
            WebModuleHeader(
                eyebrow = "Procesador Cívico & Jurídico",
                title = "Generador Oficial de Reclamación (CONDUSEF / UNE / REDECO)",
                description = "Protección con fundamento en la LPDUSF. Elige la vía procesal exacta, audita tu CURP RENAPO y genera tu PDF listo para radicar.",
                icon = Icons.Rounded.Description
            )
        }

        // 2. Efficiency Banner + Modo Asistente vs Modo Experto (exact replica of module-quejas)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    LegalGold.copy(alpha = 0.10f),
                                    MaterialTheme.colorScheme.surface,
                                    LegalEmerald.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .background(LegalGold.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        ) {
                            Icon(Icons.Rounded.Bolt, null, tint = LegalGold, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("ASISTENTE GUIADO", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                WebMonoBadge("94% ahorro", LegalEmerald.copy(alpha = 0.16f), LegalEmerald)
                            }
                            Text(
                                text = "Por tu cuenta: ~2.5 h • Con Escudo: ~8 minutos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Mode Toggle
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ModeTogglePill(
                                label = "Modo Asistente",
                                icon = Icons.Rounded.AutoAwesome,
                                active = isAssistantMode,
                                onClick = { isAssistantMode = true },
                                modifier = Modifier.weight(1f)
                            )
                            ModeTogglePill(
                                label = "Modo Experto",
                                icon = Icons.Rounded.Tune,
                                active = !isAssistantMode,
                                onClick = { isAssistantMode = false },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Problem Selector (visible in Modo Asistente)
        if (isAssistantMode) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "¿Qué problema deseas resolver hoy?",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text("1 clic", style = MaterialTheme.typography.labelSmall, color = LegalGold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuickProblemCard(
                                title = "Cargo no reconocido",
                                desc = "Cobro indebido en tarjeta (Art. 23 LTOSF).",
                                onClick = {
                                    onUpdateDraft {
                                        it.copy(
                                            procedureId = LegalProcedureType.ACLARACION_LTOSF.id,
                                            causa = "Cargos no reconocidos en tarjeta de débito/crédito",
                                            pretension = "Abono provisional en 48 horas hábiles conforme al Art. 23 LTOSF y cancelación definitiva del cargo no reconocido."
                                        )
                                    }
                                    onShowToast("Configurado: Cargos Art. 23 LTOSF.")
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickProblemCard(
                                title = "Fraude SPEI",
                                desc = "Transferencia no autorizada sin token.",
                                onClick = {
                                    onUpdateDraft {
                                        it.copy(
                                            procedureId = LegalProcedureType.CONDUSEF.id,
                                            causa = "Transferencia SPEI no autorizada / Fraude cibernético",
                                            pretension = "Reembolso íntegro más intereses moratorios (Art. 68 Bis LPDUSF) y entrega de bitácoras IP/biometría (Tesis SCJN 1a./J. 16/2021)."
                                        )
                                    }
                                    onShowToast("Configurado: Queja CONDUSEF SPEI.")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuickProblemCard(
                                title = "Amenazas cobranza",
                                desc = "Acoso telefónico o a contactos (REDECO).",
                                onClick = {
                                    onUpdateDraft {
                                        it.copy(
                                            procedureId = LegalProcedureType.REDECO.id,
                                            causa = "Cobranza amenazante, fuera de horario o a contactos (REDECO)",
                                            pretension = "Cese inmediato de llamadas intimidatorias y sanción al despacho conforme a las Disposiciones REDECO (plazo 5 días hábiles)."
                                        )
                                    }
                                    onShowToast("Configurado: Queja REDECO 5d.")
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickProblemCard(
                                title = "Deuda / Buró erróneo",
                                desc = "Reporte indebido o adeudo inexistente.",
                                onClick = {
                                    onUpdateDraft {
                                        it.copy(
                                            procedureId = LegalProcedureType.UNE.id,
                                            causa = "Reporte indebido en Buró de Crédito / adeudo no reconocido",
                                            pretension = "Corrección inmediata y eliminación del registro negativo en Buró y Círculo de Crédito más carta finiquito (Art. 50 Bis LPDUSF)."
                                        )
                                    }
                                    onShowToast("Configurado: Aclaración UNE 30d.")
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. Unified Tabs: Editar Formulario | Vista Previa PDF (Escudo Score X/100) — commit ed81dbe!
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Editar Formulario", "Vista Previa PDF ($civicScore/100)").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = viewMode == idx,
                        onClick = { viewMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = SlateInk,
                            activeContentColor = PureWhite
                        ),
                        modifier = Modifier.testTag("quejas_view_tab_$idx")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (viewMode == 1) {
            item {
                LivePdfPreviewSheet(
                    draft = draft,
                    procedure = selectedProc,
                    curpResult = curpResult,
                    civicScore = civicScore
                )
            }
        } else {
            // 6 Procedure Cards (.proc-card / .proc-card.is-active)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vía Legal (6 plantillas)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { showVaultListDialog = true }) {
                                Icon(Icons.Rounded.Lock, null, tint = LegalGold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bóveda (${vaultItems.size})", color = LegalGold, style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = {
                                onUpdateDraft {
                                    it.copy(
                                        procedureId = LegalProcedureType.CONDUSEF.id,
                                        nombre = "Ana María López Hernández",
                                        curp = "LOHA900514MDFRPN08",
                                        email = "ana.lopez.demo@correo.mx",
                                        telefono = "5512345678",
                                        domicilio = "Av. Insurgentes Sur 1420, Benito Juárez, CDMX",
                                        entidadNombre = "BBVA México",
                                        entidadFolio = "40012",
                                        numeroCuenta = "**** 4821",
                                        montoReclamado = "12450",
                                        causa = "Transferencia SPEI no autorizada / Fraude cibernético",
                                        narrativaHechos = "El día 15 de noviembre de 2026 detecté dos transferencias SPEI no reconocidas desde mi banca móvil por un total de $12,450.00 MXN sin haber recibido código token ni autorización biométrica. Reporté de inmediato al centro telefónico obteniendo folio de aclaración."
                                    )
                                }
                                onShowToast("Caso Demo CONDUSEF cargado.")
                            }) {
                                Text("Caso Demo", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(LegalProcedureType.entries) { proc ->
                            val active = draft.procedureId == proc.id
                            Surface(
                                color = if (active) SlateInk else MaterialTheme.colorScheme.surface,
                                contentColor = if (active) PureWhite else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    if (active) 1.5.dp else 1.dp,
                                    if (active) ShieldGoldStroke else MaterialTheme.colorScheme.outline
                                ),
                                shadowElevation = if (active) 4.dp else 0.dp,
                                modifier = Modifier
                                    .width(204.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onUpdateDraft { it.copy(procedureId = proc.id) } }
                                    .testTag("proc_card_${proc.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = proc.badge,
                                            containerColor = if (active) ShieldGoldStroke.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = if (active) LegalGoldBadgeText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (active) {
                                            Icon(Icons.Rounded.CheckCircle, "Seleccionada", tint = LegalGoldBadgeText, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(proc.shortTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = proc.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (active) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5-Step Wizard Pill Bar (shown in Modo Asistente)
            if (isAssistantMode) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1 to "1 Datos",
                            2 to "2 Entidad",
                            3 to "3 Hechos",
                            4 to "4 Petición",
                            5 to "5 PDF"
                        ).forEach { (stepNum, label) ->
                            val active = wizardStep == stepNum
                            Surface(
                                color = if (active) LegalGold else MaterialTheme.colorScheme.surface,
                                contentColor = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) LegalGold else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { wizardStep = stepNum }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // PASO 1: Datos Personales + CURP RENAPO
            if (!isAssistantMode || wizardStep == 1) {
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
                                Text("Paso 1: Tus Datos Personales", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                TextButton(onClick = { onUpdateDraft { ComplaintDraft(procedureId = it.procedureId) } }) {
                                    Text("Limpiar", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                                }
                            }
                            OutlinedTextField(
                                value = draft.nombre,
                                onValueChange = { v -> onUpdateDraft { it.copy(nombre = v) } },
                                label = { Text("Nombre completo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("complaint_name_input")
                            )
                            OutlinedTextField(
                                value = draft.curp,
                                onValueChange = { v -> onUpdateDraft { it.copy(curp = v.uppercase().take(18)) } },
                                label = { Text("CURP (18 caracteres — validación RENAPO offline)") },
                                singleLine = true,
                                isError = draft.curp.isNotEmpty() && !curpResult.valid,
                                trailingIcon = {
                                    if (draft.curp.isNotEmpty()) {
                                        Icon(
                                            imageVector = if (curpResult.valid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (curpResult.valid) LegalEmerald else AlertCrimson
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("complaint_curp_input")
                            )
                            if (draft.curp.isNotEmpty()) {
                                if (curpResult.valid) {
                                    Surface(
                                        color = LegalEmerald.copy(alpha = 0.10f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, LegalEmerald.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "CURP válida RENAPO • ${curpResult.gender} • ${curpResult.age} años • ${curpResult.stateName} (${curpResult.birthDate})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LegalEmerald,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    Text(curpResult.error ?: "CURP inválida", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = draft.email,
                                    onValueChange = { v -> onUpdateDraft { it.copy(email = v) } },
                                    label = { Text("Correo") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draft.telefono,
                                    onValueChange = { v -> onUpdateDraft { it.copy(telefono = v) } },
                                    label = { Text("Teléfono") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = draft.domicilio,
                                onValueChange = { v -> onUpdateDraft { it.copy(domicilio = v) } },
                                label = { Text("Domicilio para notificaciones") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isAssistantMode) {
                                Button(
                                    onClick = { wizardStep = 2 },
                                    colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = PureWhite),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Siguiente: ¿A qué institución reclamas? →")
                                }
                            }
                        }
                    }
                }
            }

            // PASO 2: Institución Financiera
            if (!isAssistantMode || wizardStep == 2) {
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
                                Text("Paso 2: Institución a Reclamar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                TextButton(
                                    onClick = { showEntityPicker = true },
                                    modifier = Modifier.testTag("complaint_pick_sipres_btn")
                                ) {
                                    Icon(Icons.Rounded.AccountBalance, null, tint = LegalGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Elegir SIPRES", color = LegalGold)
                                }
                            }
                            OutlinedTextField(
                                value = draft.entidadNombre,
                                onValueChange = { v -> onUpdateDraft { it.copy(entidadNombre = v) } },
                                label = { Text("Institución financiera o app reclamada") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("complaint_entity_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = draft.numeroCuenta,
                                    onValueChange = { v -> onUpdateDraft { it.copy(numeroCuenta = v) } },
                                    label = { Text("Cuenta / Tarjeta") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draft.montoReclamado,
                                    onValueChange = { v -> onUpdateDraft { it.copy(montoReclamado = v) } },
                                    label = { Text("Monto ($ MXN)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (isAssistantMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { wizardStep = 1 }, modifier = Modifier.weight(1f)) { Text("← Datos") }
                                    Button(
                                        onClick = { wizardStep = 3 },
                                        colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = PureWhite),
                                        modifier = Modifier.weight(1.4f)
                                    ) { Text("Siguiente: Hechos →") }
                                }
                            }
                        }
                    }
                }
            }

            // PASO 3: Relato de Hechos + Quick Template Chips
            if (!isAssistantMode || wizardStep == 3) {
                item {
                    val narrativeTemplates = listOf(
                        "Cargos no reconocidos" to "Detecté cargos en mi cuenta/tarjeta que nunca autoricé ni realicé. Solicito exhibición de pagarés, bitácoras y abono inmediato conforme al Art. 23 LTOSF.",
                        "Fraude SPEI / Phishing" to "Se efectuaron transferencias SPEI no autorizadas desde mi banca móvil sin mi consentimiento ni validación biométrica o token dinámico.",
                        "Cobranza Ilegal / REDECO" to "Un despacho de cobranza me ha llamado fuera de horario permitido (7:00–22:00 h) empleando lenguaje intimidatorio y contactando a terceros ajenos a la obligación.",
                        "Publicidad REUS" to "Continúo recibiendo llamadas comerciales ofreciendo productos financieros pese a mi oposición expresa conforme al Art. 8 LPDUSF.",
                        "Denuncia MP / 088" to "Fui objeto de hostigamiento y extorsión digital por una aplicación de préstamos no regulada que extrajo mi agenda de contactos (Art. 284 Bis CPF)."
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Paso 3: ¿Qué Ocurrió? (Relato de los Hechos)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(narrativeTemplates) { (chipTitle, tpl) ->
                                    SuggestionChip(
                                        onClick = {
                                            onUpdateDraft {
                                                it.copy(
                                                    causa = chipTitle,
                                                    narrativaHechos = if (it.narrativaHechos.isBlank()) tpl else "${it.narrativaHechos}\n$tpl"
                                                )
                                            }
                                        },
                                        label = { Text(chipTitle) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.causa,
                                onValueChange = { v -> onUpdateDraft { it.copy(causa = v) } },
                                label = { Text("Causa principal") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.narrativaHechos,
                                onValueChange = { v -> onUpdateDraft { it.copy(narrativaHechos = v) } },
                                label = { Text("Narrativa cronológica de hechos") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("complaint_narrative_input")
                            )
                            if (isAssistantMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { wizardStep = 2 }, modifier = Modifier.weight(1f)) { Text("← Entidad") }
                                    Button(
                                        onClick = { wizardStep = 4 },
                                        colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = PureWhite),
                                        modifier = Modifier.weight(1.4f)
                                    ) { Text("Siguiente: Petición →") }
                                }
                            }
                        }
                    }
                }
            }

            // PASO 4: Pretensiones + 1-Click Legal Chips
            if (!isAssistantMode || wizardStep == 4) {
                item {
                    val pretensionChips = listOf(
                        "+ Reembolso íntegro + Intereses (Art. 68 Bis)",
                        "+ Limpieza en Buró y Círculo de Crédito",
                        "+ Cancelación de comisiones e intereses",
                        "+ Cese de llamadas y acoso (REDECO)",
                        "+ Bitácoras de IP y biometría (CNBV)",
                        "+ Abono provisional 48 h (Art. 23 LTOSF)",
                        "+ Bloqueo publicitario REUS (45d / 2 años)",
                        "+ Carpeta penal y rastreo 088"
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Paso 4: ¿Qué Solución Exiges? (Pretensiones)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(pretensionChips) { chip ->
                                    val cleanClause = chip.removePrefix("+ ").trim()
                                    SuggestionChip(
                                        onClick = {
                                            onUpdateDraft {
                                                val updated = if (it.pretension.isBlank()) cleanClause else "${it.pretension}; $cleanClause"
                                                it.copy(pretension = updated)
                                            }
                                        },
                                        label = { Text(chip) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.pretension,
                                onValueChange = { v -> onUpdateDraft { it.copy(pretension = v) } },
                                label = { Text("Pretensiones concretas exigidas") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isAssistantMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { wizardStep = 3 }, modifier = Modifier.weight(1f)) { Text("← Hechos") }
                                    Button(
                                        onClick = { wizardStep = 5 },
                                        colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                                        modifier = Modifier.weight(1.4f)
                                    ) { Text("Siguiente: Firmar y PDF →") }
                                }
                            }
                        }
                    }
                }
            }

            // PASO 5: Escudo Score Cívico + Finalize Banner
            if (!isAssistantMode || wizardStep == 5) {
                item {
                    val scoreColor = when {
                        civicScore >= 80 -> LegalEmerald
                        civicScore >= 50 -> LegalGold
                        else -> AlertCrimson
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Paso 5: Escudo Score Cívico", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                StatusPill("$civicScore / 100", scoreColor.copy(alpha = 0.14f), scoreColor)
                            }
                            LinearProgressIndicator(
                                progress = { civicScore / 100f },
                                color = scoreColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                            )
                            Text(
                                text = if (civicScore >= 80) "Expediente sólido: incluye promovente, CURP válida, entidad y relato sustanciado."
                                else "Completa nombre, CURP RENAPO, entidad y narrativa cronológica para maximizar la efectividad de tu escrito.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { viewMode = 1 }, modifier = Modifier.weight(1f)) {
                                    Text("Vista Previa PDF", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                OutlinedButton(onClick = onOpenCalendar, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.CalendarMonth, null, tint = LegalGold, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Controlar Plazo", maxLines = 1, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actions: Generate PDF & Save Encrypted (always visible on both Formulario & Vista Previa PDF!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGeneratePdf,
                    enabled = !isGeneratingPdf,
                    colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("generate_pdf_btn")
                ) {
                    if (isGeneratingPdf) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Generar y Descargar PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showSaveVaultDialog = true },
                    modifier = Modifier
                        .weight(0.9f)
                        .height(50.dp)
                        .testTag("save_vault_btn")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Cifrar", maxLines = 1)
                }
            }
        }

        // Generated PDF Action Card
        generatedPdf?.let { pdf ->
            item {
                Surface(
                    color = LegalEmerald.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, LegalEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Documento PDF listo (${pdf.pageCount} pág.)", style = MaterialTheme.typography.titleMedium, color = LegalEmerald)
                        Text(pdf.fileName, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { sharePdfFile(context, pdf) },
                                modifier = Modifier.weight(1f).testTag("share_pdf_btn")
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compartir PDF")
                            }
                            FilledTonalButton(
                                onClick = { openPdfFile(context, pdf) },
                                modifier = Modifier.weight(1f).testTag("open_pdf_btn")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Abrir")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showEntityPicker) {
        SipresPickerDialog(
            entities = sipresAll,
            onDismiss = { showEntityPicker = false },
            onSelect = { entity ->
                onUpdateDraft { it.copy(entidadNombre = entity.displayName, entidadFolio = entity.f) }
                showEntityPicker = false
            }
        )
    }

    if (showSaveVaultDialog) {
        SaveVaultDialog(
            defaultLabel = draft.entidadNombre.ifBlank { "Borrador Escudo" },
            onDismiss = { showSaveVaultDialog = false },
            onConfirm = { label, pin ->
                onSaveToVault(label, pin)
                showSaveVaultDialog = false
            }
        )
    }

    if (showVaultListDialog) {
        AlertDialog(
            onDismissRequest = { showVaultListDialog = false },
            title = { Text("Bóveda Cifrada AES-256 (${vaultItems.size})") },
            text = {
                Box(modifier = Modifier.height(280.dp)) {
                    VaultTab(
                        items = vaultItems,
                        onUnlock = { id, pin, onOk ->
                            onLoadFromVault(id, pin) {
                                onOk()
                                showVaultListDialog = false
                            }
                        },
                        onDelete = onDeleteVaultItem,
                        onRequestPanicWipe = { showVaultListDialog = false }
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showVaultListDialog = false }) { Text("Cerrar") } }
        )
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) LegalGold else Color.Transparent,
        contentColor = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

@Composable
private fun QuickProblemCard(
    title: String,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(desc, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LivePdfPreviewSheet(
    draft: ComplaintDraft,
    procedure: LegalProcedureType,
    curpResult: CurpValidationResult,
    civicScore: Int
) {
    Surface(
        color = PureWhite,
        contentColor = SlateInk,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SlateBorder),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_pdf_preview_sheet")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VISTA PREVIA OFICIAL • SCORE $civicScore/100",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LegalGold
                )
                StatusPill(
                    text = procedure.badge,
                    containerColor = SlateInk,
                    contentColor = LegalGoldBadgeText
                )
            }
            Text(text = procedure.shortTitle.uppercase(), style = MaterialTheme.typography.titleLarge, color = SlateInk)
            Text(text = procedure.addressee, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            HorizontalDivider(color = LegalGold, thickness = 1.5.dp)

            Text(
                text = "ENTIDAD RECLAMADA: ${draft.entidadNombre.ifBlank { "[Sin seleccionar]" }}" +
                    if (draft.entidadFolio.isNotBlank()) "  •  SIPRES #${draft.entidadFolio}" else "",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = SlateInk
            )

            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "PROMOVENTE: ${draft.nombre.ifBlank { "[Nombre completo del usuario]" }}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SlateInk
                    )
                    Text(
                        text = "CURP: ${draft.curp.ifBlank { "[Sin capturar]" }}" +
                            if (draft.curp.isNotBlank()) (if (curpResult.valid) " (VÁLIDA RENAPO)" else " (REVISAR FORMATO)") else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (curpResult.valid) LegalEmerald else SlateMuted
                    )
                    Text(
                        text = "CONTACTO: ${draft.email.ifBlank { "[correo]" }}  •  ${draft.telefono.ifBlank { "[teléfono]" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                    if (draft.domicilio.isNotBlank()) {
                        Text("DOMICILIO: ${draft.domicilio}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Cuenta/Ref: ${draft.numeroCuenta.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                Text(
                    "Monto: ${if (draft.montoReclamado.isNotBlank()) "$${draft.montoReclamado} MXN" else "No especificado"}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = SlateInk
                )
            }

            HorizontalDivider(color = SlateBorder)

            Text("I. RELATORÍA DE HECHOS:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SlateInk)
            Text(
                text = draft.causa.ifBlank { "[Causa principal]" },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = LegalGold
            )
            Text(
                text = draft.narrativaHechos.ifBlank {
                    "Relata de forma cronológica lo ocurrido (fechas, montos, folios y comunicaciones). Al generar el PDF, se incorporará automáticamente el fundamento: ${procedure.legalBasis}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = SlateInk
            )

            Text("II. CAPÍTULO DE PRETENSIONES CONCRETAS:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SlateInk)
            Text(
                text = draft.pretension.ifBlank { "[Pretensiones concretas]" },
                style = MaterialTheme.typography.bodySmall,
                color = SlateInk
            )

            HorizontalDivider(color = SlateBorder)
            Text(
                text = "Fundamento: ${procedure.legalBasis}",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}

// ============================================================================
// STANDALONE WEB MODULE 4: LABORATORIO HEURÍSTICO DE MENSAJES & EVIDENCIAS
// ============================================================================
@Composable
private fun ForenseLabStandalone(
    input: String,
    result: ForenseAnalysisResult?,
    onInputChange: (String) -> Unit,
    onRunAnalysis: (String?) -> Unit,
    onApplyToComplaint: (ForenseAnalysisResult) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputMode by remember { mutableIntStateOf(0) } // 0=Mensaje de Texto, 1=Enlace URL, 2=Cuenta CLABE
    var clabeField by remember { mutableStateOf("") }
    val embeddedClabe = remember(input) {
        Regex("\\b\\d{18}\\b").find(input)?.value?.let { AbmClabeDecoder.decode(it) }
    }

    val quickExamples = listOf(
        Triple("Falso Banco", AlertCrimson, "Me llamaron supuestos ejecutivos de BBVA área de fraudes y me pidieron depositar $2,200 de fianza a la CLABE 646180110400000018 para liberar un crédito preaprobado."),
        Triple("Montadeudas", LegalGold, "Descargué la app Mexicash y me están amenazando con escribir a mis contactos de WhatsApp si no pago el doble en 7 días."),
        Triple("Sin Buró", SlateInk, "PRÉSTAMO SIN BURÓ $40,000 APROBADO HOY! Solo deposita $1,500 de comisión por apertura en OXXO Spin para desbloquear tu dinero."),
        Triple("Legítimo", LegalEmerald, "Confirmación oficial de cita en sucursal bancaria para firma de contrato de crédito personal. No se solicita ningún pago ni depósito previo.")
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Web Module Header + 4 One-Click Test Cases
        item {
            WebModuleHeader(
                eyebrow = "Ciberseguridad Cívica • Análisis Heurístico Digital",
                title = "Laboratorio Heurístico de Mensajes & Evidencias",
                description = "Inspecciona chats de WhatsApp, enlaces sospechosos y cuentas CLABE receptoras con evaluación heurística de riesgo 100% offline.",
                icon = Icons.Rounded.Memory,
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
                            quickExamples.forEach { (label, accent, text) ->
                                Surface(
                                    color = accent.copy(alpha = 0.12f),
                                    contentColor = accent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            inputMode = 0
                                            onRunAnalysis(text)
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }

        // 4 Heuristic KPI Cards
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WebKpiCard("Motor IA", "Offline", "EscudoBot v3 Local", InfoIndigo, Icons.Rounded.Psychology, Modifier.weight(1f))
                WebKpiCard("Cruce Bases", "409+399", "SIPRES & Radar", LegalGold, Icons.Rounded.Shield, Modifier.weight(1f))
            }
        }

        // Mode Tabs: Mensaje de Texto | Enlace URL | Cuenta CLABE (ABM)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Triple(0, "Mensaje de Texto", Icons.AutoMirrored.Rounded.Message),
                    Triple(1, "Enlace URL", Icons.Rounded.Link),
                    Triple(2, "Cuenta CLABE", Icons.Rounded.AccountBalance)
                ).forEach { (idx, label, icon) ->
                    val active = inputMode == idx
                    Surface(
                        color = if (active) SlateInk else MaterialTheme.colorScheme.surface,
                        contentColor = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) LegalGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { inputMode = idx }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (inputMode == 2) {
            item {
                val decoded = remember(clabeField) { AbmClabeDecoder.decode(clabeField) }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Decodificador Heurístico Banxico / ABM", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = clabeField,
                            onValueChange = { clabeField = it.filter { ch -> ch.isDigit() || ch == ' ' }.take(22) },
                            label = { Text("Pega la CLABE de 18 dígitos") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        decoded?.let { res ->
                            val accent = if (res.isFintechOrAggregator || !res.isChecksumValid) AlertCrimson else LegalEmerald
                            Surface(
                                color = accent.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("ABM ${res.bankCode} • ${res.bankName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                                    Text(res.warning ?: "Dígito verificador válido. Confirma que la razón social del beneficiario coincida con SIPRES.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    label = {
                        Text(
                            if (inputMode == 1) "Pega el enlace sospechoso (ej. https://bbva-bloqueo-mx.xyz/token)"
                            else "Pega el mensaje de WhatsApp, SMS o describe qué ocurrió"
                        )
                    },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("forense_input")
                )
            }

            item {
                Button(
                    onClick = { onRunAnalysis(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("forense_analyze_btn")
                ) {
                    Icon(Icons.Rounded.Psychology, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ejecutar Auditoría Heurística")
                }
            }
        }

        // Auto-detect embedded 18-digit CLABE inside text input
        embeddedClabe?.let { clabe ->
            item {
                Surface(
                    color = SkyAccent.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SkyAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CLABE DETECTADA EN EL MENSAJE • ABM ${clabe.bankCode}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SkyAccent)
                        Text(clabe.bankName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        clabe.warning?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = AlertCrimson) }
                    }
                }
            }
        }

        result?.let { res ->
            item {
                val sevColor = when (res.severity) {
                    "critica" -> AlertCrimson
                    "alta" -> LegalGold
                    else -> InfoIndigo
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, sevColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill("SEVERIDAD ${res.severity.uppercase()}", sevColor.copy(alpha = 0.14f), sevColor)
                            StatusPill(res.recommendedProcedure.shortTitle, LegalGold.copy(alpha = 0.14f), LegalGold)
                        }
                        Text(res.title, style = MaterialTheme.typography.titleLarge)
                        Text(res.summary, style = MaterialTheme.typography.bodyMedium)

                        res.detectedSipres?.let { ent ->
                            StatusPill("SIPRES detectada: ${ent.displayName} (#${ent.f})", LegalEmerald.copy(alpha = 0.14f), LegalEmerald)
                        }
                        res.detectedLoanApp?.let { app ->
                            StatusPill("App en Radar: ${app.app} (${app.reportes} reportes)", AlertCrimson.copy(alpha = 0.14f), AlertCrimson)
                        }

                        Text("Fundamento: ${res.legalBasis}", style = MaterialTheme.typography.bodySmall, color = LegalGold)
                        Text("Pasos inmediatos:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        res.actionSteps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val txt = "Evaluación Heurística (Escudo Financiero Pro): ${res.title} [${res.severity.uppercase()}] • Vía recomendada: ${res.recommendedProcedure.shortTitle} • ${res.summary}"
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Evaluación Heurística", txt))
                                    onShowToast("Evaluación heurística copiada al portapapeles.")
                                },
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copiar", maxLines = 1)
                            }
                            Button(
                                onClick = { onApplyToComplaint(res) },
                                colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                                modifier = Modifier.weight(1.3f).testTag("forense_apply_complaint_btn")
                            ) {
                                Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Iniciar Queja", maxLines = 1)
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
private fun VaultTab(
    items: List<VaultMetadata>,
    onUnlock: (String, String, () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onRequestPanicWipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    var unlockTarget by remember { mutableStateOf<VaultMetadata?>(null) }
    val formatter = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Bóveda Local Cifrada (AES-256-GCM)",
                subtitle = "PBKDF2-SHA256 (120k iteraciones) • Auto-expiración a 7 días",
                icon = Icons.Rounded.Lock
            )
        }

        if (items.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = LegalGold, modifier = Modifier.size(34.dp))
                        Text("Sin expedientes guardados", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Desde Crear Reclamación toca 'Cifrar' para resguardar un borrador con PIN local.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Expira: ${formatter.format(Instant.ofEpochMilli(item.expiresAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { unlockTarget = item }) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Descifrar expediente", tint = LegalGold)
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar expediente", tint = AlertCrimson)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onRequestPanicWipe,
                colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().testTag("vault_panic_wipe_btn")
            ) {
                Text("Borrado Total de Emergencia (Bóveda + PDFs)")
            }
        }
    }

    unlockTarget?.let { target ->
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { unlockTarget = null },
            title = { Text("Descifrar: ${target.label}") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("PIN o frase secreta") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUnlock(target.id, pin) { unlockTarget = null }
                }) { Text("Descifrar") }
            },
            dismissButton = {
                TextButton(onClick = { unlockTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SipresPickerDialog(
    entities: List<SipresEntity>,
    onDismiss: () -> Unit,
    onSelect: (SipresEntity) -> Unit
) {
    var q by remember { mutableStateOf("") }
    val filtered = remember(q, entities) {
        val norm = EscudoRepository.normalizeText(q)
        entities.filter {
            it.activa && (norm.isEmpty() ||
                EscudoRepository.normalizeText(it.displayName).contains(norm) ||
                it.f.contains(norm))
        }.take(25)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seleccionar Entidad SIPRES") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EscudoSearchField(
                    query = q,
                    onQueryChange = { q = it },
                    placeholder = "Filtrar banco o SOFIPO...",
                    testTag = "picker_sipres_search"
                )
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(filtered, key = { "${it.f}_${it.s}" }) { entity ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(entity) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(entity.displayName, style = MaterialTheme.typography.titleSmall)
                            Text("Folio #${entity.f} • ${entity.t}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun SaveVaultDialog(
    defaultLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var label by remember { mutableStateOf(defaultLabel) }
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cifrar en Bóveda Local") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nombre del expediente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("PIN o frase (mín. 4 caracteres)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(label, pin) }, enabled = pin.length >= 4) { Text("Guardar Cifrado") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun sharePdfFile(context: Context, pdf: GeneratedPdfInfo) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, pdf.uri)
        putExtra(Intent.EXTRA_SUBJECT, pdf.fileName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.cd_share_pdf)))
}

private fun openPdfFile(context: Context, pdf: GeneratedPdfInfo) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(pdf.uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { sharePdfFile(context, pdf) }
}
