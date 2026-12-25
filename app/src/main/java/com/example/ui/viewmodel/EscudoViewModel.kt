package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ComplaintDraft
import com.example.data.model.FraudCatalogData
import com.example.data.model.LegalProcedureType
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import com.example.data.model.VaultMetadata
import com.example.data.repository.EscudoRepository
import com.example.data.vault.EncryptedLocalVault
import com.example.domain.AndroidOcrQrScanner
import com.example.domain.CalendarioCnbvEngine
import com.example.domain.CreditAuditResult
import com.example.domain.CreditProductType
import com.example.domain.CreditoAuditEngine
import com.example.domain.CurpValidationResult
import com.example.domain.CurpValidator
import com.example.domain.DeadlinePreset
import com.example.domain.EscudoBotEngine
import com.example.domain.EscudoEmlParser
import com.example.domain.EscudoHeuristicsEngine
import com.example.domain.ForenseAnalysisResult
import com.example.domain.GeneratedPdfInfo
import com.example.domain.HeuristicOptions
import com.example.domain.ImageEvidenceMeta
import com.example.domain.IvaRegimen
import com.example.domain.LegalPdfGenerator
import com.example.domain.LenderVerificationStatus
import com.example.domain.MoratoriosResult
import com.example.domain.OcrMeta
import com.example.domain.PaymentFrequency
import com.example.domain.QrAuditResult
import com.example.domain.QrPayloadAuditor
import com.example.domain.RoadmapResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate

enum class AppDestination(val label: String) {
    HOME("Inicio"),
    SIPRES("SIPRES"),
    RADAR("Radar"),
    AUDITOR("Auditor"),
    ESCRITOS("Escritos")
}

enum class RadarFilter(val label: String) {
    ALL("Todas"),
    UNREGULATED("Sin CONDUSEF"),
    ACTIVE_PLAY("Activa Play"),
    CRITICAL("100+ Reportes")
}

data class CreditCalculatorUiState(
    val monto: String = "15000",
    val frecuencia: PaymentFrequency = PaymentFrequency.MENSUAL,
    val plazo: String = "12",
    val pago: String = "1950",
    val comision: String = "0",
    val catPrometido: String = "45",
    val exigeAnticipo: Boolean = false,
    val anticipoMonto: String = "0",
    val verificationStatus: LenderVerificationStatus = LenderVerificationStatus.REGULADA_SIPRES,
    val productType: CreditProductType = CreditProductType.CREDITO_PERSONAL,
    val ivaRegimen: IvaRegimen = IvaRegimen.GRAVADO_16,
    // Moratorios & Anatocismo
    val capitalVencido: String = "10000",
    val tasaOrdinaria: String = "42",
    val tasaMoratoria: String = "110",
    val diasMora: String = "60",
    val capitalizaIntereses: Boolean = false,
    val frecuenciaCapitalizacion: String = "mensual"
)

data class CalendarUiState(
    val startDate: LocalDate = LocalDate.now(),
    val preset: DeadlinePreset = DeadlinePreset.CONDUSEF_20D,
    val entityName: String = ""
)

class EscudoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EscudoRepository(application)
    private val vault = EncryptedLocalVault(application)
    private val databasesReady = CompletableDeferred<Unit>()

    val darkThemePreference: StateFlow<Boolean?> = repository.darkThemePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _currentTab = MutableStateFlow(AppDestination.HOME)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    private val _auditorSubTab = MutableStateFlow(0) // 0=CAT, 1=Moratorios, 2=Calendario CNBV
    val auditorSubTab: StateFlow<Int> = _auditorSubTab.asStateFlow()

    private val _escritosSubTab = MutableStateFlow(0) // 0=Generador PDF, 1=Laboratorio Heurístico, 2=Bóveda
    val escritosSubTab: StateFlow<Int> = _escritosSubTab.asStateFlow()

    private val _isLoadingData = MutableStateFlow(true)
    val isLoadingData: StateFlow<Boolean> = _isLoadingData.asStateFlow()

    private val _sipresAll = MutableStateFlow<List<SipresEntity>>(emptyList())
    val sipresAll: StateFlow<List<SipresEntity>> = _sipresAll.asStateFlow()

    private val _loanAppsAll = MutableStateFlow<List<LoanAppRecord>>(emptyList())
    val loanAppsAll: StateFlow<List<LoanAppRecord>> = _loanAppsAll.asStateFlow()

    private val _fraudCatalog = MutableStateFlow<FraudCatalogData?>(null)
    val fraudCatalog: StateFlow<FraudCatalogData?> = _fraudCatalog.asStateFlow()

    // SIPRES search & filter
    private val _sipresQuery = MutableStateFlow("")
    val sipresQuery: StateFlow<String> = _sipresQuery.asStateFlow()

    private val _sipresSectorFilter = MutableStateFlow("TODOS")
    val sipresSectorFilter: StateFlow<String> = _sipresSectorFilter.asStateFlow()

    private val _sipresOnlyActive = MutableStateFlow(true)
    val sipresOnlyActive: StateFlow<Boolean> = _sipresOnlyActive.asStateFlow()

    val sipresSectors: StateFlow<List<String>> = _sipresAll.map { list ->
        listOf("TODOS") + list.map { it.t }.filter { it.isNotBlank() }.distinct().sorted()
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("TODOS"))

    @OptIn(FlowPreview::class)
    val filteredSipres: StateFlow<List<SipresEntity>> = combine(
        _sipresAll,
        _sipresQuery.debounce { if (it.isEmpty()) 0L else 150L },
        _sipresSectorFilter,
        _sipresOnlyActive
    ) { list, q, sector, onlyActive ->
        val normQ = EscudoRepository.normalizeText(q)
        list.filter { entity ->
            val matchesActive = !onlyActive || entity.activa
            val matchesSector = sector == "TODOS" || entity.t == sector
            val matchesQuery = normQ.isEmpty() ||
                EscudoRepository.normalizeText(entity.displayName).contains(normQ) ||
                EscudoRepository.normalizeText(entity.s).contains(normQ) ||
                entity.f.contains(normQ) ||
                EscudoRepository.normalizeText(entity.t).contains(normQ)
            matchesActive && matchesSector && matchesQuery
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Radar Apps search & filter
    private val _radarQuery = MutableStateFlow("")
    val radarQuery: StateFlow<String> = _radarQuery.asStateFlow()

    private val _radarFilter = MutableStateFlow(RadarFilter.ALL)
    val radarFilter: StateFlow<RadarFilter> = _radarFilter.asStateFlow()

    @OptIn(FlowPreview::class)
    val filteredLoanApps: StateFlow<List<LoanAppRecord>> = combine(
        _loanAppsAll,
        _radarQuery.debounce { if (it.isEmpty()) 0L else 150L },
        _radarFilter
    ) { list, q, filter ->
        val normQ = EscudoRepository.normalizeText(q)
        list.filter { app ->
            val matchesFilter = when (filter) {
                RadarFilter.ALL -> true
                RadarFilter.UNREGULATED -> !app.isRegisteredCondusef
                RadarFilter.ACTIVE_PLAY -> app.googlePlay.equals("ACTIVA", ignoreCase = true)
                RadarFilter.CRITICAL -> app.reportes >= 100
            }
            val matchesQuery = normQ.isEmpty() || EscudoRepository.normalizeText(app.app).contains(normQ)
            matchesFilter && matchesQuery
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Credit Auditor
    private val _creditState = MutableStateFlow(CreditCalculatorUiState())
    val creditState: StateFlow<CreditCalculatorUiState> = _creditState.asStateFlow()

    val creditAuditResult: StateFlow<CreditAuditResult> = _creditState.map { st ->
        CreditoAuditEngine.auditCredit(
            montoInput = st.monto.toDoubleOrNull() ?: 15000.0,
            frequency = st.frecuencia,
            plazoInput = st.plazo.toIntOrNull() ?: 12,
            pagoInput = st.pago.toDoubleOrNull() ?: 1950.0,
            comisionInput = st.comision.toDoubleOrNull() ?: 0.0,
            catPrometido = st.catPrometido.toDoubleOrNull(),
            exigeAnticipo = st.exigeAnticipo,
            anticipoInput = st.anticipoMonto.toDoubleOrNull() ?: 0.0,
            verificationStatus = st.verificationStatus,
            product = st.productType,
            ivaRegimen = st.ivaRegimen
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CreditoAuditEngine.auditCredit(
            15000.0, PaymentFrequency.MENSUAL, 12, 1950.0, 0.0, 45.0,
            false, 0.0, LenderVerificationStatus.REGULADA_SIPRES,
            CreditProductType.CREDITO_PERSONAL, IvaRegimen.GRAVADO_16
        )
    )

    val moratoriosResult: StateFlow<MoratoriosResult> = _creditState.map { st ->
        CreditoAuditEngine.calcMoratoriosYAnatocismo(
            capitalVencidoInput = st.capitalVencido.toDoubleOrNull() ?: 0.0,
            tasaOrdinariaAnualInput = st.tasaOrdinaria.toDoubleOrNull() ?: 0.0,
            tasaMoratoriaAnualInput = st.tasaMoratoria.toDoubleOrNull() ?: 0.0,
            diasMoraInput = st.diasMora.toIntOrNull() ?: 0,
            capitalizaIntereses = st.capitalizaIntereses,
            frecuenciaCapitalizacion = st.frecuenciaCapitalizacion,
            ivaRegimen = st.ivaRegimen
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CreditoAuditEngine.calcMoratoriosYAnatocismo(10000.0, 42.0, 110.0, 60, false, "mensual", IvaRegimen.GRAVADO_16)
    )

    // Calendar CNBV
    private val _calendarState = MutableStateFlow(CalendarUiState())
    val calendarState: StateFlow<CalendarUiState> = _calendarState.asStateFlow()

    val calendarRoadmap: StateFlow<RoadmapResult> = _calendarState.map { st ->
        CalendarioCnbvEngine.computeRoadmap(st.startDate, st.preset, st.entityName)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CalendarioCnbvEngine.computeRoadmap(LocalDate.now(), DeadlinePreset.CONDUSEF_20D, "")
    )

    // Forense Multimodal v3.5 & EscudoBot v4
    private val _forenseTab = MutableStateFlow(0) // 0=Mensaje, 1=OCR/QR, 2=URL, 3=Correo .eml, 4=CLABE
    val forenseTab: StateFlow<Int> = _forenseTab.asStateFlow()

    private val _forenseInput = MutableStateFlow("")
    val forenseInput: StateFlow<String> = _forenseInput.asStateFlow()

    private val _forenseUrlInput = MutableStateFlow("")
    val forenseUrlInput: StateFlow<String> = _forenseUrlInput.asStateFlow()

    private val _forenseEmlInput = MutableStateFlow("")
    val forenseEmlInput: StateFlow<String> = _forenseEmlInput.asStateFlow()

    private val _forenseOcrText = MutableStateFlow("")
    val forenseOcrText: StateFlow<String> = _forenseOcrText.asStateFlow()

    private val _forenseImageMeta = MutableStateFlow<ImageEvidenceMeta?>(null)
    val forenseImageMeta: StateFlow<ImageEvidenceMeta?> = _forenseImageMeta.asStateFlow()

    private var lastOcrMeta: OcrMeta? = null
    private var lastQrAudit: QrAuditResult? = null

    private val _isScanningMedia = MutableStateFlow(false)
    val isScanningMedia: StateFlow<Boolean> = _isScanningMedia.asStateFlow()

    private val _scanStatusLabel = MutableStateFlow<String?>(null)
    val scanStatusLabel: StateFlow<String?> = _scanStatusLabel.asStateFlow()

    private val _forenseResult = MutableStateFlow<ForenseAnalysisResult?>(null)
    val forenseResult: StateFlow<ForenseAnalysisResult?> = _forenseResult.asStateFlow()

    private val _pendingPrefillResult = MutableStateFlow<ForenseAnalysisResult?>(null)
    val pendingPrefillResult: StateFlow<ForenseAnalysisResult?> = _pendingPrefillResult.asStateFlow()

    private val _shareOriginBanner = MutableStateFlow<String?>(null)
    val shareOriginBanner: StateFlow<String?> = _shareOriginBanner.asStateFlow()

    // Complaint Draft + CURP + PDF + Vault
    private val _draft = MutableStateFlow(ComplaintDraft())
    val draft: StateFlow<ComplaintDraft> = _draft.asStateFlow()

    val curpValidation: StateFlow<CurpValidationResult> = _draft.map { d ->
        CurpValidator.validate(d.curp)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CurpValidator.validate(""))

    private val _generatedPdf = MutableStateFlow<GeneratedPdfInfo?>(null)
    val generatedPdf: StateFlow<GeneratedPdfInfo?> = _generatedPdf.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val _vaultItems = MutableStateFlow<List<VaultMetadata>>(emptyList())
    val vaultItems: StateFlow<List<VaultMetadata>> = _vaultItems.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        loadDatabases()
        refreshVault()
    }

    private fun buildHeuristicOptions(ocrMeta: OcrMeta? = null, qrAudit: QrAuditResult? = null): HeuristicOptions {
        return HeuristicOptions(
            sipresDb = _sipresAll.value,
            appsDb = _loanAppsAll.value,
            fraudCatalog = _fraudCatalog.value,
            ocrMeta = ocrMeta,
            qrAudit = qrAudit
        )
    }

    private fun loadDatabases() {
        viewModelScope.launch {
            _isLoadingData.value = true
            try {
                val sipres = repository.loadSipresDatabase()
                val apps = repository.loadLoanAppsDatabase()
                val catalog = repository.loadFraudCatalog()
                _sipresAll.value = sipres
                _loanAppsAll.value = apps
                _fraudCatalog.value = catalog
            } catch (err: Exception) {
                _snackbarMessage.value = "Error al cargar bases locales: ${err.message}"
            } finally {
                _isLoadingData.value = false
                if (!databasesReady.isCompleted) databasesReady.complete(Unit)
            }
        }
    }

    fun navigateTo(tab: AppDestination, subTab: Int? = null) {
        _currentTab.value = tab
        if (tab == AppDestination.AUDITOR && subTab != null) _auditorSubTab.value = subTab
        if (tab == AppDestination.ESCRITOS && subTab != null) _escritosSubTab.value = subTab
    }

    fun setAuditorSubTab(index: Int) { _auditorSubTab.value = index }
    fun setEscritosSubTab(index: Int) { _escritosSubTab.value = index }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(!currentlyDark)
        }
    }

    fun updateSipresQuery(q: String) { _sipresQuery.value = q }
    fun updateSipresSector(sector: String) { _sipresSectorFilter.value = sector }
    fun toggleSipresOnlyActive() { _sipresOnlyActive.update { !it } }

    fun updateRadarQuery(q: String) { _radarQuery.value = q }
    fun updateRadarFilter(filter: RadarFilter) { _radarFilter.value = filter }

    fun updateCreditState(transform: (CreditCalculatorUiState) -> CreditCalculatorUiState) {
        _creditState.update(transform)
    }

    fun updateCalendarState(transform: (CalendarUiState) -> CalendarUiState) {
        _calendarState.update(transform)
    }

    // --- Forense Multimodal ---
    fun setForenseTab(tab: Int) { _forenseTab.value = tab }
    fun updateForenseInput(text: String) { _forenseInput.value = text }
    fun updateForenseUrlInput(url: String) { _forenseUrlInput.value = url }
    fun updateForenseEmlInput(eml: String) { _forenseEmlInput.value = eml }
    fun updateForenseOcrText(text: String) { _forenseOcrText.value = text }
    fun dismissShareBanner() { _shareOriginBanner.value = null }

    fun runForenseAnalysis(overrideText: String? = null) {
        val text = (overrideText ?: _forenseInput.value).trim()
        if (text.isEmpty()) {
            _snackbarMessage.value = "Describe tu incidente o pega el mensaje sospechoso primero."
            return
        }
        if (overrideText != null) _forenseInput.value = overrideText
        val sipresSnapshot = _sipresAll.value
        val appsSnapshot = _loanAppsAll.value
        val catalogSnapshot = _fraudCatalog.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                EscudoBotEngine.analyze(
                    rawText = text,
                    sipresList = sipresSnapshot,
                    loanApps = appsSnapshot,
                    fraudCatalog = catalogSnapshot
                )
            }
            _forenseResult.value = result
        }
    }

    fun runUrlAnalysis(overrideUrl: String? = null) {
        val url = (overrideUrl ?: _forenseUrlInput.value).trim()
        if (url.isEmpty()) {
            _snackbarMessage.value = "Pega un enlace URL para auditarlo."
            return
        }
        if (overrideUrl != null) _forenseUrlInput.value = overrideUrl
        val options = buildHeuristicOptions()
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val hRes = EscudoHeuristicsEngine.analyzeUrl(url, options)
                EscudoBotEngine.fromHeuristicResult(hRes)
            }
            _forenseResult.value = result
        }
    }

    private suspend fun computeEmlResult(eml: String, options: HeuristicOptions): ForenseAnalysisResult =
        withContext(Dispatchers.Default) {
            val hRes = EscudoEmlParser.analyzeEml(eml, options)
            EscudoBotEngine.fromHeuristicResult(hRes)
        }

    fun runEmlAnalysis(overrideEml: String? = null) {
        val eml = (overrideEml ?: _forenseEmlInput.value).trim()
        if (eml.isEmpty()) {
            _snackbarMessage.value = "Importa un archivo .eml o pega el código fuente del correo."
            return
        }
        if (overrideEml != null) _forenseEmlInput.value = overrideEml
        val options = buildHeuristicOptions()
        viewModelScope.launch {
            _forenseResult.value = computeEmlResult(eml, options)
        }
    }

    fun loadSamplePhishingEml() {
        _forenseTab.value = 3
        _forenseEmlInput.value = EscudoEmlParser.SAMPLE_PHISHING_EML
        runEmlAnalysis(EscudoEmlParser.SAMPLE_PHISHING_EML)
    }

    fun loadSampleLegitEml() {
        _forenseTab.value = 3
        _forenseEmlInput.value = EscudoEmlParser.SAMPLE_LEGIT_EML
        runEmlAnalysis(EscudoEmlParser.SAMPLE_LEGIT_EML)
    }

    fun analyzeImageUri(uri: Uri, tempCaptureFile: File? = null) {
        viewModelScope.launch {
            _forenseTab.value = 1
            _isScanningMedia.value = true
            _scanStatusLabel.value = "Depurando EXIF y ejecutando OCR + QR en dispositivo..."
            try {
                val scan = AndroidOcrQrScanner.scanImageUri(getApplication(), uri, tempCaptureFile)
                _forenseImageMeta.value = scan.meta
                _forenseOcrText.value = scan.ocrText
                lastOcrMeta = scan.ocrMeta

                val optsBase = buildHeuristicOptions()
                val (qrAudit, botResult) = withContext(Dispatchers.Default) {
                    val qr = scan.qrRawPayload?.let { QrPayloadAuditor.inspectQrPayload(it, optsBase) }
                    val fused = EscudoHeuristicsEngine.analyzeImageEvidence(
                        meta = scan.meta,
                        transcribedText = scan.ocrText,
                        options = optsBase.copy(ocrMeta = scan.ocrMeta, qrAudit = qr)
                    )
                    qr to EscudoBotEngine.fromHeuristicResult(fused)
                }
                lastQrAudit = qrAudit
                _forenseResult.value = botResult

                val summary = buildString {
                    append("Escaneo listo (${scan.ocrMeta.elapsedMs} ms)")
                    if (qrAudit != null) append(" • QR: ${qrAudit.payloadType}")
                    if (scan.ocrText.isNotBlank()) append(" • OCR ${scan.ocrMeta.confidence}%")
                }
                _scanStatusLabel.value = summary
                _snackbarMessage.value = summary
            } catch (err: Exception) {
                runCatching { tempCaptureFile?.delete() }
                _scanStatusLabel.value = null
                _snackbarMessage.value = "No se pudo analizar la imagen: ${err.message}"
            } finally {
                _isScanningMedia.value = false
            }
        }
    }

    fun reanalyzeOcrText() {
        val meta = _forenseImageMeta.value ?: ImageEvidenceMeta(name = "captura_manual.png", exifSanitized = true)
        val text = _forenseOcrText.value.trim()
        val qrSnapshot = lastQrAudit
        if (text.isEmpty() && qrSnapshot == null) {
            _snackbarMessage.value = "Selecciona una imagen o pega el texto visible primero."
            return
        }
        val options = buildHeuristicOptions(ocrMeta = lastOcrMeta, qrAudit = qrSnapshot)
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val fused = EscudoHeuristicsEngine.analyzeImageEvidence(
                    meta = meta,
                    transcribedText = text,
                    options = options
                )
                EscudoBotEngine.fromHeuristicResult(fused)
            }
            _forenseResult.value = result
        }
    }

    fun analyzeEmlUri(uri: Uri) {
        viewModelScope.launch {
            _forenseTab.value = 3
            _isScanningMedia.value = true
            _scanStatusLabel.value = "Leyendo correo .eml localmente..."
            try {
                val maxBytes = 10 * 1024 * 1024
                val rawEml = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openInputStream(uri)?.use { stream ->
                        val buffer = ByteArray(8192)
                        val out = ByteArrayOutputStream()
                        var total = 0
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) error("El archivo .eml supera el límite local de 10 MB.")
                            out.write(buffer, 0, read)
                        }
                        out.toString(Charsets.UTF_8.name())
                    } ?: error("No se pudo abrir el archivo .eml.")
                }
                _forenseEmlInput.value = rawEml
                val trimmed = rawEml.trim()
                if (trimmed.isNotEmpty()) {
                    _scanStatusLabel.value = "Auditando encabezados y adjuntos del correo .eml..."
                    _forenseResult.value = computeEmlResult(trimmed, buildHeuristicOptions())
                    _scanStatusLabel.value = "Correo .eml auditado localmente."
                } else {
                    _scanStatusLabel.value = null
                    _snackbarMessage.value = "El archivo .eml está vacío."
                }
            } catch (err: Exception) {
                _scanStatusLabel.value = null
                _snackbarMessage.value = "Error al leer .eml: ${err.message}"
            } finally {
                _isScanningMedia.value = false
            }
        }
    }

    // --- Safe Prefill Confirmation Flow ---
    private fun hasMeaningfulDraftContent(d: ComplaintDraft): Boolean {
        val defaultDraft = ComplaintDraft()
        return d.nombre.isNotBlank() ||
            d.curp.isNotBlank() ||
            d.entidadNombre.isNotBlank() ||
            d.montoReclamado.isNotBlank() ||
            d.narrativaHechos.isNotBlank() ||
            (d.causa.isNotBlank() && d.causa != defaultDraft.causa)
    }

    fun requestApplyForenseToComplaint(result: ForenseAnalysisResult) {
        if (hasMeaningfulDraftContent(_draft.value)) {
            _pendingPrefillResult.value = result
        } else {
            applyForenseToComplaint(result, preserveExisting = false)
        }
    }

    fun dismissPrefillConfirm() {
        _pendingPrefillResult.value = null
    }

    fun applyForenseToComplaint(result: ForenseAnalysisResult, preserveExisting: Boolean = false) {
        _pendingPrefillResult.value = null
        val evidenceText = result.heuristicResult?.evidenceExcerpt?.takeIf { it.isNotBlank() }
            ?: _forenseInput.value.ifBlank { _forenseOcrText.value.ifBlank { _forenseUrlInput.value } }
        val resumenAnexo = buildString {
            append("[Dictamen EscudoBot v4 — ${result.title} | Severidad: ${result.severity.uppercase()}]")
            if (result.heuristicResult != null) append(" Puntaje de riesgo: ${result.heuristicResult.score}/100.")
            if (evidenceText.isNotBlank()) append("\nEvidencia analizada:\n${evidenceText.take(600)}")
        }
        val detectedEntity = result.detectedSipres?.displayName ?: result.detectedLoanApp?.app

        _draft.update { cur ->
            if (preserveExisting) {
                cur.copy(
                    entidadNombre = cur.entidadNombre.ifBlank { detectedEntity ?: "" },
                    entidadFolio = cur.entidadFolio.ifBlank { result.detectedSipres?.f ?: "" },
                    montoReclamado = cur.montoReclamado.ifBlank { result.extractedAmount ?: "" },
                    narrativaHechos = if (cur.narrativaHechos.isBlank()) resumenAnexo else "${cur.narrativaHechos}\n\n$resumenAnexo"
                )
            } else {
                cur.copy(
                    procedureId = result.recommendedProcedure.id,
                    entidadNombre = detectedEntity ?: cur.entidadNombre,
                    entidadFolio = result.detectedSipres?.f ?: "",
                    causa = result.suggestedCausa,
                    montoReclamado = result.extractedAmount ?: cur.montoReclamado,
                    narrativaHechos = if (evidenceText.isNotBlank()) resumenAnexo else cur.narrativaHechos
                )
            }
        }
        _escritosSubTab.value = 0
        _currentTab.value = AppDestination.ESCRITOS
        _snackbarMessage.value = if (preserveExisting) {
            "Evidencia anexada preservando tus datos existentes."
        } else {
            "Escrito prellenado con diagnóstico de EscudoBot v4."
        }
    }

    // --- Share Sheet Intent Handler ---
    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_VIEW) return

        viewModelScope.launch {
            databasesReady.await()
            val mime = (intent.type ?: "").lowercase()
            when (action) {
                Intent.ACTION_SEND -> {
                    val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    when {
                        mime.startsWith("image/") && streamUri != null -> {
                            _currentTab.value = AppDestination.ESCRITOS
                            _escritosSubTab.value = 1
                            _forenseTab.value = 1
                            _shareOriginBanner.value = "Imagen recibida desde el menú Compartir de Android — procesando localmente con ML Kit."
                            analyzeImageUri(streamUri)
                        }
                        (mime == "message/rfc822" || isEmlUri(streamUri)) && streamUri != null -> {
                            _currentTab.value = AppDestination.ESCRITOS
                            _escritosSubTab.value = 1
                            _forenseTab.value = 3
                            _shareOriginBanner.value = "Correo .eml recibido desde Compartir — auditando encabezados y MIME localmente."
                            analyzeEmlUri(streamUri)
                        }
                        !sharedText.isNullOrBlank() -> {
                            _currentTab.value = AppDestination.ESCRITOS
                            _escritosSubTab.value = 1
                            val isBareUrl = !sharedText.any { it.isWhitespace() } &&
                                BARE_URL_RE.containsMatchIn(sharedText)
                            if (isBareUrl) {
                                _forenseTab.value = 2
                                _shareOriginBanner.value = "Enlace recibido desde Compartir — auditando dominio y phishing localmente."
                                runUrlAnalysis(sharedText)
                            } else {
                                _forenseTab.value = 0
                                _shareOriginBanner.value = "Texto recibido desde Compartir — evaluado con motor híbrido v3.5.0 offline."
                                runForenseAnalysis(sharedText)
                            }
                        }
                    }
                }
                Intent.ACTION_VIEW -> {
                    val dataUri = intent.data ?: return@launch
                    if (mime == "message/rfc822" || isEmlUri(dataUri)) {
                        _currentTab.value = AppDestination.ESCRITOS
                        _escritosSubTab.value = 1
                        _forenseTab.value = 3
                        _shareOriginBanner.value = "Archivo .eml abierto localmente — sin conexión a servidores."
                        analyzeEmlUri(dataUri)
                    }
                }
            }
        }
    }

    private fun isEmlUri(uri: Uri?): Boolean {
        if (uri == null) return false
        val path = (uri.lastPathSegment ?: "").lowercase()
        if (path.endsWith(".eml")) return true
        return runCatching {
            getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0 && !c.isNull(idx)) c.getString(idx).lowercase().endsWith(".eml") else false
                    } else false
                } ?: false
        }.getOrDefault(false)
    }

    fun startComplaintForSipres(entity: SipresEntity) {
        _draft.update {
            it.copy(
                procedureId = LegalProcedureType.CONDUSEF.id,
                entidadNombre = entity.displayName,
                entidadFolio = entity.f
            )
        }
        _calendarState.update { it.copy(entityName = entity.displayName) }
        _escritosSubTab.value = 0
        _currentTab.value = AppDestination.ESCRITOS
        _snackbarMessage.value = "Entidad cargada: ${entity.displayName} (Folio #${entity.f})"
    }

    fun startComplaintForLoanApp(app: LoanAppRecord) {
        val proc = if (app.isRegisteredCondusef) LegalProcedureType.CONDUSEF else LegalProcedureType.MP_088
        _draft.update {
            it.copy(
                procedureId = proc.id,
                entidadNombre = app.app,
                entidadFolio = "",
                causa = "Cobranza amenazante, ilícita o acoso a contactos",
                narrativaHechos = "Reporto a la aplicación de préstamos \"${app.app}\" (con ${app.reportes} reportes ciudadanos registrados; CONDUSEF: ${app.condusef}) por cobros indebidos y/o hostigamiento."
            )
        }
        _escritosSubTab.value = 0
        _currentTab.value = AppDestination.ESCRITOS
        _snackbarMessage.value = "Ruta preparada para ${app.app} (${proc.shortTitle})."
    }

    fun updateDraft(transform: (ComplaintDraft) -> ComplaintDraft) {
        _draft.update(transform)
    }

    fun generatePdf() {
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            runCatching {
                val current = _draft.value
                val proc = LegalProcedureType.entries.firstOrNull { it.id == current.procedureId }
                    ?: LegalProcedureType.CONDUSEF
                LegalPdfGenerator.generateComplaintPdf(getApplication(), current, proc)
            }.onSuccess { info ->
                _generatedPdf.value = info
                _snackbarMessage.value = "PDF generado (${info.pageCount} pág.): ${info.fileName}"
            }.onFailure { err ->
                _snackbarMessage.value = "Error al generar PDF: ${err.message}"
            }
            _isGeneratingPdf.value = false
        }
    }

    fun clearGeneratedPdf() { _generatedPdf.value = null }

    fun refreshVault() {
        viewModelScope.launch {
            _vaultItems.value = vault.listMetadata()
        }
    }

    fun saveDraftToVault(label: String, pin: String) {
        viewModelScope.launch {
            runCatching {
                val id = "exp_${System.currentTimeMillis()}"
                vault.saveDraft(id, label, pin, _draft.value)
            }.onSuccess {
                refreshVault()
                _snackbarMessage.value = "Expediente cifrado con AES-256-GCM (vigencia 7 días)."
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "No se pudo cifrar el expediente."
            }
        }
    }

    fun loadDraftFromVault(id: String, pin: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                vault.loadDraft(id, pin)
            }.onSuccess { loaded ->
                _draft.value = loaded
                _escritosSubTab.value = 0
                _snackbarMessage.value = "Expediente descifrado y restaurado."
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "PIN incorrecto."
            }
        }
    }

    fun deleteVaultItem(id: String) {
        viewModelScope.launch {
            vault.deleteRecord(id)
            refreshVault()
            _snackbarMessage.value = "Expediente eliminado de la bóveda."
        }
    }

    fun executePanicWipe() {
        viewModelScope.launch {
            vault.wipeAll()
            AndroidOcrQrScanner.clearTempCaptures(getApplication())
            _draft.value = ComplaintDraft()
            _forenseInput.value = ""
            _forenseUrlInput.value = ""
            _forenseEmlInput.value = ""
            _forenseOcrText.value = ""
            _forenseImageMeta.value = null
            lastOcrMeta = null
            lastQrAudit = null
            _scanStatusLabel.value = null
            _shareOriginBanner.value = null
            _pendingPrefillResult.value = null
            _forenseResult.value = null
            _generatedPdf.value = null
            refreshVault()
            _snackbarMessage.value = "Borrado de emergencia completado: borradores, PDFs, capturas OCR y bóveda eliminados."
        }
    }

    fun consumeSnackbar() { _snackbarMessage.value = null }

    override fun onCleared() {
        AndroidOcrQrScanner.closeClients()
        super.onCleared()
    }

    companion object {
        private val BARE_URL_RE = Regex("^(?:hxxps?://|https?://|www\\.)", RegexOption.IGNORE_CASE)
    }
}
