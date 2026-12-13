package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractConfig
import com.example.domain.SsContractModality
import com.example.domain.WorkYearMonth
import com.example.ui.PayslipReviewState
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatHoursCompact
import com.example.ui.util.formatPercentEs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayslipReviewScreen(
    currentConfig: ContractConfig,
    currentEffectiveIrpfPercent: Double,
    reviewState: PayslipReviewState,
    onUpdateReview: ((PayslipReviewState) -> PayslipReviewState) -> Unit,
    onApplyCalibration: () -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val semanticColors = LocalJornadappColors.current
    var showRawOcrText by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.payslip_review_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = reviewState.sourceFileName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("payslip_review_back_button")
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
                    .padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header comparison banner
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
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
                            imageVector = Icons.Filled.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Comparativa: Dato actual vs. Nómina leída",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Marca las casillas de los valores que quieras corregir y edita cualquier cifra antes de recalcular.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Expandable OCR Raw Text viewer
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semanticColors.subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showRawOcrText = !showRawOcrText }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("toggle_raw_ocr_text_button"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ver texto leído de la nómina",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showRawOcrText) {
                                    Icons.Filled.KeyboardArrowUp
                                } else {
                                    Icons.Filled.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        AnimatedVisibility(
                            visible = showRawOcrText,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = semanticColors.subtleBorder)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = reviewState.parsed.rawText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Sistema de pagas (12 vs 14)
                val pagasMismatch = reviewState.pagasCount != currentConfig.pagasCount
                ComparisonItemCard(
                    title = "Sistema de pagas",
                    currentText = "${currentConfig.pagasCount} pagas",
                    detectedText = "${reviewState.parsed.pagasCount} pagas",
                    helperText = reviewState.parsed.pagasEvidence,
                    isMismatch = pagasMismatch,
                    isDetected = true,
                    checked = reviewState.applyPagas,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyPagas = checked) }
                    }
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = reviewState.pagasCount == 12,
                            onClick = { onUpdateReview { it.copy(pagasCount = 12, applyPagas = true) } },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("12 pagas", style = MaterialTheme.typography.labelLarge)
                        }
                        SegmentedButton(
                            selected = reviewState.pagasCount == 14,
                            onClick = { onUpdateReview { it.copy(pagasCount = 14, applyPagas = true) } },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("14 pagas", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // 2. Precio por hora normal (€)
                val normalDetected = reviewState.parsed.normalHourRate
                val normalHelper = buildString {
                    reviewState.parsed.baseSalaryAmount?.let {
                        append("Salario base detectado: ${formatCurrencyEs(it)}")
                    }
                    reviewState.parsed.detectedNormalHours?.let {
                        if (isNotEmpty()) append(" · ")
                        append("Jornada leída: ${formatHoursCompact(it)}")
                    }
                }.ifEmpty { null }

                EditableComparisonCard(
                    title = "Precio hora normal (€)",
                    currentText = formatCurrencyEs(currentConfig.normalHourRate),
                    detectedText = normalDetected?.let { formatCurrencyEs(it) } ?: "No detectado",
                    helperText = normalHelper,
                    isDetected = normalDetected != null,
                    isMismatch = normalDetected != null &&
                        kotlin.math.abs(normalDetected - currentConfig.normalHourRate) > 0.01,
                    checked = reviewState.applyNormalRate,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyNormalRate = checked) }
                    },
                    fieldLabel = "Valor hora normal a aplicar",
                    fieldValue = reviewState.normalRateText,
                    suffix = "€/h",
                    onFieldValueChange = { next ->
                        if (isValidDecimalChars(next, 8)) {
                            onUpdateReview { it.copy(normalRateText = next) }
                        }
                    }
                )

                // 3. Plus de producción fijo (€)
                val bonusDetected = reviewState.parsed.fixedProductionBonus
                EditableComparisonCard(
                    title = "Plus de producción fijo (€)",
                    currentText = formatCurrencyEs(currentConfig.effectiveFixedBonus),
                    detectedText = bonusDetected?.let { formatCurrencyEs(it) } ?: "No detectado",
                    isDetected = bonusDetected != null,
                    isMismatch = bonusDetected != null &&
                        kotlin.math.abs(bonusDetected - currentConfig.effectiveFixedBonus) > 0.01,
                    checked = reviewState.applyFixedBonus,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyFixedBonus = checked) }
                    },
                    fieldLabel = "Importe plus fijo mensual",
                    fieldValue = reviewState.fixedBonusText,
                    suffix = "€",
                    onFieldValueChange = { next ->
                        if (isValidDecimalChars(next, 9)) {
                            onUpdateReview { it.copy(fixedBonusText = next) }
                        }
                    }
                )

                // 4. Precio por hora extra (€)
                val extraRateDetected = reviewState.parsed.extraHourRate
                val overtimeHelper = reviewState.parsed.overtimeAmount?.let {
                    "Importe horas extras detectado en nómina: ${formatCurrencyEs(it)}"
                }
                EditableComparisonCard(
                    title = "Precio hora extra (€)",
                    currentText = formatCurrencyEs(currentConfig.extraHourRate),
                    detectedText = extraRateDetected?.let { formatCurrencyEs(it) } ?: "No detectado",
                    helperText = overtimeHelper,
                    isDetected = extraRateDetected != null,
                    isMismatch = extraRateDetected != null &&
                        kotlin.math.abs(extraRateDetected - currentConfig.extraHourRate) > 0.01,
                    checked = reviewState.applyExtraRate,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyExtraRate = checked) }
                    },
                    fieldLabel = "Valor hora extra a aplicar",
                    fieldValue = reviewState.extraRateText,
                    suffix = "€/h",
                    onFieldValueChange = { next ->
                        if (isValidDecimalChars(next, 8)) {
                            onUpdateReview { it.copy(extraRateText = next) }
                        }
                    }
                )

                // 4b. Plus de nocturnidad (€/h)
                val nightRateDetected = reviewState.parsed.nightHourlyBonusRate
                val nightHelper = buildString {
                    reviewState.parsed.nightBonusAmount?.let {
                        append("Importe nocturnidad leído: ${formatCurrencyEs(it)}")
                    }
                    reviewState.parsed.detectedNightHours?.let {
                        if (isNotEmpty()) append(" · ")
                        append("${formatHoursCompact(it)} nocturnas")
                    }
                }.ifEmpty { null }
                EditableComparisonCard(
                    title = "Plus de nocturnidad (€/h)",
                    currentText = "${formatCurrencyEs(currentConfig.effectiveNightHourlyRate)}/h",
                    detectedText = nightRateDetected?.let { "${formatCurrencyEs(it)}/h" } ?: "No detectado",
                    helperText = nightHelper,
                    isDetected = nightRateDetected != null,
                    isMismatch = nightRateDetected != null &&
                        kotlin.math.abs(nightRateDetected - currentConfig.effectiveNightHourlyRate) > 0.01,
                    checked = reviewState.applyNightBonus,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyNightBonus = checked) }
                    },
                    fieldLabel = "Plus nocturnidad (€/h)",
                    fieldValue = reviewState.nightRateText,
                    suffix = "€/h",
                    onFieldValueChange = { next ->
                        if (isValidDecimalChars(next, 8)) {
                            onUpdateReview { it.copy(nightRateText = next) }
                        }
                    }
                )

                // 5. Retención IRPF (%)
                val irpfDetected = reviewState.parsed.irpfPercent
                val currentIrpfLabel = if (currentConfig.autoIrpfEnabled) {
                    "Automático (${formatPercentEs(currentEffectiveIrpfPercent)})"
                } else {
                    formatPercentEs(currentConfig.irpfPercent)
                }
                EditableComparisonCard(
                    title = "Retención de IRPF (%)",
                    currentText = currentIrpfLabel,
                    detectedText = irpfDetected?.let { formatPercentEs(it) } ?: "No detectado",
                    helperText = "Al aplicar este dato se fijará este % real como retención calibrada.",
                    isDetected = irpfDetected != null,
                    isMismatch = irpfDetected != null &&
                        kotlin.math.abs(irpfDetected - currentEffectiveIrpfPercent) > 0.01,
                    checked = reviewState.applyIrpf,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyIrpf = checked) }
                    },
                    fieldLabel = "Porcentaje real IRPF",
                    fieldValue = reviewState.irpfText,
                    suffix = "%",
                    onFieldValueChange = { next ->
                        if (isValidDecimalChars(next, 6)) {
                            onUpdateReview { it.copy(irpfText = next) }
                        }
                    }
                )

                // 6. Seguridad Social (Modalidad + desglose %)
                val ssDetected = reviewState.parsed.ssCcPercent != null ||
                    reviewState.parsed.ssUnemploymentPercent != null ||
                    reviewState.parsed.ssFpPercent != null ||
                    reviewState.parsed.ssMeiPercent != null

                val detectedSsSummary = if (ssDetected) {
                    buildString {
                        reviewState.parsed.ssCcPercent?.let { append("CC ${formatPercentEs(it)}") }
                        reviewState.parsed.ssUnemploymentPercent?.let {
                            if (isNotEmpty()) append(" · ")
                            append("Desemp. ${formatPercentEs(it)}")
                        }
                        reviewState.parsed.ssFpPercent?.let {
                            if (isNotEmpty()) append(" · ")
                            append("FP ${formatPercentEs(it)}")
                        }
                        reviewState.parsed.ssMeiPercent?.let {
                            if (isNotEmpty()) append(" · ")
                            append("MEI ${formatPercentEs(it)}")
                        }
                    }
                } else {
                    "No detectado"
                }

                val ssMismatch = ssDetected && (
                    reviewState.ssModality != currentConfig.ssModality ||
                        kotlin.math.abs(reviewState.selectedSsTotalPercent - currentConfig.effectiveBaseSsPercent) > 0.01
                    )

                ComparisonItemCard(
                    title = "Seguridad Social (%)",
                    currentText = "${formatPercentEs(currentConfig.effectiveBaseSsPercent)} (${currentConfig.ssModality.displayName})",
                    detectedText = detectedSsSummary,
                    isMismatch = ssMismatch,
                    isDetected = ssDetected,
                    checked = reviewState.applySs,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applySs = checked) }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SsContractModality.entries.forEach { modality ->
                            val selected = reviewState.ssModality == modality
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else semanticColors.subtleBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdateReview {
                                            it.copy(
                                                applySs = true,
                                                ssModality = modality
                                            )
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            onUpdateReview {
                                                it.copy(applySs = true, ssModality = modality)
                                            }
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = modality.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = modality.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (reviewState.ssModality == SsContractModality.PERSONALIZADO) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactPercentField(
                                    label = "C. Comunes",
                                    value = reviewState.ssCcText,
                                    onValueChange = { next ->
                                        if (isValidDecimalChars(next, 5)) {
                                            onUpdateReview { it.copy(ssCcText = next) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                CompactPercentField(
                                    label = "Desempleo",
                                    value = reviewState.ssUnemploymentText,
                                    onValueChange = { next ->
                                        if (isValidDecimalChars(next, 5)) {
                                            onUpdateReview { it.copy(ssUnemploymentText = next) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactPercentField(
                                    label = "F. Prof.",
                                    value = reviewState.ssFpText,
                                    onValueChange = { next ->
                                        if (isValidDecimalChars(next, 5)) {
                                            onUpdateReview { it.copy(ssFpText = next) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                CompactPercentField(
                                    label = "MEI",
                                    value = reviewState.ssMeiText,
                                    onValueChange = { next ->
                                        if (isValidDecimalChars(next, 5)) {
                                            onUpdateReview { it.copy(ssMeiText = next) }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 7. Conceptos exentos (€)
                val exemptDetected = reviewState.parsed.exemptAllowancesAmount
                EditableComparisonCard(
                    title = "Dietas / kilometraje / transporte exentos (€)",
                    currentText = formatCurrencyEs(currentConfig.effectiveMonthlyExemptAllowance),
                    detectedText = exemptDetected?.let { formatCurrencyEs(it) } ?: "No detectado",
                    isDetected = exemptDetected != null,
                    isMismatch = exemptDetected != null &&
                        kotlin.math.abs(exemptDetected - currentConfig.effectiveMonthlyExemptAllowance) > 0.01,
                    checked = reviewState.applyExempt,
                    onCheckedChange = { checked ->
                        onUpdateReview { it.copy(applyExempt = checked) }
                    },
                    fieldLabel = "Importe exento mensual",
                    fieldValue = reviewState.exemptText,
                    suffix = "€",
                    onFieldValueChange = { next ->
                        if (isValidDecimalChars(next, 9)) {
                            onUpdateReview { it.copy(exemptText = next) }
                        }
                    }
                )

                // 8. Guardar en Comparador histórico (Estimado vs. Nómina real)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = reviewState.saveToComparator,
                                onCheckedChange = { checked ->
                                    onUpdateReview { it.copy(saveToComparator = checked) }
                                }
                            )
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Guardar en Comparador histórico",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Guarda los totales reales de esta nómina para compararlos mes a mes con la estimación.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(visible = reviewState.saveToComparator) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val currentYm = WorkYearMonth(reviewState.payslipYear, reviewState.payslipMonth)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mes de la nómina:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = {
                                                val prev = currentYm.minusMonths(1)
                                                onUpdateReview { it.copy(payslipYear = prev.year, payslipMonth = prev.month) }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Text("-", fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = currentYm.formatSpanishTitle(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        FilledTonalIconButton(
                                            onClick = {
                                                val next = currentYm.plusMonths(1)
                                                onUpdateReview { it.copy(payslipYear = next.year, payslipMonth = next.month) }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Text("+", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactAmountField(
                                        label = "Bruto (€)",
                                        value = reviewState.grossAmountText,
                                        onValueChange = { next ->
                                            if (isValidDecimalChars(next, 10)) {
                                                onUpdateReview { it.copy(grossAmountText = next) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    CompactAmountField(
                                        label = "Neto (€)",
                                        value = reviewState.netAmountText,
                                        onValueChange = { next ->
                                            if (isValidDecimalChars(next, 10)) {
                                                onUpdateReview { it.copy(netAmountText = next) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactAmountField(
                                        label = "IRPF (€)",
                                        value = reviewState.irpfAmountText,
                                        onValueChange = { next ->
                                            if (isValidDecimalChars(next, 10)) {
                                                onUpdateReview { it.copy(irpfAmountText = next) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    CompactAmountField(
                                        label = "Seg. Social (€)",
                                        value = reviewState.ssAmountText,
                                        onValueChange = { next ->
                                            if (isValidDecimalChars(next, 10)) {
                                                onUpdateReview { it.copy(ssAmountText = next) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactAmountField(
                                        label = "H. extras (€)",
                                        value = reviewState.overtimeAmountText,
                                        onValueChange = { next ->
                                            if (isValidDecimalChars(next, 10)) {
                                                onUpdateReview { it.copy(overtimeAmountText = next) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    CompactAmountField(
                                        label = "Nocturnidad (€)",
                                        value = reviewState.nightBonusAmountText,
                                        onValueChange = { next ->
                                            if (isValidDecimalChars(next, 10)) {
                                                onUpdateReview { it.copy(nightBonusAmountText = next) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                reviewState.validationError?.let { error ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Button(
                    onClick = onApplyCalibration,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("apply_calibration_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.apply_calibration_cta),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonItemCard(
    title: String,
    currentText: String,
    detectedText: String,
    helperText: String? = null,
    isMismatch: Boolean,
    isDetected: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    editorContent: @Composable () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    val borderColor = when {
        isMismatch -> semanticColors.overtimeAccent.copy(alpha = 0.7f)
        checked -> MaterialTheme.colorScheme.primary
        else -> semanticColors.subtleBorder
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isMismatch) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = onCheckedChange
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val (badgeLabel, badgeContainer, badgeContent) = when {
                    !isDetected -> Triple(
                        "Sin detectar",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    isMismatch -> Triple(
                        "Diferencia",
                        semanticColors.overtimeContainer,
                        semanticColors.overtimeAccent
                    )
                    else -> Triple(
                        "Coincide",
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeContainer
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Dato actual en la app",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentText,
                            style = NumericBodyStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isMismatch) {
                        semanticColors.overtimeContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Detectado en nómina",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = detectedText,
                            style = NumericBodyStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                            color = if (isMismatch) semanticColors.overtimeAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            helperText?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            editorContent()
        }
    }
}

@Composable
private fun EditableComparisonCard(
    title: String,
    currentText: String,
    detectedText: String,
    helperText: String? = null,
    isDetected: Boolean,
    isMismatch: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    fieldLabel: String,
    fieldValue: String,
    suffix: String,
    onFieldValueChange: (String) -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    ComparisonItemCard(
        title = title,
        currentText = currentText,
        detectedText = detectedText,
        helperText = helperText,
        isMismatch = isMismatch,
        isDetected = isDetected,
        checked = checked,
        onCheckedChange = onCheckedChange
    ) {
        OutlinedTextField(
            value = fieldValue,
            onValueChange = onFieldValueChange,
            label = { Text(fieldLabel) },
            singleLine = true,
            textStyle = NumericBodyStyle,
            suffix = {
                Text(
                    text = suffix,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = semanticColors.subtleBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactPercentField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalJornadappColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        textStyle = NumericBodyStyle,
        suffix = { Text("%", style = MaterialTheme.typography.labelSmall) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = semanticColors.subtleBorder
        ),
        modifier = modifier
    )
}

@Composable
private fun CompactAmountField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalJornadappColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        textStyle = NumericBodyStyle,
        suffix = { Text("€", style = MaterialTheme.typography.labelSmall) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = semanticColors.subtleBorder
        ),
        modifier = modifier
    )
}

private fun isValidDecimalChars(text: String, maxLen: Int): Boolean {
    return text.length <= maxLen && text.all { it.isDigit() || it == '.' || it == ',' }
}
