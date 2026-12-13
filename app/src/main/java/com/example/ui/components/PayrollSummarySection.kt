package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.launch
import com.example.domain.ContractConfig
import com.example.domain.ExtraPaySummary
import com.example.domain.IrpfPhase
import com.example.domain.MonthlyPayrollSummary
import com.example.domain.OvertimeHandlingMode
import com.example.domain.PayrollCalculator
import com.example.domain.SeniorityInfo
import com.example.domain.SsContributionBreakdown
import com.example.domain.WeekBreakdown
import com.example.ui.SummaryTab
import com.example.ui.theme.LocalJornadappColors
import com.example.ui.theme.NumericBodyStyle
import com.example.ui.theme.NumericHeadlineStyle
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatDaysRemainingText
import com.example.ui.util.formatHoursCompact
import com.example.ui.util.formatPercentEs
import com.example.ui.util.formatSeniorityText

@Composable
fun PayrollSummarySection(
    config: ContractConfig,
    summary: MonthlyPayrollSummary,
    activeTab: SummaryTab,
    onTabSelected: (SummaryTab) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = activeTab == SummaryTab.MONTHLY,
                onClick = { onTabSelected(SummaryTab.MONTHLY) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("tab_monthly_summary")
            ) {
                Text(
                    text = stringResource(R.string.tab_monthly_summary),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            SegmentedButton(
                selected = activeTab == SummaryTab.WEEKLY,
                onClick = { onTabSelected(SummaryTab.WEEKLY) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("tab_weekly_breakdown")
            ) {
                Text(
                    text = stringResource(R.string.tab_weekly_breakdown),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "summary_tab_transition"
        ) { tab ->
            when (tab) {
                SummaryTab.MONTHLY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        NetSalaryHeroCard(config = config, summary = summary)
                        HoursAndDeductionsCard(config = config, summary = summary)
                        AnimatedVisibility(visible = summary.extraPaySummary != null) {
                            summary.extraPaySummary?.let { extra ->
                                ExtraPayCard(extra = extra)
                            }
                        }
                        SeniorityCard(config = config, seniority = summary.seniorityInfo)
                        MonthlyExportCard(
                            monthLabel = summary.yearMonth.formatSpanishTitle(),
                            onExportPdf = onExportPdf,
                            onExportCsv = onExportCsv
                        )
                    }
                }
                SummaryTab.WEEKLY -> {
                    WeeklyHorizontalCarousel(
                        config = config,
                        summary = summary
                    )
                }
            }
        }
    }
}

@Composable
private fun NetSalaryHeroCard(
    config: ContractConfig,
    summary: MonthlyPayrollSummary
) {
    val semanticColors = LocalJornadappColors.current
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
            .clip(RoundedCornerShape(21.dp))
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.estimated_net_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${config.pagasCount} pagas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = formatCurrencyEs(summary.netSalary),
                    style = NumericHeadlineStyle,
                    color = semanticColors.netPositive,
                    modifier = Modifier.testTag("net_salary_value")
                )

                HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.gross_salary_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatCurrencyEs(summary.grossSalary),
                            style = NumericBodyStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("gross_salary_value")
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.total_hours_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatHoursCompact(summary.totalHours),
                            style = NumericBodyStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("total_hours_value")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoursAndDeductionsCard(
    config: ContractConfig,
    summary: MonthlyPayrollSummary
) {
    val semanticColors = LocalJornadappColors.current
    var showSsDetails by rememberSaveable { mutableStateOf(false) }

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
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Desglose de conceptos y deducciones",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            SummaryLineItem(
                label = "${stringResource(R.string.normal_hours_label)} (${formatHoursCompact(summary.normalHours)})",
                value = formatCurrencyEs(summary.normalPayAmount),
                valueColor = MaterialTheme.colorScheme.onSurface
            )

            when (config.effectiveOvertimeHandlingMode) {
                OvertimeHandlingMode.ALL_PRODUCTION_BONUS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SummaryLineItem(
                            label = if (summary.productivityOvertimeHours > 0.001) {
                                "Plus de producción / productividad (${formatHoursCompact(summary.productivityOvertimeHours)} extra)"
                            } else {
                                "Plus de producción / productividad"
                            },
                            value = formatCurrencyEs(summary.totalProductionBonusAmount),
                            valueColor = if (summary.totalProductionBonusAmount > 0.001) {
                                semanticColors.overtimeAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            valueTag = "production_bonus_total_value"
                        )
                        if (summary.productivityOvertimeHours > 0.001 || summary.fixedProductionBonusAmount > 0.001) {
                            val parts = buildList {
                                if (summary.fixedProductionBonusAmount > 0.001) {
                                    add("Fijo ${formatCurrencyEs(summary.fixedProductionBonusAmount)}")
                                }
                                if (summary.productivityOvertimeHours > 0.001) {
                                    add("${formatHoursCompact(summary.productivityOvertimeHours)} extra a ${formatCurrencyEs(config.extraHourRate)}/h")
                                }
                            }
                            Text(
                                text = "Incluye: ${parts.joinToString(" + ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OvertimeHandlingMode.MIXED_CAP -> {
                    SummaryLineItem(
                        label = "${stringResource(R.string.extra_hours_label)} (${formatHoursCompact(summary.realOvertimeHours)})",
                        value = formatCurrencyEs(summary.overtimePayAmount),
                        valueColor = if (summary.realOvertimeHours > 0.001) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        valueTag = "real_overtime_total_value"
                    )
                    if (config.hasFixedProductionBonus || summary.productivityOvertimeHours > 0.001 || summary.totalProductionBonusAmount > 0.001) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            SummaryLineItem(
                                label = if (summary.productivityOvertimeHours > 0.001) {
                                    "Plus de producción / productividad (${formatHoursCompact(summary.productivityOvertimeHours)} extra)"
                                } else {
                                    "Plus de producción / productividad"
                                },
                                value = formatCurrencyEs(summary.totalProductionBonusAmount),
                                valueColor = if (summary.productivityOvertimeHours > 0.001) {
                                    semanticColors.overtimeAccent
                                } else {
                                    semanticColors.skyHighlight
                                },
                                valueTag = "production_bonus_total_value"
                            )
                            if (summary.productivityOvertimeHours > 0.001) {
                                val parts = buildList {
                                    if (summary.fixedProductionBonusAmount > 0.001) {
                                        add("Fijo ${formatCurrencyEs(summary.fixedProductionBonusAmount)}")
                                    }
                                    add("Exceso s/${formatHoursCompact(config.effectiveMonthlyOvertimeCap)}: ${formatHoursCompact(summary.productivityOvertimeHours)} a ${formatCurrencyEs(config.extraHourRate)}/h")
                                }
                                Text(
                                    text = "Incluye: ${parts.joinToString(" + ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OvertimeHandlingMode.ALL_OVERTIME -> {
                    SummaryLineItem(
                        label = "${stringResource(R.string.extra_hours_label)} (${formatHoursCompact(summary.realOvertimeHours)})",
                        value = formatCurrencyEs(summary.overtimePayAmount),
                        valueColor = if (summary.realOvertimeHours > 0.001) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        valueTag = "real_overtime_total_value"
                    )
                    if (config.hasFixedProductionBonus || summary.totalProductionBonusAmount > 0.001) {
                        SummaryLineItem(
                            label = stringResource(R.string.production_bonus_summary_label),
                            value = formatCurrencyEs(summary.totalProductionBonusAmount),
                            valueColor = semanticColors.skyHighlight,
                            valueTag = "production_bonus_total_value"
                        )
                    }
                }
            }

            // Annual 80h legal overtime limit counter
            AnnualOvertimeLimitBanner(
                year = summary.yearMonth.year,
                annualRealOvertimeHours = summary.annualRealOvertimeHours,
                annualLimitHours = summary.annualOvertimeLimitHours
            )

            if (summary.nightBonusAmount > 0.001 || summary.nightHours > 0.001 || config.hasNightShiftOrOverlap) {
                SummaryLineItem(
                    label = "${stringResource(R.string.night_bonus_summary_label)} (${formatHoursCompact(summary.nightHours)})",
                    value = formatCurrencyEs(summary.nightBonusAmount),
                    valueColor = if (summary.nightBonusAmount > 0.001) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    valueTag = "night_bonus_total_value"
                )
            }

            if (summary.exemptAllowancesAmount > 0.001 || config.hasExemptAllowances) {
                SummaryLineItem(
                    label = "${stringResource(R.string.exempt_allowances_summary_label)} (exento)",
                    value = "+ ${formatCurrencyEs(summary.exemptAllowancesAmount)}",
                    valueColor = semanticColors.netPositive,
                    valueTag = "exempt_allowances_value"
                )
            }

            HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.65f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SummaryLineItem(
                    label = "${stringResource(R.string.irpf_deduction_label)} (${formatPercentEs(summary.irpfDetails.effectivePercent)})",
                    value = "- ${formatCurrencyEs(summary.irpfAmount)}",
                    valueColor = semanticColors.deductionNegative,
                    valueTag = "irpf_deduction_value"
                )

                IrpfPhaseBanner(summary = summary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryLineItem(
                    label = "${stringResource(R.string.ss_deduction_label)} (${formatPercentEs(summary.ssBreakdown.effectivePercentOnGross)} s/bruto)",
                    value = "- ${formatCurrencyEs(summary.ssAmount)}",
                    valueColor = semanticColors.deductionNegative,
                    valueTag = "ss_deduction_value"
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, semanticColors.subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showSsDetails = !showSsDetails }
                        .testTag("toggle_ss_detail_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showSsDetails) {
                                stringResource(R.string.ss_detail_toggle_hide)
                            } else {
                                stringResource(R.string.ss_detail_toggle_show)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = if (showSsDetails) {
                                Icons.Filled.KeyboardArrowUp
                            } else {
                                Icons.Filled.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showSsDetails,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SsContributionDetailBox(
                        ss = summary.ssBreakdown,
                        exemptAllowancesAmount = summary.exemptAllowancesAmount
                    )
                }
            }
        }
    }
}

@Composable
private fun SsContributionDetailBox(
    ss: SsContributionBreakdown,
    exemptAllowancesAmount: Double
) {
    val semanticColors = LocalJornadappColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, semanticColors.subtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ss_detail_dropdown")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DetailMiniRow(
                label = "Base de cotización mensual",
                value = formatCurrencyEs(ss.totalContributionBase),
                valueColor = MaterialTheme.colorScheme.onSurface
            )

            if (ss.includesExtraPayProrata) {
                Text(
                    text = "Incluye prorrata pagas extras +1/6 (+${formatCurrencyEs(ss.extraPayProrataAdded)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = semanticColors.skyHighlight
                )
            }

            if (ss.isCappedAt2026Max) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = semanticColors.overtimeContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "Tope máximo 2026 aplicado: ${formatCurrencyEs(PayrollCalculator.SS_MONTHLY_MAX_CAP_2026)}/mes",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semanticColors.overtimeAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))

            DetailMiniRow(
                label = "Contingencias Comunes (${formatPercentEs(ss.ccPercent)})",
                value = formatCurrencyEs(ss.ccAmount),
                valueColor = MaterialTheme.colorScheme.onSurface
            )
            DetailMiniRow(
                label = "Desempleo (${formatPercentEs(ss.unemploymentPercent)})",
                value = formatCurrencyEs(ss.unemploymentAmount),
                valueColor = MaterialTheme.colorScheme.onSurface
            )
            DetailMiniRow(
                label = "Formación Profesional (${formatPercentEs(ss.fpPercent)})",
                value = formatCurrencyEs(ss.fpAmount),
                valueColor = MaterialTheme.colorScheme.onSurface
            )
            DetailMiniRow(
                label = "MEI (${formatPercentEs(ss.meiPercent)})",
                value = formatCurrencyEs(ss.meiAmount),
                valueColor = MaterialTheme.colorScheme.onSurface
            )

            if (ss.overtimeSsAmount > 0.001) {
                DetailMiniRow(
                    label = "Cotización adicional h. extras (${formatPercentEs(ss.overtimeSsPercent)})",
                    value = formatCurrencyEs(ss.overtimeSsAmount),
                    valueColor = semanticColors.overtimeAccent
                )
            }

            if (ss.solidarityFeeAmount > 0.001) {
                DetailMiniRow(
                    label = "Cuota de solidaridad (exceso tope)",
                    value = formatCurrencyEs(ss.solidarityFeeAmount),
                    valueColor = semanticColors.overtimeAccent
                )
            }

            if (exemptAllowancesAmount > 0.001) {
                HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))
                DetailMiniRow(
                    label = "Conceptos exentos sin retención (dietas/km)",
                    value = "+ ${formatCurrencyEs(exemptAllowancesAmount)}",
                    valueColor = semanticColors.netPositive
                )
            }
        }
    }
}

@Composable
private fun DetailMiniRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = NumericBodyStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
            color = valueColor
        )
    }
}

@Composable
private fun IrpfPhaseBanner(summary: MonthlyPayrollSummary) {
    val semanticColors = LocalJornadappColors.current
    val details = summary.irpfDetails

    val tramoText = if (details.phase != IrpfPhase.MANUAL) {
        "Tramo IRPF ${details.marginalBracketPercent.toInt()} % (${details.bracketRangeLabel}) · "
    } else {
        ""
    }

    val (badgeText, containerColor, contentColor) = when (details.phase) {
        IrpfPhase.PHASE_1_NORMAL_ONLY -> Triple(
            "${tramoText}Fase 1 · Calculado solo sobre horas normales (sin plus hasta completar 1.er mes)",
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        IrpfPhase.PHASE_2_FIRST_FULL_MONTH -> Triple(
            "${tramoText}Fase 2 · Ajustado con referencia del 1.er mes completo (${details.referenceMonth?.formatSpanishTitle().orEmpty()})",
            semanticColors.overtimeContainer.copy(alpha = 0.65f),
            semanticColors.overtimeAccent
        )
        IrpfPhase.MANUAL -> Triple(
            "IRPF configurado manualmente",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        modifier = Modifier.testTag("irpf_phase_badge")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}

@Composable
private fun ExtraPayCard(extra: ExtraPaySummary) {
    val semanticColors = LocalJornadappColors.current
    val pct = (extra.semesterProportionalRatio * 100.0).toInt().coerceIn(0, 100)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("extra_pay_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.extra_pay_block_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            SummaryLineItem(
                label = stringResource(R.string.extra_pay_month_label),
                value = "+ ${formatCurrencyEs(extra.monthlyAccrued)}",
                valueColor = semanticColors.skyHighlight
            )

            SummaryLineItem(
                label = stringResource(R.string.extra_pay_semester_label, extra.semesterKind.label),
                value = formatCurrencyEs(extra.semesterAccumulated),
                valueColor = semanticColors.skyHighlight
            )

            SummaryLineItem(
                label = "Neto estimado paga extra (solo IRPF · 0,00 € SS)",
                value = formatCurrencyEs(extra.semesterNetEstimated),
                valueColor = semanticColors.netPositive,
                valueTag = "extra_pay_net_value"
            )

            Text(
                text = "En 14 pagas, la Seguridad Social se cotiza prorrateada mes a mes (+1/6), por lo que la paga extra lleva 0,00 € de SS.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { extra.semesterProportionalRatio.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = "Vigencia en semestre: ${extra.activeDaysInSemester} de ${extra.totalDaysInSemester} días ($pct %)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (extra.isProportionalSettlement) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = semanticColors.overtimeContainer
                    ) {
                        Text(
                            text = "Contrato temporal finaliza antes del cierre: aplica finiquito proporcional",
                            style = MaterialTheme.typography.labelSmall,
                            color = semanticColors.overtimeAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeniorityCard(
    config: ContractConfig,
    seniority: SeniorityInfo
) {
    val semanticColors = LocalJornadappColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("seniority_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.seniority_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = config.contractType.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = semanticColors.skyHighlight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = formatSeniorityText(seniority),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Vigencia: ${config.validityRangeText()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            seniority.daysRemaining?.let { remaining ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (remaining in 0..30) {
                        semanticColors.overtimeContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    }
                ) {
                    Text(
                        text = formatDaysRemainingText(remaining),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (remaining in 0..30) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyHorizontalCarousel(
    config: ContractConfig,
    summary: MonthlyPayrollSummary
) {
    val weeks = summary.weekBreakdowns
    if (weeks.isEmpty()) return

    val semanticColors = LocalJornadappColors.current
    val pagerState = rememberPagerState(pageCount = { weeks.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(summary.yearMonth) {
        pagerState.scrollToPage(0)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clickable week selector tabs + page indicator dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weeks.forEachIndexed { index, week ->
                val isSelected = pagerState.currentPage == index
                val hasOvertime = week.extraWeekHours > 0.001
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        hasOvertime -> semanticColors.overtimeContainer.copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else semanticColors.subtleBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                        .testTag("week_indicator_tab_$index")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (config.availableShifts.size > 1) {
                                "S${index + 1}·${week.scheduledShift.shortLabel}"
                            } else {
                                "S${index + 1}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                hasOvertime -> semanticColors.overtimeAccent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        week.totalWeekHours > 0.001 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    }
                                )
                        )
                    }
                }
            }
        }

        // Horizontal swipeable carousel (occupies same compact height as monthly view)
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("weekly_horizontal_pager")
        ) { pageIndex ->
            WeekBreakdownCard(
                weekNumber = pageIndex + 1,
                week = weeks[pageIndex],
                config = config,
                monthTitle = summary.yearMonth.formatSpanishTitle()
            )
        }
    }
}

@Composable
private fun WeekBreakdownCard(
    weekNumber: Int,
    week: WeekBreakdown,
    config: ContractConfig,
    monthTitle: String
) {
    val semanticColors = LocalJornadappColors.current
    val rangeLabel = formatWeekRangeEs(week.weekStart, week.weekEnd)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("week_card_$weekNumber"),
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
            // Card Header: Semana X · 1 al 7 Dic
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
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Semana $weekNumber · $rangeLabel",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.availableShifts.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.testTag("week_shift_badge_$weekNumber")
                        ) {
                            Text(
                                text = week.scheduledShift.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = formatHoursCompact(week.totalWeekHours),
                            style = NumericBodyStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Net & Gross highlight strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Neto estimado semana",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatCurrencyEs(week.netAmount),
                            style = NumericBodyStyle.copy(
                                fontSize = MaterialTheme.typography.titleLarge.fontSize,
                                fontWeight = FontWeight.Bold
                            ),
                            color = semanticColors.netPositive,
                            modifier = Modifier.testTag("week_net_value_$weekNumber")
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Bruto semanal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatCurrencyEs(week.grossAmount),
                            style = NumericBodyStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("week_gross_value_$weekNumber")
                        )
                    }
                }
            }

            // Hours & Bonus breakdown
            SummaryLineItem(
                label = "Horas normales (${formatHoursCompact(week.normalWeekHours)})",
                value = formatCurrencyEs(week.normalPayAmount),
                valueColor = MaterialTheme.colorScheme.onSurface
            )

            when (config.effectiveOvertimeHandlingMode) {
                OvertimeHandlingMode.ALL_PRODUCTION_BONUS -> {
                    if (config.hasFixedProductionBonus || week.productivityOvertimeWeekHours > 0.001 || week.productionBonusAmount > 0.001) {
                        SummaryLineItem(
                            label = if (week.productivityOvertimeWeekHours > 0.001) {
                                "Plus de producción / productividad (${formatHoursCompact(week.productivityOvertimeWeekHours)} extra)"
                            } else {
                                "Plus de producción / productividad"
                            },
                            value = formatCurrencyEs(week.productionBonusAmount),
                            valueColor = if (week.productivityOvertimeWeekHours > 0.001) {
                                semanticColors.overtimeAccent
                            } else {
                                semanticColors.skyHighlight
                            }
                        )
                    }
                }
                OvertimeHandlingMode.MIXED_CAP -> {
                    SummaryLineItem(
                        label = "Horas extras (${formatHoursCompact(week.realOvertimeWeekHours)})",
                        value = formatCurrencyEs(week.overtimePayAmount),
                        valueColor = if (week.realOvertimeWeekHours > 0.001) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (config.hasFixedProductionBonus || week.productivityOvertimeWeekHours > 0.001 || week.productionBonusAmount > 0.001) {
                        SummaryLineItem(
                            label = if (week.productivityOvertimeWeekHours > 0.001) {
                                "Plus de producción / productividad (${formatHoursCompact(week.productivityOvertimeWeekHours)} extra)"
                            } else {
                                "Plus de producción / productividad"
                            },
                            value = formatCurrencyEs(week.productionBonusAmount),
                            valueColor = if (week.productivityOvertimeWeekHours > 0.001) {
                                semanticColors.overtimeAccent
                            } else {
                                semanticColors.skyHighlight
                            }
                        )
                    }
                }
                OvertimeHandlingMode.ALL_OVERTIME -> {
                    SummaryLineItem(
                        label = "Horas extras (${formatHoursCompact(week.realOvertimeWeekHours)})",
                        value = formatCurrencyEs(week.overtimePayAmount),
                        valueColor = if (week.realOvertimeWeekHours > 0.001) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (config.hasFixedProductionBonus || week.productionBonusAmount > 0.001) {
                        SummaryLineItem(
                            label = "Plus de producción",
                            value = formatCurrencyEs(week.productionBonusAmount),
                            valueColor = semanticColors.skyHighlight
                        )
                    }
                }
            }

            if (week.nightBonusAmount > 0.001 || week.nightWeekHours > 0.001 || config.hasNightShiftOrOverlap) {
                SummaryLineItem(
                    label = "Plus de nocturnidad (${formatHoursCompact(week.nightWeekHours)})",
                    value = formatCurrencyEs(week.nightBonusAmount),
                    valueColor = if (week.nightBonusAmount > 0.001) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (week.exemptAllowancesAmount > 0.001) {
                SummaryLineItem(
                    label = "Dietas / km exentos",
                    value = "+ ${formatCurrencyEs(week.exemptAllowancesAmount)}",
                    valueColor = semanticColors.netPositive
                )
            }

            HorizontalDivider(color = semanticColors.subtleBorder.copy(alpha = 0.6f))

            // Deducciones proporcionales
            SummaryLineItem(
                label = "Deducción IRPF proporcional",
                value = "- ${formatCurrencyEs(week.irpfAmount)}",
                valueColor = semanticColors.deductionNegative
            )
            SummaryLineItem(
                label = "Deducción Seguridad Social",
                value = "- ${formatCurrencyEs(week.ssAmount)}",
                valueColor = semanticColors.deductionNegative
            )

            if (kotlin.math.abs(week.monthHoursInWeek - week.totalWeekHours) > 0.01) {
                Text(
                    text = "Solo en $monthTitle: ${formatHoursCompact(week.monthNormalHoursInWeek)} norm. · ${formatHoursCompact(week.monthExtraHoursInWeek)} extra",
                    style = MaterialTheme.typography.labelSmall,
                    color = semanticColors.skyHighlight
                )
            }
        }
    }
}

private fun formatWeekRangeEs(start: com.example.domain.WorkDate, end: com.example.domain.WorkDate): String {
    return if (start.month == end.month && start.year == end.year) {
        "${start.day} al ${end.day} ${end.monthShortCapEs()}"
    } else {
        "${start.formatDayMonthEs()} al ${end.formatDayMonthEs()}"
    }
}

@Composable
private fun MonthlyExportCard(
    monthLabel: String,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit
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
            Text(
                text = "Exportar parte mensual ($monthLabel)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onExportPdf,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_monthly_pdf_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.export_monthly_pdf),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                FilledTonalButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_monthly_csv_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.export_monthly_csv),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLineItem(
    label: String,
    value: String,
    valueColor: Color,
    valueTag: String? = null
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
            color = valueColor,
            modifier = if (valueTag != null) Modifier.testTag(valueTag) else Modifier
        )
    }
}

@Composable
private fun AnnualOvertimeLimitBanner(
    year: Int,
    annualRealOvertimeHours: Double,
    annualLimitHours: Double
) {
    val semanticColors = LocalJornadappColors.current
    val reachedOrExceeded = annualRealOvertimeHours >= annualLimitHours - 0.001
    val exceeded = annualRealOvertimeHours > annualLimitHours + 0.001
    val progress = (annualRealOvertimeHours / annualLimitHours).toFloat().coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (reachedOrExceeded) {
            semanticColors.overtimeContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (reachedOrExceeded) semanticColors.overtimeAccent.copy(alpha = 0.5f) else semanticColors.subtleBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("annual_overtime_counter")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (reachedOrExceeded) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = semanticColors.overtimeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "Horas extras anuales ($year): ${formatHoursCompact(annualRealOvertimeHours)} / ${annualLimitHours.toInt()} h",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (reachedOrExceeded) {
                            semanticColors.overtimeAccent
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (reachedOrExceeded) {
                    semanticColors.overtimeAccent
                } else {
                    MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            if (reachedOrExceeded) {
                Text(
                    text = if (exceeded) {
                        "Aviso: se supera el límite legal anual de 80 h/año (Art. 35.2 ET)"
                    } else {
                        "Aviso: límite legal anual de 80 h alcanzado (Art. 35.2 ET)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = semanticColors.overtimeAccent
                )
            }
        }
    }
}
