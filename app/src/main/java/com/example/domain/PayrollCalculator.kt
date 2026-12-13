package com.example.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object PayrollCalculator {

    private const val EXTRA_PAY_RATE_FACTOR = 2.0 / 12.0 // 16.6666...% adicional por hora normal
    private const val GENERAL_DEDUCTIBLE_EXPENSE = 2_000.0
    private const val WORK_REDUCTION_MAX = 7_302.0
    private const val WORK_REDUCTION_LOWER_BOUND = 14_852.0
    private const val WORK_REDUCTION_UPPER_BOUND = 19_747.50

    // Topes y cuota de solidaridad 2026 (Régimen General)
    const val SS_MONTHLY_MAX_CAP_2026 = 5_101.20
    private const val SOLIDARITY_BAND_1_LIMIT = 5_611.32
    private const val SOLIDARITY_BAND_2_LIMIT = 7_651.80
    private const val SOLIDARITY_RATE_BAND_1 = 0.0019 // 0,19 %
    private const val SOLIDARITY_RATE_BAND_2 = 0.0021 // 0,21 %
    private const val SOLIDARITY_RATE_BAND_3 = 0.0024 // 0,24 %

    fun calculateMonthlySummary(
        config: ContractConfig,
        yearMonth: WorkYearMonth,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
        referenceToday: WorkDate = WorkDate.today()
    ): MonthlyPayrollSummary {
        val monthTotals = computeMonthHoursAndBreakdowns(
            config = config,
            yearMonth = yearMonth,
            dailyInputsByEpochDay = dailyInputsByEpochDay
        )

        val normalPay = monthTotals.normalHours * config.normalHourRate
        val nightBonusAmount = monthTotals.nightHours * config.effectiveNightHourlyRate

        val (realOvertimeHours, productivityOvertimeHours) = when (config.effectiveOvertimeHandlingMode) {
            OvertimeHandlingMode.ALL_OVERTIME -> monthTotals.extraHours to 0.0
            OvertimeHandlingMode.ALL_PRODUCTION_BONUS -> 0.0 to monthTotals.extraHours
            OvertimeHandlingMode.MIXED_CAP -> {
                val real = min(monthTotals.extraHours, config.effectiveMonthlyOvertimeCap)
                val prod = max(0.0, monthTotals.extraHours - real)
                real to prod
            }
        }
        val separatedOvertimePay = realOvertimeHours * config.extraHourRate
        val productivityOvertimePay = productivityOvertimeHours * config.extraHourRate

        val monthOverlapsContract = doesMonthOverlapContract(config, yearMonth)
        val fixedBonus = if (
            config.hasFixedProductionBonus &&
            monthOverlapsContract &&
            monthTotals.totalHours > 0.0001
        ) {
            config.effectiveFixedBonus
        } else {
            0.0
        }

        val totalProductionBonus = fixedBonus + productivityOvertimePay
        val grossSalary = normalPay + separatedOvertimePay + totalProductionBonus + nightBonusAmount

        val ssBreakdown = calculateSsContributions(
            config = config,
            grossSalary = grossSalary,
            normalPay = normalPay,
            fixedBonus = fixedBonus,
            rawOvertimePay = separatedOvertimePay,
            nightBonusAmount = nightBonusAmount,
            productivityOvertimePay = productivityOvertimePay
        )

        val irpfDetails = calculateEffectiveIrpf(
            config = config,
            dailyInputsByEpochDay = dailyInputsByEpochDay,
            referenceToday = referenceToday
        )
        val irpfAmount = grossSalary * (irpfDetails.effectivePercent / 100.0)
        val ssAmount = ssBreakdown.totalSsAmount

        val exemptAllowancesAmount = if (config.hasExemptAllowances && monthOverlapsContract) {
            val fixedExempt = if (monthTotals.totalHours > 0.0001 || monthTotals.totalDailyExempt > 0.0001) {
                config.effectiveMonthlyExemptAllowance
            } else {
                0.0
            }
            fixedExempt + monthTotals.totalDailyExempt
        } else {
            0.0
        }

        val netSalary = grossSalary - irpfAmount - ssAmount + exemptAllowancesAmount

        val extraPaySummary = if (config.pagasCount == 14) {
            calculateExtraPaySummary(
                config = config,
                yearMonth = yearMonth,
                monthlyNormalHours = monthTotals.normalHours,
                irpfPercent = irpfDetails.effectivePercent,
                dailyInputsByEpochDay = dailyInputsByEpochDay
            )
        } else {
            null
        }

        val enrichedWeekBreakdowns = monthTotals.weekBreakdowns.map { week ->
            val shareRatio = if (monthTotals.totalHours > 0.0001) {
                (week.monthHoursInWeek / monthTotals.totalHours).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            val weekNormalPay = week.normalWeekHours * config.normalHourRate
            val weekSeparatedOvertime = week.realOvertimeWeekHours * config.extraHourRate
            val weekProdOvertimePay = week.productivityOvertimeWeekHours * config.extraHourRate
            val weekNightBonus = week.nightWeekHours * config.effectiveNightHourlyRate
            val weekFixedBonus = fixedBonus * shareRatio
            val weekProductionBonus = weekFixedBonus + weekProdOvertimePay
            val weekGross = weekNormalPay + weekSeparatedOvertime + weekProductionBonus + weekNightBonus
            val weekIrpf = weekGross * (irpfDetails.effectivePercent / 100.0)
            val weekSs = if (grossSalary > 0.0001 && weekGross > 0.0001) {
                weekGross * (ssAmount / grossSalary)
            } else if (weekGross > 0.0001) {
                calculateSsContributions(
                    config = config,
                    grossSalary = weekGross,
                    normalPay = weekNormalPay,
                    fixedBonus = weekFixedBonus,
                    rawOvertimePay = weekSeparatedOvertime,
                    nightBonusAmount = weekNightBonus,
                    productivityOvertimePay = weekProdOvertimePay
                ).totalSsAmount
            } else {
                0.0
            }
            val weekExempt = if (config.hasExemptAllowances) {
                val fixedExemptShare = if (monthTotals.totalHours > 0.0001) {
                    config.effectiveMonthlyExemptAllowance * shareRatio
                } else {
                    0.0
                }
                fixedExemptShare + week.exemptAllowancesAmount
            } else {
                0.0
            }
            val weekNet = weekGross - weekIrpf - weekSs + weekExempt

            week.copy(
                normalPayAmount = weekNormalPay,
                overtimePayAmount = weekSeparatedOvertime,
                productionBonusAmount = weekProductionBonus,
                nightBonusAmount = weekNightBonus,
                grossAmount = weekGross,
                irpfAmount = weekIrpf,
                ssAmount = weekSs,
                exemptAllowancesAmount = weekExempt,
                netAmount = weekNet
            )
        }

        val annualRealOvertimeHours = calculateAnnualRealOvertimeHours(
            config = config,
            year = yearMonth.year,
            dailyInputsByEpochDay = dailyInputsByEpochDay
        )

        val seniorityInfo = calculateSeniority(config, referenceToday)

        return MonthlyPayrollSummary(
            yearMonth = yearMonth,
            dayBreakdowns = monthTotals.dayBreakdowns,
            weekBreakdowns = enrichedWeekBreakdowns,
            totalHours = monthTotals.totalHours,
            normalHours = monthTotals.normalHours,
            extraHours = monthTotals.extraHours,
            realOvertimeHours = realOvertimeHours,
            productivityOvertimeHours = productivityOvertimeHours,
            annualRealOvertimeHours = annualRealOvertimeHours,
            annualOvertimeLimitHours = 80.0,
            nightHours = monthTotals.nightHours,
            normalPayAmount = normalPay,
            overtimePayAmount = separatedOvertimePay,
            fixedProductionBonusAmount = fixedBonus,
            totalProductionBonusAmount = totalProductionBonus,
            nightBonusAmount = nightBonusAmount,
            grossSalary = grossSalary,
            irpfDetails = irpfDetails,
            irpfAmount = irpfAmount,
            ssBreakdown = ssBreakdown,
            ssAmount = ssAmount,
            exemptAllowancesAmount = exemptAllowancesAmount,
            netSalary = netSalary,
            extraPaySummary = extraPaySummary,
            seniorityInfo = seniorityInfo
        )
    }

    fun calculateAnnualRealOvertimeHours(
        config: ContractConfig,
        year: Int,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>
    ): Double {
        val mode = config.effectiveOvertimeHandlingMode
        if (mode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS) return 0.0

        var totalReal = 0.0
        for (month in 1..12) {
            val ym = WorkYearMonth(year, month)
            var monthExtra = 0.0
            for (day in 1..ym.lengthOfMonth()) {
                val date = WorkDate(year, month, day)
                if (config.isDateWithinContract(date)) {
                    val hours = (dailyInputsByEpochDay[date.toEpochDay()]?.hours ?: 0.0).coerceAtLeast(0.0)
                    monthExtra += config.splitDayHours(date, hours).second
                }
            }
            totalReal += when (mode) {
                OvertimeHandlingMode.ALL_OVERTIME -> monthExtra
                OvertimeHandlingMode.ALL_PRODUCTION_BONUS -> 0.0
                OvertimeHandlingMode.MIXED_CAP -> min(monthExtra, config.effectiveMonthlyOvertimeCap)
            }
        }
        return totalReal
    }

    fun calculateSsContributions(
        config: ContractConfig,
        grossSalary: Double,
        normalPay: Double,
        fixedBonus: Double,
        rawOvertimePay: Double,
        nightBonusAmount: Double = 0.0,
        productivityOvertimePay: Double = 0.0
    ): SsContributionBreakdown {
        val effectiveProdOvertimePay: Double
        val effectiveRealOvertimePay: Double
        if (productivityOvertimePay > 0.0001 || config.effectiveOvertimeHandlingMode == OvertimeHandlingMode.MIXED_CAP) {
            effectiveRealOvertimePay = rawOvertimePay
            effectiveProdOvertimePay = productivityOvertimePay
        } else if (config.effectiveOvertimeHandlingMode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS) {
            effectiveRealOvertimePay = 0.0
            effectiveProdOvertimePay = rawOvertimePay
        } else {
            effectiveRealOvertimePay = rawOvertimePay
            effectiveProdOvertimePay = 0.0
        }

        val ordinaryGrossForCommonBase = normalPay + fixedBonus + nightBonusAmount + effectiveProdOvertimePay
        val separateOvertimeBase = effectiveRealOvertimePay

        val includesProrata = config.pagasCount == 14 && ordinaryGrossForCommonBase > 0.0001
        val prorataAdded = if (includesProrata) {
            (normalPay + fixedBonus + nightBonusAmount) * EXTRA_PAY_RATE_FACTOR
        } else {
            0.0
        }

        val rawCommonBase = ordinaryGrossForCommonBase + prorataAdded
        val rawTotalBase = rawCommonBase + separateOvertimeBase

        val cappedCommonBase = min(rawCommonBase, SS_MONTHLY_MAX_CAP_2026)
        val remainingCapForOvertime = max(0.0, SS_MONTHLY_MAX_CAP_2026 - cappedCommonBase)
        val cappedOvertimeBase = min(separateOvertimeBase, remainingCapForOvertime)
        val isCapped = rawTotalBase > SS_MONTHLY_MAX_CAP_2026

        val ccPct = config.effectiveCcPercent
        val unempPct = config.effectiveUnemploymentPercent
        val fpPct = config.effectiveFpPercent
        val meiPct = config.effectiveMeiPercent

        val ccAmount = cappedCommonBase * (ccPct / 100.0)
        val unemploymentAmount = cappedCommonBase * (unempPct / 100.0)
        val fpAmount = cappedCommonBase * (fpPct / 100.0)
        val meiAmount = cappedCommonBase * (meiPct / 100.0)

        val overtimeSsPct = config.effectiveOvertimeSsPercent
        val overtimeSsAmount = cappedOvertimeBase * (overtimeSsPct / 100.0)

        val solidarityAmount = calculateSolidarityFee(rawTotalBase)

        val totalSsAmount = ccAmount + unemploymentAmount + fpAmount + meiAmount + overtimeSsAmount + solidarityAmount
        val effectiveOnGross = if (grossSalary > 0.0001) {
            ((totalSsAmount / grossSalary) * 100.0 * 100.0).roundToLong() / 100.0
        } else {
            0.0
        }

        return SsContributionBreakdown(
            rawCommonBase = rawCommonBase,
            includesExtraPayProrata = includesProrata,
            extraPayProrataAdded = prorataAdded,
            cappedCommonBase = cappedCommonBase,
            cappedOvertimeBase = cappedOvertimeBase,
            totalContributionBase = cappedCommonBase + cappedOvertimeBase,
            isCappedAt2026Max = isCapped,
            ccAmount = ccAmount,
            ccPercent = ccPct,
            unemploymentAmount = unemploymentAmount,
            unemploymentPercent = unempPct,
            fpAmount = fpAmount,
            fpPercent = fpPct,
            meiAmount = meiAmount,
            meiPercent = meiPct,
            overtimeSsAmount = overtimeSsAmount,
            overtimeSsPercent = overtimeSsPct,
            solidarityFeeAmount = solidarityAmount,
            totalSsAmount = totalSsAmount,
            effectivePercentOnGross = effectiveOnGross
        )
    }

    fun calculateSolidarityFee(rawTotalContributionBase: Double): Double {
        if (rawTotalContributionBase <= SS_MONTHLY_MAX_CAP_2026) return 0.0

        val band1 = (min(rawTotalContributionBase, SOLIDARITY_BAND_1_LIMIT) - SS_MONTHLY_MAX_CAP_2026)
            .coerceAtLeast(0.0)
        val band2 = (min(rawTotalContributionBase, SOLIDARITY_BAND_2_LIMIT) - SOLIDARITY_BAND_1_LIMIT)
            .coerceAtLeast(0.0)
        val band3 = (rawTotalContributionBase - SOLIDARITY_BAND_2_LIMIT)
            .coerceAtLeast(0.0)

        return (band1 * SOLIDARITY_RATE_BAND_1) +
            (band2 * SOLIDARITY_RATE_BAND_2) +
            (band3 * SOLIDARITY_RATE_BAND_3)
    }

    fun calculateEffectiveIrpf(
        config: ContractConfig,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
        referenceToday: WorkDate = WorkDate.today()
    ): IrpfCalculationDetails {
        if (!config.autoIrpfEnabled) {
            return IrpfCalculationDetails(
                effectivePercent = config.irpfPercent.coerceIn(0.0, 60.0),
                marginalBracketPercent = 0.0,
                bracketRangeLabel = "",
                taxableBase = 0.0,
                phase = IrpfPhase.MANUAL,
                projectedAnnualGross = 0.0,
                referenceMonth = null,
                referenceMonthGross = null
            )
        }

        val effectiveSsRate = config.effectiveBaseSsPercent
        val firstFullMonth = config.firstFullCalendarMonth()
        val firstFullMonthCompleted = referenceToday > firstFullMonth.atEndOfMonth()

        if (firstFullMonthCompleted) {
            val refTotals = computeMonthHoursAndBreakdowns(
                config = config,
                yearMonth = firstFullMonth,
                dailyInputsByEpochDay = dailyInputsByEpochDay
            )
            if (refTotals.totalHours > 0.0001) {
                val refNormalPay = refTotals.normalHours * config.normalHourRate
                val refOvertimePay = refTotals.extraHours * config.extraHourRate
                val refNightBonus = refTotals.nightHours * config.effectiveNightHourlyRate
                val refFixedBonus = if (config.hasFixedProductionBonus) {
                    config.effectiveFixedBonus
                } else {
                    0.0
                }
                val refMonthlyGross = refNormalPay + refOvertimePay + refFixedBonus + refNightBonus
                if (refMonthlyGross > 0.0) {
                    val projectedAnnualGross = if (config.pagasCount == 14) {
                        (refMonthlyGross * 12.0) + ((refNormalPay + refFixedBonus + refNightBonus) * 2.0)
                    } else {
                        refMonthlyGross * 12.0
                    }
                    val result = computeSpanishIrpfDetails(
                        annualGross = projectedAnnualGross,
                        ssPercent = effectiveSsRate,
                        familySituation = config.familySituation
                    )
                    return IrpfCalculationDetails(
                        effectivePercent = result.effectivePercent,
                        marginalBracketPercent = result.marginalBracketPercent,
                        bracketRangeLabel = result.bracketRangeLabel,
                        taxableBase = result.taxableBase,
                        phase = IrpfPhase.PHASE_2_FIRST_FULL_MONTH,
                        projectedAnnualGross = projectedAnnualGross,
                        referenceMonth = firstFullMonth,
                        referenceMonthGross = refMonthlyGross
                    )
                }
            }
        }

        // Fase 1: Solo horas normales de contrato proyectadas (Jornada diaria × 5 días × 52 semanas, +16.67% si 14 pagas) sin plus de producción
        val baseAnnualGross = (config.dailyHoursLimit * 5.0) * config.normalHourRate * 52.0
        val projectedAnnualGross = if (config.pagasCount == 14) {
            baseAnnualGross * (14.0 / 12.0)
        } else {
            baseAnnualGross
        }
        val result = computeSpanishIrpfDetails(
            annualGross = projectedAnnualGross,
            ssPercent = effectiveSsRate,
            familySituation = config.familySituation
        )

        return IrpfCalculationDetails(
            effectivePercent = result.effectivePercent,
            marginalBracketPercent = result.marginalBracketPercent,
            bracketRangeLabel = result.bracketRangeLabel,
            taxableBase = result.taxableBase,
            phase = IrpfPhase.PHASE_1_NORMAL_ONLY,
            projectedAnnualGross = projectedAnnualGross,
            referenceMonth = firstFullMonth,
            referenceMonthGross = null
        )
    }

    data class IrpfComputationResult(
        val effectivePercent: Double,
        val marginalBracketPercent: Double,
        val bracketRangeLabel: String,
        val taxableBase: Double
    )

    fun computeSpanishIrpfPercent(
        annualGross: Double,
        ssPercent: Double,
        familySituation: FamilySituation
    ): Double = computeSpanishIrpfDetails(annualGross, ssPercent, familySituation).effectivePercent

    fun computeSpanishIrpfDetails(
        annualGross: Double,
        ssPercent: Double,
        familySituation: FamilySituation
    ): IrpfComputationResult {
        if (annualGross <= 0.0) {
            return IrpfComputationResult(
                effectivePercent = 0.0,
                marginalBracketPercent = 19.0,
                bracketRangeLabel = "0 € – 12.450 €",
                taxableBase = 0.0
            )
        }

        val cappedAnnualContributionBase = min(annualGross, SS_MONTHLY_MAX_CAP_2026 * 12.0)
        val annualSs = cappedAnnualContributionBase * (ssPercent / 100.0)
        val netBeforeReduction = (annualGross - annualSs - GENERAL_DEDUCTIBLE_EXPENSE).coerceAtLeast(0.0)

        val workReduction = when {
            netBeforeReduction <= WORK_REDUCTION_LOWER_BOUND -> {
                min(netBeforeReduction, WORK_REDUCTION_MAX)
            }
            netBeforeReduction < WORK_REDUCTION_UPPER_BOUND -> {
                val ratio = (WORK_REDUCTION_UPPER_BOUND - netBeforeReduction) /
                    (WORK_REDUCTION_UPPER_BOUND - WORK_REDUCTION_LOWER_BOUND)
                (WORK_REDUCTION_MAX * ratio).coerceAtLeast(0.0)
            }
            else -> 0.0
        }

        val taxableBase = (netBeforeReduction - workReduction).coerceAtLeast(0.0)
        val grossTax = applySpanishIrpfBrackets(taxableBase)
        val familyAllowanceTax = applySpanishIrpfBrackets(familySituation.minimumAllowance)

        val finalTax = (grossTax - familyAllowanceTax).coerceAtLeast(0.0)
        val rawPercent = ((finalTax / annualGross) * 100.0).coerceAtLeast(0.0)
        val roundedEffective = (rawPercent * 100.0).roundToLong() / 100.0
        val (marginalBracket, rangeLabel) = when {
            taxableBase <= 12_450.0 -> 19.0 to "0 € – 12.450 €"
            taxableBase <= 20_200.0 -> 24.0 to "12.450 € – 20.200 €"
            taxableBase <= 35_200.0 -> 30.0 to "20.200 € – 35.200 €"
            taxableBase <= 60_000.0 -> 37.0 to "35.200 € – 60.000 €"
            taxableBase <= 300_000.0 -> 45.0 to "60.000 € – 300.000 €"
            else -> 47.0 to "Más de 300.000 €"
        }
        return IrpfComputationResult(
            effectivePercent = roundedEffective,
            marginalBracketPercent = marginalBracket,
            bracketRangeLabel = rangeLabel,
            taxableBase = taxableBase
        )
    }

    private fun applySpanishIrpfBrackets(amount: Double): Double {
        if (amount <= 0.0) return 0.0
        var tax = 0.0
        var remaining = amount

        val brackets = arrayOf(
            12_450.0 to 0.19,
            (20_200.0 - 12_450.0) to 0.24,
            (35_200.0 - 20_200.0) to 0.30,
            (60_000.0 - 35_200.0) to 0.37,
            (300_000.0 - 60_000.0) to 0.45,
            Double.MAX_VALUE to 0.47
        )

        for ((width, rate) in brackets) {
            if (remaining <= 0.0) break
            val slice = min(remaining, width)
            tax += slice * rate
            remaining -= slice
        }
        return tax
    }

    private data class MonthComputationResult(
        val dayBreakdowns: Map<WorkDate, DayBreakdown>,
        val weekBreakdowns: List<WeekBreakdown>,
        val totalHours: Double,
        val normalHours: Double,
        val extraHours: Double,
        val nightHours: Double,
        val totalDailyExempt: Double
    )

    private fun buildDayOvertimeSplitMap(
        config: ContractConfig,
        month: WorkYearMonth,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>
    ): Map<WorkDate, Pair<Double, Double>> {
        val result = HashMap<WorkDate, Pair<Double, Double>>(month.lengthOfMonth())
        val mode = config.effectiveOvertimeHandlingMode
        var remainingCap = config.effectiveMonthlyOvertimeCap
        for (day in 1..month.lengthOfMonth()) {
            val date = WorkDate(month.year, month.month, day)
            val inContract = config.isDateWithinContract(date)
            val rawHours = if (inContract) {
                (dailyInputsByEpochDay[date.toEpochDay()]?.hours ?: 0.0).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val (_, dayExtra) = config.splitDayHours(date, rawHours)
            val split = when (mode) {
                OvertimeHandlingMode.ALL_OVERTIME -> dayExtra to 0.0
                OvertimeHandlingMode.ALL_PRODUCTION_BONUS -> 0.0 to dayExtra
                OvertimeHandlingMode.MIXED_CAP -> {
                    val real = min(dayExtra, remainingCap)
                    remainingCap = max(0.0, remainingCap - real)
                    real to max(0.0, dayExtra - real)
                }
            }
            result[date] = split
        }
        return result
    }

    private fun computeMonthHoursAndBreakdowns(
        config: ContractConfig,
        yearMonth: WorkYearMonth,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>
    ): MonthComputationResult {
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()

        val gridStart = monthStart.startOfWeekMonday()
        val gridEnd = monthEnd.endOfWeekSunday()

        val daySplitLookup = buildMap {
            if (gridStart < monthStart) {
                putAll(buildDayOvertimeSplitMap(config, yearMonth.minusMonths(1), dailyInputsByEpochDay))
            }
            putAll(buildDayOvertimeSplitMap(config, yearMonth, dailyInputsByEpochDay))
            if (gridEnd > monthEnd) {
                putAll(buildDayOvertimeSplitMap(config, yearMonth.plusMonths(1), dailyInputsByEpochDay))
            }
        }

        val dayBreakdowns = LinkedHashMap<WorkDate, DayBreakdown>()
        val weekBreakdowns = mutableListOf<WeekBreakdown>()

        var totalMonthHours = 0.0
        var totalMonthNormal = 0.0
        var totalMonthExtra = 0.0
        var totalMonthNight = 0.0
        var totalDailyExempt = 0.0

        var currentWeekStart = gridStart
        while (currentWeekStart <= gridEnd) {
            val currentWeekEnd = currentWeekStart.endOfWeekSunday()

            var weekAccumulated = 0.0
            var weekNormal = 0.0
            var weekExtra = 0.0
            var weekRealExtra = 0.0
            var weekProdExtra = 0.0
            var weekNight = 0.0
            var weekDailyExempt = 0.0

            var monthHoursInWeek = 0.0
            var monthNormalInWeek = 0.0
            var monthExtraInWeek = 0.0
            var monthRealExtraInWeek = 0.0
            var monthProdExtraInWeek = 0.0
            var monthNightInWeek = 0.0

            for (offset in 0..6) {
                val date = currentWeekStart.plusDays(offset.toLong())
                val inContract = config.isDateWithinContract(date)
                val dailyInput = if (inContract) {
                    dailyInputsByEpochDay[date.toEpochDay()]
                } else {
                    null
                }
                val rawHours = (dailyInput?.hours ?: 0.0).coerceAtLeast(0.0)
                val dayScheduledShift = config.scheduledShiftForDate(date)
                val dayShift = dailyInput?.shiftType?.let {
                    if (it in config.availableShifts) it else dayScheduledShift
                } ?: dayScheduledShift
                val dayNightHours = (dailyInput?.nightHours ?: 0.0).coerceIn(0.0, rawHours)
                val dayExempt = if (config.hasExemptAllowances) {
                    (dailyInput?.exemptAllowance ?: 0.0).coerceAtLeast(0.0)
                } else {
                    0.0
                }

                // Cómputo diario independiente: en fin de semana 100% extras; L-V lo que supere dailyHoursLimit
                val (dayNormal, dayExtra) = config.splitDayHours(date, rawHours)
                val (dayRealExtra, dayProdExtra) = daySplitLookup[date] ?: (dayExtra to 0.0)

                weekAccumulated += rawHours
                weekNormal += dayNormal
                weekExtra += dayExtra
                weekRealExtra += dayRealExtra
                weekProdExtra += dayProdExtra
                weekNight += dayNightHours
                weekDailyExempt += dayExempt

                val inSelectedMonth = date.year == yearMonth.year && date.month == yearMonth.month
                if (inSelectedMonth) {
                    totalMonthHours += rawHours
                    totalMonthNormal += dayNormal
                    totalMonthExtra += dayExtra
                    totalMonthNight += dayNightHours
                    totalDailyExempt += dayExempt

                    monthHoursInWeek += rawHours
                    monthNormalInWeek += dayNormal
                    monthExtraInWeek += dayExtra
                    monthRealExtraInWeek += dayRealExtra
                    monthProdExtraInWeek += dayProdExtra
                    monthNightInWeek += dayNightHours
                }

                dayBreakdowns[date] = DayBreakdown(
                    date = date,
                    inSelectedMonth = inSelectedMonth,
                    inContract = inContract,
                    totalHours = rawHours,
                    normalHours = dayNormal,
                    extraHours = dayExtra,
                    exemptAllowance = dayExempt,
                    shiftType = dayShift,
                    scheduledShift = dayScheduledShift,
                    nightHours = dayNightHours
                )
            }

            weekBreakdowns.add(
                WeekBreakdown(
                    weekStart = currentWeekStart,
                    weekEnd = currentWeekEnd,
                    scheduledShift = config.scheduledShiftForDate(currentWeekStart),
                    totalWeekHours = weekAccumulated,
                    normalWeekHours = weekNormal,
                    extraWeekHours = weekExtra,
                    realOvertimeWeekHours = weekRealExtra,
                    productivityOvertimeWeekHours = weekProdExtra,
                    nightWeekHours = weekNight,
                    monthHoursInWeek = monthHoursInWeek,
                    monthNormalHoursInWeek = monthNormalInWeek,
                    monthExtraHoursInWeek = monthExtraInWeek,
                    monthRealOvertimeHoursInWeek = monthRealExtraInWeek,
                    monthProductivityOvertimeHoursInWeek = monthProdExtraInWeek,
                    monthNightHoursInWeek = monthNightInWeek,
                    exemptAllowancesAmount = weekDailyExempt
                )
            )

            currentWeekStart = currentWeekStart.plusDays(7)
        }

        return MonthComputationResult(
            dayBreakdowns = dayBreakdowns,
            weekBreakdowns = weekBreakdowns,
            totalHours = totalMonthHours,
            normalHours = totalMonthNormal,
            extraHours = totalMonthExtra,
            nightHours = totalMonthNight,
            totalDailyExempt = totalDailyExempt
        )
    }

    private fun doesMonthOverlapContract(config: ContractConfig, yearMonth: WorkYearMonth): Boolean {
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()
        if (monthEnd < config.startDate) return false
        val end = config.endDate ?: return true
        return monthStart <= end
    }

    private fun calculateExtraPaySummary(
        config: ContractConfig,
        yearMonth: WorkYearMonth,
        monthlyNormalHours: Double,
        irpfPercent: Double,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>
    ): ExtraPaySummary {
        val monthlyAccrued = monthlyNormalHours * config.normalHourRate * EXTRA_PAY_RATE_FACTOR
        val monthlyNetEstimated = monthlyAccrued * (1.0 - (irpfPercent / 100.0))

        val isFirstSemester = yearMonth.month <= 6
        val semesterKind = if (isFirstSemester) SemesterKind.VERANO else SemesterKind.NAVIDAD
        val semesterStart = if (isFirstSemester) {
            WorkDate(yearMonth.year, 1, 1)
        } else {
            WorkDate(yearMonth.year, 7, 1)
        }
        val semesterEnd = if (isFirstSemester) {
            WorkDate(yearMonth.year, 6, 30)
        } else {
            WorkDate(yearMonth.year, 12, 31)
        }

        val totalDaysInSemester = (semesterStart.daysUntil(semesterEnd) + 1L).toInt()
        val effectiveStart = maxOf(semesterStart, config.startDate)
        val effectiveContractEnd = config.endDate?.let { minOf(semesterEnd, it) } ?: semesterEnd

        if (effectiveStart > effectiveContractEnd) {
            return ExtraPaySummary(
                semesterKind = semesterKind,
                semesterStart = semesterStart,
                semesterEnd = semesterEnd,
                monthlyAccrued = monthlyAccrued,
                monthlyNetEstimated = monthlyNetEstimated,
                semesterAccumulated = 0.0,
                semesterNetEstimated = 0.0,
                activeDaysInSemester = 0,
                totalDaysInSemester = totalDaysInSemester,
                semesterProportionalRatio = 0.0,
                isProportionalSettlement = false
            )
        }

        val activeDaysInSemester = (effectiveStart.daysUntil(effectiveContractEnd) + 1L).toInt()
        val proportionalRatio = activeDaysInSemester.toDouble() / totalDaysInSemester.toDouble()
        val accrualCutoff = minOf(effectiveContractEnd, yearMonth.atEndOfMonth())

        var semesterNormalHours = 0.0
        if (effectiveStart <= accrualCutoff) {
            var dayCursor = effectiveStart
            while (dayCursor <= accrualCutoff) {
                val inContract = config.isDateWithinContract(dayCursor)
                val hours = if (inContract) {
                    (dailyInputsByEpochDay[dayCursor.toEpochDay()]?.hours ?: 0.0).coerceAtLeast(0.0)
                } else {
                    0.0
                }
                val dayNormal = config.splitDayHours(dayCursor, hours).first
                semesterNormalHours += dayNormal
                dayCursor = dayCursor.plusDays(1)
            }
        }

        val semesterAccumulated = semesterNormalHours * config.normalHourRate * EXTRA_PAY_RATE_FACTOR
        val semesterNetEstimated = semesterAccumulated * (1.0 - (irpfPercent / 100.0))
        val isProportionalSettlement = config.contractType == ContractType.TEMPORAL &&
            config.endDate != null &&
            config.endDate < semesterEnd &&
            config.endDate >= semesterStart

        return ExtraPaySummary(
            semesterKind = semesterKind,
            semesterStart = semesterStart,
            semesterEnd = semesterEnd,
            monthlyAccrued = monthlyAccrued,
            monthlyNetEstimated = monthlyNetEstimated,
            semesterAccumulated = semesterAccumulated,
            semesterNetEstimated = semesterNetEstimated,
            activeDaysInSemester = activeDaysInSemester,
            totalDaysInSemester = totalDaysInSemester,
            semesterProportionalRatio = proportionalRatio,
            isProportionalSettlement = isProportionalSettlement
        )
    }

    fun calculateSeniority(
        config: ContractConfig,
        referenceToday: WorkDate = WorkDate.today()
    ): SeniorityInfo {
        if (referenceToday < config.startDate) {
            val daysUntilStart = referenceToday.daysUntil(config.startDate)
            val daysRemaining = config.endDate?.let { referenceToday.daysUntil(it) }
            return SeniorityInfo(
                elapsedYears = 0,
                elapsedMonths = 0,
                elapsedDays = 0,
                hasStarted = false,
                daysUntilStart = daysUntilStart,
                isTemporal = config.contractType == ContractType.TEMPORAL,
                daysRemaining = daysRemaining
            )
        }

        val effectiveEnd = config.endDate?.let { minOf(referenceToday, it) } ?: referenceToday
        var years = effectiveEnd.year - config.startDate.year
        var months = effectiveEnd.month - config.startDate.month
        var days = effectiveEnd.day - config.startDate.day

        if (days < 0) {
            val prevMonth = effectiveEnd.yearMonth().minusMonths(1)
            days += prevMonth.lengthOfMonth()
            months -= 1
        }
        if (months < 0) {
            months += 12
            years -= 1
        }

        val daysRemaining = if (config.contractType == ContractType.TEMPORAL && config.endDate != null) {
            referenceToday.daysUntil(config.endDate)
        } else {
            null
        }

        return SeniorityInfo(
            elapsedYears = years.coerceAtLeast(0),
            elapsedMonths = months.coerceAtLeast(0),
            elapsedDays = days.coerceAtLeast(0),
            hasStarted = true,
            daysUntilStart = 0L,
            isTemporal = config.contractType == ContractType.TEMPORAL,
            daysRemaining = daysRemaining
        )
    }
}
