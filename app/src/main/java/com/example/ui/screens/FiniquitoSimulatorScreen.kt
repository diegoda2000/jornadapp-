package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractConfig
import com.example.domain.DailyWorkInput
import com.example.domain.FiniquitoCalculator
import com.example.domain.TerminationCause
import com.example.domain.WorkDate
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.theme.NumericHeadlineStyle
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatHoursInput
import com.example.ui.util.parseSpanishDecimal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiniquitoSimulatorScreen(
    config: ContractConfig,
    dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }
    val semanticColors = LocalJornadappColors.current

    val defaultDailySalary = remember(config) {
        FiniquitoCalculator.estimateDefaultDailySalary(config)
    }

    var selectedCause by remember {
        mutableStateOf(
            if (config.endDate != null) TerminationCause.FIN_CONTRATO_TEMPORAL else TerminationCause.DESPIDO_OBJETIVO
        )
    }
    var terminationDate by remember {
        mutableStateOf(config.endDate ?: WorkDate.today())
    }
    var takenVacationsText by remember { mutableStateOf("0") }
    var dailySalaryText by remember(config) { mutableStateOf(formatHoursInput(defaultDailySalary)) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedTakenVacations = (parseSpanishDecimal(takenVacationsText) ?: 0.0).coerceAtLeast(0.0)
    val parsedDailySalary = parseSpanishDecimal(dailySalaryText)?.coerceAtLeast(0.0) ?: defaultDailySalary

    val breakdown = remember(config, terminationDate, selectedCause, parsedTakenVacations, dailyInputsByEpochDay, parsedDailySalary) {
        FiniquitoCalculator.calculate(
            config = config,
            terminationDate = terminationDate,
            cause = selectedCause,
            takenVacationDays = parsedTakenVacations,
            dailyInputsByEpochDay = dailyInputsByEpochDay,
            customDailySalary = parsedDailySalary
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.finiquito_simulator_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("finiquito_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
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
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(1.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(21.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Calculate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Finiquito neto estimado",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = formatCurrencyEs(breakdown.totalNetEstimated),
                                style = NumericHeadlineStyle,
                                color = semanticColors.netPositive,
                                modifier = Modifier.testTag("finiquito_net_value")
                            )
                            HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Total bruto",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatCurrencyEs(breakdown.totalGrossBeforeDeductions),
                                        style = NumericBodyStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Antigüedad computada",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${breakdown.totalServiceDays} días",
                                        style = NumericBodyStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Parameters card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, semanticColors.subtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Parámetros de salida",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showDatePicker = true }
                                .testTag("finiquito_date_picker_field"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, semanticColors.subtleBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Fecha de baja / fin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = terminationDate.formatShort(),
                                        style = NumericBodyStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Elegir fecha de baja",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = takenVacationsText,
                                onValueChange = { next ->
                                    if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                                        takenVacationsText = next
                                    }
                                },
                                label = { Text("Vacaciones disfrutadas", maxLines = 1) },
                                singleLine = true,
                                textStyle = NumericBodyStyle,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.BeachAccess,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                suffix = { Text("días") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = semanticColors.subtleBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("finiquito_taken_vacations_input")
                            )

                            OutlinedTextField(
                                value = dailySalaryText,
                                onValueChange = { next ->
                                    if (next.length <= 8 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                                        dailySalaryText = next
                                    }
                                },
                                label = { Text("Salario día reg.", maxLines = 1) },
                                singleLine = true,
                                textStyle = NumericBodyStyle,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Euro,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { dailySalaryText = formatHoursInput(defaultDailySalary) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Recalcular salario diario",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                suffix = { Text("€/d") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = semanticColors.subtleBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("finiquito_daily_salary_input")
                            )
                        }

                        Text(
                            text = "Motivo de extinción",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TerminationCause.entries.forEach { cause ->
                                val selected = selectedCause == cause
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedCause = cause }
                                        .testTag("termination_cause_${cause.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else semanticColors.subtleBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { selectedCause = cause }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cause.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = cause.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Detailed breakdown card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, semanticColors.subtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Desglose del finiquito",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        FiniquitoLineRow(
                            label = "Salario pendiente del mes (${terminationDate.day} días / horas)",
                            value = formatCurrencyEs(breakdown.pendingCurrentMonthGross)
                        )
                        if (config.pagasCount == 14) {
                            FiniquitoLineRow(
                                label = "Pagas extras devengadas (semestre)",
                                value = formatCurrencyEs(breakdown.accruedExtraPayGross)
                            )
                        }
                        val unusedStr = String.format(Locale("es", "ES"), "%.1f", breakdown.unusedVacationDays)
                        val accruedStr = String.format(Locale("es", "ES"), "%.1f", breakdown.accruedVacationDays)
                        FiniquitoLineRow(
                            label = "Vacaciones no disfrutadas ($unusedStr de $accruedStr d.)",
                            value = formatCurrencyEs(breakdown.unusedVacationGross)
                        )
                        val indDaysStr = String.format(Locale("es", "ES"), "%.1f", breakdown.indemnityDays)
                        FiniquitoLineRow(
                            label = "Indemnización ($indDaysStr días)",
                            value = formatCurrencyEs(breakdown.indemnityGross),
                            valueColor = if (breakdown.indemnityGross > 0.001) semanticColors.skyHighlight else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.65f))

                        FiniquitoLineRow(
                            label = "Retención IRPF estimada",
                            value = "- ${formatCurrencyEs(breakdown.estimatedIrpfDeduction)}",
                            valueColor = semanticColors.deductionNegative
                        )
                        FiniquitoLineRow(
                            label = "Seguridad Social estimada",
                            value = "- ${formatCurrencyEs(breakdown.estimatedSsDeduction)}",
                            valueColor = semanticColors.deductionNegative
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = terminationDate.toUtcMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            terminationDate = WorkDate.fromUtcMillis(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun FiniquitoLineRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = NumericBodyStyle,
            color = valueColor
        )
    }
}
