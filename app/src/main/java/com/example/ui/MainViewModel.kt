package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupSerializer
import com.example.data.JornadappBackupPayload
import com.example.data.JornadappRepository
import com.example.data.OfflinePayslipOcrEngine
import com.example.data.PayrollReportExporter
import com.example.domain.ContractConfig
import com.example.domain.ContractType
import com.example.domain.DailyWorkInput
import com.example.domain.DayBreakdown
import com.example.domain.FamilySituation
import com.example.domain.IrpfCalculationDetails
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.NightBonusMode
import com.example.domain.NightTimeUtils
import com.example.domain.OvertimeHandlingMode
import com.example.domain.OvertimeSsType
import com.example.domain.ParsedPayslipData
import com.example.domain.PayrollCalculator
import com.example.domain.PayslipParser
import com.example.domain.SavedPayslip
import com.example.domain.ShiftRegime
import com.example.domain.SsContractModality
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import com.example.domain.WorkYearMonth
import com.example.ui.util.formatHoursInput
import com.example.ui.util.parseSpanishDecimal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class SummaryTab {
    MONTHLY,
    WEEKLY
}

enum class DashboardSubView {
    CALENDAR,
    WORKER_PROFILE,
    PAYSLIP_REVIEW,
    PAYSLIP_COMPARATOR,
    FINIQUITO_SIMULATOR
}

data class PayslipReviewState(
    val sourceFileName: String = "",
    val parsed: ParsedPayslipData,
    val applyPagas: Boolean,
    val pagasCount: Int,
    val applySs: Boolean,
    val ssModality: SsContractModality,
    val ssCcText: String,
    val ssUnemploymentText: String,
    val ssFpText: String,
    val ssMeiText: String,
    val applyNormalRate: Boolean,
    val normalRateText: String,
    val applyExtraRate: Boolean,
    val extraRateText: String,
    val applyFixedBonus: Boolean,
    val fixedBonusText: String,
    val applyNightBonus: Boolean,
    val nightRateText: String,
    val applyIrpf: Boolean,
    val irpfText: String,
    val applyExempt: Boolean,
    val exemptText: String,
    val saveToComparator: Boolean = true,
    val payslipYear: Int,
    val payslipMonth: Int,
    val grossAmountText: String,
    val netAmountText: String,
    val irpfAmountText: String,
    val ssAmountText: String,
    val nightBonusAmountText: String,
    val overtimeAmountText: String,
    val validationError: String? = null
) {
    val selectedSsTotalPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) {
            (parseSpanishDecimal(ssCcText) ?: ssModality.defaultCcPercent) +
                (parseSpanishDecimal(ssUnemploymentText) ?: ssModality.defaultUnemploymentPercent) +
                (parseSpanishDecimal(ssFpText) ?: ssModality.defaultFpPercent) +
                (parseSpanishDecimal(ssMeiText) ?: ssModality.defaultMeiPercent)
        } else {
            ssModality.defaultTotalPercent
        }

    companion object {
        fun fromParsed(
            fileName: String,
            parsed: ParsedPayslipData,
            current: ContractConfig,
            fallbackMonth: WorkYearMonth
        ): PayslipReviewState {
            val pagasDiffers = parsed.pagasCount != current.pagasCount

            val detectedModality = parsed.inferredSsModality ?: current.ssModality
            val ccVal = parsed.ssCcPercent ?: detectedModality.defaultCcPercent
            val unempVal = parsed.ssUnemploymentPercent ?: detectedModality.defaultUnemploymentPercent
            val fpVal = parsed.ssFpPercent ?: detectedModality.defaultFpPercent
            val meiVal = parsed.ssMeiPercent ?: detectedModality.defaultMeiPercent
            val hasSsDetection = parsed.ssCcPercent != null ||
                parsed.ssUnemploymentPercent != null ||
                parsed.ssFpPercent != null ||
                parsed.ssMeiPercent != null
            val ssDiffers = hasSsDetection && (
                detectedModality != current.ssModality ||
                    kotlin.math.abs(ccVal - current.effectiveCcPercent) > 0.01 ||
                    kotlin.math.abs(unempVal - current.effectiveUnemploymentPercent) > 0.01 ||
                    kotlin.math.abs(fpVal - current.effectiveFpPercent) > 0.01 ||
                    kotlin.math.abs(meiVal - current.effectiveMeiPercent) > 0.01
                )

            val normalRateDetected = parsed.normalHourRate
            val normalRateDiffers = normalRateDetected != null &&
                kotlin.math.abs(normalRateDetected - current.normalHourRate) > 0.01

            val extraRateDetected = parsed.extraHourRate
            val extraRateDiffers = extraRateDetected != null &&
                kotlin.math.abs(extraRateDetected - current.extraHourRate) > 0.01

            val bonusDetected = parsed.fixedProductionBonus
            val bonusDiffers = bonusDetected != null &&
                kotlin.math.abs(bonusDetected - current.effectiveFixedBonus) > 0.01

            val nightRateDetected = parsed.nightHourlyBonusRate
            val nightRateDiffers = nightRateDetected != null &&
                kotlin.math.abs(nightRateDetected - current.effectiveNightHourlyRate) > 0.01

            val irpfDetected = parsed.irpfPercent
            val irpfDiffers = irpfDetected != null &&
                (current.autoIrpfEnabled || kotlin.math.abs(irpfDetected - current.irpfPercent) > 0.01)

            val exemptDetected = parsed.exemptAllowancesAmount
            val exemptDiffers = exemptDetected != null &&
                kotlin.math.abs(exemptDetected - current.effectiveMonthlyExemptAllowance) > 0.01

            return PayslipReviewState(
                sourceFileName = fileName,
                parsed = parsed,
                applyPagas = pagasDiffers,
                pagasCount = parsed.pagasCount,
                applySs = ssDiffers,
                ssModality = detectedModality,
                ssCcText = String.format(Locale.US, "%.2f", ccVal),
                ssUnemploymentText = String.format(Locale.US, "%.2f", unempVal),
                ssFpText = String.format(Locale.US, "%.2f", fpVal),
                ssMeiText = String.format(Locale.US, "%.2f", meiVal),
                applyNormalRate = normalRateDiffers,
                normalRateText = normalRateDetected?.let { formatHoursInput(it) }
                    ?: formatHoursInput(current.normalHourRate),
                applyExtraRate = extraRateDiffers,
                extraRateText = extraRateDetected?.let { formatHoursInput(it) }
                    ?: formatHoursInput(current.extraHourRate),
                applyFixedBonus = bonusDiffers,
                fixedBonusText = bonusDetected?.let { formatHoursInput(it) }
                    ?: if (current.effectiveFixedBonus > 0.0) formatHoursInput(current.effectiveFixedBonus) else "",
                applyNightBonus = nightRateDiffers,
                nightRateText = nightRateDetected?.let { formatHoursInput(it) }
                    ?: if (current.effectiveNightHourlyRate > 0.0) formatHoursInput(current.effectiveNightHourlyRate) else "",
                applyIrpf = irpfDiffers,
                irpfText = irpfDetected?.let { String.format(Locale.US, "%.2f", it) }
                    ?: formatHoursInput(current.irpfPercent),
                applyExempt = exemptDiffers,
                exemptText = exemptDetected?.let { formatHoursInput(it) }
                    ?: if (current.effectiveMonthlyExemptAllowance > 0.0) formatHoursInput(current.effectiveMonthlyExemptAllowance) else "",
                saveToComparator = true,
                payslipYear = parsed.detectedYear ?: fallbackMonth.year,
                payslipMonth = parsed.detectedMonth ?: fallbackMonth.month,
                grossAmountText = parsed.totalGrossAmount?.let { formatHoursInput(it) } ?: "",
                netAmountText = parsed.totalNetAmount?.let { formatHoursInput(it) } ?: "",
                irpfAmountText = parsed.irpfAmount?.let { formatHoursInput(it) } ?: "",
                ssAmountText = parsed.ssTotalAmount?.let { formatHoursInput(it) } ?: "",
                nightBonusAmountText = parsed.nightBonusAmount?.let { formatHoursInput(it) } ?: "",
                overtimeAmountText = parsed.overtimeAmount?.let { formatHoursInput(it) } ?: ""
            )
        }
    }
}

data class ContractFormState(
    val contractType: ContractType = ContractType.INDEFINIDO,
    val startDate: WorkDate? = WorkDate.today(),
    val endDate: WorkDate? = null,
    val pagasCount: Int = 12,
    val dailyHoursText: String = "8",
    val normalRateText: String = "",
    val extraRateText: String = "",
    val hasFixedProductionBonus: Boolean = false,
    val fixedProductionBonusText: String = "",
    val overtimeHandlingMode: OvertimeHandlingMode = OvertimeHandlingMode.ALL_OVERTIME,
    val monthlyOvertimeCapText: String = "6",
    val shiftRegime: ShiftRegime = ShiftRegime.SINGLE_MORNING,
    val initialShift: WorkShiftType = WorkShiftType.MORNING,
    val morningStartText: String = "06:00",
    val morningEndText: String = "14:00",
    val afternoonStartText: String = "14:00",
    val afternoonEndText: String = "22:00",
    val nightStartText: String = "22:00",
    val nightEndText: String = "06:00",
    val nightWindowStartText: String = "22:00",
    val nightWindowEndText: String = "06:00",
    val nightBonusMode: NightBonusMode = NightBonusMode.PERCENTAGE,
    val nightBonusValueText: String = "25",
    val autoIrpfEnabled: Boolean = true,
    val familySituation: FamilySituation = FamilySituation.SIN_HIJOS,
    val irpfText: String = "12",
    val ssModality: SsContractModality = SsContractModality.INDEFINIDO_FIJO_DISCONTINUO,
    val ssCcText: String = "4.70",
    val ssUnemploymentText: String = "1.55",
    val ssFpText: String = "0.10",
    val ssMeiText: String = "0.15",
    val overtimeSsType: OvertimeSsType = OvertimeSsType.ESTRUCTURAL_NORMAL,
    val hasExemptAllowances: Boolean = false,
    val monthlyExemptAllowanceText: String = "",
    val lastCalibrationDate: WorkDate? = null,
    val validationError: String? = null
) {
    val hasNightShiftOrOverlap: Boolean
        get() {
            if (shiftRegime == ShiftRegime.THREE_SHIFTS) return true
            val nwStart = NightTimeUtils.parseTimeMinutes(nightWindowStartText)
                ?: NightTimeUtils.DEFAULT_NIGHT_WINDOW_START
            val nwEnd = NightTimeUtils.parseTimeMinutes(nightWindowEndText)
                ?: NightTimeUtils.DEFAULT_NIGHT_WINDOW_END
            val mStart = NightTimeUtils.parseTimeMinutes(morningStartText)
                ?: NightTimeUtils.DEFAULT_MORNING_START
            val mEnd = NightTimeUtils.parseTimeMinutes(morningEndText)
                ?: NightTimeUtils.DEFAULT_MORNING_END
            if (NightTimeUtils.doesScheduleOverlapNightWindow(mStart, mEnd, nwStart, nwEnd)) {
                return true
            }
            if (shiftRegime == ShiftRegime.TWO_SHIFTS) {
                val aStart = NightTimeUtils.parseTimeMinutes(afternoonStartText)
                    ?: NightTimeUtils.DEFAULT_AFTERNOON_START
                val aEnd = NightTimeUtils.parseTimeMinutes(afternoonEndText)
                    ?: NightTimeUtils.DEFAULT_AFTERNOON_END
                if (NightTimeUtils.doesScheduleOverlapNightWindow(aStart, aEnd, nwStart, nwEnd)) {
                    return true
                }
            }
            return false
        }

    val computedBaseSsPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) {
            (parseSpanishDecimal(ssCcText) ?: ssModality.defaultCcPercent) +
                (parseSpanishDecimal(ssUnemploymentText) ?: ssModality.defaultUnemploymentPercent) +
                (parseSpanishDecimal(ssFpText) ?: ssModality.defaultFpPercent) +
                (parseSpanishDecimal(ssMeiText) ?: ssModality.defaultMeiPercent)
        } else {
            ssModality.defaultTotalPercent
        }

    val computedUnemploymentPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) {
            parseSpanishDecimal(ssUnemploymentText) ?: ssModality.defaultUnemploymentPercent
        } else {
            ssModality.defaultUnemploymentPercent
        }

    val computedFpPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) {
            parseSpanishDecimal(ssFpText) ?: ssModality.defaultFpPercent
        } else {
            ssModality.defaultFpPercent
        }

    val computedOvertimeSsPercent: Double
        get() = overtimeSsType.baseRateWithoutUnemploymentFp + computedUnemploymentPercent + computedFpPercent

    companion object {
        fun fromConfig(config: ContractConfig): ContractFormState {
            return ContractFormState(
                contractType = config.contractType,
                startDate = config.startDate,
                endDate = config.endDate,
                pagasCount = config.pagasCount,
                dailyHoursText = formatHoursInput(config.dailyHoursLimit),
                normalRateText = formatHoursInput(config.normalHourRate),
                extraRateText = formatHoursInput(config.extraHourRate),
                hasFixedProductionBonus = config.hasFixedProductionBonus,
                fixedProductionBonusText = if (config.hasFixedProductionBonus && config.fixedProductionBonus > 0.0) {
                    formatHoursInput(config.fixedProductionBonus)
                } else {
                    ""
                },
                overtimeHandlingMode = config.effectiveOvertimeHandlingMode,
                monthlyOvertimeCapText = formatHoursInput(config.effectiveMonthlyOvertimeCap).ifEmpty { "0" },
                shiftRegime = config.shiftRegime,
                initialShift = config.effectiveInitialShift,
                morningStartText = NightTimeUtils.formatMinutes(config.morningStartMinutes),
                morningEndText = NightTimeUtils.formatMinutes(config.morningEndMinutes),
                afternoonStartText = NightTimeUtils.formatMinutes(config.afternoonStartMinutes),
                afternoonEndText = NightTimeUtils.formatMinutes(config.afternoonEndMinutes),
                nightStartText = NightTimeUtils.formatMinutes(config.nightStartMinutes),
                nightEndText = NightTimeUtils.formatMinutes(config.nightEndMinutes),
                nightWindowStartText = NightTimeUtils.formatMinutes(config.nightWindowStartMinutes),
                nightWindowEndText = NightTimeUtils.formatMinutes(config.nightWindowEndMinutes),
                nightBonusMode = config.nightBonusMode,
                nightBonusValueText = formatHoursInput(config.nightBonusValue).ifEmpty { "0" },
                autoIrpfEnabled = config.autoIrpfEnabled,
                familySituation = config.familySituation,
                irpfText = formatHoursInput(config.irpfPercent),
                ssModality = config.ssModality,
                ssCcText = String.format(Locale.US, "%.2f", config.effectiveCcPercent),
                ssUnemploymentText = String.format(Locale.US, "%.2f", config.effectiveUnemploymentPercent),
                ssFpText = String.format(Locale.US, "%.2f", config.effectiveFpPercent),
                ssMeiText = String.format(Locale.US, "%.2f", config.effectiveMeiPercent),
                overtimeSsType = config.overtimeSsType,
                hasExemptAllowances = config.hasExemptAllowances,
                monthlyExemptAllowanceText = if (config.hasExemptAllowances && config.monthlyExemptAllowance > 0.0) {
                    formatHoursInput(config.monthlyExemptAllowance)
                } else {
                    ""
                },
                lastCalibrationDate = config.lastCalibrationDate,
                validationError = null
            )
        }
    }
}

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Onboarding(
        val formState: ContractFormState,
        val irpfPreview: IrpfCalculationDetails?
    ) : MainUiState

    data class Dashboard(
        val config: ContractConfig,
        val summary: MonthlyPayrollSummary,
        val dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
        val savedPayslips: List<SavedPayslip>,
        val selectedDayDate: WorkDate?,
        val subView: DashboardSubView,
        val isSettingsOpen: Boolean,
        val settingsFormState: ContractFormState,
        val settingsIrpfPreview: IrpfCalculationDetails?,
        val summaryTab: SummaryTab,
        val isScanningPayslip: Boolean,
        val payslipReviewState: PayslipReviewState?
    ) : MainUiState {
        val selectedDayBreakdown: DayBreakdown?
            get() = selectedDayDate?.let { summary.dayBreakdowns[it] }
    }
}

sealed interface UiEvent {
    data class ShowOutOfContractMessage(val validityRange: String) : UiEvent
    data class ShowInfoMessage(val message: String) : UiEvent
}

private data class NavigationState(
    val activeMonth: WorkYearMonth = WorkYearMonth.current(),
    val selectedDayDate: WorkDate? = null,
    val subView: DashboardSubView = DashboardSubView.CALENDAR,
    val isSettingsOpen: Boolean = false,
    val summaryTab: SummaryTab = SummaryTab.MONTHLY
)

private data class PayslipUiBundle(
    val isScanning: Boolean = false,
    val reviewState: PayslipReviewState? = null
)

class MainViewModel(
    private val repository: JornadappRepository
) : ViewModel() {

    private val navState = MutableStateFlow(NavigationState())
    private val onboardingFormState = MutableStateFlow(ContractFormState())
    private val settingsFormState = MutableStateFlow(ContractFormState())
    private val payslipUiBundle = MutableStateFlow(PayslipUiBundle())

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            repository.contractConfig,
            repository.dailyInputsByEpochDay,
            repository.savedPayslips,
            navState
        ) { config, dailyInputs, payslips, nav ->
            QuadData(config, dailyInputs, payslips, nav)
        },
        onboardingFormState,
        settingsFormState,
        payslipUiBundle
    ) { (config, dailyInputs, payslips, nav), onboardingForm, settingsForm, payslipBundle ->
        if (config == null) {
            MainUiState.Onboarding(
                formState = onboardingForm,
                irpfPreview = buildPreviewIrpf(onboardingForm, dailyInputs)
            )
        } else {
            val summary = PayrollCalculator.calculateMonthlySummary(
                config = config,
                yearMonth = nav.activeMonth,
                dailyInputsByEpochDay = dailyInputs
            )
            MainUiState.Dashboard(
                config = config,
                summary = summary,
                dailyInputsByEpochDay = dailyInputs,
                savedPayslips = payslips,
                selectedDayDate = nav.selectedDayDate,
                subView = nav.subView,
                isSettingsOpen = nav.isSettingsOpen,
                settingsFormState = settingsForm,
                settingsIrpfPreview = if (nav.isSettingsOpen) {
                    buildPreviewIrpf(settingsForm, dailyInputs)
                } else {
                    null
                },
                summaryTab = nav.summaryTab,
                isScanningPayslip = payslipBundle.isScanning,
                payslipReviewState = payslipBundle.reviewState
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState.Loading
    )

    private data class QuadData(
        val config: ContractConfig?,
        val dailyInputs: Map<Long, DailyWorkInput>,
        val savedPayslips: List<SavedPayslip>,
        val nav: NavigationState
    )

    private fun buildPreviewIrpf(
        form: ContractFormState,
        dailyInputs: Map<Long, DailyWorkInput>
    ): IrpfCalculationDetails? {
        if (!form.autoIrpfEnabled) return null
        val start = form.startDate ?: return null
        val dailyHours = parseSpanishDecimal(form.dailyHoursText) ?: return null
        val normalRate = parseSpanishDecimal(form.normalRateText) ?: return null
        if (dailyHours <= 0.0 || dailyHours > 24.0 || normalRate <= 0.0) return null
        val extraRate = parseSpanishDecimal(form.extraRateText) ?: 0.0
        val fixedBonus = if (form.hasFixedProductionBonus) {
            parseSpanishDecimal(form.fixedProductionBonusText)?.coerceAtLeast(0.0) ?: 0.0
        } else {
            0.0
        }
        val ccPct = parseSpanishDecimal(form.ssCcText) ?: form.ssModality.defaultCcPercent
        val unempPct = parseSpanishDecimal(form.ssUnemploymentText) ?: form.ssModality.defaultUnemploymentPercent
        val fpPct = parseSpanishDecimal(form.ssFpText) ?: form.ssModality.defaultFpPercent
        val meiPct = parseSpanishDecimal(form.ssMeiText) ?: form.ssModality.defaultMeiPercent
        val nightVal = parseSpanishDecimal(form.nightBonusValueText)?.coerceAtLeast(0.0) ?: 0.0

        val previewConfig = ContractConfig(
            contractType = form.contractType,
            startDate = start,
            endDate = if (form.contractType == ContractType.TEMPORAL) form.endDate else null,
            pagasCount = if (form.pagasCount == 14) 14 else 12,
            dailyHoursLimit = dailyHours,
            normalHourRate = normalRate,
            extraHourRate = extraRate,
            irpfPercent = 0.0,
            ssPercent = form.computedBaseSsPercent,
            hasFixedProductionBonus = form.hasFixedProductionBonus,
            fixedProductionBonus = fixedBonus,
            overtimeAsProductionBonus = form.overtimeHandlingMode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS,
            overtimeHandlingMode = form.overtimeHandlingMode,
            monthlyOvertimeCapHours = parseSpanishDecimal(form.monthlyOvertimeCapText)?.coerceAtLeast(0.0) ?: 6.0,
            autoIrpfEnabled = true,
            familySituation = form.familySituation,
            ssModality = form.ssModality,
            ssCcPercent = ccPct,
            ssUnemploymentPercent = unempPct,
            ssFpPercent = fpPct,
            ssMeiPercent = meiPct,
            overtimeSsType = form.overtimeSsType,
            shiftRegime = form.shiftRegime,
            nightBonusMode = form.nightBonusMode,
            nightBonusValue = nightVal,
            initialShift = form.initialShift
        )
        return PayrollCalculator.calculateEffectiveIrpf(
            config = previewConfig,
            dailyInputsByEpochDay = dailyInputs
        )
    }

    fun updateFormContractType(isOnboarding: Boolean, type: ContractType) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { current ->
            val newModality = if (current.ssModality == SsContractModality.PERSONALIZADO) {
                SsContractModality.PERSONALIZADO
            } else {
                SsContractModality.defaultForContractType(type)
            }
            current.copy(
                contractType = type,
                endDate = if (type == ContractType.INDEFINIDO) null else current.endDate,
                ssModality = newModality,
                ssCcText = String.format(Locale.US, "%.2f", newModality.defaultCcPercent),
                ssUnemploymentText = String.format(Locale.US, "%.2f", newModality.defaultUnemploymentPercent),
                ssFpText = String.format(Locale.US, "%.2f", newModality.defaultFpPercent),
                ssMeiText = String.format(Locale.US, "%.2f", newModality.defaultMeiPercent),
                validationError = null
            )
        }
    }

    fun updateFormSsModality(isOnboarding: Boolean, modality: SsContractModality) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { current ->
            val newContractType = modality.linkedContractType ?: current.contractType
            current.copy(
                contractType = newContractType,
                endDate = if (newContractType == ContractType.INDEFINIDO) null else current.endDate,
                ssModality = modality,
                ssCcText = if (modality == SsContractModality.PERSONALIZADO) current.ssCcText else String.format(Locale.US, "%.2f", modality.defaultCcPercent),
                ssUnemploymentText = if (modality == SsContractModality.PERSONALIZADO) current.ssUnemploymentText else String.format(Locale.US, "%.2f", modality.defaultUnemploymentPercent),
                ssFpText = if (modality == SsContractModality.PERSONALIZADO) current.ssFpText else String.format(Locale.US, "%.2f", modality.defaultFpPercent),
                ssMeiText = if (modality == SsContractModality.PERSONALIZADO) current.ssMeiText else String.format(Locale.US, "%.2f", modality.defaultMeiPercent),
                validationError = null
            )
        }
    }

    fun updateFormSsCc(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(ssCcText = value, validationError = null) }
    }

    fun updateFormSsUnemployment(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(ssUnemploymentText = value, validationError = null) }
    }

    fun updateFormSsFp(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(ssFpText = value, validationError = null) }
    }

    fun updateFormSsMei(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(ssMeiText = value, validationError = null) }
    }

    fun updateFormOvertimeSsType(isOnboarding: Boolean, type: OvertimeSsType) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(overtimeSsType = type, validationError = null) }
    }

    fun updateFormHasExemptAllowances(isOnboarding: Boolean, enabled: Boolean) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update {
            it.copy(
                hasExemptAllowances = enabled,
                monthlyExemptAllowanceText = if (enabled) it.monthlyExemptAllowanceText else "",
                validationError = null
            )
        }
    }

    fun updateFormMonthlyExemptAllowance(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(monthlyExemptAllowanceText = value, validationError = null) }
    }

    fun updateFormStartDate(isOnboarding: Boolean, date: WorkDate) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(startDate = date, validationError = null) }
    }

    fun updateFormEndDate(isOnboarding: Boolean, date: WorkDate?) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(endDate = date, validationError = null) }
    }

    fun updateFormPagas(isOnboarding: Boolean, pagas: Int) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(pagasCount = pagas, validationError = null) }
    }

    fun updateFormDailyHours(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(dailyHoursText = value, validationError = null) }
    }

    fun updateFormNormalRate(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(normalRateText = value, validationError = null) }
    }

    fun updateFormExtraRate(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(extraRateText = value, validationError = null) }
    }

    fun updateFormHasFixedProductionBonus(isOnboarding: Boolean, enabled: Boolean) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update {
            it.copy(
                hasFixedProductionBonus = enabled,
                fixedProductionBonusText = if (enabled) it.fixedProductionBonusText else "",
                validationError = null
            )
        }
    }

    fun updateFormFixedProductionBonus(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(fixedProductionBonusText = value, validationError = null) }
    }

    fun updateFormOvertimeHandlingMode(isOnboarding: Boolean, mode: OvertimeHandlingMode) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { current ->
            val capText = if (mode == OvertimeHandlingMode.MIXED_CAP && current.monthlyOvertimeCapText.isBlank()) {
                "6"
            } else {
                current.monthlyOvertimeCapText
            }
            current.copy(
                overtimeHandlingMode = mode,
                monthlyOvertimeCapText = capText,
                validationError = null
            )
        }
    }

    fun updateFormMonthlyOvertimeCap(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(monthlyOvertimeCapText = value, validationError = null) }
    }

    fun updateFormShiftRegime(isOnboarding: Boolean, regime: ShiftRegime) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { current ->
            val adjustedInitial = when (regime) {
                ShiftRegime.SINGLE_MORNING -> WorkShiftType.MORNING
                ShiftRegime.TWO_SHIFTS -> if (current.initialShift == WorkShiftType.NIGHT) WorkShiftType.MORNING else current.initialShift
                ShiftRegime.THREE_SHIFTS -> current.initialShift
            }
            current.copy(
                shiftRegime = regime,
                initialShift = adjustedInitial,
                validationError = null
            )
        }
    }

    fun updateFormInitialShift(isOnboarding: Boolean, shift: WorkShiftType) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(initialShift = shift, validationError = null) }
    }

    fun updateFormMorningStart(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(morningStartText = value, validationError = null) }
    }

    fun updateFormMorningEnd(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(morningEndText = value, validationError = null) }
    }

    fun updateFormAfternoonStart(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(afternoonStartText = value, validationError = null) }
    }

    fun updateFormAfternoonEnd(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(afternoonEndText = value, validationError = null) }
    }

    fun updateFormNightStart(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(nightStartText = value, validationError = null) }
    }

    fun updateFormNightEnd(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(nightEndText = value, validationError = null) }
    }

    fun updateFormNightWindowStart(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(nightWindowStartText = value, validationError = null) }
    }

    fun updateFormNightWindowEnd(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(nightWindowEndText = value, validationError = null) }
    }

    fun updateFormNightBonusMode(isOnboarding: Boolean, mode: NightBonusMode) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { current ->
            val defaultVal = when (mode) {
                NightBonusMode.PERCENTAGE -> if (current.nightBonusMode != mode && current.nightBonusValueText == "2.5") "25" else current.nightBonusValueText
                NightBonusMode.FIXED_EURO_PER_HOUR -> if (current.nightBonusMode != mode && current.nightBonusValueText == "25") "2.5" else current.nightBonusValueText
            }
            current.copy(nightBonusMode = mode, nightBonusValueText = defaultVal, validationError = null)
        }
    }

    fun updateFormNightBonusValue(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(nightBonusValueText = value, validationError = null) }
    }

    fun updateFormAutoIrpf(isOnboarding: Boolean, enabled: Boolean) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        val dailyInputs = (uiState.value as? MainUiState.Dashboard)?.dailyInputsByEpochDay ?: emptyMap()
        target.update { current ->
            val updatedIrpfText = if (!enabled && current.autoIrpfEnabled) {
                val preview = buildPreviewIrpf(current.copy(autoIrpfEnabled = true), dailyInputs)
                if (preview != null) formatHoursInput(preview.effectivePercent) else current.irpfText
            } else {
                current.irpfText
            }
            current.copy(
                autoIrpfEnabled = enabled,
                irpfText = updatedIrpfText,
                validationError = null
            )
        }
    }

    fun updateFormFamilySituation(isOnboarding: Boolean, situation: FamilySituation) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(familySituation = situation, validationError = null) }
    }

    fun updateFormIrpf(isOnboarding: Boolean, value: String) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        target.update { it.copy(irpfText = value, validationError = null) }
    }

    fun submitContractForm(isOnboarding: Boolean) {
        val target = if (isOnboarding) onboardingFormState else settingsFormState
        val form = target.value
        val validation = validateAndBuildConfig(form)
        validation.fold(
            onSuccess = { newConfig ->
                viewModelScope.launch {
                    repository.saveContractConfig(newConfig)
                    if (!isOnboarding) {
                        navState.update { it.copy(isSettingsOpen = false) }
                        _events.emit(UiEvent.ShowInfoMessage("Configuración del contrato actualizada"))
                    }
                }
            },
            onFailure = { error ->
                target.update { it.copy(validationError = error.message) }
            }
        )
    }

    fun openWorkerProfile() {
        navState.update {
            it.copy(
                subView = DashboardSubView.WORKER_PROFILE,
                isSettingsOpen = false,
                selectedDayDate = null
            )
        }
    }

    fun closeWorkerProfile() {
        navState.update { it.copy(subView = DashboardSubView.CALENDAR) }
    }

    fun openPayslipComparator() {
        navState.update {
            it.copy(
                subView = DashboardSubView.PAYSLIP_COMPARATOR,
                isSettingsOpen = false,
                selectedDayDate = null
            )
        }
    }

    fun closePayslipComparator() {
        navState.update { it.copy(subView = DashboardSubView.WORKER_PROFILE) }
    }

    fun openFiniquitoSimulator() {
        navState.update {
            it.copy(
                subView = DashboardSubView.FINIQUITO_SIMULATOR,
                isSettingsOpen = false,
                selectedDayDate = null
            )
        }
    }

    fun closeFiniquitoSimulator() {
        navState.update { it.copy(subView = DashboardSubView.WORKER_PROFILE) }
    }

    fun openSettings(currentConfig: ContractConfig) {
        settingsFormState.value = ContractFormState.fromConfig(currentConfig)
        navState.update { it.copy(isSettingsOpen = true, selectedDayDate = null) }
    }

    fun closeSettings() {
        navState.update { it.copy(isSettingsOpen = false) }
    }

    fun analyzePayslipDocument(context: Context, uri: Uri, currentConfig: ContractConfig) {
        viewModelScope.launch {
            payslipUiBundle.update { it.copy(isScanning = true) }
            val result = OfflinePayslipOcrEngine.extractTextFromDocument(context.applicationContext, uri)
            result.fold(
                onSuccess = { ocrOutput ->
                    val parsed = PayslipParser.parse(
                        rawText = ocrOutput.extractedText,
                        currentConfig = currentConfig
                    )
                    val review = PayslipReviewState.fromParsed(
                        fileName = ocrOutput.fileName,
                        parsed = parsed,
                        current = currentConfig,
                        fallbackMonth = navState.value.activeMonth
                    )
                    payslipUiBundle.value = PayslipUiBundle(isScanning = false, reviewState = review)
                    navState.update { it.copy(subView = DashboardSubView.PAYSLIP_REVIEW) }
                },
                onFailure = { error ->
                    payslipUiBundle.update { it.copy(isScanning = false) }
                    _events.emit(
                        UiEvent.ShowInfoMessage(
                            error.message ?: "No se pudo leer la nómina seleccionada."
                        )
                    )
                }
            )
        }
    }

    fun closePayslipReview() {
        payslipUiBundle.update { it.copy(reviewState = null) }
        navState.update { it.copy(subView = DashboardSubView.WORKER_PROFILE) }
    }

    fun updateReview(transform: (PayslipReviewState) -> PayslipReviewState) {
        payslipUiBundle.update { bundle ->
            val current = bundle.reviewState ?: return@update bundle
            bundle.copy(reviewState = transform(current).copy(validationError = null))
        }
    }

    fun applyPayslipCalibration(currentConfig: ContractConfig) {
        val review = payslipUiBundle.value.reviewState ?: return

        val updatedPagas = if (review.applyPagas) review.pagasCount else currentConfig.pagasCount

        val updatedModality: SsContractModality
        val updatedCc: Double
        val updatedUnemployment: Double
        val updatedFp: Double
        val updatedMei: Double
        if (review.applySs) {
            updatedModality = review.ssModality
            if (updatedModality == SsContractModality.PERSONALIZADO) {
                updatedCc = parseSpanishDecimal(review.ssCcText)
                    ?: return setReviewError("Porcentaje de Contingencias Comunes no válido.")
                updatedUnemployment = parseSpanishDecimal(review.ssUnemploymentText)
                    ?: return setReviewError("Porcentaje de Desempleo no válido.")
                updatedFp = parseSpanishDecimal(review.ssFpText)
                    ?: return setReviewError("Porcentaje de Formación Profesional no válido.")
                updatedMei = parseSpanishDecimal(review.ssMeiText)
                    ?: return setReviewError("Porcentaje de MEI no válido.")
                if (updatedCc < 0.0 || updatedUnemployment < 0.0 || updatedFp < 0.0 || updatedMei < 0.0) {
                    return setReviewError("Los porcentajes de Seguridad Social no pueden ser negativos.")
                }
            } else {
                updatedCc = updatedModality.defaultCcPercent
                updatedUnemployment = updatedModality.defaultUnemploymentPercent
                updatedFp = updatedModality.defaultFpPercent
                updatedMei = updatedModality.defaultMeiPercent
            }
        } else {
            updatedModality = currentConfig.ssModality
            updatedCc = currentConfig.effectiveCcPercent
            updatedUnemployment = currentConfig.effectiveUnemploymentPercent
            updatedFp = currentConfig.effectiveFpPercent
            updatedMei = currentConfig.effectiveMeiPercent
        }

        val updatedNormalRate = if (review.applyNormalRate) {
            val v = parseSpanishDecimal(review.normalRateText)
            if (v == null || v <= 0.0) {
                return setReviewError("El precio por hora normal debe ser mayor que 0 €.")
            }
            v
        } else {
            currentConfig.normalHourRate
        }

        val updatedExtraRate = if (review.applyExtraRate) {
            val v = parseSpanishDecimal(review.extraRateText)
            if (v == null || v < 0.0) {
                return setReviewError("El precio por hora extra no es válido.")
            }
            v
        } else {
            currentConfig.extraHourRate
        }

        val (updatedHasBonus, updatedFixedBonus) = if (review.applyFixedBonus) {
            val v = if (review.fixedBonusText.isBlank()) 0.0 else parseSpanishDecimal(review.fixedBonusText)
            if (v == null || v < 0.0) {
                return setReviewError("El plus de producción fijo no es válido.")
            }
            (v > 0.0) to v
        } else {
            currentConfig.hasFixedProductionBonus to currentConfig.fixedProductionBonus
        }

        val (updatedNightMode, updatedNightValue) = if (review.applyNightBonus) {
            val v = if (review.nightRateText.isBlank()) 0.0 else parseSpanishDecimal(review.nightRateText)
            if (v == null || v < 0.0) {
                return setReviewError("El plus de nocturnidad (€/h) no es válido.")
            }
            NightBonusMode.FIXED_EURO_PER_HOUR to v
        } else {
            currentConfig.nightBonusMode to currentConfig.nightBonusValue
        }

        val (updatedAutoIrpf, updatedIrpfPercent) = if (review.applyIrpf) {
            val v = parseSpanishDecimal(review.irpfText)
            if (v == null || v < 0.0 || v > 60.0) {
                return setReviewError("El porcentaje de IRPF debe estar entre 0 % y 60 %.")
            }
            false to v
        } else {
            currentConfig.autoIrpfEnabled to currentConfig.irpfPercent
        }

        val (updatedHasExempt, updatedExempt) = if (review.applyExempt) {
            val v = if (review.exemptText.isBlank()) 0.0 else parseSpanishDecimal(review.exemptText)
            if (v == null || v < 0.0) {
                return setReviewError("El importe de dietas / kilometraje exentos no es válido.")
            }
            (v > 0.0 || currentConfig.hasExemptAllowances) to v
        } else {
            currentConfig.hasExemptAllowances to currentConfig.monthlyExemptAllowance
        }

        val parsedGross = review.grossAmountText.trim().takeIf { it.isNotEmpty() }?.let {
            parseSpanishDecimal(it) ?: return setReviewError("Importe bruto de la nómina no válido.")
        }
        val parsedNet = review.netAmountText.trim().takeIf { it.isNotEmpty() }?.let {
            parseSpanishDecimal(it) ?: return setReviewError("Importe neto de la nómina no válido.")
        }
        val parsedIrpfAmt = review.irpfAmountText.trim().takeIf { it.isNotEmpty() }?.let {
            parseSpanishDecimal(it) ?: return setReviewError("Importe IRPF de la nómina no válido.")
        }
        val parsedSsAmt = review.ssAmountText.trim().takeIf { it.isNotEmpty() }?.let {
            parseSpanishDecimal(it) ?: return setReviewError("Importe SS de la nómina no válido.")
        }
        val parsedOvertimeAmt = review.overtimeAmountText.trim().takeIf { it.isNotEmpty() }?.let {
            parseSpanishDecimal(it) ?: return setReviewError("Importe horas extras de la nómina no válido.")
        }
        val parsedNightAmt = review.nightBonusAmountText.trim().takeIf { it.isNotEmpty() }?.let {
            parseSpanishDecimal(it) ?: return setReviewError("Importe nocturnidad de la nómina no válido.")
        }

        val updatedContractType = updatedModality.linkedContractType ?: currentConfig.contractType
        val newConfig = currentConfig.copy(
            contractType = updatedContractType,
            endDate = if (updatedContractType == ContractType.INDEFINIDO) null else currentConfig.endDate,
            pagasCount = updatedPagas,
            normalHourRate = updatedNormalRate,
            extraHourRate = updatedExtraRate,
            hasFixedProductionBonus = updatedHasBonus,
            fixedProductionBonus = updatedFixedBonus,
            nightBonusMode = updatedNightMode,
            nightBonusValue = updatedNightValue,
            autoIrpfEnabled = updatedAutoIrpf,
            irpfPercent = updatedIrpfPercent,
            ssPercent = updatedCc + updatedUnemployment + updatedFp + updatedMei,
            ssModality = updatedModality,
            ssCcPercent = updatedCc,
            ssUnemploymentPercent = updatedUnemployment,
            ssFpPercent = updatedFp,
            ssMeiPercent = updatedMei,
            hasExemptAllowances = updatedHasExempt,
            monthlyExemptAllowance = updatedExempt,
            lastCalibrationDate = WorkDate.today()
        )

        viewModelScope.launch {
            repository.saveContractConfig(newConfig)
            if (review.saveToComparator) {
                repository.savePayslipRecord(
                    SavedPayslip(
                        year = review.payslipYear,
                        month = review.payslipMonth,
                        fileName = review.sourceFileName,
                        savedDate = WorkDate.today(),
                        grossAmount = parsedGross,
                        netAmount = parsedNet,
                        irpfAmount = parsedIrpfAmt,
                        irpfPercent = review.parsed.irpfPercent,
                        ssAmount = parsedSsAmt,
                        productionBonusAmount = review.parsed.fixedProductionBonus,
                        overtimeAmount = parsedOvertimeAmt,
                        nightBonusAmount = parsedNightAmt,
                        exemptAllowancesAmount = review.parsed.exemptAllowancesAmount
                    )
                )
            }
            payslipUiBundle.update { it.copy(reviewState = null) }
            navState.update { it.copy(subView = DashboardSubView.WORKER_PROFILE) }
            _events.emit(
                UiEvent.ShowInfoMessage(
                    if (review.saveToComparator) {
                        "Nómina guardada en comparador y ajustes actualizados"
                    } else {
                        "Nómina calibrada y cálculos de todos los meses actualizados"
                    }
                )
            )
        }
    }

    fun deleteSavedPayslip(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedPayslip(id)
            _events.emit(UiEvent.ShowInfoMessage("Nómina eliminada del historial"))
        }
    }

    private fun setReviewError(message: String) {
        payslipUiBundle.update { bundle ->
            val current = bundle.reviewState ?: return@update bundle
            bundle.copy(reviewState = current.copy(validationError = message))
        }
    }

    fun previousMonth() {
        navState.update { it.copy(activeMonth = it.activeMonth.minusMonths(1), selectedDayDate = null) }
    }

    fun nextMonth() {
        navState.update { it.copy(activeMonth = it.activeMonth.plusMonths(1), selectedDayDate = null) }
    }

    fun goToCurrentMonth() {
        navState.update { it.copy(activeMonth = WorkYearMonth.current(), selectedDayDate = null) }
    }

    fun selectSummaryTab(tab: SummaryTab) {
        navState.update { it.copy(summaryTab = tab) }
    }

    fun onDayClicked(day: DayBreakdown, config: ContractConfig) {
        if (!day.inContract) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowOutOfContractMessage(config.validityRangeText()))
            }
            return
        }
        navState.update { it.copy(selectedDayDate = day.date) }
    }

    fun dismissDayEditor() {
        navState.update { it.copy(selectedDayDate = null) }
    }

    fun saveDayLog(
        date: WorkDate,
        hours: Double,
        exemptAllowance: Double,
        shiftType: WorkShiftType,
        nightHours: Double,
        closeAfter: Boolean = true
    ) {
        val clampedHours = hours.coerceIn(0.0, 24.0)
        val clampedExempt = exemptAllowance.coerceAtLeast(0.0)
        val clampedNight = nightHours.coerceIn(0.0, clampedHours)
        viewModelScope.launch {
            repository.saveDayLog(date, clampedHours, clampedExempt, shiftType, clampedNight)
            if (closeAfter) {
                navState.update { it.copy(selectedDayDate = null) }
            }
        }
    }

    fun applyBatchShiftTemplate(
        config: ContractConfig,
        dates: List<WorkDate>,
        shiftType: WorkShiftType,
        hours: Double
    ) {
        val validDates = dates.filter { config.isDateWithinContract(it) }
        if (validDates.isEmpty()) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowInfoMessage("No hay días válidos dentro del contrato para aplicar la plantilla."))
            }
            return
        }
        val cleanHours = hours.coerceIn(0.0, 24.0)
        val autoNight = config.calculateAutoNightHours(shiftType, cleanHours)
        viewModelScope.launch {
            val entries = validDates.map { date ->
                date to DailyWorkInput(
                    hours = cleanHours,
                    exemptAllowance = 0.0,
                    shiftType = shiftType,
                    nightHours = autoNight
                )
            }
            repository.batchSaveDayLogs(entries)
            _events.emit(
                UiEvent.ShowInfoMessage(
                    "Aplicado turno ${shiftType.displayName} (${formatHoursInput(cleanHours)}h) a ${validDates.size} días"
                )
            )
        }
    }

    fun clearDayHours(date: WorkDate) {
        viewModelScope.launch {
            repository.clearWorkHours(date)
            navState.update { it.copy(selectedDayDate = null) }
        }
    }

    fun exportMonthlyPdf(context: Context, uri: Uri, config: ContractConfig, summary: MonthlyPayrollSummary) {
        viewModelScope.launch {
            val res = PayrollReportExporter.writeMonthlyPdfToUri(context.applicationContext, uri, config, summary)
            res.fold(
                onSuccess = { _events.emit(UiEvent.ShowInfoMessage("Parte mensual PDF exportado correctamente")) },
                onFailure = { _events.emit(UiEvent.ShowInfoMessage(it.message ?: "Error al exportar PDF")) }
            )
        }
    }

    fun exportMonthlyCsv(context: Context, uri: Uri, config: ContractConfig, summary: MonthlyPayrollSummary) {
        viewModelScope.launch {
            val res = PayrollReportExporter.writeMonthlyCsvToUri(context.applicationContext, uri, config, summary)
            res.fold(
                onSuccess = { _events.emit(UiEvent.ShowInfoMessage("Parte mensual CSV exportado correctamente")) },
                onFailure = { _events.emit(UiEvent.ShowInfoMessage(it.message ?: "Error al exportar CSV")) }
            )
        }
    }

    fun exportJsonBackup(
        context: Context,
        uri: Uri,
        config: ContractConfig,
        dailyInputs: Map<Long, DailyWorkInput>,
        savedPayslips: List<SavedPayslip>
    ) {
        viewModelScope.launch {
            val json = BackupSerializer.serialize(
                JornadappBackupPayload(
                    contractConfig = config,
                    dailyInputsByEpochDay = dailyInputs,
                    savedPayslips = savedPayslips
                )
            )
            val res = PayrollReportExporter.writeTextToUri(context.applicationContext, uri, json)
            res.fold(
                onSuccess = { _events.emit(UiEvent.ShowInfoMessage("Copia de seguridad guardada correctamente")) },
                onFailure = { _events.emit(UiEvent.ShowInfoMessage(it.message ?: "Error al exportar copia de seguridad")) }
            )
        }
    }

    fun importJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val textRes = PayrollReportExporter.readTextFromUri(context.applicationContext, uri)
            textRes.fold(
                onSuccess = { raw ->
                    val parsedRes = BackupSerializer.deserialize(raw)
                    parsedRes.fold(
                        onSuccess = { payload ->
                            repository.restoreBackupPayload(payload)
                            _events.emit(
                                UiEvent.ShowInfoMessage(
                                    "Copia restaurada: ${payload.dailyInputsByEpochDay.size} jornadas y ${payload.savedPayslips.size} nóminas"
                                )
                            )
                        },
                        onFailure = { err ->
                            _events.emit(UiEvent.ShowInfoMessage(err.message ?: "Archivo JSON no válido"))
                        }
                    )
                },
                onFailure = { err ->
                    _events.emit(UiEvent.ShowInfoMessage(err.message ?: "No se pudo leer la copia de seguridad"))
                }
            )
        }
    }

    private fun validateAndBuildConfig(form: ContractFormState): Result<ContractConfig> {
        val startDate = form.startDate
            ?: return Result.failure(IllegalArgumentException("Selecciona la fecha de inicio del contrato."))

        val endDate = if (form.contractType == ContractType.TEMPORAL) {
            val pickedEnd = form.endDate
                ?: return Result.failure(IllegalArgumentException("Selecciona la fecha de fin para el contrato temporal."))
            if (pickedEnd < startDate) {
                return Result.failure(IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio."))
            }
            pickedEnd
        } else {
            null
        }

        val dailyHours = parseSpanishDecimal(form.dailyHoursText)
        if (dailyHours == null || dailyHours <= 0.0 || dailyHours > 24.0) {
            return Result.failure(IllegalArgumentException("Introduce una jornada diaria válida (entre 1 y 24 h)."))
        }

        val normalRate = parseSpanishDecimal(form.normalRateText)
        if (normalRate == null || normalRate <= 0.0) {
            return Result.failure(IllegalArgumentException("Introduce un precio por hora normal mayor que 0 €."))
        }

        val extraRate = parseSpanishDecimal(form.extraRateText)
        if (extraRate == null || extraRate < 0.0) {
            return Result.failure(IllegalArgumentException("Introduce un precio por hora extra válido (0 € o superior)."))
        }

        val morningStart = NightTimeUtils.parseTimeMinutes(form.morningStartText)
            ?: return Result.failure(IllegalArgumentException("Hora de inicio del turno de mañana no válida (usa HH:MM, ej. 06:00)."))
        val morningEnd = NightTimeUtils.parseTimeMinutes(form.morningEndText)
            ?: return Result.failure(IllegalArgumentException("Hora de fin del turno de mañana no válida (usa HH:MM, ej. 14:00)."))

        val afternoonStart = if (form.shiftRegime.shiftCount >= 2) {
            NightTimeUtils.parseTimeMinutes(form.afternoonStartText)
                ?: return Result.failure(IllegalArgumentException("Hora de inicio del turno de tarde no válida (usa HH:MM, ej. 14:00)."))
        } else {
            NightTimeUtils.DEFAULT_AFTERNOON_START
        }
        val afternoonEnd = if (form.shiftRegime.shiftCount >= 2) {
            NightTimeUtils.parseTimeMinutes(form.afternoonEndText)
                ?: return Result.failure(IllegalArgumentException("Hora de fin del turno de tarde no válida (usa HH:MM, ej. 22:00)."))
        } else {
            NightTimeUtils.DEFAULT_AFTERNOON_END
        }

        val nightStart = if (form.shiftRegime.shiftCount >= 3) {
            NightTimeUtils.parseTimeMinutes(form.nightStartText)
                ?: return Result.failure(IllegalArgumentException("Hora de inicio del turno de noche no válida (usa HH:MM, ej. 22:00)."))
        } else {
            NightTimeUtils.DEFAULT_NIGHT_START
        }
        val nightEnd = if (form.shiftRegime.shiftCount >= 3) {
            NightTimeUtils.parseTimeMinutes(form.nightEndText)
                ?: return Result.failure(IllegalArgumentException("Hora de fin del turno de noche no válida (usa HH:MM, ej. 06:00)."))
        } else {
            NightTimeUtils.DEFAULT_NIGHT_END
        }

        val nightWindowStart = if (form.shiftRegime == ShiftRegime.THREE_SHIFTS) {
            NightTimeUtils.parseTimeMinutes(form.nightWindowStartText)
                ?: return Result.failure(IllegalArgumentException("Inicio de franja nocturna no válido (usa HH:MM, ej. 22:00)."))
        } else {
            NightTimeUtils.parseTimeMinutes(form.nightWindowStartText) ?: NightTimeUtils.DEFAULT_NIGHT_WINDOW_START
        }
        val nightWindowEnd = if (form.shiftRegime == ShiftRegime.THREE_SHIFTS) {
            NightTimeUtils.parseTimeMinutes(form.nightWindowEndText)
                ?: return Result.failure(IllegalArgumentException("Fin de franja nocturna no válido (usa HH:MM, ej. 06:00)."))
        } else {
            NightTimeUtils.parseTimeMinutes(form.nightWindowEndText) ?: NightTimeUtils.DEFAULT_NIGHT_WINDOW_END
        }

        val nightBonusVal = if (form.shiftRegime == ShiftRegime.THREE_SHIFTS) {
            val parsedNight = if (form.nightBonusValueText.isBlank()) {
                0.0
            } else {
                parseSpanishDecimal(form.nightBonusValueText)
            }
            if (parsedNight == null || parsedNight < 0.0) {
                return Result.failure(IllegalArgumentException("Introduce un valor válido para el Plus de nocturnidad (0 o superior)."))
            }
            parsedNight
        } else {
            parseSpanishDecimal(form.nightBonusValueText)?.coerceAtLeast(0.0) ?: 25.0
        }

        val fixedBonus = if (form.hasFixedProductionBonus) {
            val parsedBonus = parseSpanishDecimal(form.fixedProductionBonusText)
            if (parsedBonus == null || parsedBonus < 0.0) {
                return Result.failure(IllegalArgumentException("Introduce el importe del plus de producción fijo (€)."))
            }
            parsedBonus
        } else {
            0.0
        }

        val monthlyOvertimeCap = if (form.overtimeHandlingMode == OvertimeHandlingMode.MIXED_CAP) {
            val parsedCap = parseSpanishDecimal(form.monthlyOvertimeCapText)
            if (parsedCap == null || parsedCap < 0.0 || parsedCap > 300.0) {
                return Result.failure(IllegalArgumentException("Introduce un tope mensual de horas extras válido (entre 0 y 300 h)."))
            }
            parsedCap
        } else {
            parseSpanishDecimal(form.monthlyOvertimeCapText)?.coerceIn(0.0, 300.0) ?: 6.0
        }

        val monthlyExempt = if (form.hasExemptAllowances) {
            if (form.monthlyExemptAllowanceText.isBlank()) {
                0.0
            } else {
                val parsedExempt = parseSpanishDecimal(form.monthlyExemptAllowanceText)
                if (parsedExempt == null || parsedExempt < 0.0) {
                    return Result.failure(IllegalArgumentException("Introduce un importe de dietas / kilometraje válido (0 € o superior)."))
                }
                parsedExempt
            }
        } else {
            0.0
        }

        val ccPct: Double
        val unempPct: Double
        val fpPct: Double
        val meiPct: Double
        if (form.ssModality == SsContractModality.PERSONALIZADO) {
            ccPct = parseSpanishDecimal(form.ssCcText)
                ?: return Result.failure(IllegalArgumentException("Introduce un porcentaje válido para Contingencias Comunes."))
            unempPct = parseSpanishDecimal(form.ssUnemploymentText)
                ?: return Result.failure(IllegalArgumentException("Introduce un porcentaje válido para Desempleo."))
            fpPct = parseSpanishDecimal(form.ssFpText)
                ?: return Result.failure(IllegalArgumentException("Introduce un porcentaje válido para Formación Profesional."))
            meiPct = parseSpanishDecimal(form.ssMeiText)
                ?: return Result.failure(IllegalArgumentException("Introduce un porcentaje válido para el MEI."))
            if (ccPct < 0.0 || unempPct < 0.0 || fpPct < 0.0 || meiPct < 0.0 ||
                (ccPct + unempPct + fpPct + meiPct) > 50.0
            ) {
                return Result.failure(IllegalArgumentException("Los porcentajes personalizados de Seguridad Social deben estar entre 0 % y 50 %."))
            }
        } else {
            ccPct = form.ssModality.defaultCcPercent
            unempPct = form.ssModality.defaultUnemploymentPercent
            fpPct = form.ssModality.defaultFpPercent
            meiPct = form.ssModality.defaultMeiPercent
        }

        val irpf = if (form.autoIrpfEnabled) {
            val dailyInputs = (uiState.value as? MainUiState.Dashboard)?.dailyInputsByEpochDay ?: emptyMap()
            buildPreviewIrpf(form, dailyInputs)?.effectivePercent
                ?: parseSpanishDecimal(form.irpfText)?.coerceIn(0.0, 60.0)
                ?: 0.0
        } else {
            val parsedIrpf = parseSpanishDecimal(form.irpfText)
            if (parsedIrpf == null || parsedIrpf < 0.0 || parsedIrpf > 60.0) {
                return Result.failure(IllegalArgumentException("Introduce un IRPF válido (entre 0 % y 60 %)."))
            }
            parsedIrpf
        }

        val baseSsTotal = ccPct + unempPct + fpPct + meiPct

        return Result.success(
            ContractConfig(
                contractType = form.contractType,
                startDate = startDate,
                endDate = endDate,
                pagasCount = if (form.pagasCount == 14) 14 else 12,
                dailyHoursLimit = dailyHours,
                normalHourRate = normalRate,
                extraHourRate = extraRate,
                irpfPercent = irpf,
                ssPercent = baseSsTotal,
                hasFixedProductionBonus = form.hasFixedProductionBonus,
                fixedProductionBonus = fixedBonus,
                overtimeAsProductionBonus = form.overtimeHandlingMode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS,
                overtimeHandlingMode = form.overtimeHandlingMode,
                monthlyOvertimeCapHours = monthlyOvertimeCap,
                autoIrpfEnabled = form.autoIrpfEnabled,
                familySituation = form.familySituation,
                ssModality = form.ssModality,
                ssCcPercent = ccPct,
                ssUnemploymentPercent = unempPct,
                ssFpPercent = fpPct,
                ssMeiPercent = meiPct,
                overtimeSsType = form.overtimeSsType,
                hasExemptAllowances = form.hasExemptAllowances,
                monthlyExemptAllowance = monthlyExempt,
                lastCalibrationDate = form.lastCalibrationDate,
                shiftRegime = form.shiftRegime,
                morningStartMinutes = morningStart,
                morningEndMinutes = morningEnd,
                afternoonStartMinutes = afternoonStart,
                afternoonEndMinutes = afternoonEnd,
                nightStartMinutes = nightStart,
                nightEndMinutes = nightEnd,
                nightWindowStartMinutes = nightWindowStart,
                nightWindowEndMinutes = nightWindowEnd,
                nightBonusMode = form.nightBonusMode,
                nightBonusValue = nightBonusVal,
                initialShift = when (form.shiftRegime) {
                    ShiftRegime.SINGLE_MORNING -> WorkShiftType.MORNING
                    ShiftRegime.TWO_SHIFTS -> if (form.initialShift == WorkShiftType.NIGHT) WorkShiftType.MORNING else form.initialShift
                    ShiftRegime.THREE_SHIFTS -> form.initialShift
                }
            )
        )
    }

    class Factory(private val repository: JornadappRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
