package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractType
import com.example.domain.FamilySituation
import com.example.domain.IrpfCalculationDetails
import com.example.domain.IrpfPhase
import com.example.domain.NightBonusMode
import com.example.domain.NightTimeUtils
import com.example.domain.OvertimeHandlingMode
import com.example.domain.OvertimeSsType
import com.example.domain.ShiftRegime
import com.example.domain.SsContractModality
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import com.example.ui.ContractFormState
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatPercentEs
import com.example.ui.util.parseSpanishDecimal
import kotlinx.coroutines.delay

private enum class ActiveDateTarget {
    START,
    END
}

private enum class ActiveTimeTarget {
    MORNING_START,
    MORNING_END,
    AFTERNOON_START,
    AFTERNOON_END,
    NIGHT_START,
    NIGHT_END,
    NIGHT_WINDOW_START,
    NIGHT_WINDOW_END
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContractConfigScreen(
    formState: ContractFormState,
    irpfPreview: IrpfCalculationDetails?,
    isOnboarding: Boolean,
    onContractTypeSelected: (ContractType) -> Unit,
    onStartDateSelected: (WorkDate) -> Unit,
    onEndDateSelected: (WorkDate?) -> Unit,
    onPagasSelected: (Int) -> Unit,
    onDailyHoursChanged: (String) -> Unit,
    onNormalRateChanged: (String) -> Unit,
    onExtraRateChanged: (String) -> Unit,
    onHasFixedBonusChanged: (Boolean) -> Unit,
    onFixedBonusChanged: (String) -> Unit,
    onOvertimeHandlingModeSelected: (OvertimeHandlingMode) -> Unit,
    onMonthlyOvertimeCapChanged: (String) -> Unit,
    onShiftRegimeSelected: (ShiftRegime) -> Unit,
    onInitialShiftSelected: (WorkShiftType) -> Unit,
    onMorningStartChanged: (String) -> Unit,
    onMorningEndChanged: (String) -> Unit,
    onAfternoonStartChanged: (String) -> Unit,
    onAfternoonEndChanged: (String) -> Unit,
    onNightStartChanged: (String) -> Unit,
    onNightEndChanged: (String) -> Unit,
    onNightWindowStartChanged: (String) -> Unit,
    onNightWindowEndChanged: (String) -> Unit,
    onNightBonusModeSelected: (NightBonusMode) -> Unit,
    onNightBonusValueChanged: (String) -> Unit,
    onSsModalitySelected: (SsContractModality) -> Unit,
    onSsCcChanged: (String) -> Unit,
    onSsUnemploymentChanged: (String) -> Unit,
    onSsFpChanged: (String) -> Unit,
    onSsMeiChanged: (String) -> Unit,
    onOvertimeSsTypeSelected: (OvertimeSsType) -> Unit,
    onHasExemptAllowancesChanged: (Boolean) -> Unit,
    onMonthlyExemptAllowanceChanged: (String) -> Unit,
    onAutoIrpfChanged: (Boolean) -> Unit,
    onFamilySituationSelected: (FamilySituation) -> Unit,
    onIrpfChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateBack: (() -> Unit)? = null
) {
    if (!isOnboarding && onNavigateBack != null) {
        BackHandler { onNavigateBack() }
    }

    var activeDateTarget by remember { mutableStateOf<ActiveDateTarget?>(null) }
    var activeTimeTarget by remember { mutableStateOf<ActiveTimeTarget?>(null) }

    // Accordions closed by default for compact single-screen overview
    var shiftsExpanded by rememberSaveable { mutableStateOf(false) }
    var ssExpanded by rememberSaveable { mutableStateOf(false) }
    var irpfExpanded by rememberSaveable { mutableStateOf(false) }

    val semanticColors = LocalJornadappColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isOnboarding) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        if (onNavigateBack != null) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier.testTag("settings_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                tonalElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(50.dp)
                            .testTag("save_contract_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOnboarding) {
                                stringResource(R.string.save_and_continue)
                            } else {
                                stringResource(R.string.save_changes)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .then(if (isOnboarding) Modifier.statusBarsPadding() else Modifier)
                    .padding(horizontal = 14.dp, vertical = if (isOnboarding) 10.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isOnboarding) {
                    OnboardingHeroHeader()
                }

                AnimatedVisibility(
                    visible = formState.validationError != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = formState.validationError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // 1. Contrato y pagas (siempre visible y compacto)
                SectionCard(
                    title = "Contrato y pagas",
                    icon = Icons.Filled.Badge
                ) {
                    val isTemporal = formState.contractType == ContractType.TEMPORAL
                    val temporalRequester = rememberAutoScrollRequester(isTemporal)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(temporalRequester),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactDropdownField(
                            label = "Contrato",
                            selectedLabel = formState.contractType.displayName,
                            options = ContractType.entries,
                            optionLabel = { it.displayName },
                            onOptionSelected = onContractTypeSelected,
                            testTag = "contract_type_dropdown",
                            modifier = Modifier.weight(1.05f)
                        )

                        CompactDatePickerField(
                            label = "Inicio",
                            valueText = formState.startDate?.formatShort() ?: "Elegir",
                            hasValue = formState.startDate != null,
                            icon = Icons.Filled.CalendarMonth,
                            showIcon = !isTemporal,
                            testTag = "start_date_picker_field",
                            modifier = Modifier.weight(1f),
                            onClick = { activeDateTarget = ActiveDateTarget.START }
                        )

                        if (isTemporal) {
                            CompactDatePickerField(
                                label = "Fin",
                                valueText = formState.endDate?.formatShort() ?: "Elegir",
                                hasValue = formState.endDate != null,
                                icon = Icons.Filled.EventAvailable,
                                showIcon = false,
                                testTag = "end_date_picker_field",
                                modifier = Modifier.weight(1f),
                                onClick = { activeDateTarget = ActiveDateTarget.END }
                            )
                        }
                    }

                    val availableInitialShifts = when (formState.shiftRegime) {
                        ShiftRegime.SINGLE_MORNING -> listOf(WorkShiftType.MORNING)
                        ShiftRegime.TWO_SHIFTS -> listOf(WorkShiftType.MORNING, WorkShiftType.AFTERNOON)
                        ShiftRegime.THREE_SHIFTS -> listOf(WorkShiftType.MORNING, WorkShiftType.AFTERNOON, WorkShiftType.NIGHT)
                    }
                    val showInitialShift = formState.shiftRegime != ShiftRegime.SINGLE_MORNING
                    val initialShiftRequester = rememberAutoScrollRequester(showInitialShift)
                    AnimatedVisibility(
                        visible = showInitialShift,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(initialShiftRequester),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val selectedInitialShift = if (formState.initialShift in availableInitialShifts) {
                            formState.initialShift
                        } else {
                            WorkShiftType.MORNING
                        }
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            CompactDropdownField(
                                label = stringResource(R.string.initial_shift_label),
                                selectedLabel = selectedInitialShift.displayName,
                                options = availableInitialShifts,
                                optionLabel = { it.displayName },
                                optionSubtitle = { shift ->
                                    when (formState.shiftRegime) {
                                        ShiftRegime.TWO_SHIFTS -> if (shift == WorkShiftType.MORNING) {
                                            "Rotación semanal: Mañana ↔ Tarde"
                                        } else {
                                            "Rotación semanal: Tarde ↔ Mañana"
                                        }
                                        ShiftRegime.THREE_SHIFTS -> when (shift) {
                                            WorkShiftType.MORNING -> "Rotación semanal: Mañana → Tarde → Noche"
                                            WorkShiftType.AFTERNOON -> "Rotación semanal: Tarde → Noche → Mañana"
                                            WorkShiftType.NIGHT -> "Rotación semanal: Noche → Mañana → Tarde"
                                        }
                                        ShiftRegime.SINGLE_MORNING -> null
                                    }
                                },
                                onOptionSelected = onInitialShiftSelected,
                                testTag = "initial_shift_dropdown"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val pagasOptions = remember { listOf(12, 14) }
                    CompactDropdownField(
                        label = stringResource(R.string.pagas_count_label),
                        selectedLabel = if (formState.pagasCount == 14) {
                            stringResource(R.string.pagas_14)
                        } else {
                            stringResource(R.string.pagas_12)
                        },
                        options = pagasOptions,
                        optionLabel = { count ->
                            if (count == 14) "14 pagas (verano y Navidad)" else "12 pagas (prorrateadas)"
                        },
                        onOptionSelected = onPagasSelected,
                        testTag = "pagas_dropdown"
                    )
                }

                // 2. Jornada y tarifas (siempre visible y compacto)
                SectionCard(
                    title = "Jornada y tarifas",
                    icon = Icons.Filled.Payments
                ) {
                    NumericInputField(
                        value = formState.dailyHoursText,
                        onValueChange = onDailyHoursChanged,
                        label = stringResource(R.string.daily_hours_label),
                        suffix = "h/día",
                        leadingIcon = Icons.Filled.Schedule,
                        testTag = "daily_hours_input"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumericInputField(
                            value = formState.normalRateText,
                            onValueChange = onNormalRateChanged,
                            label = "Hora normal (€)",
                            suffix = "€/h",
                            leadingIcon = Icons.Filled.Euro,
                            testTag = "normal_rate_input",
                            modifier = Modifier.weight(1f)
                        )
                        NumericInputField(
                            value = formState.extraRateText,
                            onValueChange = onExtraRateChanged,
                            label = "Hora extra (€)",
                            suffix = "€/h",
                            leadingIcon = Icons.Filled.Euro,
                            testTag = "extra_rate_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CheckboxOptionRow(
                        checked = formState.hasFixedProductionBonus,
                        onCheckedChange = onHasFixedBonusChanged,
                        title = stringResource(R.string.production_bonus_checkbox),
                        subtitle = null,
                        testTag = "fixed_production_bonus_checkbox"
                    )

                    val plusBonusRequester = rememberAutoScrollRequester(formState.hasFixedProductionBonus)
                    AnimatedVisibility(
                        visible = formState.hasFixedProductionBonus,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(plusBonusRequester),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            NumericInputField(
                                value = formState.fixedProductionBonusText,
                                onValueChange = onFixedBonusChanged,
                                label = stringResource(R.string.production_bonus_amount_label),
                                suffix = "€/mes",
                                leadingIcon = Icons.Filled.Euro,
                                testTag = "fixed_production_bonus_input"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CompactDropdownField(
                        label = stringResource(R.string.overtime_mode_label),
                        selectedLabel = formState.overtimeHandlingMode.displayName,
                        options = OvertimeHandlingMode.entries,
                        optionLabel = { it.displayName },
                        optionSubtitle = { it.subtitle },
                        onOptionSelected = onOvertimeHandlingModeSelected,
                        testTag = "overtime_mode_dropdown"
                    )

                    val showMixedCap = formState.overtimeHandlingMode == OvertimeHandlingMode.MIXED_CAP
                    val mixedCapRequester = rememberAutoScrollRequester(showMixedCap)
                    AnimatedVisibility(
                        visible = showMixedCap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(mixedCapRequester),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NumericInputField(
                                value = formState.monthlyOvertimeCapText,
                                onValueChange = onMonthlyOvertimeCapChanged,
                                label = stringResource(R.string.monthly_overtime_cap_label),
                                suffix = "h/mes",
                                leadingIcon = Icons.Filled.Schedule,
                                testTag = "monthly_overtime_cap_input"
                            )
                            Text(
                                text = "Hasta ese tope cotizan como horas extras reales (límite legal 80 h/año); el exceso pasa a Plus de productividad.",
                                style = MaterialTheme.typography.labelSmall,
                                color = semanticColors.skyHighlight
                            )
                        }
                    }
                }

                // 3. Acordeón colapsable: Régimen de turnos
                val effectiveInitial = when (formState.shiftRegime) {
                    ShiftRegime.SINGLE_MORNING -> WorkShiftType.MORNING
                    ShiftRegime.TWO_SHIFTS -> if (formState.initialShift == WorkShiftType.NIGHT) WorkShiftType.MORNING else formState.initialShift
                    ShiftRegime.THREE_SHIFTS -> formState.initialShift
                }
                val shiftsSummary = when (formState.shiftRegime) {
                    ShiftRegime.SINGLE_MORNING -> "Solo mañana (${formState.morningStartText} - ${formState.morningEndText})"
                    ShiftRegime.TWO_SHIFTS -> "2 turnos · 1.ª sem: ${effectiveInitial.displayName}"
                    ShiftRegime.THREE_SHIFTS -> "3 turnos · 1.ª sem: ${effectiveInitial.displayName} · Noct. +${formState.nightBonusValueText.ifBlank { "0" }}${formState.nightBonusMode.suffix}"
                }
                CollapsibleAccordionCard(
                    title = "Turnos: $shiftsSummary",
                    icon = Icons.Filled.NightsStay,
                    expanded = shiftsExpanded,
                    onToggle = { shiftsExpanded = !shiftsExpanded },
                    testTag = "accordion_shifts"
                ) {
                    CompactDropdownField(
                        label = stringResource(R.string.shift_regime_label),
                        selectedLabel = formState.shiftRegime.displayName,
                        options = ShiftRegime.entries,
                        optionLabel = { it.displayName },
                        optionSubtitle = { it.subtitle },
                        onOptionSelected = onShiftRegimeSelected,
                        testTag = "shift_regime_dropdown"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShiftTimeRangeRow(
                            title = "Turno de mañana",
                            startValue = formState.morningStartText,
                            endValue = formState.morningEndText,
                            onStartChanged = onMorningStartChanged,
                            onEndChanged = onMorningEndChanged,
                            onPickStart = { activeTimeTarget = ActiveTimeTarget.MORNING_START },
                            onPickEnd = { activeTimeTarget = ActiveTimeTarget.MORNING_END },
                            startTestTag = "morning_start_input",
                            endTestTag = "morning_end_input"
                        )

                        val showTwoShifts = formState.shiftRegime.shiftCount >= 2
                        val twoShiftsRequester = rememberAutoScrollRequester(showTwoShifts)
                        AnimatedVisibility(
                            visible = showTwoShifts,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(twoShiftsRequester)
                        ) {
                            ShiftTimeRangeRow(
                                title = "Turno de tarde",
                                startValue = formState.afternoonStartText,
                                endValue = formState.afternoonEndText,
                                onStartChanged = onAfternoonStartChanged,
                                onEndChanged = onAfternoonEndChanged,
                                onPickStart = { activeTimeTarget = ActiveTimeTarget.AFTERNOON_START },
                                onPickEnd = { activeTimeTarget = ActiveTimeTarget.AFTERNOON_END },
                                startTestTag = "afternoon_start_input",
                                endTestTag = "afternoon_end_input"
                            )
                        }

                        // Mostrar Turno de noche, Franja nocturna legal y Plus de nocturnidad ÚNICAMENTE en 3 turnos
                        val showThreeShifts = formState.shiftRegime == ShiftRegime.THREE_SHIFTS
                        val threeShiftsRequester = rememberAutoScrollRequester(showThreeShifts)
                        AnimatedVisibility(
                            visible = showThreeShifts,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(threeShiftsRequester)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ShiftTimeRangeRow(
                                        title = "Turno de noche",
                                        startValue = formState.nightStartText,
                                        endValue = formState.nightEndText,
                                        onStartChanged = onNightStartChanged,
                                        onEndChanged = onNightEndChanged,
                                        onPickStart = { activeTimeTarget = ActiveTimeTarget.NIGHT_START },
                                        onPickEnd = { activeTimeTarget = ActiveTimeTarget.NIGHT_END },
                                        startTestTag = "night_start_input",
                                        endTestTag = "night_end_input"
                                    )

                                    ShiftTimeRangeRow(
                                        title = stringResource(R.string.night_window_label) + " (legal)",
                                        startValue = formState.nightWindowStartText,
                                        endValue = formState.nightWindowEndText,
                                        onStartChanged = onNightWindowStartChanged,
                                        onEndChanged = onNightWindowEndChanged,
                                        onPickStart = { activeTimeTarget = ActiveTimeTarget.NIGHT_WINDOW_START },
                                        onPickEnd = { activeTimeTarget = ActiveTimeTarget.NIGHT_WINDOW_END },
                                        startTestTag = "night_window_start_input",
                                        endTestTag = "night_window_end_input"
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.NightsStay,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(R.string.night_bonus_label),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                                NightBonusMode.entries.forEachIndexed { index, mode ->
                                                    SegmentedButton(
                                                        selected = formState.nightBonusMode == mode,
                                                        onClick = { onNightBonusModeSelected(mode) },
                                                        shape = SegmentedButtonDefaults.itemShape(
                                                            index = index,
                                                            count = NightBonusMode.entries.size
                                                        ),
                                                        modifier = Modifier.testTag("night_bonus_mode_${mode.name.lowercase()}")
                                                    ) {
                                                        Text(
                                                            text = mode.shortLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }

                                            NumericInputField(
                                                value = formState.nightBonusValueText,
                                                onValueChange = onNightBonusValueChanged,
                                                label = if (formState.nightBonusMode == NightBonusMode.PERCENTAGE) {
                                                    "Recargo nocturnidad (%)"
                                                } else {
                                                    "Importe extra por hora nocturna (€/h)"
                                                },
                                                suffix = formState.nightBonusMode.suffix,
                                                leadingIcon = Icons.Filled.NightsStay,
                                                testTag = "night_bonus_value_input"
                                            )

                                        val normalRateVal = parseSpanishDecimal(formState.normalRateText) ?: 0.0
                                        val bonusVal = parseSpanishDecimal(formState.nightBonusValueText) ?: 0.0
                                        if (formState.nightBonusMode == NightBonusMode.PERCENTAGE && normalRateVal > 0.0) {
                                            val perHourEuro = normalRateVal * (bonusVal.coerceAtLeast(0.0) / 100.0)
                                            Text(
                                                text = "Equivale a +${formatCurrencyEs(perHourEuro)}/h entre ${formState.nightWindowStartText} y ${formState.nightWindowEndText}.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = semanticColors.skyHighlight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Acordeón colapsable: Seguridad Social y dietas
                val ssHeaderSummary = buildString {
                    append("Seguridad Social: ${formatPercentEs(formState.computedBaseSsPercent)}")
                    if (formState.hasExemptAllowances) append(" · Dietas")
                }
                CollapsibleAccordionCard(
                    title = ssHeaderSummary,
                    icon = Icons.Filled.Shield,
                    expanded = ssExpanded,
                    onToggle = { ssExpanded = !ssExpanded },
                    testTag = "accordion_ss"
                ) {
                    CompactDropdownField(
                        label = "Modalidad de Seguridad Social (Desempleo)",
                        selectedLabel = formState.ssModality.displayName,
                        options = SsContractModality.entries,
                        optionLabel = { it.displayName },
                        optionSubtitle = { it.subtitle },
                        onOptionSelected = onSsModalitySelected,
                        testTag = "ss_modality_dropdown"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val isCustomSs = formState.ssModality == SsContractModality.PERSONALIZADO
                    val customSsRequester = rememberAutoScrollRequester(isCustomSs)
                    if (isCustomSs) {
                        Column(
                            modifier = Modifier.bringIntoViewRequester(customSsRequester),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NumericInputField(
                                    value = formState.ssCcText,
                                    onValueChange = onSsCcChanged,
                                    label = "Cont. Comunes (%)",
                                    suffix = "%",
                                    leadingIcon = null,
                                    testTag = "ss_custom_cc_input",
                                    modifier = Modifier.weight(1f)
                                )
                                NumericInputField(
                                    value = formState.ssUnemploymentText,
                                    onValueChange = onSsUnemploymentChanged,
                                    label = "Desempleo (%)",
                                    suffix = "%",
                                    leadingIcon = null,
                                    testTag = "ss_custom_unemployment_input",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NumericInputField(
                                    value = formState.ssFpText,
                                    onValueChange = onSsFpChanged,
                                    label = "Form. Prof. (%)",
                                    suffix = "%",
                                    leadingIcon = null,
                                    testTag = "ss_custom_fp_input",
                                    modifier = Modifier.weight(1f)
                                )
                                NumericInputField(
                                    value = formState.ssMeiText,
                                    onValueChange = onSsMeiChanged,
                                    label = "MEI (%)",
                                    suffix = "%",
                                    leadingIcon = null,
                                    testTag = "ss_custom_mei_input",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ss_breakdown_preview_card"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, semanticColors.subtleBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tipo base SS 2026",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatPercentEs(formState.computedBaseSsPercent),
                                        style = NumericBodyStyle,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("ss_readonly_value")
                                    )
                                }
                                Text(
                                    text = "CC 4,70 % + Desempleo ${formatPercentEs(formState.computedUnemploymentPercent)} + FP 0,10 % + MEI 0,15 %",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (formState.pagasCount == 14) {
                                        "14 pagas: prorrata +1/6 mensual en base (~7,58 % sobre bruto mes) y 0,00 € SS en pagas extras."
                                    } else {
                                        "12 pagas: cotiza directo sobre bruto ordinario. Tope 2026: 5.101,20 €/mes."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semanticColors.skyHighlight
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (formState.overtimeHandlingMode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "En modo productividad, todo el exceso cotiza dentro de Contingencias Comunes al ${formatPercentEs(formState.computedBaseSsPercent)}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        CompactDropdownField(
                            label = "Cotización de horas extras reales",
                            selectedLabel = "${formState.overtimeSsType.displayName} (${formatPercentEs(formState.computedOvertimeSsPercent)})",
                            options = OvertimeSsType.entries,
                            optionLabel = { type ->
                                val rate = type.baseRateWithoutUnemploymentFp +
                                    formState.computedUnemploymentPercent +
                                    formState.computedFpPercent
                                "${type.displayName} (${formatPercentEs(rate)})"
                            },
                            onOptionSelected = onOvertimeSsTypeSelected,
                            testTag = "overtime_ss_dropdown"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CheckboxOptionRow(
                        checked = formState.hasExemptAllowances,
                        onCheckedChange = onHasExemptAllowancesChanged,
                        title = "Cobro dietas / kilometraje exentos",
                        subtitle = "Se suman directo al Neto sin descuento de SS ni IRPF.",
                        testTag = "exempt_allowances_checkbox"
                    )

                    val exemptRequester = rememberAutoScrollRequester(formState.hasExemptAllowances)
                    AnimatedVisibility(
                        visible = formState.hasExemptAllowances,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(exemptRequester),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            NumericInputField(
                                value = formState.monthlyExemptAllowanceText,
                                onValueChange = onMonthlyExemptAllowanceChanged,
                                label = "Importe mensual fijo exento (€)",
                                suffix = "€/mes",
                                leadingIcon = Icons.Filled.DirectionsCar,
                                testTag = "monthly_exempt_allowance_input"
                            )
                        }
                    }
                }

                // 5. Acordeón colapsable: IRPF y situación familiar
                val irpfHeaderSummary = if (formState.autoIrpfEnabled) {
                    if (irpfPreview != null) {
                        "IRPF: Automático · ${formatPercentEs(irpfPreview.effectivePercent)} (Tramo ${irpfPreview.marginalBracketPercent.toInt()} %)"
                    } else {
                        "IRPF: Automático · ${formState.familySituation.displayName}"
                    }
                } else {
                    val manualVal = parseSpanishDecimal(formState.irpfText) ?: 0.0
                    "IRPF: Manual · ${formatPercentEs(manualVal)}"
                }
                CollapsibleAccordionCard(
                    title = irpfHeaderSummary,
                    icon = Icons.Filled.AccountBalance,
                    expanded = irpfExpanded,
                    onToggle = { irpfExpanded = !irpfExpanded },
                    testTag = "accordion_irpf"
                ) {
                    val irpfModeOptions = remember { listOf(true, false) }
                    CompactDropdownField(
                        label = stringResource(R.string.irpf_mode_label),
                        selectedLabel = if (formState.autoIrpfEnabled) {
                            "Automático (escala estatal 2 fases)"
                        } else {
                            "Manual (%)"
                        },
                        options = irpfModeOptions,
                        optionLabel = { auto ->
                            if (auto) "Automático (escala estatal 2 fases)" else "Manual (%)"
                        },
                        onOptionSelected = onAutoIrpfChanged,
                        testTag = "irpf_mode_dropdown"
                    )

                    val autoIrpfRequester = rememberAutoScrollRequester(formState.autoIrpfEnabled)
                    AnimatedVisibility(
                        visible = formState.autoIrpfEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(autoIrpfRequester),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactDropdownField(
                                label = stringResource(R.string.family_situation_label),
                                selectedLabel = formState.familySituation.displayName,
                                options = FamilySituation.entries,
                                optionLabel = { it.displayName },
                                onOptionSelected = onFamilySituationSelected,
                                testTag = "family_situation_dropdown"
                            )

                            if (irpfPreview != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("irpf_preview_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Porcentaje exacto de IRPF aplicable",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "Tramo correspondiente: ${irpfPreview.marginalBracketPercent.toInt()} % (${irpfPreview.bracketRangeLabel})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.testTag("irpf_preview_bracket_label")
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = formatPercentEs(irpfPreview.effectivePercent),
                                                style = NumericBodyStyle.copy(
                                                    fontSize = MaterialTheme.typography.titleMedium.fontSize
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("irpf_preview_effective_percent")
                                            )
                                        }

                                        if (irpfPreview.effectivePercent <= 0.001) {
                                            Text(
                                                text = "Retención 0,00 %: exento tras aplicar mínimo personal/familiar y reducción por rendimientos del trabajo.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = semanticColors.netPositive
                                            )
                                        }

                                        Text(
                                            text = if (irpfPreview.phase == IrpfPhase.PHASE_2_FIRST_FULL_MONTH) {
                                                "Fase 2 (${irpfPreview.referenceMonth?.formatSpanishTitle().orEmpty()}) · Bruto anual: ${formatCurrencyEs(irpfPreview.projectedAnnualGross)} · Base liquidable: ${formatCurrencyEs(irpfPreview.taxableBase)}"
                                            } else {
                                                "Fase 1 (solo horas normales) · Bruto anual: ${formatCurrencyEs(irpfPreview.projectedAnnualGross)} · Base liquidable: ${formatCurrencyEs(irpfPreview.taxableBase)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, semanticColors.subtleBorder)
                                ) {
                                    Text(
                                        text = "Introduce el precio por hora normal para calcular el porcentaje exacto de retención y el tramo de IRPF correspondiente.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    val manualIrpfRequester = rememberAutoScrollRequester(!formState.autoIrpfEnabled)
                    AnimatedVisibility(
                        visible = !formState.autoIrpfEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(manualIrpfRequester),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            NumericInputField(
                                value = formState.irpfText,
                                onValueChange = onIrpfChanged,
                                label = "Retención de IRPF manual (%)",
                                suffix = "%",
                                leadingIcon = null,
                                testTag = "irpf_input"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    val currentTarget = activeDateTarget
    if (currentTarget != null) {
        val initialDate = when (currentTarget) {
            ActiveDateTarget.START -> formState.startDate ?: WorkDate.today()
            ActiveDateTarget.END -> formState.endDate ?: formState.startDate ?: WorkDate.today()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.toUtcMillis()
        )
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val picked = WorkDate.fromUtcMillis(millis)
                            when (currentTarget) {
                                ActiveDateTarget.START -> onStartDateSelected(picked)
                                ActiveDateTarget.END -> onEndDateSelected(picked)
                            }
                        }
                        activeDateTarget = null
                    },
                    modifier = Modifier.testTag("date_picker_confirm")
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val currentTimeTarget = activeTimeTarget
    if (currentTimeTarget != null) {
        val rawCurrent = when (currentTimeTarget) {
            ActiveTimeTarget.MORNING_START -> formState.morningStartText
            ActiveTimeTarget.MORNING_END -> formState.morningEndText
            ActiveTimeTarget.AFTERNOON_START -> formState.afternoonStartText
            ActiveTimeTarget.AFTERNOON_END -> formState.afternoonEndText
            ActiveTimeTarget.NIGHT_START -> formState.nightStartText
            ActiveTimeTarget.NIGHT_END -> formState.nightEndText
            ActiveTimeTarget.NIGHT_WINDOW_START -> formState.nightWindowStartText
            ActiveTimeTarget.NIGHT_WINDOW_END -> formState.nightWindowEndText
        }
        val initialMinutes = NightTimeUtils.parseTimeMinutes(rawCurrent) ?: (8 * 60)
        val timePickerState = rememberTimePickerState(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { activeTimeTarget = null },
            title = { Text("Seleccionar hora") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val formatted = NightTimeUtils.formatMinutes(timePickerState.hour * 60 + timePickerState.minute)
                        when (currentTimeTarget) {
                            ActiveTimeTarget.MORNING_START -> onMorningStartChanged(formatted)
                            ActiveTimeTarget.MORNING_END -> onMorningEndChanged(formatted)
                            ActiveTimeTarget.AFTERNOON_START -> onAfternoonStartChanged(formatted)
                            ActiveTimeTarget.AFTERNOON_END -> onAfternoonEndChanged(formatted)
                            ActiveTimeTarget.NIGHT_START -> onNightStartChanged(formatted)
                            ActiveTimeTarget.NIGHT_END -> onNightEndChanged(formatted)
                            ActiveTimeTarget.NIGHT_WINDOW_START -> onNightWindowStartChanged(formatted)
                            ActiveTimeTarget.NIGHT_WINDOW_END -> onNightWindowEndChanged(formatted)
                        }
                        activeTimeTarget = null
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimeTarget = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> CompactDropdownField(
    label: String,
    selectedLabel: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    optionSubtitle: ((T) -> String?)? = null
) {
    val semanticColors = LocalJornadappColors.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = semanticColors.subtleBorder,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .testTag(testTag)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = optionLabel(option),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val sub = optionSubtitle?.invoke(option)
                            if (!sub.isNullOrBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun rememberAutoScrollRequester(expanded: Boolean): BringIntoViewRequester {
    val requester = remember { BringIntoViewRequester() }
    var previous by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded && !previous) {
            delay(150L)
            requester.bringIntoView()
            delay(160L)
            requester.bringIntoView()
        }
        previous = expanded
    }
    return requester
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CollapsibleAccordionCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    val accordionRequester = rememberAutoScrollRequester(expanded)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(accordionRequester),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else semanticColors.subtleBorder
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = if (expanded) "Contraer" else "Desplegar",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 14.dp)
                ) {
                    HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(10.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun CompactDatePickerField(
    label: String,
    valueText: String,
    hasValue: Boolean,
    icon: ImageVector,
    showIcon: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, semanticColors.subtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = valueText,
                    style = NumericBodyStyle.copy(
                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                    ),
                    color = if (hasValue) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showIcon) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ShiftTimeRangeRow(
    title: String,
    startValue: String,
    endValue: String,
    onStartChanged: (String) -> Unit,
    onEndChanged: (String) -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    startTestTag: String,
    endTestTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimeInputField(
                value = startValue,
                onValueChange = onStartChanged,
                label = "Inicio",
                onPickTime = onPickStart,
                testTag = startTestTag,
                modifier = Modifier.weight(1f)
            )
            TimeInputField(
                value = endValue,
                onValueChange = onEndChanged,
                label = "Fin",
                onPickTime = onPickEnd,
                testTag = endTestTag,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TimeInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    onPickTime: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalJornadappColors.current
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.length <= 5 && next.all { it.isDigit() || it == ':' }) {
                onValueChange(next)
            }
        },
        label = { Text(label, maxLines = 1) },
        placeholder = { Text("08:00") },
        singleLine = true,
        textStyle = NumericBodyStyle,
        trailingIcon = {
            IconButton(onClick = onPickTime) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Elegir $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = semanticColors.subtleBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun CheckboxOptionRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String?,
    testTag: String
) {
    val semanticColors = LocalJornadappColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                semanticColors.subtleBorder.copy(alpha = 0.7f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeroHeader() {
    val semanticColors = LocalJornadappColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = semanticColors.skyHighlight
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "· ${stringResource(R.string.onboarding_title)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, semanticColors.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun NumericInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suffix: String,
    leadingIcon: ImageVector?,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalJornadappColors.current
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.length <= 8 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                onValueChange(next)
            }
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        textStyle = NumericBodyStyle,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        suffix = {
            Text(
                text = suffix,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = semanticColors.subtleBorder,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
