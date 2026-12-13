package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractConfig
import com.example.domain.DayBreakdown
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import com.example.ui.MainUiState
import com.example.ui.SummaryTab
import com.example.ui.components.DayHoursBottomSheet
import com.example.ui.components.PayrollSummarySection
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBadgeStyle
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.util.formatHoursCompact
import com.example.ui.util.formatHoursInput
import com.example.ui.util.parseSpanishDecimal

private val WEEKDAY_HEADERS = listOf("L", "M", "X", "J", "V", "S", "D")

private enum class BatchScope(val label: String) {
    WEEKDAYS_MONTH("L-V del mes"),
    CURRENT_WEEK("Semana en curso"),
    CUSTOM_DAYS("Elegir días")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDashboardScreen(
    state: MainUiState.Dashboard,
    snackbarHostState: SnackbarHostState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onDayClick: (DayBreakdown) -> Unit,
    onDismissDaySheet: () -> Unit,
    onQuickSaveHours: (WorkDate, Double, Double, WorkShiftType, Double) -> Unit,
    onSaveDayHours: (WorkDate, Double, Double, WorkShiftType, Double) -> Unit,
    onClearDayHours: (WorkDate) -> Unit,
    onApplyBatchShiftTemplate: (List<WorkDate>, WorkShiftType, Double) -> Unit,
    onTabSelected: (SummaryTab) -> Unit,
    onExportMonthlyPdf: () -> Unit,
    onExportMonthlyCsv: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val today = remember { WorkDate.today() }
    val semanticColors = LocalJornadappColors.current
    var showBatchTemplateSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = semanticColors.skyHighlight
                        )
                        Text(
                            text = "${state.config.contractType.displayName} · ${state.config.pagasCount} pagas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("worker_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = stringResource(R.string.worker_profile_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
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
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalendarCard(
                    config = state.config,
                    summary = state.summary,
                    today = today,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onJumpToCurrentMonth = onJumpToCurrentMonth,
                    onOpenBatchTemplate = { showBatchTemplateSheet = true },
                    onDayClick = onDayClick
                )

                PayrollSummarySection(
                    config = state.config,
                    summary = state.summary,
                    activeTab = state.summaryTab,
                    onTabSelected = onTabSelected,
                    onExportPdf = onExportMonthlyPdf,
                    onExportCsv = onExportMonthlyCsv
                )
            }
        }
    }

    val selectedDay = state.selectedDayBreakdown
    if (selectedDay != null) {
        DayHoursBottomSheet(
            day = selectedDay,
            config = state.config,
            onDismiss = onDismissDaySheet,
            onQuickSaveHours = onQuickSaveHours,
            onSaveAndClose = onSaveDayHours,
            onClearDay = onClearDayHours
        )
    }

    if (showBatchTemplateSheet) {
        BatchShiftTemplateBottomSheet(
            config = state.config,
            summary = state.summary,
            today = today,
            onDismiss = { showBatchTemplateSheet = false },
            onApply = { dates, shift, hours ->
                showBatchTemplateSheet = false
                onApplyBatchShiftTemplate(dates, shift, hours)
            }
        )
    }
}

@Composable
private fun CalendarCard(
    config: ContractConfig,
    summary: MonthlyPayrollSummary,
    today: WorkDate,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onOpenBatchTemplate: () -> Unit,
    onDayClick: (DayBreakdown) -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    val showShiftBadge = config.availableShifts.size > 1
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Month header with navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.testTag("prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.prev_month_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onJumpToCurrentMonth)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = summary.yearMonth.formatSpanishTitle(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Vigencia: ${config.validityRangeText()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next_month_cd),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Quick batch shift template action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onOpenBatchTemplate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("open_batch_template_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Aplicar turno / plantilla",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Weekday header (Lunes - Domingo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WEEKDAY_HEADERS.forEachIndexed { idx, dayName ->
                    val isWeekend = idx >= 5
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isWeekend) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Calendar weeks grid
            val allDays = summary.dayBreakdowns.values.toList()
            val weekChunks = allDays.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                weekChunks.forEach { weekDays ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekDays.forEach { day ->
                            CalendarDayCell(
                                day = day,
                                isToday = day.date == today,
                                showShiftBadge = showShiftBadge,
                                modifier = Modifier.weight(1f),
                                onClick = { onDayClick(day) }
                            )
                        }
                    }
                }
            }

            // Compact legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendPill(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    label = "Normales"
                )
                LegendPill(
                    color = semanticColors.overtimeContainer,
                    textColor = semanticColors.overtimeAccent,
                    label = "Con extra"
                )
                if (config.hasNightShiftOrOverlap) {
                    LegendPill(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        textColor = MaterialTheme.colorScheme.primary,
                        label = "Nocturnas",
                        showMoon = true
                    )
                }
                LegendPill(
                    color = semanticColors.outOfContractSurface,
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "Fuera vigencia",
                    showLock = true
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: DayBreakdown,
    isToday: Boolean,
    showShiftBadge: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    val cellShape = RoundedCornerShape(12.dp)

    val containerColor = when {
        !day.inContract -> semanticColors.outOfContractSurface
        day.contributedToOvertime -> semanticColors.overtimeContainer.copy(alpha = 0.55f)
        day.hasNightHours -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        day.hasHours -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    val borderStroke = when {
        isToday && day.inContract -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        day.contributedToOvertime -> BorderStroke(1.dp, semanticColors.overtimeAccent.copy(alpha = 0.65f))
        day.hasNightHours -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        !day.inContract -> BorderStroke(0.5.dp, semanticColors.subtleBorder.copy(alpha = 0.4f))
        else -> BorderStroke(0.5.dp, semanticColors.subtleBorder.copy(alpha = 0.7f))
    }

    val contentAlpha = when {
        !day.inContract -> 0.48f
        !day.inSelectedMonth -> 0.52f
        else -> 1f
    }

    Box(
        modifier = modifier
            .height(68.dp)
            .clip(cellShape)
            .background(containerColor)
            .border(borderStroke, cellShape)
            .clickable(onClick = onClick)
            .alpha(contentAlpha)
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .testTag("calendar_day_${day.date.year}_${day.date.month}_${day.date.day}"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = day.date.day.toString(),
                    style = NumericBodyStyle.copy(
                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isToday && day.inContract) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (day.hasNightHours) {
                    Icon(
                        imageVector = Icons.Filled.NightsStay,
                        contentDescription = "Horas nocturnas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }

            when {
                !day.inContract -> {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Fuera de vigencia",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                }
                day.hasHours -> {
                    val baseLabel = if (day.contributedToOvertime) {
                        if (day.normalHours > 0.0001) {
                            "${formatHoursCompact(day.normalHours)}+${formatHoursCompact(day.extraHours)}"
                        } else {
                            "+${formatHoursCompact(day.extraHours)}"
                        }
                    } else {
                        formatHoursCompact(day.totalHours)
                    }
                    val suffixParts = buildString {
                        if (showShiftBadge) append("·${day.shiftType.shortLabel}")
                        if (day.hasExemptAllowance) append("·€")
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (day.contributedToOvertime) {
                            semanticColors.overtimeContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = "$baseLabel$suffixParts",
                            style = NumericBadgeStyle.copy(
                                lineHeight = NumericBadgeStyle.fontSize * 1.1f
                            ),
                            color = if (day.contributedToOvertime) {
                                semanticColors.overtimeAccent
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                        )
                    }
                }
                day.hasExemptAllowance -> {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "+€",
                            style = NumericBadgeStyle,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
                else -> {
                    if (showShiftBadge) {
                        Text(
                            text = day.scheduledShift.shortLabel,
                            style = NumericBadgeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            maxLines = 1
                        )
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BatchShiftTemplateBottomSheet(
    config: ContractConfig,
    summary: MonthlyPayrollSummary,
    today: WorkDate,
    onDismiss: () -> Unit,
    onApply: (List<WorkDate>, WorkShiftType, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableShifts = config.availableShifts
    val defaultAnchor = if (today.yearMonth() == summary.yearMonth) today else summary.yearMonth.atDay(1)
    var selectedShift by remember { mutableStateOf(config.scheduledShiftForDate(defaultAnchor)) }
    var hoursText by remember { mutableStateOf(formatHoursInput(config.dailyHoursLimit)) }
    var selectedScope by remember { mutableStateOf(BatchScope.WEEKDAYS_MONTH) }
    val customSelectedDays = remember { mutableStateListOf<WorkDate>() }
    var errorText by remember { mutableStateOf<String?>(null) }

    val monthDaysInContract = remember(summary.yearMonth, config) {
        summary.dayBreakdowns.values
            .filter { it.inSelectedMonth && it.inContract }
            .map { it.date }
            .sorted()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Aplicar turno a varios días",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Rellena rápidamente varios días de ${summary.yearMonth.formatSpanishTitle()} con un turno y horas fijas. Las horas nocturnas se calcularán automáticamente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (availableShifts.size > 1) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    availableShifts.forEachIndexed { index, shift ->
                        SegmentedButton(
                            selected = selectedShift == shift,
                            onClick = { selectedShift = shift },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = availableShifts.size)
                        ) {
                            Text(shift.displayName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = hoursText,
                onValueChange = { next ->
                    if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                        hoursText = next
                        errorText = null
                    }
                },
                label = { Text("Horas por día") },
                singleLine = true,
                textStyle = NumericBodyStyle,
                leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                suffix = { Text("h/día") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                BatchScope.entries.forEachIndexed { index, scope ->
                    SegmentedButton(
                        selected = selectedScope == scope,
                        onClick = {
                            selectedScope = scope
                            errorText = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = BatchScope.entries.size)
                    ) {
                        Text(scope.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }

            if (selectedScope == BatchScope.CUSTOM_DAYS) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    monthDaysInContract.forEach { d ->
                        val picked = d in customSelectedDays
                        FilterChip(
                            selected = picked,
                            onClick = {
                                if (picked) customSelectedDays.remove(d) else customSelectedDays.add(d)
                                errorText = null
                            },
                            label = { Text(d.day.toString(), style = NumericBodyStyle) }
                        )
                    }
                }
            }

            errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val parsedHours = parseSpanishDecimal(hoursText)
                    if (parsedHours == null || parsedHours <= 0.0 || parsedHours > 24.0) {
                        errorText = "Introduce un número de horas válido (entre 0,5 y 24)."
                        return@Button
                    }
                    val targetDates = when (selectedScope) {
                        BatchScope.WEEKDAYS_MONTH -> monthDaysInContract.filter { it.dayOfWeekIso() in 1..5 }
                        BatchScope.CURRENT_WEEK -> {
                            val anchor = if (today.yearMonth() == summary.yearMonth) today else summary.yearMonth.atDay(1)
                            val weekStart = anchor.startOfWeekMonday()
                            (0..6).map { weekStart.plusDays(it.toLong()) }
                                .filter { it.yearMonth() == summary.yearMonth && config.isDateWithinContract(it) }
                        }
                        BatchScope.CUSTOM_DAYS -> customSelectedDays.toList()
                    }
                    if (targetDates.isEmpty()) {
                        errorText = "Selecciona al menos un día válido dentro del contrato."
                        return@Button
                    }
                    onApply(targetDates, selectedShift, parsedHours)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_batch_template_confirm_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Aplicar plantilla", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LegendPill(
    color: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    label: String,
    showLock: Boolean = false,
    showMoon: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            if (showLock) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(8.dp)
                )
            } else if (showMoon) {
                Icon(
                    imageVector = Icons.Filled.NightsStay,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
