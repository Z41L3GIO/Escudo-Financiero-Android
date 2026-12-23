package com.example.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ComplaintDraft
import com.example.data.model.LegalProcedureType
import com.example.data.model.SipresEntity
import com.example.data.model.VaultMetadata
import com.example.data.repository.EscudoRepository
import com.example.domain.CurpValidationResult
import com.example.domain.ForenseAnalysisResult
import com.example.domain.GeneratedPdfInfo
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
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
    modifier: Modifier = Modifier
) {
    val tabTitles = listOf("Escrito PDF", "EscudoBot", "Bóveda (${vaultItems.size})")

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
                        modifier = Modifier.testTag("escritos_subtab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            when (subTab) {
                0 -> ComplaintGeneratorTab(
                    draft = draft,
                    curpResult = curpResult,
                    sipresAll = sipresAll,
                    generatedPdf = generatedPdf,
                    isGeneratingPdf = isGeneratingPdf,
                    onUpdateDraft = onUpdateDraft,
                    onGeneratePdf = onGeneratePdf,
                    onSaveToVault = onSaveToVault,
                    modifier = Modifier.weight(1f)
                )
                1 -> ForenseCopilotTab(
                    input = forenseInput,
                    result = forenseResult,
                    onInputChange = onForenseInputChange,
                    onRunAnalysis = onRunForense,
                    onApplyToComplaint = onApplyForense,
                    modifier = Modifier.weight(1f)
                )
                else -> VaultTab(
                    items = vaultItems,
                    onUnlock = onLoadFromVault,
                    onDelete = onDeleteVaultItem,
                    onRequestPanicWipe = onRequestPanicWipe,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ComplaintGeneratorTab(
    draft: ComplaintDraft,
    curpResult: CurpValidationResult,
    sipresAll: List<SipresEntity>,
    generatedPdf: GeneratedPdfInfo?,
    isGeneratingPdf: Boolean,
    onUpdateDraft: ((ComplaintDraft) -> ComplaintDraft) -> Unit,
    onGeneratePdf: () -> Unit,
    onSaveToVault: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showEntityPicker by remember { mutableStateOf(false) }
    var showSaveVaultDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Generador de Escritos Legales PDF",
                subtitle = "6 plantillas mexicanas + validador CURP RENAPO (6 capas)",
                icon = Icons.Rounded.Description
            )
        }

        // 6 Procedure Cards
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LegalProcedureType.entries) { proc ->
                    val active = draft.procedureId == proc.id
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) LegalGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .width(196.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onUpdateDraft { it.copy(procedureId = proc.id) } }
                            .testTag("proc_card_${proc.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                text = proc.badge,
                                containerColor = if (active) LegalGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (active) Color(0xFFFDE68A) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(proc.shortTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = proc.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Promoter Data + Live CURP RENAPO Validator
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
                    Text("1. Datos del Promovente", style = MaterialTheme.typography.titleMedium)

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
                            Text(
                                text = curpResult.error ?: "CURP inválida",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlertCrimson
                            )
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
                }
            }
        }

        // Entity & Facts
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("2. Entidad y Hechos", style = MaterialTheme.typography.titleMedium)
                        TextButton(
                            onClick = { showEntityPicker = true },
                            modifier = Modifier.testTag("complaint_pick_sipres_btn")
                        ) {
                            Icon(Icons.Rounded.AccountBalance, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Elegir SIPRES")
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
                }
            }
        }

        // Actions: Generate PDF & Save Encrypted
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGeneratePdf,
                    enabled = !isGeneratingPdf,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("generate_pdf_btn")
                ) {
                    if (isGeneratingPdf) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Generar PDF")
                }
                OutlinedButton(
                    onClick = { showSaveVaultDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_vault_btn")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cifrar")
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
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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

        item { Spacer(Modifier.height(12.dp)) }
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
}

@Composable
private fun ForenseCopilotTab(
    input: String,
    result: ForenseAnalysisResult?,
    onInputChange: (String) -> Unit,
    onRunAnalysis: (String?) -> Unit,
    onApplyToComplaint: (ForenseAnalysisResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickSamples = listOf(
        "App montadeudas" to "Descargué Mexicash y me están amenazando con escribir a mis contactos si no pago el doble en 7 días.",
        "SPEI no autorizado" to "Me llamaron supuestos ejecutivos de BBVA y realizaron una transferencia SPEI de $18,500 que no autoricé.",
        "Falso préstamo" to "Me aprobaron un préstamo sin buró pero me piden depositar $2,200 de anticipo por fianza antes de liberar el dinero.",
        "Cargo tarjeta" to "Tengo dos cargos no reconocidos en mi tarjeta Banamex por $4,800 que nunca compré."
    )

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "EscudoBot Forense (100% Offline)",
                subtitle = "Diagnóstico determinista de incidentes y mensajes sospechosos",
                icon = Icons.Rounded.Psychology
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickSamples) { (chipLabel, sampleText) ->
                    SuggestionChip(
                        onClick = { onRunAnalysis(sampleText) },
                        label = { Text(chipLabel) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text("Describe qué ocurrió o pega el SMS/WhatsApp recibido") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("forense_input")
            )
        }

        item {
            Button(
                onClick = { onRunAnalysis(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("forense_analyze_btn")
            ) {
                Icon(Icons.Rounded.Psychology, null)
                Spacer(Modifier.width(8.dp))
                Text("Analizar Incidente (Local)")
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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

                        Text("Pasos inmediatos:", style = MaterialTheme.typography.titleSmall)
                        res.actionSteps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = { onApplyToComplaint(res) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forense_apply_complaint_btn")
                        ) {
                            Icon(Icons.Rounded.Description, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Prellenar Escrito PDF (${res.recommendedProcedure.shortTitle})")
                        }
                    }
                }
            }
        }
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
                            text = "Desde la pestaña Escrito PDF toca 'Cifrar' para resguardar un borrador con PIN local.",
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
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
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
            TextButton(
                onClick = { onConfirm(label, pin) },
                enabled = pin.length >= 4
            ) { Text("Guardar Cifrado") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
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
