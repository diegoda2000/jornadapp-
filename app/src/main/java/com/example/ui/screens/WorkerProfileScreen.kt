package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractConfig
import com.example.domain.IrpfPhase
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.NightBonusMode
import com.example.domain.NightTimeUtils
import com.example.domain.OvertimeHandlingMode
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatDaysRemainingText
import com.example.ui.util.formatHoursCompact
import com.example.ui.util.formatPercentEs
import com.example.ui.util.formatSeniorityText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerProfileScreen(
    config: ContractConfig,
    summary: MonthlyPayrollSummary,
    savedPayslipsCount: Int,
    isScanningPayslip: Boolean,
    snackbarHostState: SnackbarHostState,
    onPayslipDocumentSelected: (Uri) -> Unit,
    onEditManually: () -> Unit,
    onOpenComparator: () -> Unit,
    onOpenFiniquito: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(enabled = !isScanningPayslip) {
        onNavigateBack()
    }

    val semanticColors = LocalJornadappColors.current
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPayslipDocumentSelected(uri)
        }
    }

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
                    Text(
                        text = stringResource(R.string.worker_profile_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        enabled = !isScanningPayslip,
                        modifier = Modifier.testTag("profile_back_button")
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
                // Calibration status & offline guarantee card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Última calibración con nómina real",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = config.lastCalibrationDate?.formatLongSpanish()
                                    ?: "Sin calibrar todavía · Lectura OCR 100 % offline",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("last_calibration_value")
                            )
                        }
                    }
                }

                // 1. Datos del contrato
                ProfileSectionCard(
                    title = "Datos del contrato",
                    icon = Icons.Filled.Badge
                ) {
                    ProfileDataRow(
                        label = "Modalidad",
                        value = config.ssModality.displayName
                    )
                    ProfileDataRow(
                        label = "Tipo de contrato",
                        value = config.contractType.displayName
                    )
                    ProfileDataRow(
                        label = "Fecha de inicio",
                        value = config.startDate.formatShort()
                    )
                    config.endDate?.let { end ->
                        ProfileDataRow(
                            label = "Fecha de fin",
                            value = end.formatShort()
                        )
                    }
                    ProfileDataRow(
                        label = "Antigüedad acumulada",
                        value = formatSeniorityText(summary.seniorityInfo)
                    )
                    summary.seniorityInfo.daysRemaining?.let { remaining ->
                        ProfileDataRow(
                            label = "Tiempo restante",
                            value = formatDaysRemainingText(remaining),
                            valueColor = if (remaining in 0..30) {
                                semanticColors.overtimeAccent
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }

                // 2. Condiciones salariales, jornada y turnos
                ProfileSectionCard(
                    title = "Condiciones salariales y jornada",
                    icon = Icons.Filled.Payments
                ) {
                    ProfileDataRow(
                        label = "Jornada laboral diaria",
                        value = "${formatHoursCompact(config.dailyHoursLimit)}/día (${formatHoursCompact(config.weeklyHoursLimit)}/sem)"
                    )
                    ProfileDataRow(
                        label = "Sistema de pagas",
                        value = if (config.pagasCount == 12) {
                            "12 pagas (prorrateadas)"
                        } else {
                            "14 pagas (verano y Navidad)"
                        }
                    )
                    ProfileDataRow(
                        label = "Precio hora normal",
                        value = formatCurrencyEs(config.normalHourRate)
                    )
                    ProfileDataRow(
                        label = "Precio hora extra",
                        value = formatCurrencyEs(config.extraHourRate)
                    )
                    ProfileDataRow(
                        label = "Plus de producción fijo",
                        value = if (config.hasFixedProductionBonus && config.effectiveFixedBonus > 0.0) {
                            formatCurrencyEs(config.effectiveFixedBonus)
                        } else {
                            "0,00 € (no activo)"
                        }
                    )
                    val overtimeModeValue = when (config.effectiveOvertimeHandlingMode) {
                        OvertimeHandlingMode.ALL_OVERTIME -> "Todas como H. Extras"
                        OvertimeHandlingMode.ALL_PRODUCTION_BONUS -> "Todas a Productividad"
                        OvertimeHandlingMode.MIXED_CAP -> "Mixto (tope ${formatHoursCompact(config.effectiveMonthlyOvertimeCap)}/mes)"
                    }
                    ProfileDataRow(
                        label = "Gestión de horas extras",
                        value = overtimeModeValue,
                        valueColor = if (config.effectiveOvertimeHandlingMode != OvertimeHandlingMode.ALL_OVERTIME) {
                            semanticColors.skyHighlight
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    val reachedAnnualLimit = summary.annualRealOvertimeHours >= summary.annualOvertimeLimitHours - 0.001
                    ProfileDataRow(
                        label = "Horas extras anuales (${summary.yearMonth.year})",
                        value = "${formatHoursCompact(summary.annualRealOvertimeHours)} / ${summary.annualOvertimeLimitHours.toInt()} h",
                        valueColor = if (reachedAnnualLimit) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (reachedAnnualLimit) {
                        Text(
                            text = "Límite legal anual de 80 h alcanzado (Art. 35.2 ET)",
                            style = MaterialTheme.typography.labelSmall,
                            color = semanticColors.overtimeAccent
                        )
                    }

                    HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))

                    ProfileDataRow(
                        label = "Régimen de turnos",
                        value = if (config.availableShifts.size > 1) {
                            "${config.shiftRegime.displayName} (Inicio: ${config.effectiveInitialShift.displayName})"
                        } else {
                            config.shiftRegime.displayName
                        }
                    )
                    val scheduleSummary = config.availableShifts.joinToString(" · ") { shift ->
                        "${shift.displayName}: ${config.shiftRangeFor(shift).formatRange()}"
                    }
                    Text(
                        text = scheduleSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (config.hasNightShiftOrOverlap) {
                        val nightRateLabel = if (config.nightBonusMode == NightBonusMode.PERCENTAGE) {
                            "+${formatPercentEs(config.nightBonusValue)} (${formatCurrencyEs(config.effectiveNightHourlyRate)}/h)"
                        } else {
                            "+${formatCurrencyEs(config.effectiveNightHourlyRate)}/h"
                        }
                        ProfileDataRow(
                            label = "Plus de nocturnidad",
                            value = nightRateLabel,
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Franja nocturna: ${NightTimeUtils.formatMinutes(config.nightWindowStartMinutes)} - ${NightTimeUtils.formatMinutes(config.nightWindowEndMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 3. Fiscalidad y cotización
                ProfileSectionCard(
                    title = "Fiscalidad y cotización",
                    icon = Icons.Filled.AccountBalance
                ) {
                    val irpfModeText = when (summary.irpfDetails.phase) {
                        IrpfPhase.PHASE_1_NORMAL_ONLY -> "Automático · Fase 1 (horas normales)"
                        IrpfPhase.PHASE_2_FIRST_FULL_MONTH -> "Automático · Fase 2 (1.er mes real)"
                        IrpfPhase.MANUAL -> "Manual / Calibrado"
                    }
                    ProfileDataRow(
                        label = "Modo de IRPF",
                        value = irpfModeText
                    )
                    ProfileDataRow(
                        label = "% exacto de IRPF aplicado",
                        value = formatPercentEs(summary.irpfDetails.effectivePercent),
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                    if (summary.irpfDetails.phase != IrpfPhase.MANUAL) {
                        ProfileDataRow(
                            label = "Tramo correspondiente",
                            value = "${summary.irpfDetails.marginalBracketPercent.toInt()} % (${summary.irpfDetails.bracketRangeLabel})"
                        )
                    }

                    HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))

                    ProfileDataRow(
                        label = "SS tipo base total",
                        value = formatPercentEs(config.effectiveBaseSsPercent)
                    )
                    ProfileDataRow(
                        label = "SS efectiva real (mes actual)",
                        value = formatPercentEs(summary.ssBreakdown.effectivePercentOnGross),
                        valueColor = semanticColors.skyHighlight
                    )
                    Text(
                        text = "Desglose SS: CC ${formatPercentEs(config.effectiveCcPercent)} · Desempleo ${formatPercentEs(config.effectiveUnemploymentPercent)} · FP ${formatPercentEs(config.effectiveFpPercent)} · MEI ${formatPercentEs(config.effectiveMeiPercent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ProfileDataRow(
                        label = "Dietas / km exentos",
                        value = if (config.hasExemptAllowances || summary.exemptAllowancesAmount > 0.001) {
                            "${formatCurrencyEs(config.effectiveMonthlyExemptAllowance)}/mes (mes: ${formatCurrencyEs(summary.exemptAllowancesAmount)})"
                        } else {
                            "0,00 €"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Action buttons
                Button(
                    onClick = {
                        documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                    },
                    enabled = !isScanningPayslip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("attach_payslip_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isScanningPayslip) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Analizando nómina offline...",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.attach_payslip_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                OutlinedButton(
                    onClick = onEditManually,
                    enabled = !isScanningPayslip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("edit_manually_from_profile_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, semanticColors.subtleBorder)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.edit_manually_cta),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 4. Herramientas del Trabajador & Copia de seguridad JSON
                ProfileSectionCard(
                    title = "Herramientas del Trabajador",
                    icon = Icons.Filled.Calculate
                ) {
                    FilledTonalButton(
                        onClick = onOpenComparator,
                        enabled = !isScanningPayslip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_payslip_comparator_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CompareArrows,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Comparador: Estimado vs. Nómina real ($savedPayslipsCount)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    FilledTonalButton(
                        onClick = onOpenFiniquito,
                        enabled = !isScanningPayslip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_finiquito_simulator_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.finiquito_simulator_title),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))

                    Text(
                        text = "Copia de seguridad local (JSON)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportBackup,
                            enabled = !isScanningPayslip,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_backup_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, semanticColors.subtleBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Backup,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Exportar",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            enabled = !isScanningPayslip,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_backup_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, semanticColors.subtleBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Restaurar",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Procesamiento 100 % local en tu dispositivo (sin internet)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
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
            Row(verticalAlignment = Alignment.CenterVertically) {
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
private fun ProfileDataRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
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
