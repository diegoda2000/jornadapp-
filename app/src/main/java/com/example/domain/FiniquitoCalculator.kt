package com.example.domain

import kotlin.math.max
import kotlin.math.min

object FiniquitoCalculator {

    private const val VACATION_DAYS_PER_YEAR = 30.0 // 30 días naturales/año según ET
    private const val DAYS_PER_YEAR = 365.0

    fun estimateDefaultDailySalary(config: ContractConfig): Double {
        val baseWeekly = (config.dailyHoursLimit * 5.0) * config.normalHourRate
        val annualBase = baseWeekly * 52.0
        val annualWithBonus = annualBase + (config.effectiveFixedBonus * 12.0)
        val annualWithExtraPays = if (config.pagasCount == 14) {
            annualWithBonus + ((baseWeekly * 52.0 / 12.0) + config.effectiveFixedBonus) * 2.0
        } else {
            annualWithBonus
        }
        return annualWithExtraPays / DAYS_PER_YEAR
    }

    fun calculate(
        config: ContractConfig,
        terminationDate: WorkDate,
        cause: TerminationCause,
        takenVacationDays: Double,
        dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
        customDailySalary: Double? = null
    ): FiniquitoBreakdown {
        val effectiveStart = config.startDate
        val safeEnd = if (terminationDate < effectiveStart) effectiveStart else terminationDate
        val totalServiceDays = (effectiveStart.daysUntil(safeEnd) + 1L).coerceAtLeast(1L)

        val dailySalary = (customDailySalary ?: estimateDefaultDailySalary(config)).coerceAtLeast(0.0)

        // 1. Pendiente del mes en curso hasta fecha de baja
        val termMonth = safeEnd.yearMonth()
        val monthStart = termMonth.atDay(1)
        var loggedMonthNormal = 0.0
        var loggedMonthExtra = 0.0
        var loggedMonthNight = 0.0
        var dayCursor = maxOf(monthStart, effectiveStart)
        while (dayCursor <= safeEnd) {
            val input = dailyInputsByEpochDay[dayCursor.toEpochDay()]
            if (input != null && input.hours > 0.0) {
                val (norm, ext) = config.splitDayHours(dayCursor, input.hours)
                loggedMonthNormal += norm
                loggedMonthExtra += ext
                loggedMonthNight += input.nightHours.coerceIn(0.0, input.hours)
            }
            dayCursor = dayCursor.plusDays(1)
        }
        val loggedMonthHours = loggedMonthNormal + loggedMonthExtra
        val pendingCurrentMonthGross = if (loggedMonthHours > 0.001) {
            (loggedMonthNormal * config.normalHourRate) +
                (loggedMonthExtra * config.extraHourRate) +
                (loggedMonthNight * config.effectiveNightHourlyRate) +
                (config.effectiveFixedBonus * (safeEnd.day.toDouble() / termMonth.lengthOfMonth().toDouble()))
        } else {
            // Si aún no hay horas apuntadas en ese mes, prorrateo natural de días trabajados
            val monthGrossEstimate = (config.dailyHoursLimit * 5.0 * config.normalHourRate * 52.0 / 12.0) +
                config.effectiveFixedBonus
            monthGrossEstimate * ((safeEnd.day - monthStart.day + 1).toDouble() / termMonth.lengthOfMonth().toDouble())
        }

        // 2. Pagas extras devengadas y no cobradas en el semestre en curso (solo si 14 pagas)
        val accruedExtraPayGross = if (config.pagasCount == 14) {
            val isFirstSemester = safeEnd.month <= 6
            val semStart = if (isFirstSemester) WorkDate(safeEnd.year, 1, 1) else WorkDate(safeEnd.year, 7, 1)
            val semEnd = if (isFirstSemester) WorkDate(safeEnd.year, 6, 30) else WorkDate(safeEnd.year, 12, 31)
            val totalSemDays = (semStart.daysUntil(semEnd) + 1L).toDouble()
            val effSemStart = maxOf(semStart, effectiveStart)
            if (safeEnd >= effSemStart) {
                val activeSemDays = (effSemStart.daysUntil(safeEnd) + 1L).toDouble()
                val singleExtraPayFull = ((config.dailyHoursLimit * 5.0 * config.normalHourRate * 52.0) / 12.0) +
                    config.effectiveFixedBonus
                singleExtraPayFull * (activeSemDays / totalSemDays).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
        } else {
            0.0
        }

        // 3. Vacaciones generadas en el año natural (30 días naturales / año) menos disfrutadas
        val yearStart = WorkDate(safeEnd.year, 1, 1)
        val yearEnd = WorkDate(safeEnd.year, 12, 31)
        val daysInYear = (yearStart.daysUntil(yearEnd) + 1L).toDouble()
        val vacStart = maxOf(yearStart, effectiveStart)
        val accruedVacationDays = if (safeEnd >= vacStart) {
            val activeYearDays = (vacStart.daysUntil(safeEnd) + 1L).toDouble()
            VACATION_DAYS_PER_YEAR * (activeYearDays / daysInYear)
        } else {
            0.0
        }
        val cleanTaken = takenVacationDays.coerceAtLeast(0.0)
        val unusedVacationDays = (accruedVacationDays - cleanTaken).coerceAtLeast(0.0)
        val unusedVacationGross = unusedVacationDays * dailySalary

        // 4. Indemnización según causa
        val yearsOfService = totalServiceDays.toDouble() / DAYS_PER_YEAR
        val rawIndemnityDays = cause.daysPerYearIndemnity * yearsOfService
        val cappedIndemnityDays = cause.maxMonthsCap?.let { maxMonths ->
            min(rawIndemnityDays, maxMonths * 30.4167)
        } ?: rawIndemnityDays
        val indemnityGross = cappedIndemnityDays * dailySalary

        val totalGrossBeforeDeductions = pendingCurrentMonthGross +
            accruedExtraPayGross +
            unusedVacationGross +
            indemnityGross

        // Retenciones estimadas
        val irpfPercent = PayrollCalculator.calculateEffectiveIrpf(
            config = config,
            dailyInputsByEpochDay = dailyInputsByEpochDay,
            referenceToday = safeEnd
        ).effectivePercent
        val ssPercent = config.effectiveBaseSsPercent

        // Vacaciones no disfrutadas y salario pendiente cotizan a SS y tributan IRPF.
        // Pagas extras llevan solo IRPF (0 € SS porque se cotizan mes a mes).
        // Indemnización no cotiza a SS; tributa IRPF solo si fin contrato temporal.
        val ssSubjectAmount = pendingCurrentMonthGross + unusedVacationGross
        val irpfSubjectAmount = pendingCurrentMonthGross +
            accruedExtraPayGross +
            unusedVacationGross +
            (if (cause.indemnityIsIrpfExempt) 0.0 else indemnityGross)

        val estimatedSs = ssSubjectAmount * (ssPercent / 100.0)
        val estimatedIrpf = irpfSubjectAmount * (irpfPercent / 100.0)
        val totalNetEstimated = (totalGrossBeforeDeductions - estimatedSs - estimatedIrpf).coerceAtLeast(0.0)

        return FiniquitoBreakdown(
            terminationDate = safeEnd,
            cause = cause,
            totalServiceDays = totalServiceDays,
            dailyRegulatorSalary = dailySalary,
            pendingCurrentMonthGross = pendingCurrentMonthGross,
            accruedExtraPayGross = accruedExtraPayGross,
            accruedVacationDays = accruedVacationDays,
            takenVacationDays = cleanTaken,
            unusedVacationDays = unusedVacationDays,
            unusedVacationGross = unusedVacationGross,
            indemnityDays = cappedIndemnityDays,
            indemnityGross = indemnityGross,
            totalGrossBeforeDeductions = totalGrossBeforeDeductions,
            estimatedIrpfDeduction = estimatedIrpf,
            estimatedSsDeduction = estimatedSs,
            totalNetEstimated = totalNetEstimated
        )
    }
}
