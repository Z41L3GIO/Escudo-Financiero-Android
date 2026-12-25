package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.FraudCatalogData
import com.example.domain.AndroidOcrQrScanner
import com.example.domain.EmlAuditSummary
import com.example.domain.EscudoHeuristicsEngine
import com.example.domain.ForenseAnalysisResult
import com.example.domain.HeuristicAnalysisResult
import com.example.domain.HeuristicOptions
import com.example.domain.ImageEvidenceMeta
import com.example.domain.QrAuditResult
import com.example.ui.components.AbmClabeDecoder
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.StatusPill
import com.example.ui.components.WebKpiCard
import com.example.ui.components.WebModuleHeader
import com.example.ui.components.WebMonoBadge
import com.example.ui.components.formatNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateInk
import java.io.File
import java.util.Locale

@Composable
fun ForenseLabScreen(
    fraudCatalog: FraudCatalogData?,
    activeTab: Int,
    input: String,
    urlInput: String,
    emlInput: String,
    ocrText: String,
    imageMeta: ImageEvidenceMeta?,
    isScanningMedia: Boolean,
    scanStatusLabel: String?,
    shareOriginBanner: String?,
    result: ForenseAnalysisResult?,
    onTabChange: (Int) -> Unit,
    onInputChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onEmlChange: (String) -> Unit,
    onOcrTextChange: (String) -> Unit,
    onDismissShareBanner: () -> Unit,
    onRunAnalysis: (String?) -> Unit,
    onRunUrlAnalysis: (String?) -> Unit,
    onRunEmlAnalysis: (String?) -> Unit,
    onLoadSamplePhishingEml: () -> Unit,
    onLoadSampleLegitEml: () -> Unit,
    onAnalyzeImageUri: (Uri, File?) -> Unit,
    onReanalyzeOcrText: () -> Unit,
    onAnalyzeEmlUri: (Uri) -> Unit,
    onApplyToComplaint: (ForenseAnalysisResult) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var clabeField by remember { mutableStateOf("") }
    var showCatalogModal by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onAnalyzeImageUri(uri, null)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val file = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            onAnalyzeImageUri(uri, file)
        } else {
            runCatching { file?.delete() }
        }
    }

    val emlPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAnalyzeEmlUri(uri)
    }

    val embeddedClabe = remember(input) {
        Regex("\\b\\d{18}\\b").find(input)?.value?.let { AbmClabeDecoder.decode(it) }
    }

    val quickExamples = remember {
        listOf(
            Triple("Falso Banco", AlertCrimson, "Me llamaron supuestos ejecutivos de BBVA área de fraudes y me pidieron depositar $2,200 de fianza a la CLABE 646180110400000018 para liberar un crédito preaprobado."),
            Triple("Montadeudas", LegalGold, "Descargué la app Mexicash y me están amenazando con escribir a mis contactos de WhatsApp si no pago el doble en 7 días."),
            Triple("La Patrona", AlertCrimson, "Soy la señora tu patrona, tuve una emergencia legal, busca el sobre amarillo en la recámara principal con el dinero y alhajas y deposita 15000 en OXXO, no le avises al señor."),
            Triple("Fotomulta", InfoIndigo, "Multa por cámara: su vehículo sobrepasó el límite de velocidad. Realice el trámite correspondiente aquí: ink.mx/multa-9281"),
            Triple("Cripto USDT", AlertCrimson, "Necesito dinero hoy: invierte en nuestro grupo VIP de Telegram con rendimientos garantizados enviando USDT a TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t."),
            Triple("Legítimo", LegalEmerald, "BBVA Informa: Se realizó una compra por $450.00 MXN en Tienda Soriana con tu tarjeta terminación 1234. Si reconoces esta operación no necesitas hacer nada.")
        )
    }

    val totalMsgs = fraudCatalog?.stats?.totalMessages ?: 3132
    val totalCats = fraudCatalog?.stats?.categoriesCount ?: 24
    val totalArchs = fraudCatalog?.archetypes?.size ?: 144

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial header + 1-tap examples + Catalog button
        item {
            WebModuleHeader(
                eyebrow = "Ciberseguridad Cívica • Motor Híbrido v3.5.0 Offline",
                title = "Laboratorio Heurístico Multimodal & Evidencias",
                description = "Analiza SMS, WhatsApp, capturas (OCR ML Kit), códigos QR/CoDi, enlaces URL, correos .eml y CLABEs 100% en tu teléfono sin acceso a internet.",
                icon = Icons.Rounded.Memory,
                trailingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                onTabChange(0)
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

                        OutlinedButton(
                            onClick = { showCatalogModal = true },
                            enabled = fraudCatalog != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forense_open_catalog_btn")
                        ) {
                            Icon(Icons.Rounded.LibraryBooks, null, tint = LegalGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Explorar Catálogo MX ($totalCats tipologías • $totalArchs arquetipos)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = LegalGold
                            )
                        }
                    }
                }
            )
        }

        // Share Sheet origin banner
        if (!shareOriginBanner.isNullOrBlank()) {
            item {
                Surface(
                    color = InfoIndigo.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, InfoIndigo.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = InfoIndigo, modifier = Modifier.size(18.dp))
                        Text(
                            text = shareOriginBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissShareBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Cerrar aviso", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 3 compact KPI cards
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WebKpiCard("Motor", "v3.5", "Híbrido Offline", InfoIndigo, Icons.Rounded.Psychology, Modifier.weight(1f))
                WebKpiCard("Catálogo", formatNumber(totalMsgs), "$totalCats tipologías", LegalGold, Icons.Rounded.LibraryBooks, Modifier.weight(1f))
                WebKpiCard("Bases", "409+399", "SIPRES & Radar", LegalEmerald, Icons.Rounded.Shield, Modifier.weight(1f))
            }
        }

        // 5-Tab Multimodal Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(0, "Mensaje", Icons.AutoMirrored.Rounded.Message),
                    Triple(1, "OCR / QR", Icons.Rounded.QrCodeScanner),
                    Triple(2, "Enlace URL", Icons.Rounded.Link),
                    Triple(3, "Correo .eml", Icons.Rounded.Email),
                    Triple(4, "CLABE ABM", Icons.Rounded.AccountBalance)
                ).forEach { (idx, label, icon) ->
                    val active = activeTab == idx
                    Surface(
                        color = if (active) SlateInk else MaterialTheme.colorScheme.surface,
                        contentColor = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) LegalGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onTabChange(idx) }
                            .testTag("forense_tab_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(icon, null, modifier = Modifier.size(15.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Tab Content
        when (activeTab) {
            1 -> {
                // OCR / QR (ML Kit On-Device)
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, InfoIndigo.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, null, tint = InfoIndigo, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("OCR Español + Escáner QRishing (ML Kit)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Sin permiso de cámara permanente ni red. Los metadatos EXIF/GPS se depuran en RAM.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    enabled = !isScanningMedia,
                                    colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                                    modifier = Modifier.weight(1f).testTag("forense_pick_image_btn")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Elegir captura / QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val file = AndroidOcrQrScanner.createTempCaptureFile(context)
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                            pendingCameraFile = file
                                            pendingCameraUri = uri
                                            cameraLauncher.launch(uri)
                                        }.onFailure { err ->
                                            onShowToast("No se pudo abrir la cámara del sistema: ${err.message}")
                                        }
                                    },
                                    enabled = !isScanningMedia,
                                    modifier = Modifier.weight(1f).testTag("forense_take_photo_btn")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Tomar foto", maxLines = 1)
                                }
                            }

                            if (isScanningMedia) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = LegalGold)
                                    Text(scanStatusLabel ?: "Escaneando localmente...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else if (!scanStatusLabel.isNullOrBlank()) {
                                WebMonoBadge(scanStatusLabel, LegalEmerald.copy(alpha = 0.14f), LegalEmerald)
                            }

                            imageMeta?.let { meta ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(meta.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${meta.width}×${meta.height} px • ${String.format(Locale.US, "%.1f KB", meta.size / 1024.0)} • EXIF/GPS depurado",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = ocrText,
                                onValueChange = onOcrTextChange,
                                label = { Text("Texto extraído por OCR (editable antes de re-analizar)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("forense_ocr_text_input")
                            )
                            OutlinedButton(
                                onClick = onReanalyzeOcrText,
                                enabled = !isScanningMedia,
                                modifier = Modifier.fillMaxWidth().testTag("forense_reanalyze_ocr_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Re-analizar texto OCR")
                            }
                        }
                    }
                }
            }

            2 -> {
                // Enlace URL
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = onUrlChange,
                            label = { Text("Pega el enlace sospechoso (ej. https://bbva-alerta-mx.top/login)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("forense_url_input")
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "bbva.mx" to "https://www.bbva.mx",
                                "Clon BBVA" to "https://bbva-alerta-mx.top/login",
                                "Fotomulta" to "https://ink.mx/multa-9281",
                                "Punycode" to "https://xn--bbv-8na.xyz/verify"
                            ).forEach { (label, sample) ->
                                FilterChip(
                                    selected = urlInput == sample,
                                    onClick = { onRunUrlAnalysis(sample) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Button(
                            onClick = { onRunUrlAnalysis(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("forense_url_analyze_btn")
                        ) {
                            Icon(Icons.Rounded.Link, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Auditar Enlace URL")
                        }
                    }
                }
            }

            3 -> {
                // Correo .eml RFC 2822 / MIME
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Auditor Forense de Correos .eml (RFC 2822 / MIME)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Verifica SPF, DKIM, DMARC, spoofing From/Reply-To/Return-Path, enlaces HTML disfrazados y adjuntos peligrosos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { emlPickerLauncher.launch(arrayOf("message/rfc822", "text/plain", "application/octet-stream")) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = PureWhite),
                                    modifier = Modifier.weight(1.2f).testTag("forense_import_eml_btn")
                                ) {
                                    Icon(Icons.Rounded.AttachFile, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Importar .eml", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onLoadSamplePhishingEml,
                                    modifier = Modifier.weight(1f).testTag("forense_demo_phishing_eml_btn")
                                ) {
                                    Text("Demo SAT", maxLines = 1, color = AlertCrimson)
                                }
                                OutlinedButton(
                                    onClick = onLoadSampleLegitEml,
                                    modifier = Modifier.weight(1f).testTag("forense_demo_legit_eml_btn")
                                ) {
                                    Text("Legítimo", maxLines = 1, color = LegalEmerald)
                                }
                            }

                            OutlinedTextField(
                                value = emlInput,
                                onValueChange = onEmlChange,
                                label = { Text("Código fuente .eml (encabezados y cuerpo MIME)") },
                                minLines = 5,
                                maxLines = 10,
                                modifier = Modifier.fillMaxWidth().testTag("forense_eml_input")
                            )
                            Button(
                                onClick = { onRunEmlAnalysis(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = LegalGold, contentColor = PureWhite),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("forense_eml_analyze_btn")
                            ) {
                                Icon(Icons.Rounded.Email, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Auditar Correo .eml")
                            }
                        }
                    }
                }
            }

            4 -> {
                // CLABE ABM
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
                                modifier = Modifier.fillMaxWidth().testTag("forense_clabe_input")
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
            }

            else -> {
                // Mensaje de Texto (default)
                item {
                    OutlinedTextField(
                        value = input,
                        onValueChange = onInputChange,
                        label = { Text("Pega el mensaje de WhatsApp, SMS o describe qué ocurrió") },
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
                        Text("Ejecutar Auditoría Híbrida v3.5")
                    }
                }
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
            }
        }

        // Rich Hybrid v3.5 Verdict Panel
        result?.let { res ->
            item {
                ForenseResultPanel(
                    res = res,
                    onCopy = {
                        val hScore = res.heuristicResult?.score
                        val txt = buildString {
                            append("Evaluación Heurística (Escudo Financiero Pro v3.5): ${res.title}")
                            if (hScore != null) append(" [$hScore/100]")
                            append(" [${res.severity.uppercase(Locale.ROOT)}] • Vía: ${res.recommendedProcedure.shortTitle} • ${res.summary}")
                        }
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Evaluación Heurística", txt))
                        onShowToast("Dictamen heurístico copiado al portapapeles.")
                    },
                    onApplyToComplaint = { onApplyToComplaint(res) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCatalogModal && fraudCatalog != null) {
        CatalogExplorerDialog(
            catalog = fraudCatalog,
            onDismiss = { showCatalogModal = false },
            onTryExample = { example ->
                showCatalogModal = false
                onTabChange(0)
                onRunAnalysis(example)
            }
        )
    }
}

@Composable
private fun ForenseResultPanel(
    res: ForenseAnalysisResult,
    onCopy: () -> Unit,
    onApplyToComplaint: () -> Unit
) {
    val h = res.heuristicResult
    val sevColor = when (res.severity) {
        "critica" -> AlertCrimson
        "alta" -> LegalGold
        "baja" -> LegalEmerald
        else -> InfoIndigo
    }
    val scoreVal = h?.score

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, sevColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("forense_result_panel")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("SEVERIDAD ${res.severity.uppercase(Locale.ROOT)}", sevColor.copy(alpha = 0.14f), sevColor)
                    StatusPill(res.recommendedProcedure.shortTitle, LegalGold.copy(alpha = 0.14f), LegalGold)
                }
                if (scoreVal != null) {
                    Text(
                        text = "$scoreVal/100",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = sevColor
                    )
                }
            }

            if (scoreVal != null) {
                LinearProgressIndicator(
                    progress = { scoreVal / 100f },
                    color = sevColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                )
            }

            Text(res.title, style = MaterialTheme.typography.titleLarge)
            Text(res.summary, style = MaterialTheme.typography.bodyMedium)

            // Dual Engine Breakdown (Rules vs ML MX)
            if (h != null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebMonoBadge("Reglas: ${h.ruleScore}/100", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    h.mlScore?.let { ml ->
                        val mlColor = if (ml >= 65) AlertCrimson else if (ml >= 30) LegalGold else LegalEmerald
                        WebMonoBadge("ML MX: $ml% (${h.mlConfidence ?: "media"})", mlColor.copy(alpha = 0.14f), mlColor)
                    }
                    h.ocrMeta?.let { om ->
                        if (om.autoExtracted) {
                            WebMonoBadge("OCR: ${om.confidence}% • ${om.elapsedMs}ms", InfoIndigo.copy(alpha = 0.14f), InfoIndigo)
                        }
                    }
                }
            }

            res.detectedSipres?.let { ent ->
                StatusPill("SIPRES: ${ent.displayName} (#${ent.f})", LegalEmerald.copy(alpha = 0.14f), LegalEmerald)
            }
            res.detectedLoanApp?.let { app ->
                StatusPill("Radar: ${app.app} (${app.reportes} reportes)", AlertCrimson.copy(alpha = 0.14f), AlertCrimson)
            }

            // QRishing / CoDi / Crypto Card
            h?.qrAudit?.let { qr -> QrAuditBox(qr) }

            // .eml Technical Audit Card
            h?.emlAudit?.let { eml -> EmlAuditBox(eml) }

            // Red Flags List
            if (h != null && h.redFlags.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("Señales detectadas (${h.redFlags.size}):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                h.redFlags.take(8).forEach { rf ->
                    val fc = when (rf.severity) {
                        "critica" -> AlertCrimson
                        "alta" -> LegalGold
                        else -> InfoIndigo
                    }
                    Surface(
                        color = fc.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, fc.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, null, tint = fc, modifier = Modifier.size(14.dp))
                                Text(rf.badge, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = fc, modifier = Modifier.weight(1f))
                            }
                            Text(rf.desc, style = MaterialTheme.typography.bodySmall)
                            if (rf.evidence.isNotBlank()) {
                                Text("Evidencia: ${rf.evidence.take(110)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // IOCs Summary Card
            if (h != null && hasAnyIocs(h)) {
                IocsSummaryBox(h)
            }

            // Top 3 Catalog MX Matches
            if (h != null && h.catalogMatches.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("Coincidencias en Catálogo MX (Top ${h.catalogMatches.size}):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                h.catalogMatches.forEach { m ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(m.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                WebMonoBadge("${m.similarity}%", LegalGold.copy(alpha = 0.16f), LegalGold)
                            }
                            Text("${m.channel} • ${m.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(m.explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Text("Fundamento: ${res.legalBasis}", style = MaterialTheme.typography.bodySmall, color = LegalGold)
            Text("Pasos inmediatos:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            res.actionSteps.forEachIndexed { idx, step ->
                Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copiar", maxLines = 1)
                }
                Button(
                    onClick = onApplyToComplaint,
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

@Composable
private fun QrAuditBox(qr: QrAuditResult) {
    val accent = when {
        qr.riskScore >= 65 -> AlertCrimson
        qr.riskScore >= 30 -> LegalGold
        else -> LegalEmerald
    }
    Surface(
        color = accent.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.QrCodeScanner, null, tint = accent, modifier = Modifier.size(16.dp))
                Text(qr.payloadLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
            }
            Text(qr.summary, style = MaterialTheme.typography.bodySmall)
            Text("Payload: ${qr.rawPayload.take(160)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (qr.parsedMeta.isNotEmpty()) {
                qr.parsedMeta.entries.take(4).forEach { (k, v) ->
                    Text("$k: $v", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun EmlAuditBox(eml: EmlAuditSummary) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Auditoría Técnica de Encabezados .eml", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AuthBadge("SPF", eml.auth.spf)
                AuthBadge("DKIM", eml.auth.dkim)
                AuthBadge("DMARC", eml.auth.dmarc)
            }
            if (eml.headers.from.isNotBlank()) Text("De: ${eml.headers.from}", style = MaterialTheme.typography.labelSmall)
            if (eml.headers.replyTo.isNotBlank()) Text("Reply-To: ${eml.headers.replyTo}", style = MaterialTheme.typography.labelSmall)
            if (eml.headers.returnPath.isNotBlank()) Text("Return-Path: ${eml.headers.returnPath}", style = MaterialTheme.typography.labelSmall)
            if (eml.spoofing.displayNameSpoofing) {
                Text("Alerta: Display-Name spoofing (${eml.spoofing.spoofedBrand})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AlertCrimson)
            }
            if (eml.disguisedLinks.isNotEmpty()) {
                Text("Enlaces HTML disfrazados: ${eml.disguisedLinks.size}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AlertCrimson)
                eml.disguisedLinks.take(3).forEach { dl ->
                    Text("• Dice ${dl.claimedDomain} → abre ${dl.actualDomain}", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (eml.dangerousAttachments.isNotEmpty()) {
                Text("Adjuntos peligrosos: ${eml.dangerousAttachments.size}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AlertCrimson)
                eml.dangerousAttachments.take(3).forEach { att ->
                    Text("• ${att.filename}: ${att.reason}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AuthBadge(label: String, status: String) {
    val color = when (status.lowercase(Locale.ROOT)) {
        "pass" -> LegalEmerald
        "fail" -> AlertCrimson
        "softfail" -> LegalGold
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    WebMonoBadge("$label: ${status.uppercase(Locale.ROOT)}", color.copy(alpha = 0.14f), color)
}

private fun hasAnyIocs(h: HeuristicAnalysisResult): Boolean {
    val i = h.iocs
    return i.urls.isNotEmpty() || i.clabes.isNotEmpty() || i.cryptoWallets.isNotEmpty() ||
        i.phones.isNotEmpty() || i.emails.isNotEmpty() || i.amounts.isNotEmpty() || i.apps.isNotEmpty()
}

@Composable
private fun IocsSummaryBox(h: HeuristicAnalysisResult) {
    val i = h.iocs
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Indicadores Técnicos (IOCs)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            i.urls.take(4).forEach { u ->
                val tag = if (u.isOfficial) "OFICIAL" else if (u.isSuspicious) "RIESGO" else "EXTERNA"
                val col = if (u.isOfficial) LegalEmerald else if (u.isSuspicious) AlertCrimson else LegalGold
                Text("URL [$tag]: ${u.regDomain.ifBlank { u.value }}", style = MaterialTheme.typography.labelSmall, color = col)
            }
            i.clabes.take(3).forEach { c ->
                Text("CLABE ${c.value} (${c.bankName}, check=${if (c.isValidCheckDigit) "OK" else "INV"})", style = MaterialTheme.typography.labelSmall)
            }
            i.cryptoWallets.take(3).forEach { w ->
                Text("Wallet [${w.network}]: ${w.value.take(28)}…", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
            }
            i.phones.take(3).forEach { p ->
                val note = if (p.isForeignHighRisk) " • ${p.country}" else ""
                Text("Tel: ${p.raw}$note", style = MaterialTheme.typography.labelSmall)
            }
            i.emails.take(3).forEach { e ->
                Text("Correo: ${e.value}${if (e.isFreeWebmail) " (gratuito)" else ""}", style = MaterialTheme.typography.labelSmall)
            }
            if (i.amounts.isNotEmpty()) {
                Text("Montos: ${i.amounts.joinToString(", ") { "$$it" }}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun CatalogExplorerDialog(
    catalog: FraudCatalogData,
    onDismiss: () -> Unit,
    onTryExample: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("todas") }
    var selectedChannel by remember { mutableStateOf("todos") }

    val channels = remember { listOf("todos" to "Todos", "whatsapp" to "WhatsApp", "sms" to "SMS", "correo" to "Correo", "llamada" to "Llamada", "redes" to "Redes", "marketplace" to "Marketplace") }
    val searchResult = remember(query, selectedCategory, selectedChannel, catalog) {
        EscudoHeuristicsEngine.searchCatalog(
            query = query,
            category = selectedCategory,
            channel = selectedChannel,
            options = HeuristicOptions(fraudCatalog = catalog)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LibraryBooks, null, tint = LegalGold)
                Column {
                    Text("Catálogo MX de Fraudes", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${formatNumber(catalog.stats.totalMessages)} mensajes • ${searchResult.items.size} arquetipos filtrados",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EscudoSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Buscar sobre amarillo, SAT, USDT, fotomulta...",
                    testTag = "catalog_search_input"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(channels) { (key, label) ->
                        FilterChip(
                            selected = selectedChannel == key,
                            onClick = { selectedChannel = key },
                            label = { Text(label) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "todas",
                            onClick = { selectedCategory = "todas" },
                            label = { Text("Todas (24)") }
                        )
                    }
                    items(catalog.categories.values.toList(), key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.id,
                            onClick = { selectedCategory = cat.id },
                            label = { Text(cat.shortLabel.ifBlank { cat.label }, maxLines = 1) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchResult.items, key = { it.id }) { arch ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(arch.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    WebMonoBadge(arch.channel, LegalGold.copy(alpha = 0.14f), LegalGold)
                                }
                                Text(arch.explanation, style = MaterialTheme.typography.bodySmall)
                                Text("\"${arch.example}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(arch.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TextButton(onClick = { onTryExample(arch.example) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                        Text("Probar en Lab", color = LegalGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}
