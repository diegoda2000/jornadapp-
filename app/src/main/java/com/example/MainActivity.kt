package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.JornadappRepository
import com.example.domain.WorkDate
import com.example.ui.DashboardSubView
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.CalendarDashboardScreen
import com.example.ui.screens.ContractConfigScreen
import com.example.ui.screens.FiniquitoSimulatorScreen
import com.example.ui.screens.PayslipComparatorScreen
import com.example.ui.screens.PayslipReviewScreen
import com.example.ui.screens.WorkerProfileScreen
import com.example.ui.theme.JornadappTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(JornadappRepository.getInstance(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JornadappTheme {
                JornadappApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun JornadappApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val dashboard = uiState as? MainUiState.Dashboard ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.exportMonthlyPdf(context, uri, dashboard.config, dashboard.summary)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val dashboard = uiState as? MainUiState.Dashboard ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.exportMonthlyCsv(context, uri, dashboard.config, dashboard.summary)
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val dashboard = uiState as? MainUiState.Dashboard ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.exportJsonBackup(
                context = context,
                uri = uri,
                config = dashboard.config,
                dailyInputs = dashboard.dailyInputsByEpochDay,
                savedPayslips = dashboard.savedPayslips
            )
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importJsonBackup(context, uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowOutOfContractMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.out_of_contract_warning, event.validityRange)
                    )
                }
                is UiEvent.ShowInfoMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val state = uiState) {
            is MainUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is MainUiState.Onboarding -> {
                ContractConfigScreen(
                    formState = state.formState,
                    irpfPreview = state.irpfPreview,
                    isOnboarding = true,
                    onContractTypeSelected = { viewModel.updateFormContractType(true, it) },
                    onStartDateSelected = { viewModel.updateFormStartDate(true, it) },
                    onEndDateSelected = { viewModel.updateFormEndDate(true, it) },
                    onPagasSelected = { viewModel.updateFormPagas(true, it) },
                    onDailyHoursChanged = { viewModel.updateFormDailyHours(true, it) },
                    onNormalRateChanged = { viewModel.updateFormNormalRate(true, it) },
                    onExtraRateChanged = { viewModel.updateFormExtraRate(true, it) },
                    onHasFixedBonusChanged = { viewModel.updateFormHasFixedProductionBonus(true, it) },
                    onFixedBonusChanged = { viewModel.updateFormFixedProductionBonus(true, it) },
                    onOvertimeHandlingModeSelected = { viewModel.updateFormOvertimeHandlingMode(true, it) },
                    onMonthlyOvertimeCapChanged = { viewModel.updateFormMonthlyOvertimeCap(true, it) },
                    onShiftRegimeSelected = { viewModel.updateFormShiftRegime(true, it) },
                    onInitialShiftSelected = { viewModel.updateFormInitialShift(true, it) },
                    onMorningStartChanged = { viewModel.updateFormMorningStart(true, it) },
                    onMorningEndChanged = { viewModel.updateFormMorningEnd(true, it) },
                    onAfternoonStartChanged = { viewModel.updateFormAfternoonStart(true, it) },
                    onAfternoonEndChanged = { viewModel.updateFormAfternoonEnd(true, it) },
                    onNightStartChanged = { viewModel.updateFormNightStart(true, it) },
                    onNightEndChanged = { viewModel.updateFormNightEnd(true, it) },
                    onNightWindowStartChanged = { viewModel.updateFormNightWindowStart(true, it) },
                    onNightWindowEndChanged = { viewModel.updateFormNightWindowEnd(true, it) },
                    onNightBonusModeSelected = { viewModel.updateFormNightBonusMode(true, it) },
                    onNightBonusValueChanged = { viewModel.updateFormNightBonusValue(true, it) },
                    onSsModalitySelected = { viewModel.updateFormSsModality(true, it) },
                    onSsCcChanged = { viewModel.updateFormSsCc(true, it) },
                    onSsUnemploymentChanged = { viewModel.updateFormSsUnemployment(true, it) },
                    onSsFpChanged = { viewModel.updateFormSsFp(true, it) },
                    onSsMeiChanged = { viewModel.updateFormSsMei(true, it) },
                    onOvertimeSsTypeSelected = { viewModel.updateFormOvertimeSsType(true, it) },
                    onHasExemptAllowancesChanged = { viewModel.updateFormHasExemptAllowances(true, it) },
                    onMonthlyExemptAllowanceChanged = { viewModel.updateFormMonthlyExemptAllowance(true, it) },
                    onAutoIrpfChanged = { viewModel.updateFormAutoIrpf(true, it) },
                    onFamilySituationSelected = { viewModel.updateFormFamilySituation(true, it) },
                    onIrpfChanged = { viewModel.updateFormIrpf(true, it) },
                    onSubmit = { viewModel.submitContractForm(isOnboarding = true) }
                )
            }

            is MainUiState.Dashboard -> {
                when {
                    state.isSettingsOpen -> {
                        ContractConfigScreen(
                            formState = state.settingsFormState,
                            irpfPreview = state.settingsIrpfPreview,
                            isOnboarding = false,
                            onContractTypeSelected = { viewModel.updateFormContractType(false, it) },
                            onStartDateSelected = { viewModel.updateFormStartDate(false, it) },
                            onEndDateSelected = { viewModel.updateFormEndDate(false, it) },
                            onPagasSelected = { viewModel.updateFormPagas(false, it) },
                            onDailyHoursChanged = { viewModel.updateFormDailyHours(false, it) },
                            onNormalRateChanged = { viewModel.updateFormNormalRate(false, it) },
                            onExtraRateChanged = { viewModel.updateFormExtraRate(false, it) },
                            onHasFixedBonusChanged = { viewModel.updateFormHasFixedProductionBonus(false, it) },
                            onFixedBonusChanged = { viewModel.updateFormFixedProductionBonus(false, it) },
                            onOvertimeHandlingModeSelected = { viewModel.updateFormOvertimeHandlingMode(false, it) },
                            onMonthlyOvertimeCapChanged = { viewModel.updateFormMonthlyOvertimeCap(false, it) },
                            onShiftRegimeSelected = { viewModel.updateFormShiftRegime(false, it) },
                            onInitialShiftSelected = { viewModel.updateFormInitialShift(false, it) },
                            onMorningStartChanged = { viewModel.updateFormMorningStart(false, it) },
                            onMorningEndChanged = { viewModel.updateFormMorningEnd(false, it) },
                            onAfternoonStartChanged = { viewModel.updateFormAfternoonStart(false, it) },
                            onAfternoonEndChanged = { viewModel.updateFormAfternoonEnd(false, it) },
                            onNightStartChanged = { viewModel.updateFormNightStart(false, it) },
                            onNightEndChanged = { viewModel.updateFormNightEnd(false, it) },
                            onNightWindowStartChanged = { viewModel.updateFormNightWindowStart(false, it) },
                            onNightWindowEndChanged = { viewModel.updateFormNightWindowEnd(false, it) },
                            onNightBonusModeSelected = { viewModel.updateFormNightBonusMode(false, it) },
                            onNightBonusValueChanged = { viewModel.updateFormNightBonusValue(false, it) },
                            onSsModalitySelected = { viewModel.updateFormSsModality(false, it) },
                            onSsCcChanged = { viewModel.updateFormSsCc(false, it) },
                            onSsUnemploymentChanged = { viewModel.updateFormSsUnemployment(false, it) },
                            onSsFpChanged = { viewModel.updateFormSsFp(false, it) },
                            onSsMeiChanged = { viewModel.updateFormSsMei(false, it) },
                            onOvertimeSsTypeSelected = { viewModel.updateFormOvertimeSsType(false, it) },
                            onHasExemptAllowancesChanged = { viewModel.updateFormHasExemptAllowances(false, it) },
                            onMonthlyExemptAllowanceChanged = { viewModel.updateFormMonthlyExemptAllowance(false, it) },
                            onAutoIrpfChanged = { viewModel.updateFormAutoIrpf(false, it) },
                            onFamilySituationSelected = { viewModel.updateFormFamilySituation(false, it) },
                            onIrpfChanged = { viewModel.updateFormIrpf(false, it) },
                            onSubmit = { viewModel.submitContractForm(isOnboarding = false) },
                            onNavigateBack = { viewModel.closeSettings() }
                        )
                    }

                    state.subView == DashboardSubView.PAYSLIP_REVIEW && state.payslipReviewState != null -> {
                        PayslipReviewScreen(
                            currentConfig = state.config,
                            currentEffectiveIrpfPercent = state.summary.irpfDetails.effectivePercent,
                            reviewState = state.payslipReviewState,
                            onUpdateReview = { transform -> viewModel.updateReview(transform) },
                            onApplyCalibration = { viewModel.applyPayslipCalibration(state.config) },
                            onNavigateBack = { viewModel.closePayslipReview() }
                        )
                    }

                    state.subView == DashboardSubView.PAYSLIP_COMPARATOR -> {
                        PayslipComparatorScreen(
                            config = state.config,
                            dailyInputsByEpochDay = state.dailyInputsByEpochDay,
                            savedPayslips = state.savedPayslips,
                            onDeletePayslip = { id -> viewModel.deleteSavedPayslip(id) },
                            onNavigateBack = { viewModel.closePayslipComparator() }
                        )
                    }

                    state.subView == DashboardSubView.FINIQUITO_SIMULATOR -> {
                        FiniquitoSimulatorScreen(
                            config = state.config,
                            dailyInputsByEpochDay = state.dailyInputsByEpochDay,
                            onNavigateBack = { viewModel.closeFiniquitoSimulator() }
                        )
                    }

                    state.subView == DashboardSubView.WORKER_PROFILE -> {
                        val today = WorkDate.today()
                        WorkerProfileScreen(
                            config = state.config,
                            summary = state.summary,
                            savedPayslipsCount = state.savedPayslips.size,
                            isScanningPayslip = state.isScanningPayslip,
                            snackbarHostState = snackbarHostState,
                            onPayslipDocumentSelected = { uri ->
                                viewModel.analyzePayslipDocument(context, uri, state.config)
                            },
                            onEditManually = { viewModel.openSettings(state.config) },
                            onOpenComparator = { viewModel.openPayslipComparator() },
                            onOpenFiniquito = { viewModel.openFiniquitoSimulator() },
                            onExportBackup = {
                                val fileName = "jornadapp_backup_${today.year}_${today.month}_${today.day}.json"
                                backupExportLauncher.launch(fileName)
                            },
                            onImportBackup = {
                                backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onNavigateBack = { viewModel.closeWorkerProfile() }
                        )
                    }

                    else -> {
                        CalendarDashboardScreen(
                            state = state,
                            snackbarHostState = snackbarHostState,
                            onPreviousMonth = { viewModel.previousMonth() },
                            onNextMonth = { viewModel.nextMonth() },
                            onJumpToCurrentMonth = { viewModel.goToCurrentMonth() },
                            onDayClick = { day -> viewModel.onDayClicked(day, state.config) },
                            onDismissDaySheet = { viewModel.dismissDayEditor() },
                            onQuickSaveHours = { date, hours, exempt, shift, nightHours ->
                                viewModel.saveDayLog(date, hours, exempt, shift, nightHours, closeAfter = false)
                            },
                            onSaveDayHours = { date, hours, exempt, shift, nightHours ->
                                viewModel.saveDayLog(date, hours, exempt, shift, nightHours, closeAfter = true)
                            },
                            onClearDayHours = { date -> viewModel.clearDayHours(date) },
                            onApplyBatchShiftTemplate = { dates, shift, hours ->
                                viewModel.applyBatchShiftTemplate(state.config, dates, shift, hours)
                            },
                            onTabSelected = { tab -> viewModel.selectSummaryTab(tab) },
                            onExportMonthlyPdf = {
                                val ym = state.summary.yearMonth
                                pdfExportLauncher.launch("jornadapp_parte_${ym.year}_${ym.month}.pdf")
                            },
                            onExportMonthlyCsv = {
                                val ym = state.summary.yearMonth
                                csvExportLauncher.launch("jornadapp_parte_${ym.year}_${ym.month}.csv")
                            },
                            onOpenProfile = { viewModel.openWorkerProfile() },
                            onOpenSettings = { viewModel.openSettings(state.config) }
                        )
                    }
                }
            }
        }
    }
}
