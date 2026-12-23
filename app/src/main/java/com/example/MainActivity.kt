package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.SafeHarborLegalDialog
import com.example.ui.screens.AuditorScreen
import com.example.ui.screens.EscritosScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SipresScreen
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.EscudoTheme
import com.example.ui.theme.LegalGold
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.EscudoViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            val vm: EscudoViewModel = viewModel()
            val darkPref by vm.darkThemePreference.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = darkPref ?: systemDark

            EscudoTheme(darkThemeOverride = darkPref) {
                EscudoAppRoot(
                    vm = vm,
                    isDark = isDark,
                    useNavRail = useNavRail
                )
            }
        }
    }
}

private fun destinationIcon(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.HOME -> Icons.Rounded.Home
    AppDestination.SIPRES -> Icons.Rounded.AccountBalance
    AppDestination.RADAR -> Icons.Rounded.PhonelinkErase
    AppDestination.AUDITOR -> Icons.Rounded.Calculate
    AppDestination.ESCRITOS -> Icons.Rounded.Description
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EscudoAppRoot(
    vm: EscudoViewModel,
    isDark: Boolean,
    useNavRail: Boolean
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
    val forenseInput by vm.forenseInput.collectAsStateWithLifecycle()
    val forenseResult by vm.forenseResult.collectAsStateWithLifecycle()
    val vaultItems by vm.vaultItems.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showPanicConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeSnackbar()
        }
    }

    BackHandler(enabled = currentTab != AppDestination.HOME) {
        vm.navigateTo(AppDestination.HOME)
    }

    val unregulatedAppsCount = remember(loanAppsAll) { loanAppsAll.count { !it.isRegisteredCondusef } }
    val totalLoanReports = remember(loanAppsAll) { loanAppsAll.sumOf { it.reportes } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = LegalGold
                        )
                        Text(
                            text = "  ${stringResource(R.string.app_name)}",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showLegalDialog = true },
                        modifier = Modifier.testTag("topbar_legal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = stringResource(R.string.cd_open_legal)
                        )
                    }
                    IconButton(
                        onClick = { vm.toggleDarkTheme(isDark) },
                        modifier = Modifier.testTag("topbar_theme_btn")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme)
                        )
                    }
                    IconButton(
                        onClick = { showPanicConfirm = true },
                        modifier = Modifier.testTag("topbar_panic_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = stringResource(R.string.cd_panic_wipe),
                            tint = AlertCrimson
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (!useNavRail) {
                NavigationBar {
                    AppDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentTab == dest,
                            onClick = { vm.navigateTo(dest) },
                            icon = { Icon(destinationIcon(dest), contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail) {
                NavigationRail {
                    AppDestination.entries.forEach { dest ->
                        NavigationRailItem(
                            selected = currentTab == dest,
                            onClick = { vm.navigateTo(dest) },
                            icon = { Icon(destinationIcon(dest), contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) },
                            modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                        )
                    }
                }
            }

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
                        onRequestPanicWipe = { showPanicConfirm = true }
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
                        onStartComplaint = vm::startComplaintForSipres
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
                        onStartComplaintForApp = vm::startComplaintForLoanApp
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
                        onUpdateCalendar = vm::updateCalendarState
                    )

                    AppDestination.ESCRITOS -> EscritosScreen(
                        subTab = escritosSubTab,
                        onSubTabChange = vm::setEscritosSubTab,
                        draft = draft,
                        curpResult = curpResult,
                        sipresAll = sipresAll,
                        generatedPdf = generatedPdf,
                        isGeneratingPdf = isGeneratingPdf,
                        forenseInput = forenseInput,
                        forenseResult = forenseResult,
                        vaultItems = vaultItems,
                        onUpdateDraft = vm::updateDraft,
                        onGeneratePdf = vm::generatePdf,
                        onForenseInputChange = vm::updateForenseInput,
                        onRunForense = vm::runForenseAnalysis,
                        onApplyForense = vm::applyForenseToComplaint,
                        onSaveToVault = vm::saveDraftToVault,
                        onLoadFromVault = vm::loadDraftFromVault,
                        onDeleteVaultItem = vm::deleteVaultItem,
                        onRequestPanicWipe = { showPanicConfirm = true }
                    )
                }
            }
        }
    }

    if (showLegalDialog) {
        SafeHarborLegalDialog(onDismiss = { showLegalDialog = false })
    }

    if (showPanicConfirm) {
        AlertDialog(
            onDismissRequest = { showPanicConfirm = false },
            icon = { Icon(Icons.Rounded.DeleteForever, null, tint = AlertCrimson) },
            title = { Text("¿Ejecutar Borrado de Emergencia?") },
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
}
