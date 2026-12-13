package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ContractConfig
import com.example.domain.DailyWorkInput
import com.example.domain.PayrollCalculator
import com.example.domain.SavedPayslip
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.util.formatCurrencyEs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayslipComparatorScreen(
    config: ContractConfig,
    dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
    savedPayslips: List<SavedPayslip>,
    onDeletePayslip: (Long) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }
    val semanticColors = LocalJornadappColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.payslip_comparator_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("comparator_back_button")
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
                if (savedPayslips.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, semanticColors.subtleBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Aún no hay nóminas guardadas",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Adjunta una nómina real (PDF o foto) desde el Perfil del Trabajador y marca «Guardar en Comparador histórico» para ver la comparativa mes a mes frente a tu estimación.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    savedPayslips.forEach { payslip ->
                        PayslipComparisonCard(
                            config = config,
                            payslip = payslip,
                            dailyInputsByEpochDay = dailyInputsByEpochDay,
                            onDelete = { onDeletePayslip(payslip.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PayslipComparisonCard(
    config: ContractConfig,
    payslip: SavedPayslip,
    dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
    onDelete: () -> Unit
) {
    val semanticColors = LocalJornadappColors.current
    val estimated = remember(config, payslip.yearMonth, dailyInputsByEpochDay) {
        PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = payslip.yearMonth,
            dailyInputsByEpochDay = dailyInputsByEpochDay
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comparator_card_${payslip.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = payslip.yearMonth.formatSpanishTitle(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${payslip.fileName} · Guardada ${payslip.savedDate.formatShort()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_saved_payslip_${payslip.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Eliminar nómina del historial",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Table headers
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Concepto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.3f)
                )
                Text(
                    text = "Estimado",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Real",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Dif.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.95f)
                )
            }

            HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.65f))

            ComparatorMetricRow(
                label = "Salario Neto",
                estimated = estimated.netSalary,
                real = payslip.netAmount,
                highlightBold = true
            )
            ComparatorMetricRow(
                label = "Salario Bruto",
                estimated = estimated.grossSalary,
                real = payslip.grossAmount
            )
            ComparatorMetricRow(
                label = "IRPF",
                estimated = estimated.irpfAmount,
                real = payslip.irpfAmount,
                isDeduction = true
            )
            ComparatorMetricRow(
                label = "Seg. Social",
                estimated = estimated.ssAmount,
                real = payslip.ssAmount,
                isDeduction = true
            )
            ComparatorMetricRow(
                label = "Horas extras",
                estimated = estimated.overtimePayAmount,
                real = payslip.overtimeAmount
            )
            ComparatorMetricRow(
                label = "Plus prod.",
                estimated = estimated.totalProductionBonusAmount,
                real = payslip.productionBonusAmount
            )
            ComparatorMetricRow(
                label = "Nocturnidad",
                estimated = estimated.nightBonusAmount,
                real = payslip.nightBonusAmount
            )
            ComparatorMetricRow(
                label = "Dietas ex.",
                estimated = estimated.exemptAllowancesAmount,
                real = payslip.exemptAllowancesAmount
            )
        }
    }
}

@Composable
private fun ComparatorMetricRow(
    label: String,
    estimated: Double,
    real: Double?,
    highlightBold: Boolean = false,
    isDeduction: Boolean = false
) {
    val semanticColors = LocalJornadappColors.current
    val diff = real?.let { it - estimated }
    val diffColor = when {
        diff == null || kotlin.math.abs(diff) < 0.5 -> MaterialTheme.colorScheme.onSurfaceVariant
        isDeduction -> if (diff < 0) semanticColors.netPositive else semanticColors.deductionNegative
        else -> if (diff > 0) semanticColors.netPositive else semanticColors.deductionNegative
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlightBold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.3f)
        )
        Text(
            text = formatCurrencyEs(estimated),
            style = NumericBodyStyle.copy(
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                fontWeight = if (highlightBold) FontWeight.Bold else FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = real?.let { formatCurrencyEs(it) } ?: "—",
            style = NumericBodyStyle.copy(
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
                fontWeight = if (highlightBold) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (real != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier.weight(0.95f),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (diff != null) {
                val prefix = if (diff > 0.005) "+" else ""
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = diffColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$prefix${formatCurrencyEs(diff)}",
                        style = NumericBodyStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                        color = diffColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
