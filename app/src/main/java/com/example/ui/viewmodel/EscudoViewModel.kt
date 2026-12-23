package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ComplaintDraft
import com.example.data.model.LegalProcedureType
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import com.example.data.model.VaultMetadata
import com.example.data.repository.EscudoRepository
import com.example.data.vault.EncryptedLocalVault
import com.example.domain.CalendarioCnbvEngine
import com.example.domain.CreditAuditResult
import com.example.domain.CreditProductType
import com.example.domain.CreditoAuditEngine
import com.example.domain.CurpValidationResult
import com.example.domain.CurpValidator
import com.example.domain.DeadlinePreset
import com.example.domain.EscudoBotEngine
import com.example.domain.ForenseAnalysisResult
import com.example.domain.GeneratedPdfInfo
import com.example.domain.IvaRegimen
import com.example.domain.LegalPdfGenerator
import com.example.domain.LenderVerificationStatus
import com.example.domain.MoratoriosResult
import com.example.domain.PaymentFrequency
import com.example.domain.RoadmapResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

    val darkThemePreference: StateFlow<Boolean?> = repository.darkThemePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _currentTab = MutableStateFlow(AppDestination.HOME)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    private val _auditorSubTab = MutableStateFlow(0) // 0=CAT, 1=Moratorios, 2=Calendario CNBV
    val auditorSubTab: StateFlow<Int> = _auditorSubTab.asStateFlow()

    private val _escritosSubTab = MutableStateFlow(0) // 0=Generador PDF, 1=EscudoBot Forense, 2=Bóveda
    val escritosSubTab: StateFlow<Int> = _escritosSubTab.asStateFlow()

    private val _isLoadingData = MutableStateFlow(true)
    val isLoadingData: StateFlow<Boolean> = _isLoadingData.asStateFlow()

    private val _sipresAll = MutableStateFlow<List<SipresEntity>>(emptyList())
    val sipresAll: StateFlow<List<SipresEntity>> = _sipresAll.asStateFlow()

    private val _loanAppsAll = MutableStateFlow<List<LoanAppRecord>>(emptyList())
    val loanAppsAll: StateFlow<List<LoanAppRecord>> = _loanAppsAll.asStateFlow()

    // SIPRES search & filter
    private val _sipresQuery = MutableStateFlow("")
    val sipresQuery: StateFlow<String> = _sipresQuery.asStateFlow()

    private val _sipresSectorFilter = MutableStateFlow("TODOS")
    val sipresSectorFilter: StateFlow<String> = _sipresSectorFilter.asStateFlow()

    private val _sipresOnlyActive = MutableStateFlow(true)
    val sipresOnlyActive: StateFlow<Boolean> = _sipresOnlyActive.asStateFlow()

    val sipresSectors: StateFlow<List<String>> = _sipresAll.combine(_sipresSectorFilter) { list, _ ->
        listOf("TODOS") + list.map { it.t }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("TODOS"))

    val filteredSipres: StateFlow<List<SipresEntity>> = combine(
        _sipresAll, _sipresQuery, _sipresSectorFilter, _sipresOnlyActive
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Radar Apps search & filter
    private val _radarQuery = MutableStateFlow("")
    val radarQuery: StateFlow<String> = _radarQuery.asStateFlow()

    private val _radarFilter = MutableStateFlow(RadarFilter.ALL)
    val radarFilter: StateFlow<RadarFilter> = _radarFilter.asStateFlow()

    val filteredLoanApps: StateFlow<List<LoanAppRecord>> = combine(
        _loanAppsAll, _radarQuery, _radarFilter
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Credit Auditor
    private val _creditState = MutableStateFlow(CreditCalculatorUiState())
    val creditState: StateFlow<CreditCalculatorUiState> = _creditState.asStateFlow()

    val creditAuditResult: StateFlow<CreditAuditResult> = _creditState.combine(_sipresAll) { st, _ ->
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

    val moratoriosResult: StateFlow<MoratoriosResult> = _creditState.combine(_sipresAll) { st, _ ->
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

    val calendarRoadmap: StateFlow<RoadmapResult> = _calendarState.combine(_sipresAll) { st, _ ->
        CalendarioCnbvEngine.computeRoadmap(st.startDate, st.preset, st.entityName)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CalendarioCnbvEngine.computeRoadmap(LocalDate.now(), DeadlinePreset.CONDUSEF_20D, "")
    )

    // Forense EscudoBot
    private val _forenseInput = MutableStateFlow("")
    val forenseInput: StateFlow<String> = _forenseInput.asStateFlow()

    private val _forenseResult = MutableStateFlow<ForenseAnalysisResult?>(null)
    val forenseResult: StateFlow<ForenseAnalysisResult?> = _forenseResult.asStateFlow()

    // Complaint Draft + CURP + PDF + Vault
    private val _draft = MutableStateFlow(ComplaintDraft())
    val draft: StateFlow<ComplaintDraft> = _draft.asStateFlow()

    val curpValidation: StateFlow<CurpValidationResult> = _draft.combine(_sipresAll) { d, _ ->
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

    private fun loadDatabases() {
        viewModelScope.launch {
            _isLoadingData.value = true
            runCatching {
                val sipres = repository.loadSipresDatabase()
                val apps = repository.loadLoanAppsDatabase()
                _sipresAll.value = sipres
                _loanAppsAll.value = apps
            }.onFailure {
                _snackbarMessage.value = "Error al cargar bases locales: ${it.message}"
            }
            _isLoadingData.value = false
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

    fun updateForenseInput(text: String) { _forenseInput.value = text }

    fun runForenseAnalysis(overrideText: String? = null) {
        val text = (overrideText ?: _forenseInput.value).trim()
        if (text.isEmpty()) {
            _snackbarMessage.value = "Describe tu incidente o pega el mensaje sospechoso primero."
            return
        }
        if (overrideText != null) _forenseInput.value = overrideText
        _forenseResult.value = EscudoBotEngine.analyze(text, _sipresAll.value, _loanAppsAll.value)
    }

    fun applyForenseToComplaint(result: ForenseAnalysisResult) {
        _draft.update {
            it.copy(
                procedureId = result.recommendedProcedure.id,
                entidadNombre = result.detectedSipres?.displayName
                    ?: result.detectedLoanApp?.app
                    ?: it.entidadNombre,
                entidadFolio = result.detectedSipres?.f ?: "",
                causa = result.suggestedCausa,
                montoReclamado = result.extractedAmount ?: it.montoReclamado,
                narrativaHechos = _forenseInput.value.ifBlank { it.narrativaHechos }
            )
        }
        _escritosSubTab.value = 0
        _currentTab.value = AppDestination.ESCRITOS
        _snackbarMessage.value = "Escrito prellenado con diagnóstico de EscudoBot."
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
            _draft.value = ComplaintDraft()
            _forenseInput.value = ""
            _forenseResult.value = null
            _generatedPdf.value = null
            refreshVault()
            _snackbarMessage.value = "Borrado de emergencia completado: borradores, PDFs y bóveda eliminados."
        }
    }

    fun consumeSnackbar() { _snackbarMessage.value = null }
}
