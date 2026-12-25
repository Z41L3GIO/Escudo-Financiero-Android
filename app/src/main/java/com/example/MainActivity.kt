package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.LegalProcedureType
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import com.example.data.repository.EscudoRepository
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.EscudoShieldLogo
import com.example.ui.components.SafeHarborLegalDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.WebBlockHeader
import com.example.ui.components.WebMonoBadge
import com.example.ui.components.formatNumber
import com.example.ui.screens.AuditorScreen
import com.example.ui.screens.EscritosScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SipresScreen
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseSoft
import com.example.ui.theme.EscudoTheme
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBright
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.LegalNavy
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SlateHover
import com.example.ui.theme.SlateInk
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.EscudoViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private val vm: EscudoViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0) {
            vm.handleIncomingIntent(intent)
        }
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val usePermanentSidebar = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
            val darkPref by vm.darkThemePreference.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = darkPref ?: systemDark
            var fontScaleMultiplier by remember { mutableFloatStateOf(1.0f) }
            var highContrast by remember { mutableStateOf(false) }

            EscudoTheme(
                darkThemeOverride = darkPref,
                fontScaleMultiplier = fontScaleMultiplier,
                highContrast = highContrast
            ) {
                EscudoAppRoot(
                    vm = vm,
                    isDark = isDark,
                    usePermanentSidebar = usePermanentSidebar,
                    fontScaleMultiplier = fontScaleMultiplier,
                    onFontScaleChange = { fontScaleMultiplier = it },
                    highContrast = highContrast,
                    onToggleHighContrast = { highContrast = !highContrast }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        vm.handleIncomingIntent(intent)
    }
}

private enum class WebNavId(val mobileLabel: String, val icon: ImageVector) {
    NOSOTROS("Inicio", Icons.Rounded.Home),
    DIRECTORIO("SIPRES", Icons.Rounded.AccountBalance),
    RADAR("Radar", Icons.Rounded.PhonelinkErase),
    CREDITO("Crédito", Icons.Rounded.Speed),
    FORENSE("IA", Icons.Rounded.Memory),
    QUEJAS("Queja", Icons.Rounded.Description),
    CALENDARIO("Plazos", Icons.Rounded.CalendarMonth)
}

private fun resolveActiveWebNav(
    dest: AppDestination,
    auditorSubTab: Int,
    escritosSubTab: Int
): WebNavId = when (dest) {
    AppDestination.HOME -> WebNavId.NOSOTROS
    AppDestination.SIPRES -> WebNavId.DIRECTORIO
    AppDestination.RADAR -> WebNavId.RADAR
    AppDestination.AUDITOR -> if (auditorSubTab == 2) WebNavId.CALENDARIO else WebNavId.CREDITO
    AppDestination.ESCRITOS -> if (escritosSubTab == 1) WebNavId.FORENSE else WebNavId.QUEJAS
}

private fun breadcrumbTitle(nav: WebNavId): String = when (nav) {
    WebNavId.NOSOTROS -> "Quiénes Somos, Visión y Problemática"
    WebNavId.DIRECTORIO -> "Directorio SIPRES & CNBV"
    WebNavId.RADAR -> "Radar Comunitario & 399 Apps"
    WebNavId.CREDITO -> "Medidor de Crédito"
    WebNavId.FORENSE -> "Laboratorio Heurístico"
    WebNavId.QUEJAS -> "Generador de Reclamación PDF"
    WebNavId.CALENDARIO -> "Plazos Legales & Calendario"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EscudoAppRoot(
    vm: EscudoViewModel,
    isDark: Boolean,
    usePermanentSidebar: Boolean,
    fontScaleMultiplier: Float,
    onFontScaleChange: (Float) -> Unit,
    highContrast: Boolean,
    onToggleHighContrast: () -> Unit
) {
    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val auditorSubTab by vm.auditorSubTab.collectAsStateWithLifecycle()
    val escritosSubTab by vm.escritosSubTab.collectAsStateWithLifecycle()
    val isLoading by vm.isLoadingData.collectAsStateWithLifecycle()

    val sipresAll by vm.sipresAll.collectAsStateWithLifecycle()
    val filteredSipres by vm.filteredSipres.collectAsStateWithLifecycle()
    val sipresQuery by vm.sipresQuery.collectAsStateWithLifecycle()
    val sipresSectors by vm.sipresSectors.collectAsStateWithLifecycle()
    val sipresSectorFilter by vm.sipresSectorFilter.collectAsStateWithLifecycle()
    val sipresOnlyActive by vm.sipresOnlyActive.collectAsStateWithLifecycle()

    val loanAppsAll by vm.loanAppsAll.collectAsStateWithLifecycle()
    val filteredLoanApps by vm.filteredLoanApps.collectAsStateWithLifecycle()
    val radarQuery by vm.radarQuery.collectAsStateWithLifecycle()
    val radarFilter by vm.radarFilter.collectAsStateWithLifecycle()

    val creditState by vm.creditState.collectAsStateWithLifecycle()
    val creditResult by vm.creditAuditResult.collectAsStateWithLifecycle()
    val moratoriosResult by vm.moratoriosResult.collectAsStateWithLifecycle()
    val calendarState by vm.calendarState.collectAsStateWithLifecycle()
    val calendarRoadmap by vm.calendarRoadmap.collectAsStateWithLifecycle()

    val draft by vm.draft.collectAsStateWithLifecycle()
    val curpResult by vm.curpValidation.collectAsStateWithLifecycle()
    val generatedPdf by vm.generatedPdf.collectAsStateWithLifecycle()
    val isGeneratingPdf by vm.isGeneratingPdf.collectAsStateWithLifecycle()
    val fraudCatalog by vm.fraudCatalog.collectAsStateWithLifecycle()
    val forenseTab by vm.forenseTab.collectAsStateWithLifecycle()
    val forenseInput by vm.forenseInput.collectAsStateWithLifecycle()
    val forenseUrlInput by vm.forenseUrlInput.collectAsStateWithLifecycle()
    val forenseEmlInput by vm.forenseEmlInput.collectAsStateWithLifecycle()
    val forenseOcrText by vm.forenseOcrText.collectAsStateWithLifecycle()
    val forenseImageMeta by vm.forenseImageMeta.collectAsStateWithLifecycle()
    val isScanningMedia by vm.isScanningMedia.collectAsStateWithLifecycle()
    val scanStatusLabel by vm.scanStatusLabel.collectAsStateWithLifecycle()
    val forenseResult by vm.forenseResult.collectAsStateWithLifecycle()
    val pendingPrefillResult by vm.pendingPrefillResult.collectAsStateWithLifecycle()
    val shareOriginBanner by vm.shareOriginBanner.collectAsStateWithLifecycle()
    val vaultItems by vm.vaultItems.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var showLegalDialog by remember { mutableStateOf(false) }
    var showPanicConfirm by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showComparatorModal by remember { mutableStateOf(false) }
    val comparedEntities = remember { mutableStateListOf<SipresEntity>() }

    val activeWebNav = resolveActiveWebNav(currentTab, auditorSubTab, escritosSubTab)

    val showToast: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val toggleCompareEntity: (SipresEntity) -> Unit = { entity ->
        val existingIdx = comparedEntities.indexOfFirst { it.f == entity.f && it.s == entity.s }
        if (existingIdx >= 0) {
            comparedEntities.removeAt(existingIdx)
            showToast("${entity.displayName} retirada del comparador.")
        } else if (comparedEntities.size >= 3) {
            showToast("Máximo 3 entidades en el comparador. Quita una primero.")
        } else {
            comparedEntities.add(entity)
            showToast("${entity.displayName} agregada al comparador (${comparedEntities.size}/3).")
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeSnackbar()
        }
    }

    BackHandler(enabled = drawerState.isOpen || currentTab != AppDestination.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            vm.navigateTo(AppDestination.HOME)
        }
    }

    val unregulatedAppsCount = remember(loanAppsAll) { loanAppsAll.count { !it.isRegisteredCondusef } }
    val totalLoanReports = remember(loanAppsAll) { loanAppsAll.sumOf { it.reportes } }

    val navigateFromWebNav: (WebNavId) -> Unit = { id ->
        when (id) {
            WebNavId.NOSOTROS -> vm.navigateTo(AppDestination.HOME)
            WebNavId.DIRECTORIO -> vm.navigateTo(AppDestination.SIPRES)
            WebNavId.RADAR -> vm.navigateTo(AppDestination.RADAR)
            WebNavId.CREDITO -> vm.navigateTo(AppDestination.AUDITOR, 0)
            WebNavId.FORENSE -> vm.navigateTo(AppDestination.ESCRITOS, 1)
            WebNavId.QUEJAS -> vm.navigateTo(AppDestination.ESCRITOS, 0)
            WebNavId.CALENDARIO -> vm.navigateTo(AppDestination.AUDITOR, 2)
        }
        if (!usePermanentSidebar && drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }

    val sidebarContent: @Composable () -> Unit = {
        EscudoSidebarContent(
            activeNav = activeWebNav,
            isDark = isDark,
            sipresCount = sipresAll.size.takeIf { it > 0 } ?: 409,
            radarCount = loanAppsAll.size.takeIf { it > 0 } ?: 399,
            comparedCount = comparedEntities.size,
            showCloseButton = !usePermanentSidebar,
            fontScaleMultiplier = fontScaleMultiplier,
            onFontScaleChange = onFontScaleChange,
            highContrast = highContrast,
            onToggleHighContrast = onToggleHighContrast,
            onSelectNav = navigateFromWebNav,
            onClose = { scope.launch { drawerState.close() } },
            onOpenComparator = {
                if (!usePermanentSidebar) scope.launch { drawerState.close() }
                showComparatorModal = true
            },
            onShowLegal = {
                if (!usePermanentSidebar) scope.launch { drawerState.close() }
                showLegalDialog = true
            }
        )
    }

    val mainContent: @Composable () -> Unit = {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                EscudoWebTopBar(
                    breadcrumbTitle = breadcrumbTitle(activeWebNav),
                    isDark = isDark,
                    highContrast = highContrast,
                    comparedCount = comparedEntities.size,
                    showMenuButton = !usePermanentSidebar,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onSearchClick = { showGlobalSearch = true },
                    onComparatorClick = { showComparatorModal = true },
                    onToggleHighContrast = onToggleHighContrast,
                    onToggleTheme = { vm.toggleDarkTheme(isDark) },
                    onPanicClick = { showPanicConfirm = true }
                )
            },
            bottomBar = {
                // Exact replica of web #mobile-bottom-nav (7 tabs on mobile/tablet!)
                if (!usePermanentSidebar) {
                    EscudoWebMobileBottomNav(
                        activeNav = activeWebNav,
                        onSelectNav = navigateFromWebNav
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = LegalGold)
                    }
                } else {
                    when (currentTab) {
                        AppDestination.HOME -> HomeScreen(
                            sipresList = sipresAll,
                            loanApps = loanAppsAll,
                            vaultCount = vaultItems.size,
                            onNavigate = { dest, sub -> vm.navigateTo(dest, sub) },
                            onOpenSipresSearch = { q ->
                                vm.updateSipresQuery(q)
                                vm.navigateTo(AppDestination.SIPRES)
                            },
                            onOpenRadarSearch = { q ->
                                vm.updateRadarQuery(q)
                                vm.navigateTo(AppDestination.RADAR)
                            },
                            onShowLegalDialog = { showLegalDialog = true },
                            onRequestPanicWipe = { showPanicConfirm = true },
                            onOpenVaultModal = { vm.navigateTo(AppDestination.ESCRITOS, 2) },
                            onShowToast = showToast
                        )

                        AppDestination.SIPRES -> SipresScreen(
                            entities = filteredSipres,
                            totalCount = sipresAll.size,
                            query = sipresQuery,
                            sectors = sipresSectors,
                            selectedSector = sipresSectorFilter,
                            onlyActive = sipresOnlyActive,
                            onQueryChange = vm::updateSipresQuery,
                            onSectorSelected = vm::updateSipresSector,
                            onToggleOnlyActive = vm::toggleSipresOnlyActive,
                            onStartComplaint = vm::startComplaintForSipres,
                            comparedEntities = comparedEntities,
                            onToggleCompare = toggleCompareEntity,
                            onOpenComparator = { showComparatorModal = true },
                            onStartReusComplaint = {
                                vm.updateDraft {
                                    it.copy(
                                        procedureId = LegalProcedureType.REUS.id,
                                        causa = "Oposición a llamadas publicitarias y telemarketing financiero (REUS)",
                                        pretension = "Inscripción y bloqueo publicitario inmediato por 2 años conforme al Art. 8 LPDUSF."
                                    )
                                }
                                vm.navigateTo(AppDestination.ESCRITOS, 0)
                                showToast("Escrito REUS preconfigurado.")
                            }
                        )

                        AppDestination.RADAR -> RadarScreen(
                            apps = filteredLoanApps,
                            allAppsCount = loanAppsAll.size,
                            unregulatedCount = unregulatedAppsCount,
                            totalReports = totalLoanReports,
                            query = radarQuery,
                            selectedFilter = radarFilter,
                            onQueryChange = vm::updateRadarQuery,
                            onFilterChange = vm::updateRadarFilter,
                            onStartComplaintForApp = vm::startComplaintForLoanApp,
                            onStartGeneralDenuncia = {
                                vm.updateDraft {
                                    it.copy(
                                        procedureId = LegalProcedureType.MP_088.id,
                                        causa = "Cobranza extrajudicial ilícita y extorsión digital por app montadeudas"
                                    )
                                }
                                vm.navigateTo(AppDestination.ESCRITOS, 0)
                            },
                            onStartRedecoComplaint = {
                                vm.updateDraft {
                                    it.copy(
                                        procedureId = LegalProcedureType.REDECO.id,
                                        causa = "Acoso y malas prácticas de despacho de cobranza (REDECO)"
                                    )
                                }
                                vm.navigateTo(AppDestination.ESCRITOS, 0)
                            },
                            onShowToast = showToast
                        )

                        AppDestination.AUDITOR -> AuditorScreen(
                            subTab = auditorSubTab,
                            onSubTabChange = vm::setAuditorSubTab,
                            creditState = creditState,
                            creditResult = creditResult,
                            moratoriosResult = moratoriosResult,
                            calendarState = calendarState,
                            calendarRoadmap = calendarRoadmap,
                            onUpdateCredit = vm::updateCreditState,
                            onUpdateCalendar = vm::updateCalendarState,
                            onStartComplaintFromCredit = { diagText ->
                                vm.updateDraft {
                                    it.copy(
                                        procedureId = LegalProcedureType.CONDUSEF.id,
                                        causa = "Cobro abusivo de intereses / discrepancia en CAT real",
                                        narrativaHechos = diagText
                                    )
                                }
                                vm.navigateTo(AppDestination.ESCRITOS, 0)
                                showToast("Diagnóstico de crédito cargado en Quejas PDF.")
                            },
                            onOpenForense = { vm.navigateTo(AppDestination.ESCRITOS, 1) },
                            onShowToast = showToast
                        )

                        AppDestination.ESCRITOS -> EscritosScreen(
                            subTab = escritosSubTab,
                            onSubTabChange = vm::setEscritosSubTab,
                            draft = draft,
                            curpResult = curpResult,
                            sipresAll = sipresAll,
                            generatedPdf = generatedPdf,
                            isGeneratingPdf = isGeneratingPdf,
                            fraudCatalog = fraudCatalog,
                            forenseTab = forenseTab,
                            forenseInput = forenseInput,
                            forenseUrlInput = forenseUrlInput,
                            forenseEmlInput = forenseEmlInput,
                            forenseOcrText = forenseOcrText,
                            forenseImageMeta = forenseImageMeta,
                            isScanningMedia = isScanningMedia,
                            scanStatusLabel = scanStatusLabel,
                            shareOriginBanner = shareOriginBanner,
                            forenseResult = forenseResult,
                            vaultItems = vaultItems,
                            onUpdateDraft = vm::updateDraft,
                            onGeneratePdf = vm::generatePdf,
                            onForenseTabChange = vm::setForenseTab,
                            onForenseInputChange = vm::updateForenseInput,
                            onForenseUrlChange = vm::updateForenseUrlInput,
                            onForenseEmlChange = vm::updateForenseEmlInput,
                            onForenseOcrTextChange = vm::updateForenseOcrText,
                            onDismissShareBanner = vm::dismissShareBanner,
                            onRunForense = vm::runForenseAnalysis,
                            onRunUrlAnalysis = vm::runUrlAnalysis,
                            onRunEmlAnalysis = vm::runEmlAnalysis,
                            onLoadSamplePhishingEml = vm::loadSamplePhishingEml,
                            onLoadSampleLegitEml = vm::loadSampleLegitEml,
                            onAnalyzeImageUri = vm::analyzeImageUri,
                            onReanalyzeOcrText = vm::reanalyzeOcrText,
                            onAnalyzeEmlUri = vm::analyzeEmlUri,
                            onApplyForense = vm::requestApplyForenseToComplaint,
                            onSaveToVault = vm::saveDraftToVault,
                            onLoadFromVault = vm::loadDraftFromVault,
                            onDeleteVaultItem = vm::deleteVaultItem,
                            onRequestPanicWipe = { showPanicConfirm = true },
                            onOpenCalendar = { vm.navigateTo(AppDestination.AUDITOR, 2) },
                            onShowToast = showToast
                        )
                    }
                }
            }
        }
    }

    if (usePermanentSidebar) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    modifier = Modifier.width(284.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    sidebarContent()
                }
            }
        ) {
            mainContent()
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(304.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface
                ) {
                    sidebarContent()
                }
            }
        ) {
            mainContent()
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            sipresList = sipresAll,
            loanApps = loanAppsAll,
            onDismiss = { showGlobalSearch = false },
            onSelectSipres = { name ->
                showGlobalSearch = false
                vm.updateSipresQuery(name)
                vm.navigateTo(AppDestination.SIPRES)
            },
            onSelectRadar = { name ->
                showGlobalSearch = false
                vm.updateRadarQuery(name)
                vm.navigateTo(AppDestination.RADAR)
            }
        )
    }

    if (showComparatorModal) {
        EntityComparatorDialog(
            compared = comparedEntities,
            allEntities = sipresAll,
            onToggle = toggleCompareEntity,
            onClear = { comparedEntities.clear() },
            onDismiss = { showComparatorModal = false }
        )
    }

    if (showLegalDialog) {
        SafeHarborLegalDialog(onDismiss = { showLegalDialog = false })
    }

    if (showPanicConfirm) {
        AlertDialog(
            onDismissRequest = { showPanicConfirm = false },
            icon = { Icon(Icons.Rounded.DeleteForever, null, tint = AlertCrimson) },
            title = { Text("¿Ejecutar Salida Rápida / Borrado?") },
            text = {
                Text(
                    "Se eliminarán inmediatamente todos tus borradores de escritos, PDFs generados en caché y expedientes cifrados de la bóveda local.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.executePanicWipe()
                        comparedEntities.clear()
                        showPanicConfirm = false
                    },
                    modifier = Modifier.testTag("confirm_panic_wipe_btn")
                ) {
                    Text("Eliminar todo", color = AlertCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPanicConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    pendingPrefillResult?.let { pending ->
        AlertDialog(
            onDismissRequest = vm::dismissPrefillConfirm,
            icon = { Icon(Icons.Rounded.Description, null, tint = LegalGold) },
            title = { Text("Ya tienes un borrador de queja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tu formulario de reclamación ya contiene datos capturados. ¿Cómo deseas incorporar el dictamen \"${pending.title}\"?",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Conservar y anexar: mantiene tu nombre, CURP, entidad y monto actuales, y añade la evidencia al relato de hechos.\n• Reemplazar caso: actualiza vía procesal, causa y entidad según el análisis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { vm.applyForenseToComplaint(pending, preserveExisting = false) }) {
                        Text("Reemplazar", color = AlertCrimson)
                    }
                    TextButton(onClick = { vm.applyForenseToComplaint(pending, preserveExisting = true) }) {
                        Text("Conservar y anexar", color = LegalGold, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissPrefillConfirm) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun EscudoWebTopBar(
    breadcrumbTitle: String,
    isDark: Boolean,
    highContrast: Boolean,
    comparedCount: Int,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onComparatorClick: () -> Unit,
    onToggleHighContrast: () -> Unit,
    onToggleTheme: () -> Unit,
    onPanicClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showMenuButton) {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.size(38.dp).testTag("topbar_menu_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú de navegación",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }

                // Breadcrumb: Plataforma Cívica > Sección actual
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Cívica",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = breadcrumbTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Global Search button
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onSearchClick)
                        .testTag("topbar_search_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Search, "Buscar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Text("Buscar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Comparator shortcut when items selected
                if (comparedCount > 0) {
                    Surface(
                        color = LegalGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(onClick = onComparatorClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, "Comparar", tint = LegalGold, modifier = Modifier.size(14.dp))
                            Text("$comparedCount", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LegalGold)
                        }
                    }
                }

                // Contraste AAA button (matching web header!)
                Surface(
                    color = if (highContrast) LegalGold.copy(alpha = 0.18f) else Color.Transparent,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, if (highContrast) LegalGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onToggleHighContrast)
                        .testTag("topbar_contrast_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Contrast, "Contraste AAA", tint = LegalGold, modifier = Modifier.size(14.dp))
                        Text("AAA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                // Theme Toggle
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.size(36.dp).testTag("topbar_theme_btn")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = if (isDark) LegalGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Salida Rápida button (matching web rose pill!)
                Surface(
                    color = AlertRose.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AlertRose.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onPanicClick)
                        .testTag("topbar_panic_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = stringResource(R.string.cd_panic_wipe),
                        tint = AlertRose,
                        modifier = Modifier.padding(7.dp).size(17.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun EscudoWebMobileBottomNav(
    activeNav: WebNavId,
    onSelectNav: (WebNavId) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WebNavId.entries.forEach { nav ->
                    val selected = activeNav == nav
                    val fg = if (selected) LegalGold else MaterialTheme.colorScheme.onSurfaceVariant
                    val bg = if (selected) LegalGold.copy(alpha = 0.12f) else Color.Transparent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable { onSelectNav(nav) }
                            .padding(vertical = 5.dp, horizontal = 2.dp)
                            .testTag("mobile_nav_${nav.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = nav.icon,
                            contentDescription = nav.mobileLabel,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = nav.mobileLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EscudoSidebarContent(
    activeNav: WebNavId,
    isDark: Boolean,
    sipresCount: Int,
    radarCount: Int,
    comparedCount: Int,
    showCloseButton: Boolean,
    fontScaleMultiplier: Float,
    onFontScaleChange: (Float) -> Unit,
    highContrast: Boolean,
    onToggleHighContrast: () -> Unit,
    onSelectNav: (WebNavId) -> Unit,
    onClose: () -> Unit,
    onOpenComparator: () -> Unit,
    onShowLegal: () -> Unit
) {
    Column(modifier = Modifier.fillMaxHeight().fillMaxWidth()) {
        // Brand Header (exact web sidebar top: dark rounded-xl shield square + serif Escudo Financiero + PRO • LEGALTECH)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(SlateInk, LegalNavy)))
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.45f)),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = LegalGold, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Escudo Financiero",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "PRO • LEGALTECH",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = LegalGold,
                    maxLines = 1
                )
            }
            if (showCloseButton) {
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar menú", modifier = Modifier.size(18.dp))
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Grouped Navigation Scroll Area
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Portada Principal
            SidebarNavItem(
                title = "Inicio / Quiénes Somos",
                subtitle = "Visión, misión y problemática",
                selected = activeNav == WebNavId.NOSOTROS,
                isDark = isDark,
                leadingLogo = true,
                icon = null,
                badgeText = null,
                badgeBg = Color.Transparent,
                badgeFg = Color.Transparent,
                testTag = "nav_home",
                onClick = { onSelectNav(WebNavId.NOSOTROS) }
            )

            // Bloque 1
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WebBlockHeader(
                    label = "1. Verificar y Prevenir",
                    dotColor = LegalGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
                SidebarNavItem(
                    title = "Consultar Institución",
                    subtitle = "Bancos, Fintech y SOFIPOs",
                    selected = activeNav == WebNavId.DIRECTORIO,
                    isDark = isDark,
                    icon = Icons.Rounded.AccountBalance,
                    badgeText = "$sipresCount",
                    badgeBg = MaterialTheme.colorScheme.surfaceVariant,
                    badgeFg = MaterialTheme.colorScheme.onSurfaceVariant,
                    testTag = "nav_sipres",
                    onClick = { onSelectNav(WebNavId.DIRECTORIO) }
                )
                SidebarNavItem(
                    title = "Radar Comunitario",
                    subtitle = "Apps montadeudas y alertas",
                    selected = activeNav == WebNavId.RADAR,
                    isDark = isDark,
                    icon = Icons.Rounded.PhonelinkErase,
                    badgeText = "$radarCount",
                    badgeBg = AlertRose.copy(alpha = 0.14f),
                    badgeFg = if (isDark) AlertRoseSoft else AlertRose,
                    testTag = "nav_radar",
                    onClick = { onSelectNav(WebNavId.RADAR) }
                )
            }

            // Bloque 2
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WebBlockHeader(
                    label = "2. Analizar y Calcular",
                    dotColor = LegalEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
                SidebarNavItem(
                    title = "Medidor de Crédito",
                    subtitle = "CAT real e intereses México",
                    selected = activeNav == WebNavId.CREDITO,
                    isDark = isDark,
                    icon = Icons.Rounded.Speed,
                    badgeText = "CAT",
                    badgeBg = LegalEmerald.copy(alpha = 0.14f),
                    badgeFg = LegalEmerald,
                    testTag = "nav_auditor",
                    onClick = { onSelectNav(WebNavId.CREDITO) }
                )
                SidebarNavItem(
                    title = "Laboratorio Heurístico",
                    subtitle = "SMS, capturas, links y CLABE",
                    selected = activeNav == WebNavId.FORENSE,
                    isDark = isDark,
                    icon = Icons.Rounded.Memory,
                    badgeText = "IA",
                    badgeBg = InfoIndigo.copy(alpha = 0.14f),
                    badgeFg = if (isDark) InfoIndigoBright else InfoIndigo,
                    testTag = "nav_forense",
                    onClick = { onSelectNav(WebNavId.FORENSE) }
                )
            }

            // Bloque 3
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WebBlockHeader(
                    label = "3. Defenderte y Seguir",
                    dotColor = InfoIndigo,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
                SidebarNavItem(
                    title = "Crear Reclamación",
                    subtitle = "Queja CONDUSEF / REDECO PDF",
                    selected = activeNav == WebNavId.QUEJAS,
                    isDark = isDark,
                    icon = Icons.Rounded.Description,
                    badgeText = "PDF",
                    badgeBg = LegalGold.copy(alpha = 0.16f),
                    badgeFg = LegalGold,
                    testTag = "nav_escritos",
                    onClick = { onSelectNav(WebNavId.QUEJAS) }
                )
                SidebarNavItem(
                    title = "Plazos & Calendario",
                    subtitle = "Plazos CNBV, fases y prescripción",
                    selected = activeNav == WebNavId.CALENDARIO,
                    isDark = isDark,
                    icon = Icons.Rounded.CalendarMonth,
                    iconTint = LegalGold,
                    badgeText = "5–30D",
                    badgeBg = LegalEmerald.copy(alpha = 0.14f),
                    badgeFg = LegalEmerald,
                    testTag = "nav_calendario",
                    onClick = { onSelectNav(WebNavId.CALENDARIO) }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Herramientas y Lectura (matching web mobile drawer extra tools)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "HERRAMIENTAS Y LECTURA",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenComparator)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, tint = LegalGold, modifier = Modifier.size(16.dp))
                            Text("Comparador de Entidades", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                        }
                        Text(
                            if (comparedCount > 0) "$comparedCount/3" else "Máx. 3",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (comparedCount > 0) LegalGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tamaño de Texto", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("A-" to 0.90f, "A" to 1.0f, "A+" to 1.15f).forEach { (label, scale) ->
                                val active = abs(fontScaleMultiplier - scale) < 0.02f
                                Surface(
                                    color = if (active) LegalGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (active) LegalGold else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onFontScaleChange(scale) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) LegalGold else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = if (highContrast) LegalGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (highContrast) LegalGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleHighContrast)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Contrast, null, tint = LegalGold, modifier = Modifier.size(16.dp))
                            Text("Contraste AAA", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                        }
                        Text(if (highContrast) "ACTIVO" else "Normal", style = MaterialTheme.typography.labelSmall, color = LegalGold)
                    }
                }
            }
        }

        // Exact Web Sidebar Footer Card (Bases Indexadas / Motor PDF / PWA Local / Aviso Legal)
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bases Indexadas:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("100% Local", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LegalEmerald)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Motor PDF:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Vectorial", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(modifier = Modifier.size(6.dp).background(LegalEmerald, CircleShape))
                            Text("App Local", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LegalEmerald)
                        }
                        WebMonoBadge("Validación", LegalEmerald.copy(alpha = 0.12f), LegalEmerald)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onShowLegal)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Balance, null, tint = LegalGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Aviso Legal & Safe Harbor",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    title: String,
    subtitle: String,
    selected: Boolean,
    isDark: Boolean,
    icon: ImageVector?,
    iconTint: Color? = null,
    leadingLogo: Boolean = false,
    badgeText: String?,
    badgeBg: Color,
    badgeFg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val activeBg = if (isDark) ObsidianElevated else SlateHover
    val bgColor = if (selected) activeBg else Color.Transparent
    val barColor = if (selected) LegalGold else Color.Transparent
    val contentTint = when {
        iconTint != null -> iconTint
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(44.dp)
                .background(barColor)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leadingLogo) {
                EscudoShieldLogo(modifier = Modifier.size(26.dp))
            } else if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = contentTint, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold),
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badgeText.isNullOrBlank()) {
                WebMonoBadge(text = badgeText, containerColor = badgeBg, contentColor = badgeFg)
            }
        }
    }
}

@Composable
private fun EntityComparatorDialog(
    compared: List<SipresEntity>,
    allEntities: List<SipresEntity>,
    onToggle: (SipresEntity) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var addQuery by remember { mutableStateOf("") }
    val addMatches = remember(addQuery, allEntities, compared) {
        val norm = EscudoRepository.normalizeText(addQuery)
        if (norm.length < 2) emptyList()
        else allEntities.filter { ent ->
            compared.none { it.f == ent.f && it.s == ent.s } &&
                (EscudoRepository.normalizeText(ent.displayName).contains(norm) || ent.f.contains(norm))
        }.take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, tint = LegalGold)
                Text("Comparador SIPRES (${compared.size}/3)", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (compared.size < 3) {
                    EscudoSearchField(
                        query = addQuery,
                        onQueryChange = { addQuery = it },
                        placeholder = "Agregar institución (ej. BBVA, Nu, Klar)...",
                        testTag = "comparator_add_input"
                    )
                    addMatches.forEach { ent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onToggle(ent)
                                    addQuery = ""
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${ent.displayName} (#${ent.f})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text("+ Agregar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = LegalGold)
                        }
                    }
                }

                if (compared.isEmpty()) {
                    Text(
                        text = "Selecciona hasta 3 instituciones desde el Directorio SIPRES o el buscador arriba para comparar su folio, garantía IPAB, UNE y cobertura REDECO/REUS lado a lado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        compared.forEach { ent ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.width(178.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        WebMonoBadge("#${ent.f}", LegalGold.copy(alpha = 0.16f), LegalGold)
                                        IconButton(onClick = { onToggle(ent) }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Rounded.Close, "Quitar", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(ent.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 2)
                                    HorizontalDivider()
                                    Text("Estatus: ${if (ent.activa) ent.r else "Histórica"}", style = MaterialTheme.typography.bodySmall)
                                    Text("Sector: ${ent.t}", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    Text(
                                        "IPAB: ${if (ent.garantiaDepositos?.aplicaIpab == true) "Sí (400k UDIS)" else ent.garantiaDepositos?.fondoAlterno?.ifBlank { "No aplica" } ?: "No aplica"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text("Queja en línea: ${if (ent.quejaElectronicaHabilitada) "Sí" else "No"}", style = MaterialTheme.typography.bodySmall)
                                    Text("REDECO: ${if (ent.redecoSujeto) "Sí" else "No"} • REUS: ${if (ent.reusAplica) "Sí" else "No"}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        dismissButton = {
            if (compared.isNotEmpty()) {
                TextButton(onClick = onClear) { Text("Limpiar", color = AlertCrimson) }
            }
        }
    )
}

@Composable
private fun GlobalSearchDialog(
    sipresList: List<SipresEntity>,
    loanApps: List<LoanAppRecord>,
    onDismiss: () -> Unit,
    onSelectSipres: (String) -> Unit,
    onSelectRadar: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val norm = remember(query) { EscudoRepository.normalizeText(query) }
    val sipresMatches = remember(norm, sipresList) {
        if (norm.length < 2) emptyList()
        else sipresList.filter {
            EscudoRepository.normalizeText(it.displayName).contains(norm) ||
                EscudoRepository.normalizeText(it.s).contains(norm) ||
                it.f.contains(norm)
        }.take(5)
    }
    val radarMatches = remember(norm, loanApps) {
        if (norm.length < 2) emptyList()
        else loanApps.filter { EscudoRepository.normalizeText(it.app).contains(norm) }.take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Search, null, tint = LegalGold)
                Text("Búsqueda Global", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EscudoSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Banco, folio SIPRES o app montadeudas...",
                    testTag = "global_search_modal_input"
                )
                if (norm.length < 2) {
                    Text(
                        text = "Escribe al menos 2 caracteres para buscar en las ${sipresList.size} entidades SIPRES y ${loanApps.size} apps del Radar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (sipresMatches.isEmpty() && radarMatches.isEmpty()) {
                    Text("Sin coincidencias para \"$query\".", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (sipresMatches.isNotEmpty()) {
                            item { Text("SIPRES", style = MaterialTheme.typography.labelSmall, color = LegalEmerald) }
                            items(sipresMatches, key = { "s_${it.f}_${it.s}" }) { ent ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSipres(ent.displayName) }
                                        .padding(vertical = 7.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(ent.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Folio #${ent.f}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        text = if (ent.isRegulated) "REGULADA" else ent.r,
                                        containerColor = LegalEmerald.copy(alpha = 0.14f),
                                        contentColor = LegalEmerald
                                    )
                                }
                            }
                        }
                        if (radarMatches.isNotEmpty()) {
                            item { Text("RADAR APPS", style = MaterialTheme.typography.labelSmall, color = AlertCrimson, modifier = Modifier.padding(top = 4.dp)) }
                            items(radarMatches, key = { "r_${it.num}" }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectRadar(app.app) }
                                        .padding(vertical = 7.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(app.app, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${formatNumber(app.reportes)} reportes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        text = app.riskLabel,
                                        containerColor = AlertCrimson.copy(alpha = 0.12f),
                                        contentColor = AlertCrimson
                                    )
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
