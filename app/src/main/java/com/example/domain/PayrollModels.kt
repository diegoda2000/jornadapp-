package com.example.domain

enum class ContractType(val defaultSsPercent: Double, val displayName: String) {
    INDEFINIDO(defaultSsPercent = 6.50, displayName = "Indefinido"),
    TEMPORAL(defaultSsPercent = 6.55, displayName = "Temporal");

    companion object {
        fun fromStored(value: String): ContractType {
            return entries.firstOrNull { it.name == value } ?: INDEFINIDO
        }
    }
}

enum class SsContractModality(
    val displayName: String,
    val subtitle: String,
    val linkedContractType: ContractType?,
    val defaultCcPercent: Double,
    val defaultUnemploymentPercent: Double,
    val defaultFpPercent: Double,
    val defaultMeiPercent: Double
) {
    INDEFINIDO_FIJO_DISCONTINUO(
        displayName = "Indefinido / Fijo discontinuo",
        subtitle = "Desempleo 1,55 % · Base total 6,50 %",
        linkedContractType = ContractType.INDEFINIDO,
        defaultCcPercent = 4.70,
        defaultUnemploymentPercent = 1.55,
        defaultFpPercent = 0.10,
        defaultMeiPercent = 0.15
    ),
    TEMPORAL_PRODUCCION(
        displayName = "Temporal producción / resto",
        subtitle = "Desempleo 1,60 % · Base total 6,55 %",
        linkedContractType = ContractType.TEMPORAL,
        defaultCcPercent = 4.70,
        defaultUnemploymentPercent = 1.60,
        defaultFpPercent = 0.10,
        defaultMeiPercent = 0.15
    ),
    TEMPORAL_SUSTITUCION_FORMATIVO(
        displayName = "Temporal sustitución / relevo / formativo",
        subtitle = "Desempleo 1,55 % · Base total 6,50 %",
        linkedContractType = ContractType.TEMPORAL,
        defaultCcPercent = 4.70,
        defaultUnemploymentPercent = 1.55,
        defaultFpPercent = 0.10,
        defaultMeiPercent = 0.15
    ),
    PERSONALIZADO(
        displayName = "Personalizado",
        subtitle = "Editar porcentajes manualmente (otro régimen)",
        linkedContractType = null,
        defaultCcPercent = 4.70,
        defaultUnemploymentPercent = 1.55,
        defaultFpPercent = 0.10,
        defaultMeiPercent = 0.15
    );

    val defaultTotalPercent: Double
        get() = defaultCcPercent + defaultUnemploymentPercent + defaultFpPercent + defaultMeiPercent

    companion object {
        fun fromStored(value: String): SsContractModality {
            return entries.firstOrNull { it.name == value } ?: INDEFINIDO_FIJO_DISCONTINUO
        }

        fun defaultForContractType(type: ContractType): SsContractModality {
            return when (type) {
                ContractType.INDEFINIDO -> INDEFINIDO_FIJO_DISCONTINUO
                ContractType.TEMPORAL -> TEMPORAL_PRODUCCION
            }
        }
    }
}

enum class OvertimeSsType(val displayName: String, val baseRateWithoutUnemploymentFp: Double) {
    ESTRUCTURAL_NORMAL(
        displayName = "Normales / estructurales",
        baseRateWithoutUnemploymentFp = 4.70
    ),
    FUERZA_MAYOR(
        displayName = "Fuerza mayor",
        baseRateWithoutUnemploymentFp = 2.00
    );

    companion object {
        fun fromStored(value: String): OvertimeSsType {
            return entries.firstOrNull { it.name == value } ?: ESTRUCTURAL_NORMAL
        }
    }
}

enum class OvertimeHandlingMode(
    val displayName: String,
    val shortName: String,
    val subtitle: String
) {
    ALL_OVERTIME(
        displayName = "Todas como Horas Extras",
        shortName = "Todas como H. Extras",
        subtitle = "100 % del exceso diario va a la línea de Horas extras"
    ),
    ALL_PRODUCTION_BONUS(
        displayName = "Todas como Plus de producción / productividad",
        shortName = "Todas a Productividad",
        subtitle = "100 % del exceso diario se suma en Plus de producción"
    ),
    MIXED_CAP(
        displayName = "Modo Mixto (Tope mensual + productividad)",
        shortName = "Modo Mixto",
        subtitle = "Hasta el tope mensual como horas extras y el resto a productividad"
    );

    companion object {
        fun fromStored(value: String): OvertimeHandlingMode {
            return entries.firstOrNull { it.name == value } ?: ALL_OVERTIME
        }
    }
}

enum class FamilySituation(val displayName: String, val minimumAllowance: Double) {
    SIN_HIJOS(displayName = "Sin hijos", minimumAllowance = 5550.0),
    UN_HIJO(displayName = "1 hijo", minimumAllowance = 5550.0 + 2400.0),
    DOS_O_MAS_HIJOS(displayName = "2 o más hijos", minimumAllowance = 5550.0 + 2400.0 + 2700.0);

    companion object {
        fun fromStored(value: String): FamilySituation {
            return entries.firstOrNull { it.name == value } ?: SIN_HIJOS
        }
    }
}

enum class IrpfPhase {
    MANUAL,
    PHASE_1_NORMAL_ONLY,
    PHASE_2_FIRST_FULL_MONTH
}

data class IrpfCalculationDetails(
    val effectivePercent: Double,
    val marginalBracketPercent: Double,
    val bracketRangeLabel: String,
    val taxableBase: Double,
    val phase: IrpfPhase,
    val projectedAnnualGross: Double,
    val referenceMonth: WorkYearMonth?,
    val referenceMonthGross: Double?
)

data class SsContributionBreakdown(
    val rawCommonBase: Double,
    val includesExtraPayProrata: Boolean,
    val extraPayProrataAdded: Double,
    val cappedCommonBase: Double,
    val cappedOvertimeBase: Double,
    val totalContributionBase: Double,
    val isCappedAt2026Max: Boolean,
    val ccAmount: Double,
    val ccPercent: Double,
    val unemploymentAmount: Double,
    val unemploymentPercent: Double,
    val fpAmount: Double,
    val fpPercent: Double,
    val meiAmount: Double,
    val meiPercent: Double,
    val overtimeSsAmount: Double,
    val overtimeSsPercent: Double,
    val solidarityFeeAmount: Double,
    val totalSsAmount: Double,
    val effectivePercentOnGross: Double
)

enum class ShiftRegime(
    val displayName: String,
    val subtitle: String,
    val shiftCount: Int
) {
    SINGLE_MORNING(
        displayName = "Turno de mañana",
        subtitle = "Turno único diurno",
        shiftCount = 1
    ),
    TWO_SHIFTS(
        displayName = "Turno de mañana y tarde",
        subtitle = "2 turnos",
        shiftCount = 2
    ),
    THREE_SHIFTS(
        displayName = "Turno de mañana, tarde y noche",
        subtitle = "3 turnos / rotativo",
        shiftCount = 3
    );

    companion object {
        fun fromStored(value: String): ShiftRegime {
            return entries.firstOrNull { it.name == value } ?: SINGLE_MORNING
        }
    }
}

enum class WorkShiftType(
    val displayName: String,
    val shortLabel: String
) {
    MORNING("Mañana", "M"),
    AFTERNOON("Tarde", "T"),
    NIGHT("Noche", "N");

    companion object {
        fun fromStored(value: String): WorkShiftType {
            return entries.firstOrNull { it.name == value } ?: MORNING
        }
    }
}

enum class NightBonusMode(
    val displayName: String,
    val shortLabel: String,
    val suffix: String
) {
    PERCENTAGE(
        displayName = "Porcentaje adicional s/ hora normal (%)",
        shortLabel = "% s/ hora normal",
        suffix = "%"
    ),
    FIXED_EURO_PER_HOUR(
        displayName = "Importe fijo extra por hora (€/h)",
        shortLabel = "Importe fijo €/h",
        suffix = "€/h"
    );

    companion object {
        fun fromStored(value: String): NightBonusMode {
            return entries.firstOrNull { it.name == value } ?: PERCENTAGE
        }
    }
}

data class ShiftTimeRange(
    val startMinutes: Int,
    val endMinutes: Int
) {
    val durationHours: Double
        get() {
            val diff = if (endMinutes > startMinutes) {
                endMinutes - startMinutes
            } else if (endMinutes < startMinutes) {
                (24 * 60 - startMinutes) + endMinutes
            } else {
                0
            }
            return diff / 60.0
        }

    fun formatRange(): String = "${NightTimeUtils.formatMinutes(startMinutes)} - ${NightTimeUtils.formatMinutes(endMinutes)}"
}

object NightTimeUtils {
    const val MINUTES_PER_DAY = 24 * 60
    const val DEFAULT_MORNING_START = 6 * 60
    const val DEFAULT_MORNING_END = 14 * 60
    const val DEFAULT_AFTERNOON_START = 14 * 60
    const val DEFAULT_AFTERNOON_END = 22 * 60
    const val DEFAULT_NIGHT_START = 22 * 60
    const val DEFAULT_NIGHT_END = 6 * 60
    const val DEFAULT_NIGHT_WINDOW_START = 22 * 60
    const val DEFAULT_NIGHT_WINDOW_END = 6 * 60

    fun formatMinutes(totalMinutes: Int): String {
        val safe = ((totalMinutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val h = safe / 60
        val m = safe % 60
        return String.format(java.util.Locale.ROOT, "%02d:%02d", h, m)
    }

    fun parseTimeMinutes(raw: String): Int? {
        val trimmed = raw.trim()
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(trimmed) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    /**
     * Calculates how many hours of [workedHours] starting at [shiftStartMinutes]
     * fall inside the night window [[nightWindowStartMinutes], [nightWindowEndMinutes]].
     */
    fun calculateNightOverlapHours(
        shiftStartMinutes: Int,
        workedHours: Double,
        nightWindowStartMinutes: Int,
        nightWindowEndMinutes: Int
    ): Double {
        if (workedHours <= 0.0001) return 0.0
        if (nightWindowStartMinutes == nightWindowEndMinutes) return 0.0

        val startSafe = ((shiftStartMinutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val workedMinutes = kotlin.math.round(workedHours.coerceIn(0.0, 24.0) * 60.0).toInt()
        if (workedMinutes <= 0) return 0.0

        val workStart = startSafe
        val workEnd = startSafe + workedMinutes

        val nightIntervals = buildNightIntervalsIn48Hours(
            nightStart = ((nightWindowStartMinutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY,
            nightEnd = ((nightWindowEndMinutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        )

        var overlapMinutes = 0
        for ((nStart, nEnd) in nightIntervals) {
            val s = maxOf(workStart, nStart)
            val e = minOf(workEnd, nEnd)
            if (e > s) {
                overlapMinutes += (e - s)
            }
        }
        return kotlin.math.round((overlapMinutes / 60.0) * 100.0) / 100.0
    }

    fun doesScheduleOverlapNightWindow(
        shiftStartMinutes: Int,
        shiftEndMinutes: Int,
        nightWindowStartMinutes: Int,
        nightWindowEndMinutes: Int
    ): Boolean {
        val duration = ShiftTimeRange(shiftStartMinutes, shiftEndMinutes).durationHours
        if (duration <= 0.0) return false
        return calculateNightOverlapHours(
            shiftStartMinutes = shiftStartMinutes,
            workedHours = duration,
            nightWindowStartMinutes = nightWindowStartMinutes,
            nightWindowEndMinutes = nightWindowEndMinutes
        ) > 0.001
    }

    private fun buildNightIntervalsIn48Hours(nightStart: Int, nightEnd: Int): List<Pair<Int, Int>> {
        return if (nightStart < nightEnd) {
            listOf(
                nightStart to nightEnd,
                (nightStart + MINUTES_PER_DAY) to (nightEnd + MINUTES_PER_DAY)
            )
        } else {
            // Wraps midnight (e.g., 22:00 - 06:00)
            listOf(
                0 to nightEnd,
                nightStart to (MINUTES_PER_DAY + nightEnd),
                (MINUTES_PER_DAY + nightStart) to (2 * MINUTES_PER_DAY)
            )
        }
    }
}

data class ContractConfig(
    val contractType: ContractType,
    val startDate: WorkDate,
    val endDate: WorkDate?,
    val pagasCount: Int,
    val dailyHoursLimit: Double = 8.0,
    val normalHourRate: Double,
    val extraHourRate: Double,
    val irpfPercent: Double,
    val ssPercent: Double,
    val hasFixedProductionBonus: Boolean = false,
    val fixedProductionBonus: Double = 0.0,
    val overtimeAsProductionBonus: Boolean = false,
    val overtimeHandlingMode: OvertimeHandlingMode = if (overtimeAsProductionBonus) {
        OvertimeHandlingMode.ALL_PRODUCTION_BONUS
    } else {
        OvertimeHandlingMode.ALL_OVERTIME
    },
    val monthlyOvertimeCapHours: Double = 6.0,
    val autoIrpfEnabled: Boolean = true,
    val familySituation: FamilySituation = FamilySituation.SIN_HIJOS,
    val ssModality: SsContractModality = SsContractModality.defaultForContractType(contractType),
    val ssCcPercent: Double = ssModality.defaultCcPercent,
    val ssUnemploymentPercent: Double = ssModality.defaultUnemploymentPercent,
    val ssFpPercent: Double = ssModality.defaultFpPercent,
    val ssMeiPercent: Double = ssModality.defaultMeiPercent,
    val overtimeSsType: OvertimeSsType = OvertimeSsType.ESTRUCTURAL_NORMAL,
    val hasExemptAllowances: Boolean = false,
    val monthlyExemptAllowance: Double = 0.0,
    val lastCalibrationDate: WorkDate? = null,
    val shiftRegime: ShiftRegime = ShiftRegime.SINGLE_MORNING,
    val morningStartMinutes: Int = NightTimeUtils.DEFAULT_MORNING_START,
    val morningEndMinutes: Int = NightTimeUtils.DEFAULT_MORNING_END,
    val afternoonStartMinutes: Int = NightTimeUtils.DEFAULT_AFTERNOON_START,
    val afternoonEndMinutes: Int = NightTimeUtils.DEFAULT_AFTERNOON_END,
    val nightStartMinutes: Int = NightTimeUtils.DEFAULT_NIGHT_START,
    val nightEndMinutes: Int = NightTimeUtils.DEFAULT_NIGHT_END,
    val nightWindowStartMinutes: Int = NightTimeUtils.DEFAULT_NIGHT_WINDOW_START,
    val nightWindowEndMinutes: Int = NightTimeUtils.DEFAULT_NIGHT_WINDOW_END,
    val nightBonusMode: NightBonusMode = NightBonusMode.PERCENTAGE,
    val nightBonusValue: Double = 25.0,
    val initialShift: WorkShiftType = WorkShiftType.MORNING
) {
    val effectiveOvertimeHandlingMode: OvertimeHandlingMode
        get() = if (overtimeAsProductionBonus && overtimeHandlingMode == OvertimeHandlingMode.ALL_OVERTIME) {
            OvertimeHandlingMode.ALL_PRODUCTION_BONUS
        } else {
            overtimeHandlingMode
        }

    val effectiveMonthlyOvertimeCap: Double
        get() = monthlyOvertimeCapHours.coerceAtLeast(0.0)

    val weeklyHoursLimit: Double
        get() = dailyHoursLimit * 5.0

    /**
     * En sábados y domingos todas las horas trabajadas son horas extras (0 h normales).
     * De lunes a viernes se aplica la jornada laboral diaria configurada.
     */
    fun splitDayHours(date: WorkDate, rawHours: Double): Pair<Double, Double> {
        val clean = rawHours.coerceAtLeast(0.0)
        if (date.isWeekend()) {
            return 0.0 to clean
        }
        val normal = kotlin.math.min(clean, dailyHoursLimit)
        val extra = kotlin.math.max(0.0, clean - normal)
        return normal to extra
    }

    val effectiveFixedBonus: Double
        get() = if (hasFixedProductionBonus) fixedProductionBonus.coerceAtLeast(0.0) else 0.0

    val effectiveMonthlyExemptAllowance: Double
        get() = if (hasExemptAllowances) monthlyExemptAllowance.coerceAtLeast(0.0) else 0.0

    val effectiveCcPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) ssCcPercent else ssModality.defaultCcPercent

    val effectiveUnemploymentPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) ssUnemploymentPercent else ssModality.defaultUnemploymentPercent

    val effectiveFpPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) ssFpPercent else ssModality.defaultFpPercent

    val effectiveMeiPercent: Double
        get() = if (ssModality == SsContractModality.PERSONALIZADO) ssMeiPercent else ssModality.defaultMeiPercent

    val effectiveBaseSsPercent: Double
        get() = effectiveCcPercent + effectiveUnemploymentPercent + effectiveFpPercent + effectiveMeiPercent

    val effectiveOvertimeSsPercent: Double
        get() = overtimeSsType.baseRateWithoutUnemploymentFp + effectiveUnemploymentPercent + effectiveFpPercent

    val availableShifts: List<WorkShiftType>
        get() = when (shiftRegime) {
            ShiftRegime.SINGLE_MORNING -> listOf(WorkShiftType.MORNING)
            ShiftRegime.TWO_SHIFTS -> listOf(WorkShiftType.MORNING, WorkShiftType.AFTERNOON)
            ShiftRegime.THREE_SHIFTS -> listOf(WorkShiftType.MORNING, WorkShiftType.AFTERNOON, WorkShiftType.NIGHT)
        }

    val effectiveInitialShift: WorkShiftType
        get() = if (initialShift in availableShifts) initialShift else WorkShiftType.MORNING

    /**
     * Rotación semanal automática (lunes a domingo) calculada a partir de [startDate]
     * y [effectiveInitialShift] según el régimen de turnos configurado.
     */
    fun scheduledShiftForDate(date: WorkDate): WorkShiftType {
        val shifts = availableShifts
        if (shifts.size <= 1) return WorkShiftType.MORNING
        val startMonday = startDate.startOfWeekMonday()
        val targetMonday = date.startOfWeekMonday()
        val weeksElapsed = Math.floorDiv(startMonday.daysUntil(targetMonday), 7L).toInt()
        val initialIndex = shifts.indexOf(effectiveInitialShift).coerceAtLeast(0)
        val rotatedIndex = Math.floorMod(initialIndex + weeksElapsed, shifts.size)
        return shifts[rotatedIndex]
    }

    fun shiftRangeFor(shiftType: WorkShiftType): ShiftTimeRange {
        return when (shiftType) {
            WorkShiftType.MORNING -> ShiftTimeRange(morningStartMinutes, morningEndMinutes)
            WorkShiftType.AFTERNOON -> ShiftTimeRange(afternoonStartMinutes, afternoonEndMinutes)
            WorkShiftType.NIGHT -> ShiftTimeRange(nightStartMinutes, nightEndMinutes)
        }
    }

    val hasNightShiftOrOverlap: Boolean
        get() {
            if (shiftRegime == ShiftRegime.THREE_SHIFTS) return true
            if (NightTimeUtils.doesScheduleOverlapNightWindow(
                    morningStartMinutes, morningEndMinutes,
                    nightWindowStartMinutes, nightWindowEndMinutes
                )
            ) return true
            if (shiftRegime == ShiftRegime.TWO_SHIFTS && NightTimeUtils.doesScheduleOverlapNightWindow(
                    afternoonStartMinutes, afternoonEndMinutes,
                    nightWindowStartMinutes, nightWindowEndMinutes
                )
            ) return true
            return false
        }

    val effectiveNightHourlyRate: Double
        get() {
            val clean = nightBonusValue.coerceAtLeast(0.0)
            return when (nightBonusMode) {
                NightBonusMode.PERCENTAGE -> normalHourRate * (clean / 100.0)
                NightBonusMode.FIXED_EURO_PER_HOUR -> clean
            }
        }

    fun calculateAutoNightHours(shiftType: WorkShiftType, hoursWorked: Double): Double {
        val normalizedShift = if (shiftType in availableShifts) shiftType else WorkShiftType.MORNING
        val shiftStart = shiftRangeFor(normalizedShift).startMinutes
        return NightTimeUtils.calculateNightOverlapHours(
            shiftStartMinutes = shiftStart,
            workedHours = hoursWorked,
            nightWindowStartMinutes = nightWindowStartMinutes,
            nightWindowEndMinutes = nightWindowEndMinutes
        )
    }

    fun isDateWithinContract(date: WorkDate): Boolean {
        if (date < startDate) return false
        val end = endDate ?: return true
        return date <= end
    }

    fun firstFullCalendarMonth(): WorkYearMonth {
        return if (startDate.day == 1) {
            startDate.yearMonth()
        } else {
            startDate.yearMonth().plusMonths(1)
        }
    }

    fun validityRangeText(): String {
        return if (endDate != null) {
            "${startDate.formatShort()} - ${endDate.formatShort()}"
        } else {
            "Desde ${startDate.formatShort()}"
        }
    }
}

data class DailyWorkInput(
    val hours: Double,
    val exemptAllowance: Double = 0.0,
    val shiftType: WorkShiftType = WorkShiftType.MORNING,
    val nightHours: Double = 0.0
)

data class DayBreakdown(
    val date: WorkDate,
    val inSelectedMonth: Boolean,
    val inContract: Boolean,
    val totalHours: Double,
    val normalHours: Double,
    val extraHours: Double,
    val exemptAllowance: Double = 0.0,
    val shiftType: WorkShiftType = WorkShiftType.MORNING,
    val scheduledShift: WorkShiftType = WorkShiftType.MORNING,
    val nightHours: Double = 0.0
) {
    val hasHours: Boolean get() = totalHours > 0.0001
    val hasExemptAllowance: Boolean get() = exemptAllowance > 0.0001
    val hasNightHours: Boolean get() = nightHours > 0.0001
    val contributedToOvertime: Boolean get() = extraHours > 0.0001
}

data class WeekBreakdown(
    val weekStart: WorkDate,
    val weekEnd: WorkDate,
    val scheduledShift: WorkShiftType = WorkShiftType.MORNING,
    val totalWeekHours: Double,
    val normalWeekHours: Double,
    val extraWeekHours: Double,
    val realOvertimeWeekHours: Double = 0.0,
    val productivityOvertimeWeekHours: Double = 0.0,
    val nightWeekHours: Double = 0.0,
    val monthHoursInWeek: Double,
    val monthNormalHoursInWeek: Double,
    val monthExtraHoursInWeek: Double,
    val monthRealOvertimeHoursInWeek: Double = 0.0,
    val monthProductivityOvertimeHoursInWeek: Double = 0.0,
    val monthNightHoursInWeek: Double = 0.0,
    val normalPayAmount: Double = 0.0,
    val overtimePayAmount: Double = 0.0,
    val productionBonusAmount: Double = 0.0,
    val nightBonusAmount: Double = 0.0,
    val grossAmount: Double = 0.0,
    val irpfAmount: Double = 0.0,
    val ssAmount: Double = 0.0,
    val exemptAllowancesAmount: Double = 0.0,
    val netAmount: Double = 0.0
)

enum class SemesterKind(val label: String) {
    VERANO("Verano (1 ene - 30 jun)"),
    NAVIDAD("Navidad (1 jul - 31 dic)")
}

data class ExtraPaySummary(
    val semesterKind: SemesterKind,
    val semesterStart: WorkDate,
    val semesterEnd: WorkDate,
    val monthlyAccrued: Double,
    val monthlyNetEstimated: Double,
    val semesterAccumulated: Double,
    val semesterNetEstimated: Double,
    val activeDaysInSemester: Int,
    val totalDaysInSemester: Int,
    val semesterProportionalRatio: Double,
    val isProportionalSettlement: Boolean
)

data class SeniorityInfo(
    val elapsedYears: Int,
    val elapsedMonths: Int,
    val elapsedDays: Int,
    val hasStarted: Boolean,
    val daysUntilStart: Long,
    val isTemporal: Boolean,
    val daysRemaining: Long?
)

data class MonthlyPayrollSummary(
    val yearMonth: WorkYearMonth,
    val dayBreakdowns: Map<WorkDate, DayBreakdown>,
    val weekBreakdowns: List<WeekBreakdown>,
    val totalHours: Double,
    val normalHours: Double,
    val extraHours: Double,
    val realOvertimeHours: Double = 0.0,
    val productivityOvertimeHours: Double = 0.0,
    val annualRealOvertimeHours: Double = 0.0,
    val annualOvertimeLimitHours: Double = 80.0,
    val nightHours: Double = 0.0,
    val normalPayAmount: Double,
    val overtimePayAmount: Double,
    val fixedProductionBonusAmount: Double,
    val totalProductionBonusAmount: Double,
    val nightBonusAmount: Double = 0.0,
    val grossSalary: Double,
    val irpfDetails: IrpfCalculationDetails,
    val irpfAmount: Double,
    val ssBreakdown: SsContributionBreakdown,
    val ssAmount: Double,
    val exemptAllowancesAmount: Double,
    val netSalary: Double,
    val extraPaySummary: ExtraPaySummary?,
    val seniorityInfo: SeniorityInfo
)

data class SavedPayslip(
    val id: Long = 0,
    val year: Int,
    val month: Int,
    val fileName: String,
    val savedDate: WorkDate,
    val grossAmount: Double?,
    val netAmount: Double?,
    val irpfAmount: Double?,
    val irpfPercent: Double?,
    val ssAmount: Double?,
    val productionBonusAmount: Double?,
    val overtimeAmount: Double?,
    val nightBonusAmount: Double?,
    val exemptAllowancesAmount: Double?,
    val notes: String = ""
) {
    val yearMonth: WorkYearMonth get() = WorkYearMonth(year, month)
}

enum class TerminationCause(
    val displayName: String,
    val subtitle: String,
    val daysPerYearIndemnity: Int,
    val maxMonthsCap: Int?,
    val indemnityIsIrpfExempt: Boolean
) {
    FIN_CONTRATO_TEMPORAL(
        displayName = "Fin de contrato temporal",
        subtitle = "12 días por año trabajado (tributa IRPF)",
        daysPerYearIndemnity = 12,
        maxMonthsCap = null,
        indemnityIsIrpfExempt = false
    ),
    DESPIDO_OBJETIVO(
        displayName = "Despido objetivo / ERE",
        subtitle = "20 días por año (máx. 12 mensualidades · exento IRPF)",
        daysPerYearIndemnity = 20,
        maxMonthsCap = 12,
        indemnityIsIrpfExempt = true
    ),
    DESPIDO_IMPROCEDENTE(
        displayName = "Despido improcedente",
        subtitle = "33 días por año (máx. 24 mensualidades · exento IRPF)",
        daysPerYearIndemnity = 33,
        maxMonthsCap = 24,
        indemnityIsIrpfExempt = true
    ),
    BAJA_VOLUNTARIA(
        displayName = "Baja voluntaria / Período prueba",
        subtitle = "Sin indemnización (0 días)",
        daysPerYearIndemnity = 0,
        maxMonthsCap = null,
        indemnityIsIrpfExempt = true
    )
}

data class FiniquitoBreakdown(
    val terminationDate: WorkDate,
    val cause: TerminationCause,
    val totalServiceDays: Long,
    val dailyRegulatorSalary: Double,
    val pendingCurrentMonthGross: Double,
    val accruedExtraPayGross: Double,
    val accruedVacationDays: Double,
    val takenVacationDays: Double,
    val unusedVacationDays: Double,
    val unusedVacationGross: Double,
    val indemnityDays: Double,
    val indemnityGross: Double,
    val totalGrossBeforeDeductions: Double,
    val estimatedIrpfDeduction: Double,
    val estimatedSsDeduction: Double,
    val totalNetEstimated: Double
)
