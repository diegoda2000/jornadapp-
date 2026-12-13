package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractConfig
import com.example.domain.DayBreakdown
import com.example.domain.NightTimeUtils
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatHoursCompact
import com.example.ui.util.formatHoursInput
import com.example.ui.util.parseSpanishDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayHoursBottomSheet(
    day: DayBreakdown,
    config: ContractConfig,
    onDismiss: () -> Unit,
    onQuickSaveHours: (WorkDate, Double, Double, WorkShiftType, Double) -> Unit,
    onSaveAndClose: (WorkDate, Double, Double, WorkShiftType, Double) -> Unit,
    onClearDay: (WorkDate) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalJornadappColors.current
    val availableShifts = config.availableShifts

    val autoScheduledShift = remember(day.date, config) {
        config.scheduledShiftForDate(day.date)
    }
    val initialShift = if (day.hasHours && day.shiftType in availableShifts) {
        day.shiftType
    } else {
        autoScheduledShift
    }

    var selectedShift by remember(day.date, config) {
        mutableStateOf(initialShift)
    }
    var hoursText by remember(day.date) {
        mutableStateOf(formatHoursInput(day.totalHours))
    }
    var isNightOverride by remember(day.date, config) {
        val initialAuto = config.calculateAutoNightHours(initialShift, day.totalHours)
        mutableStateOf(day.hasHours && kotlin.math.abs(day.nightHours - initialAuto) > 0.02)
    }
    var nightHoursText by remember(day.date, config) {
        val initialNight = if (day.hasHours) day.nightHours else config.calculateAutoNightHours(initialShift, day.totalHours)
        mutableStateOf(if (initialNight > 0.0001) formatHoursInput(initialNight) else "0")
    }
    var exemptText by remember(day.date) {
        mutableStateOf(if (day.exemptAllowance > 0.0001) formatHoursInput(day.exemptAllowance) else "")
    }
    var inputError by remember(day.date) {
        mutableStateOf<String?>(null)
    }

    fun recalculateAutoNightIfAllowed(newShift: WorkShiftType, newHours: Double) {
        if (!isNightOverride) {
            val autoNight = config.calculateAutoNightHours(newShift, newHours)
            nightHoursText = formatHoursInput(autoNight).ifEmpty { "0" }
        }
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.log_hours_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = day.date.formatLongSpanish(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (availableShifts.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.day_shift_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (selectedShift == autoScheduledShift) {
                                    "Turno automático: ${autoScheduledShift.displayName}"
                                } else {
                                    "Cambio puntual (toca ${autoScheduledShift.displayName})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedShift == autoScheduledShift) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    semanticColors.overtimeAccent
                                },
                                modifier = Modifier.testTag("auto_shift_badge")
                            )
                        }
                        Text(
                            text = config.shiftRangeFor(selectedShift).formatRange(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        availableShifts.forEachIndexed { index, shift ->
                            SegmentedButton(
                                selected = selectedShift == shift,
                                onClick = {
                                    selectedShift = shift
                                    isNightOverride = false
                                    val parsedH = (parseSpanishDecimal(hoursText) ?: 0.0).coerceIn(0.0, 24.0)
                                    val autoNight = config.calculateAutoNightHours(shift, parsedH)
                                    nightHoursText = formatHoursInput(autoNight).ifEmpty { "0" }
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = availableShifts.size
                                ),
                                modifier = Modifier.testTag("day_shift_${shift.name.lowercase()}")
                            ) {
                                Text(shift.displayName, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            val liveHours = (parseSpanishDecimal(hoursText) ?: 0.0).coerceIn(0.0, 24.0)
            val (liveNormal, liveExtra) = config.splitDayHours(day.date, liveHours)
            val liveNight = (parseSpanishDecimal(nightHoursText) ?: 0.0).coerceIn(0.0, liveHours)
            val liveNightBonusEuro = liveNight * config.effectiveNightHourlyRate
            val isWeekendDay = day.date.isWeekend()

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, semanticColors.subtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isWeekendDay) "Fin de semana" else "Jornada diaria",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isWeekendDay) {
                            Text(
                                text = "100 % horas extras",
                                style = MaterialTheme.typography.labelSmall,
                                color = semanticColors.overtimeAccent
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isWeekendDay) {
                            Text(
                                text = "${formatHoursCompact(liveNormal)} / ${formatHoursCompact(config.dailyHoursLimit)}",
                                style = NumericBodyStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (liveExtra > 0.001) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = semanticColors.overtimeContainer
                            ) {
                                Text(
                                    text = "+${formatHoursCompact(liveExtra)} extra",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semanticColors.overtimeAccent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (liveNight > 0.001) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${formatHoursCompact(liveNight)} noc. (+${formatCurrencyEs(liveNightBonusEuro)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = hoursText,
                onValueChange = { next ->
                    if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                        hoursText = next
                        inputError = null
                        val parsedH = (parseSpanishDecimal(next) ?: 0.0).coerceIn(0.0, 24.0)
                        recalculateAutoNightIfAllowed(selectedShift, parsedH)
                    }
                },
                label = { Text(stringResource(R.string.hours_worked_input_label)) },
                placeholder = { Text("Ej. 8 o 7.5") },
                singleLine = true,
                textStyle = NumericBodyStyle,
                isError = inputError != null,
                supportingText = inputError?.let { err ->
                    { Text(text = err, color = MaterialTheme.colorScheme.error) }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                suffix = {
                    Text(
                        text = "horas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = semanticColors.subtleBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_hours_input")
            )

            AnimatedVisibility(visible = config.hasNightShiftOrOverlap || liveNight > 0.001 || day.hasNightHours) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = nightHoursText,
                        onValueChange = { next ->
                            if (next.length <= 6 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                                nightHoursText = next
                                isNightOverride = true
                                inputError = null
                            }
                        },
                        label = { Text(stringResource(R.string.day_night_hours_label)) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        textStyle = NumericBodyStyle,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.NightsStay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = if (isNightOverride) {
                            {
                                TextButton(
                                    onClick = {
                                        isNightOverride = false
                                        val parsedH = (parseSpanishDecimal(hoursText) ?: 0.0).coerceIn(0.0, 24.0)
                                        val autoNight = config.calculateAutoNightHours(selectedShift, parsedH)
                                        nightHoursText = formatHoursInput(autoNight).ifEmpty { "0" }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Auto",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Auto", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else null,
                        suffix = {
                            Text(
                                text = "h noct.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        supportingText = {
                            val windowStr = "${NightTimeUtils.formatMinutes(config.nightWindowStartMinutes)} - ${NightTimeUtils.formatMinutes(config.nightWindowEndMinutes)}"
                            val bonusHint = if (liveNight > 0.001) {
                                " · Plus nocturnidad: +${formatCurrencyEs(liveNightBonusEuro)}"
                            } else {
                                ""
                            }
                            Text(
                                text = "Franja nocturna ($windowStr)$bonusHint · Calculado automáticamente según inicio del turno.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = semanticColors.subtleBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("day_night_hours_input")
                    )
                }
            }

            if (config.hasExemptAllowances) {
                OutlinedTextField(
                    value = exemptText,
                    onValueChange = { next ->
                        if (next.length <= 8 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                            exemptText = next
                            inputError = null
                        }
                    },
                    label = { Text(stringResource(R.string.day_exempt_allowance_label)) },
                    placeholder = { Text("Opcional, ej. 24.50") },
                    singleLine = true,
                    textStyle = NumericBodyStyle,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            tint = semanticColors.skyHighlight
                        )
                    },
                    suffix = {
                        Text(
                            text = "€",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = semanticColors.subtleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("day_exempt_allowance_input")
                )
            }

            // Quick action buttons: +4h, +8h, Borrar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val current = parseSpanishDecimal(hoursText) ?: 0.0
                        val updated = (current + 4.0).coerceIn(0.0, 24.0)
                        val exemptVal = if (config.hasExemptAllowances) {
                            (parseSpanishDecimal(exemptText) ?: 0.0).coerceAtLeast(0.0)
                        } else {
                            day.exemptAllowance
                        }
                        hoursText = formatHoursInput(updated)
                        val nightVal = if (isNightOverride) {
                            (parseSpanishDecimal(nightHoursText) ?: 0.0).coerceIn(0.0, updated)
                        } else {
                            config.calculateAutoNightHours(selectedShift, updated).also {
                                nightHoursText = formatHoursInput(it).ifEmpty { "0" }
                            }
                        }
                        inputError = null
                        onQuickSaveHours(day.date, updated, exemptVal, selectedShift, nightVal)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_4h_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "4 h", style = MaterialTheme.typography.labelLarge)
                }

                FilledTonalButton(
                    onClick = {
                        val current = parseSpanishDecimal(hoursText) ?: 0.0
                        val updated = (current + 8.0).coerceIn(0.0, 24.0)
                        val exemptVal = if (config.hasExemptAllowances) {
                            (parseSpanishDecimal(exemptText) ?: 0.0).coerceAtLeast(0.0)
                        } else {
                            day.exemptAllowance
                        }
                        hoursText = formatHoursInput(updated)
                        val nightVal = if (isNightOverride) {
                            (parseSpanishDecimal(nightHoursText) ?: 0.0).coerceIn(0.0, updated)
                        } else {
                            config.calculateAutoNightHours(selectedShift, updated).also {
                                nightHoursText = formatHoursInput(it).ifEmpty { "0" }
                            }
                        }
                        inputError = null
                        onQuickSaveHours(day.date, updated, exemptVal, selectedShift, nightVal)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_8h_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "8 h", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { onClearDay(day.date) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("clear_day_hours_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.clear_hours),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Button(
                onClick = {
                    val trimmedHours = hoursText.trim()
                    val trimmedExempt = exemptText.trim()
                    val trimmedNight = nightHoursText.trim()

                    val parsedExempt = if (!config.hasExemptAllowances) {
                        day.exemptAllowance
                    } else if (trimmedExempt.isEmpty()) {
                        0.0
                    } else {
                        val value = parseSpanishDecimal(trimmedExempt)
                        if (value == null || value < 0.0) {
                            inputError = "Introduce un importe válido para dietas / km."
                            return@Button
                        }
                        value
                    }

                    if (trimmedHours.isEmpty() && parsedExempt <= 0.0001) {
                        onClearDay(day.date)
                    } else {
                        val parsedHours = if (trimmedHours.isEmpty()) 0.0 else parseSpanishDecimal(trimmedHours)
                        val parsedNight = if (trimmedNight.isEmpty()) 0.0 else parseSpanishDecimal(trimmedNight)

                        when {
                            parsedHours == null || parsedHours < 0.0 -> {
                                inputError = "Introduce un número válido de horas."
                            }
                            parsedHours > 24.0 -> {
                                inputError = "Un día no puede superar las 24 horas."
                            }
                            parsedNight == null || parsedNight < 0.0 -> {
                                inputError = "Introduce un número válido de horas nocturnas."
                            }
                            parsedNight > parsedHours + 0.001 -> {
                                inputError = "Las horas nocturnas no pueden superar el total de horas del día."
                            }
                            else -> {
                                onSaveAndClose(day.date, parsedHours, parsedExempt, selectedShift, parsedNight)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_day_hours_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.save_hours),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
