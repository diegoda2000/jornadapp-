package com.example.domain

import java.util.Calendar
import java.util.Locale

data class WorkDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<WorkDate> {

    init {
        require(month in 1..12) { "Invalid month: $month" }
        require(day in 1..daysInMonth(year, month)) { "Invalid day $day for $year-$month" }
    }

    override fun compareTo(other: WorkDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toEpochDay(): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (m + if (m > 2) -3L else 9L) + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    /** ISO-8601 day of week: 1 = Lunes .. 7 = Domingo */
    fun dayOfWeekIso(): Int {
        val mod = ((toEpochDay() + 3L) % 7L + 7L) % 7L
        return mod.toInt() + 1
    }

    fun isWeekend(): Boolean = dayOfWeekIso() >= 6

    fun plusDays(days: Long): WorkDate = fromEpochDay(toEpochDay() + days)

    fun minusDays(days: Long): WorkDate = fromEpochDay(toEpochDay() - days)

    fun daysUntil(other: WorkDate): Long = other.toEpochDay() - toEpochDay()

    fun startOfWeekMonday(): WorkDate = minusDays((dayOfWeekIso() - 1).toLong())

    fun endOfWeekSunday(): WorkDate = plusDays((7 - dayOfWeekIso()).toLong())

    fun yearMonth(): WorkYearMonth = WorkYearMonth(year, month)

    fun toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

    fun formatShort(): String = String.format(Locale.ROOT, "%02d/%02d/%04d", day, month, year)

    fun monthShortCapEs(): String {
        val short = SPANISH_MONTHS_SHORT[month - 1]
        return short.replaceFirstChar { it.uppercase() }
    }

    fun formatDayMonthEs(): String = "$day ${monthShortCapEs()}"

    fun formatLongSpanish(): String {
        val dayName = SPANISH_DAYS_FULL[dayOfWeekIso() - 1]
        val monthName = SPANISH_MONTHS_SHORT[month - 1]
        return "$dayName, $day $monthName $year"
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L

        private val SPANISH_DAYS_FULL = listOf(
            "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
        )

        private val SPANISH_MONTHS_SHORT = listOf(
            "ene", "feb", "mar", "abr", "may", "jun",
            "jul", "ago", "sep", "oct", "nov", "dic"
        )

        fun isLeapYear(year: Int): Boolean {
            return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
        }

        fun daysInMonth(year: Int, month: Int): Int {
            return when (month) {
                1, 3, 5, 7, 8, 10, 12 -> 31
                4, 6, 9, 11 -> 30
                2 -> if (isLeapYear(year)) 29 else 28
                else -> throw IllegalArgumentException("Invalid month: $month")
            }
        }

        fun fromEpochDay(epochDay: Long): WorkDate {
            val z = epochDay + 719468L
            val era = (if (z >= 0) z else z - 146096L) / 146097L
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
            val m = (mp + if (mp < 10L) 3L else -9L).toInt()
            val finalYear = (y + if (m <= 2) 1L else 0L).toInt()
            return WorkDate(finalYear, m, d)
        }

        fun fromUtcMillis(millis: Long): WorkDate {
            val epochDay = Math.floorDiv(millis, MILLIS_PER_DAY)
            return fromEpochDay(epochDay)
        }

        fun today(): WorkDate {
            val cal = Calendar.getInstance()
            return WorkDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

data class WorkYearMonth(
    val year: Int,
    val month: Int
) : Comparable<WorkYearMonth> {

    init {
        require(month in 1..12) { "Invalid month: $month" }
    }

    override fun compareTo(other: WorkYearMonth): Int {
        if (year != other.year) return year.compareTo(other.year)
        return month.compareTo(other.month)
    }

    fun lengthOfMonth(): Int = WorkDate.daysInMonth(year, month)

    fun atDay(day: Int): WorkDate = WorkDate(year, month, day)

    fun atEndOfMonth(): WorkDate = WorkDate(year, month, lengthOfMonth())

    fun plusMonths(delta: Int): WorkYearMonth {
        val totalMonths = year * 12 + (month - 1) + delta
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        return WorkYearMonth(newYear, newMonth)
    }

    fun minusMonths(delta: Int): WorkYearMonth = plusMonths(-delta)

    fun formatSpanishTitle(): String = "${SPANISH_MONTHS_FULL[month - 1]} $year"

    fun formatSpanishShort(): String = "${atDay(1).monthShortCapEs()} $year"

    companion object {
        private val SPANISH_MONTHS_FULL = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )

        fun current(): WorkYearMonth = WorkDate.today().yearMonth()
    }
}
