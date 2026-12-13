package com.example

import com.example.domain.ContractConfig
import com.example.domain.ContractType
import com.example.domain.DailyWorkInput
import com.example.domain.FamilySituation
import com.example.domain.FiniquitoCalculator
import com.example.domain.IrpfPhase
import com.example.domain.NightBonusMode
import com.example.domain.OvertimeHandlingMode
import com.example.domain.OvertimeSsType
import com.example.domain.PayrollCalculator
import com.example.domain.SemesterKind
import com.example.domain.ShiftRegime
import com.example.domain.SsContractModality
import com.example.domain.TerminationCause
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import com.example.domain.WorkYearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayrollCalculatorTest {

    @Test
    fun workDate_roundtripAndDayOfWeek_areAccurate() {
        val leapDate = WorkDate(2024, 2, 29)
        val epoch = leapDate.toEpochDay()
        assertEquals(leapDate, WorkDate.fromEpochDay(epoch))
        assertEquals(4, leapDate.dayOfWeekIso()) // Thursday

        val monday = WorkDate(2026, 11, 30)
        assertEquals(1, monday.dayOfWeekIso())
        assertEquals(7, monday.plusDays(6).dayOfWeekIso())

        val utcMillis = leapDate.toUtcMillis()
        assertEquals(leapDate, WorkDate.fromUtcMillis(utcMillis))
    }

    @Test
    fun dailyOvertimeRule_appliesIndependentlyPerDayEvenInShortWeek_andPopulatesWeeklyTotals() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 15.0,
            extraHourRate = 22.0,
            irpfPercent = 12.0,
            ssPercent = 6.50,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.INDEFINIDO_FIJO_DISCONTINUO,
            overtimeSsType = OvertimeSsType.ESTRUCTURAL_NORMAL
        )

        // Only 2 days worked in the week (< 40h total), yet both exceed 8h/day!
        // Nov 30 (Mon, outside Dec): 10h -> 8h norm + 2h extra (not counted in Dec monthly totals, counted in week 1)
        // Dec 1 (Tue): 9.5h -> 8h norm + 1.5h extra
        // Dec 4 (Fri): 6.5h -> 6.5h norm + 0h extra
        val inputsMap = mapOf(
            WorkDate(2026, 11, 30).toEpochDay() to DailyWorkInput(10.0),
            WorkDate(2026, 12, 1).toEpochDay() to DailyWorkInput(9.5),
            WorkDate(2026, 12, 4).toEpochDay() to DailyWorkInput(6.5)
        )

        val decSummary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 12),
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 12, 4)
        )

        assertEquals(16.0, decSummary.totalHours, 0.001)
        assertEquals(14.5, decSummary.normalHours, 0.001)
        assertEquals(1.5, decSummary.extraHours, 0.001)

        val tuesday = decSummary.dayBreakdowns[WorkDate(2026, 12, 1)]!!
        assertTrue(tuesday.contributedToOvertime)
        assertEquals(8.0, tuesday.normalHours, 0.001)
        assertEquals(1.5, tuesday.extraHours, 0.001)

        val friday = decSummary.dayBreakdowns[WorkDate(2026, 12, 4)]!!
        assertFalse(friday.contributedToOvertime)
        assertEquals(6.5, friday.normalHours, 0.001)
        assertEquals(0.0, friday.extraHours, 0.001)

        val normalPay = 14.5 * 15.0 // 217.50
        val extraPay = 1.5 * 22.0   // 33.00
        val expectedGross = normalPay + extraPay // 250.50
        val expectedIrpf = expectedGross * 0.12
        val expectedSs = (normalPay * 0.065) + (extraPay * 0.0635)
        val expectedNet = expectedGross - expectedIrpf - expectedSs

        assertEquals(expectedGross, decSummary.grossSalary, 0.001)
        assertEquals(expectedIrpf, decSummary.irpfAmount, 0.001)
        assertEquals(expectedSs, decSummary.ssAmount, 0.001)
        assertEquals(expectedNet, decSummary.netSalary, 0.001)
        assertNull(decSummary.extraPaySummary)

        // Check Week 1 breakdown includes Nov 30 + Dec 1 + Dec 4 = 26h (22.5h norm + 3.5h extra)
        val week1 = decSummary.weekBreakdowns.first()
        assertEquals(26.0, week1.totalWeekHours, 0.001)
        assertEquals(22.5, week1.normalWeekHours, 0.001)
        assertEquals(3.5, week1.extraWeekHours, 0.001)
        assertEquals((22.5 * 15.0) + (3.5 * 22.0), week1.grossAmount, 0.001)
        assertTrue(week1.netAmount > 0.0 && week1.netAmount < week1.grossAmount)
    }

    @Test
    fun temporalContract_ignoresOutOfRangeDaysAndCalculates14PagasSemesterWithZeroSsOnExtraPay() {
        val config = ContractConfig(
            contractType = ContractType.TEMPORAL,
            startDate = WorkDate(2026, 3, 1),
            endDate = WorkDate(2026, 5, 15),
            pagasCount = 14,
            dailyHoursLimit = 8.0,
            normalHourRate = 12.0,
            extraHourRate = 18.0,
            irpfPercent = 10.0,
            ssPercent = 6.55,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.TEMPORAL_PRODUCCION
        )

        val inputsMap = mapOf(
            WorkDate(2026, 2, 27).toEpochDay() to DailyWorkInput(8.0), // Before start -> ignored
            WorkDate(2026, 3, 2).toEpochDay() to DailyWorkInput(8.0),  // Valid in March
            WorkDate(2026, 5, 14).toEpochDay() to DailyWorkInput(8.0), // Valid in May
            WorkDate(2026, 5, 20).toEpochDay() to DailyWorkInput(8.0)  // After end -> ignored
        )

        val maySummary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 5),
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 5, 1)
        )

        assertEquals(8.0, maySummary.normalHours, 0.001)
        assertEquals(0.0, maySummary.extraHours, 0.001)
        assertFalse(maySummary.dayBreakdowns[WorkDate(2026, 5, 20)]!!.inContract)

        // 14 pagas prorates +1/6 on SS base: 96 * (7/6) = 112 € base; 112 * 6.55% = 7.336 € SS
        assertTrue(maySummary.ssBreakdown.includesExtraPayProrata)
        assertEquals(112.0, maySummary.ssBreakdown.totalContributionBase, 0.001)
        assertEquals(112.0 * 0.0655, maySummary.ssAmount, 0.001)

        val extraPay = maySummary.extraPaySummary
        assertNotNull(extraPay)
        extraPay!!
        assertEquals(SemesterKind.VERANO, extraPay.semesterKind)
        assertTrue(extraPay.isProportionalSettlement)
        assertEquals(16.0, extraPay.monthlyAccrued, 0.001)
        assertEquals(32.0, extraPay.semesterAccumulated, 0.001)
        assertEquals(28.80, extraPay.semesterNetEstimated, 0.001)
        assertEquals(14L, maySummary.seniorityInfo.daysRemaining)
    }

    @Test
    fun overtimeAsProductionBonus_usesExtraRateAndFoldsIntoCommonSsBase() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 10.0,
            extraHourRate = 18.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            hasFixedProductionBonus = true,
            fixedProductionBonus = 150.0,
            overtimeAsProductionBonus = true,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.INDEFINIDO_FIJO_DISCONTINUO
        )

        // Mon-Fri: 9h/day -> 45h -> 40h normal + 5h extra
        val inputsMap = mapOf(
            WorkDate(2026, 6, 1).toEpochDay() to DailyWorkInput(9.0),
            WorkDate(2026, 6, 2).toEpochDay() to DailyWorkInput(9.0),
            WorkDate(2026, 6, 3).toEpochDay() to DailyWorkInput(9.0),
            WorkDate(2026, 6, 4).toEpochDay() to DailyWorkInput(9.0),
            WorkDate(2026, 6, 5).toEpochDay() to DailyWorkInput(9.0)
        )

        val summary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 6),
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 6, 10)
        )

        assertEquals(40.0, summary.normalHours, 0.001)
        assertEquals(5.0, summary.extraHours, 0.001)
        assertEquals(400.0, summary.normalPayAmount, 0.001)
        assertEquals(0.0, summary.overtimePayAmount, 0.001) // Folded into Plus de producción
        assertEquals(150.0, summary.fixedProductionBonusAmount, 0.001)
        assertEquals(240.0, summary.totalProductionBonusAmount, 0.001)
        assertEquals(640.0, summary.grossSalary, 0.001)
        assertEquals(64.0, summary.irpfAmount, 0.001)
        assertEquals(41.6, summary.ssAmount, 0.001)
        assertEquals(0.0, summary.ssBreakdown.overtimeSsAmount, 0.001)
    }

    @Test
    fun spanishIrpfScale_matchesSmiAndFamilyDeductions() {
        val smiPercent = PayrollCalculator.computeSpanishIrpfPercent(
            annualGross = 15_876.0,
            ssPercent = 6.50,
            familySituation = FamilySituation.SIN_HIJOS
        )
        assertEquals(0.0, smiPercent, 0.001)

        val detailsNoKids = PayrollCalculator.computeSpanishIrpfDetails(
            annualGross = 24_000.0,
            ssPercent = 6.50,
            familySituation = FamilySituation.SIN_HIJOS
        )
        assertEquals(13.51, detailsNoKids.effectivePercent, 0.01)
        assertEquals(30.0, detailsNoKids.marginalBracketPercent, 0.01)
        val pctNoKids = detailsNoKids.effectivePercent

        val pctTwoKids = PayrollCalculator.computeSpanishIrpfPercent(
            annualGross = 24_000.0,
            ssPercent = 6.50,
            familySituation = FamilySituation.DOS_O_MAS_HIJOS
        )
        assertTrue(pctTwoKids < pctNoKids)
    }

    @Test
    fun autoIrpf_transitionsFromPhase1Daily5DaysToPhase2AfterFirstFullCalendarMonth() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 3, 15),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 10.0,
            extraHourRate = 18.0,
            irpfPercent = 0.0,
            ssPercent = 6.50,
            hasFixedProductionBonus = true,
            fixedProductionBonus = 500.0,
            overtimeAsProductionBonus = true,
            autoIrpfEnabled = true,
            familySituation = FamilySituation.SIN_HIJOS
        )

        // 15 days * 9h (120 norm + 15 extra) + 4 days * 11.25h (32 norm + 13 extra)
        // Total April: 152 norm (1520€) + 28 extra (504€) + 500€ bonus = 2524€ -> 30.288€ annual
        val inputsMap = mutableMapOf<Long, DailyWorkInput>()
        for (weekStartDay in listOf(6, 13, 20)) {
            val monday = WorkDate(2026, 4, weekStartDay)
            for (offset in 0..4) {
                inputsMap[monday.plusDays(offset.toLong()).toEpochDay()] = DailyWorkInput(9.0)
            }
        }
        val lastMonday = WorkDate(2026, 4, 27)
        for (offset in 0..3) {
            inputsMap[lastMonday.plusDays(offset.toLong()).toEpochDay()] = DailyWorkInput(11.25)
        }

        // Phase 1: 8h * 5 days * 10€/h * 52 weeks = 20.800 €
        val phase1 = PayrollCalculator.calculateEffectiveIrpf(
            config = config,
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 4, 25)
        )
        assertEquals(IrpfPhase.PHASE_1_NORMAL_ONLY, phase1.phase)
        assertEquals(20_800.0, phase1.projectedAnnualGross, 0.01)

        val phase2 = PayrollCalculator.calculateEffectiveIrpf(
            config = config,
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 5, 5)
        )
        assertEquals(IrpfPhase.PHASE_2_FIRST_FULL_MONTH, phase2.phase)
        assertEquals(WorkYearMonth(2026, 4), phase2.referenceMonth)
        assertEquals(2_524.0, phase2.referenceMonthGross!!, 0.01)
        assertEquals(30_288.0, phase2.projectedAnnualGross, 0.01)
        assertTrue(phase2.effectivePercent > phase1.effectivePercent)
    }

    @Test
    fun forceMajeureOvertime_andSubstitutionModality_useCorrect2026Rates() {
        val config = ContractConfig(
            contractType = ContractType.TEMPORAL,
            startDate = WorkDate(2026, 1, 1),
            endDate = WorkDate(2026, 12, 31),
            pagasCount = 14,
            dailyHoursLimit = 8.0,
            normalHourRate = 20.0,
            extraHourRate = 30.0,
            irpfPercent = 15.0,
            ssPercent = 6.50,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.TEMPORAL_SUSTITUCION_FORMATIVO,
            overtimeSsType = OvertimeSsType.FUERZA_MAYOR
        )

        // 5 days * 10h = 40h normal (800€) + 10h extra (300€)
        val inputsMap = mapOf(
            WorkDate(2026, 7, 6).toEpochDay() to DailyWorkInput(10.0),
            WorkDate(2026, 7, 7).toEpochDay() to DailyWorkInput(10.0),
            WorkDate(2026, 7, 8).toEpochDay() to DailyWorkInput(10.0),
            WorkDate(2026, 7, 9).toEpochDay() to DailyWorkInput(10.0),
            WorkDate(2026, 7, 10).toEpochDay() to DailyWorkInput(10.0)
        )

        val summary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 7),
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 7, 15)
        )

        assertEquals(6.50, config.effectiveBaseSsPercent, 0.001)
        assertEquals(3.65, config.effectiveOvertimeSsPercent, 0.001)

        val expectedCommonBase = 800.0 * (7.0 / 6.0)
        val expectedCommonSs = expectedCommonBase * 0.065
        val expectedOvertimeSs = 300.0 * 0.0365
        assertEquals(expectedCommonSs + expectedOvertimeSs, summary.ssAmount, 0.01)
        assertTrue(summary.ssBreakdown.effectivePercentOnGross in 6.4..6.6)
    }

    @Test
    fun exemptAllowances_addedDirectlyToNet_withoutSsOrIrpf() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 15.0,
            extraHourRate = 20.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            autoIrpfEnabled = false,
            hasExemptAllowances = true,
            monthlyExemptAllowance = 120.0
        )

        val inputsMap = mapOf(
            WorkDate(2026, 8, 3).toEpochDay() to DailyWorkInput(hours = 8.0, exemptAllowance = 30.0),
            WorkDate(2026, 8, 4).toEpochDay() to DailyWorkInput(hours = 8.0, exemptAllowance = 25.0)
        )

        val summary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 8),
            dailyInputsByEpochDay = inputsMap,
            referenceToday = WorkDate(2026, 8, 10)
        )

        assertEquals(240.0, summary.grossSalary, 0.001)
        assertEquals(24.0, summary.irpfAmount, 0.001)
        assertEquals(240.0 * 0.065, summary.ssAmount, 0.001)
        assertEquals(175.0, summary.exemptAllowancesAmount, 0.001)
        assertEquals(240.0 - 24.0 - (240.0 * 0.065) + 175.0, summary.netSalary, 0.001)
    }

    @Test
    fun ssMonthlyMaxCap2026_andSolidarityFeeTiers_applyAbove5101_20() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 100.0,
            extraHourRate = 150.0,
            irpfPercent = 20.0,
            ssPercent = 6.50,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.INDEFINIDO_FIJO_DISCONTINUO
        )

        val ss = PayrollCalculator.calculateSsContributions(
            config = config,
            grossSalary = 8_000.0,
            normalPay = 8_000.0,
            fixedBonus = 0.0,
            rawOvertimePay = 0.0
        )

        assertTrue(ss.isCappedAt2026Max)
        assertEquals(5_101.20, ss.totalContributionBase, 0.001)
        val expectedSolidarity = (510.12 * 0.0019) + (2040.48 * 0.0021) + (348.20 * 0.0024)
        assertEquals(expectedSolidarity, ss.solidarityFeeAmount, 0.001)
        assertEquals((5_101.20 * 0.065) + expectedSolidarity, ss.totalSsAmount, 0.001)
    }

    @Test
    fun shiftNightOverlap_andNightBonusContribution_workCorrectly() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 12.0,
            extraHourRate = 18.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            autoIrpfEnabled = false,
            shiftRegime = ShiftRegime.THREE_SHIFTS,
            nightBonusMode = NightBonusMode.PERCENTAGE,
            nightBonusValue = 25.0 // +3.00 EUR/h
        )

        // Night shift 22:00-06:00 for 8h -> 8h night
        assertEquals(8.0, config.calculateAutoNightHours(WorkShiftType.NIGHT, 8.0), 0.01)
        // Afternoon shift 14:00-22:00 extended to 10h (ends 00:00) -> 2h night + 2h extra
        assertEquals(2.0, config.calculateAutoNightHours(WorkShiftType.AFTERNOON, 10.0), 0.01)
        // Morning shift 06:00-14:00 for 8h -> 0h night
        assertEquals(0.0, config.calculateAutoNightHours(WorkShiftType.MORNING, 8.0), 0.01)

        val day1 = DailyWorkInput(
            hours = 8.0,
            shiftType = WorkShiftType.NIGHT,
            nightHours = 8.0
        )
        val day2 = DailyWorkInput(
            hours = 10.0,
            shiftType = WorkShiftType.AFTERNOON,
            nightHours = 2.0
        )
        val inputs = mapOf(
            WorkDate(2026, 9, 7).toEpochDay() to day1,
            WorkDate(2026, 9, 8).toEpochDay() to day2
        )

        val summary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 9),
            dailyInputsByEpochDay = inputs,
            referenceToday = WorkDate(2026, 9, 10)
        )

        assertEquals(16.0, summary.normalHours, 0.001)
        assertEquals(2.0, summary.extraHours, 0.001)
        assertEquals(10.0, summary.nightHours, 0.001)
        assertEquals(30.0, summary.nightBonusAmount, 0.001) // 10h * 3 EUR/h
        assertEquals((16.0 * 12.0) + (2.0 * 18.0) + 30.0, summary.grossSalary, 0.001)
        assertEquals(30.0, summary.weekBreakdowns.first { it.nightWeekHours > 0.0 }.nightBonusAmount, 0.001)
    }

    @Test
    fun finiquitoCalculator_computesVacationsExtraPayAndIndemnity() {
        val config = ContractConfig(
            contractType = ContractType.TEMPORAL,
            startDate = WorkDate(2026, 1, 1),
            endDate = WorkDate(2026, 6, 30),
            pagasCount = 14,
            dailyHoursLimit = 8.0,
            normalHourRate = 12.0,
            extraHourRate = 16.0,
            irpfPercent = 10.0,
            ssPercent = 6.55,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.TEMPORAL_PRODUCCION
        )

        val finiquito = FiniquitoCalculator.calculate(
            config = config,
            terminationDate = WorkDate(2026, 6, 30),
            cause = TerminationCause.FIN_CONTRATO_TEMPORAL,
            takenVacationDays = 5.0,
            dailyInputsByEpochDay = emptyMap()
        )

        assertTrue(finiquito.pendingCurrentMonthGross > 0.0)
        assertTrue(finiquito.accruedExtraPayGross > 0.0)
        assertTrue(finiquito.unusedVacationDays > 9.0)
        assertTrue(finiquito.indemnityDays in 5.8..6.1)
        assertTrue(finiquito.totalNetEstimated > 0.0)
        assertTrue(finiquito.totalNetEstimated < finiquito.totalGrossBeforeDeductions)
    }

    @Test
    fun spanishIrpfTopBracket_over300kReturns47PercentBracket() {
        val details = PayrollCalculator.computeSpanishIrpfDetails(
            annualGross = 350_000.0,
            ssPercent = 6.50,
            familySituation = FamilySituation.SIN_HIJOS
        )
        assertEquals(47.0, details.marginalBracketPercent, 0.01)
        assertEquals("Más de 300.000 €", details.bracketRangeLabel)
        assertTrue(details.effectivePercent > 35.0)
    }

    @Test
    fun mixedOvertimeMode_splitsCapToRealOvertimeAndExcessToProductivity_withCorrectSsAndWeeklyAccumulation() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 10.0,
            extraHourRate = 20.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            hasFixedProductionBonus = true,
            fixedProductionBonus = 100.0,
            overtimeHandlingMode = OvertimeHandlingMode.MIXED_CAP,
            monthlyOvertimeCapHours = 6.0,
            autoIrpfEnabled = false,
            ssModality = SsContractModality.INDEFINIDO_FIJO_DISCONTINUO,
            overtimeSsType = OvertimeSsType.ESTRUCTURAL_NORMAL
        )

        // Week 1 (Dec 1-4): 4 days * 9.5h = 32h normal + 6h extra -> exhausts 6h cap (6h real, 0h prod)
        // Week 2 (Dec 7-11): 5 days * 10h = 40h normal + 10h extra -> 0h real, 10h prod
        // Week 3 (Dec 14-15): 2 days * 9h = 16h normal + 2h extra -> 0h real, 2h prod
        // Total Dec: 88h normal (880€), 18h extra = 6h real (120€) + 12h prod (240€) + 100€ fixed = 340€ prod
        val inputs = mutableMapOf<Long, DailyWorkInput>()
        for (d in 1..4) {
            inputs[WorkDate(2026, 12, d).toEpochDay()] = DailyWorkInput(9.5)
        }
        for (d in 7..11) {
            inputs[WorkDate(2026, 12, d).toEpochDay()] = DailyWorkInput(10.0)
        }
        for (d in 14..15) {
            inputs[WorkDate(2026, 12, d).toEpochDay()] = DailyWorkInput(9.0)
        }

        // Add 10h overtime in Nov (same year, also capped at 6h real overtime)
        for (d in 2..6) {
            inputs[WorkDate(2026, 11, d).toEpochDay()] = DailyWorkInput(10.0)
        }

        val summary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 12),
            dailyInputsByEpochDay = inputs,
            referenceToday = WorkDate(2026, 12, 20)
        )

        assertEquals(88.0, summary.normalHours, 0.001)
        assertEquals(18.0, summary.extraHours, 0.001)
        assertEquals(6.0, summary.realOvertimeHours, 0.001)
        assertEquals(12.0, summary.productivityOvertimeHours, 0.001)
        assertEquals(120.0, summary.overtimePayAmount, 0.001)
        assertEquals(340.0, summary.totalProductionBonusAmount, 0.001)
        assertEquals(880.0 + 120.0 + 340.0, summary.grossSalary, 0.001)

        // SS: (880 + 340) * 6.50% + 120 * 6.35%
        val expectedSs = (1220.0 * 0.065) + (120.0 * 0.0635)
        assertEquals(expectedSs, summary.ssAmount, 0.001)

        // Weekly accumulation: Week 1 takes all 6h real overtime, Week 2 routes all 10h to productivity
        val week1 = summary.weekBreakdowns[0]
        val week2 = summary.weekBreakdowns[1]
        assertEquals(6.0, week1.realOvertimeWeekHours, 0.001)
        assertEquals(0.0, week1.productivityOvertimeWeekHours, 0.001)
        assertEquals(120.0, week1.overtimePayAmount, 0.001)
        assertEquals(0.0, week2.realOvertimeWeekHours, 0.001)
        assertEquals(10.0, week2.productivityOvertimeWeekHours, 0.001)
        assertEquals(0.0, week2.overtimePayAmount, 0.001)
        assertTrue(week2.productionBonusAmount > 200.0)

        // Annual real overtime counter: 6h in Nov + 6h in Dec = 12h (productivity excess does NOT count)
        assertEquals(12.0, summary.annualRealOvertimeHours, 0.001)
    }

    @Test
    fun annualOvertimeCounter_tracksAllOvertimeUpToAndPast80Hours() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 12.0,
            extraHourRate = 18.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            overtimeHandlingMode = OvertimeHandlingMode.ALL_OVERTIME,
            autoIrpfEnabled = false
        )

        // 21 weekdays * 12h = 84h overtime across Jan & Feb (4h/weekday)
        val inputs = mutableMapOf<Long, DailyWorkInput>()
        val janWeekdays = listOf(1, 2, 5, 6, 7, 8, 9, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23)
        for (d in janWeekdays) {
            inputs[WorkDate(2026, 1, d).toEpochDay()] = DailyWorkInput(12.0)
        }
        for (d in 2..5) {
            inputs[WorkDate(2026, 2, d).toEpochDay()] = DailyWorkInput(12.0)
        }

        val summary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 2),
            dailyInputsByEpochDay = inputs,
            referenceToday = WorkDate(2026, 2, 10)
        )

        assertEquals(84.0, summary.annualRealOvertimeHours, 0.001)
        assertEquals(80.0, summary.annualOvertimeLimitHours, 0.001)
    }

    @Test
    fun weekendHours_saturdayAndSundayAreAlways100PercentOvertime() {
        val config = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 1, 1),
            endDate = null,
            pagasCount = 14,
            dailyHoursLimit = 8.0,
            normalHourRate = 12.0,
            extraHourRate = 20.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            overtimeHandlingMode = OvertimeHandlingMode.ALL_OVERTIME,
            autoIrpfEnabled = false
        )

        // June 2026: Fri Jun 5 (8h normal), Sat Jun 6 (8h -> 100% extra), Sun Jun 7 (4h -> 100% extra)
        val weekendOnlyInputs = mapOf(
            WorkDate(2026, 6, 6).toEpochDay() to DailyWorkInput(8.0),
            WorkDate(2026, 6, 7).toEpochDay() to DailyWorkInput(4.0)
        )

        val weekendOnlySummary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 6),
            dailyInputsByEpochDay = weekendOnlyInputs,
            referenceToday = WorkDate(2026, 6, 10)
        )

        assertEquals(12.0, weekendOnlySummary.totalHours, 0.001)
        assertEquals(0.0, weekendOnlySummary.normalHours, 0.001)
        assertEquals(12.0, weekendOnlySummary.extraHours, 0.001)
        assertEquals(240.0, weekendOnlySummary.overtimePayAmount, 0.001)
        assertEquals(0.0, weekendOnlySummary.normalPayAmount, 0.001)
        assertEquals(0.0, weekendOnlySummary.extraPaySummary!!.semesterAccumulated, 0.001)
        assertEquals(12.0, weekendOnlySummary.annualRealOvertimeHours, 0.001)
        assertTrue(weekendOnlySummary.dayBreakdowns[WorkDate(2026, 6, 6)]!!.contributedToOvertime)
        assertTrue(weekendOnlySummary.dayBreakdowns[WorkDate(2026, 6, 7)]!!.contributedToOvertime)

        val combinedInputs = weekendOnlyInputs + mapOf(
            WorkDate(2026, 6, 5).toEpochDay() to DailyWorkInput(8.0)
        )
        val combinedSummary = PayrollCalculator.calculateMonthlySummary(
            config = config,
            yearMonth = WorkYearMonth(2026, 6),
            dailyInputsByEpochDay = combinedInputs,
            referenceToday = WorkDate(2026, 6, 10)
        )
        assertEquals(8.0, combinedSummary.normalHours, 0.001)
        assertEquals(12.0, combinedSummary.extraHours, 0.001)
        assertEquals(96.0 + 240.0, combinedSummary.grossSalary, 0.001)
    }

    @Test
    fun weeklyShiftRotation_twoAndThreeShifts_rotateMondayToSundayFromStartDate() {
        // Start date: Wednesday 2026-04-01 (week starts Mon 2026-03-30)
        val twoShiftConfig = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2026, 4, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 12.0,
            extraHourRate = 18.0,
            irpfPercent = 10.0,
            ssPercent = 6.50,
            shiftRegime = ShiftRegime.TWO_SHIFTS,
            initialShift = WorkShiftType.MORNING
        )
        // Week 1 (2026-03-30..2026-04-05): Morning
        assertEquals(WorkShiftType.MORNING, twoShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 1)))
        assertEquals(WorkShiftType.MORNING, twoShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 5)))
        // Week 2 (2026-04-06..2026-04-12): Afternoon
        assertEquals(WorkShiftType.AFTERNOON, twoShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 6)))
        assertEquals(WorkShiftType.AFTERNOON, twoShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 12)))
        // Week 3 (2026-04-13..2026-04-19): Morning
        assertEquals(WorkShiftType.MORNING, twoShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 13)))

        // 3 shifts starting on Afternoon
        val threeShiftConfig = twoShiftConfig.copy(
            shiftRegime = ShiftRegime.THREE_SHIFTS,
            initialShift = WorkShiftType.AFTERNOON
        )
        // Week 1: Afternoon -> Week 2: Night -> Week 3: Morning -> Week 4: Afternoon
        assertEquals(WorkShiftType.AFTERNOON, threeShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 3)))
        assertEquals(WorkShiftType.NIGHT, threeShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 6)))
        assertEquals(WorkShiftType.MORNING, threeShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 13)))
        assertEquals(WorkShiftType.AFTERNOON, threeShiftConfig.scheduledShiftForDate(WorkDate(2026, 4, 20)))

        // Afternoon 10h (14:00-00:00) auto-calculates 2h night overlap
        assertEquals(2.0, threeShiftConfig.calculateAutoNightHours(WorkShiftType.AFTERNOON, 10.0), 0.01)

        val aprilSummary = PayrollCalculator.calculateMonthlySummary(
            config = threeShiftConfig,
            yearMonth = WorkYearMonth(2026, 4),
            dailyInputsByEpochDay = emptyMap(),
            referenceToday = WorkDate(2026, 4, 10)
        )
        assertEquals(WorkShiftType.AFTERNOON, aprilSummary.weekBreakdowns[0].scheduledShift)
        assertEquals(WorkShiftType.NIGHT, aprilSummary.weekBreakdowns[1].scheduledShift)
        assertEquals(WorkShiftType.MORNING, aprilSummary.weekBreakdowns[2].scheduledShift)
        assertEquals(WorkShiftType.AFTERNOON, aprilSummary.dayBreakdowns[WorkDate(2026, 4, 2)]!!.scheduledShift)
        assertEquals(WorkShiftType.NIGHT, aprilSummary.dayBreakdowns[WorkDate(2026, 4, 7)]!!.scheduledShift)
    }
}
