package com.example.ui.util

import com.example.domain.SeniorityInfo
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val SpanishLocale = Locale("es", "ES")

fun formatCurrencyEs(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(SpanishLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return format.format(amount)
}

fun formatHoursCompact(hours: Double): String {
    val rounded = Math.round(hours * 100.0) / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.001) {
        "${rounded.toLong()}h"
    } else {
        val text = String.format(SpanishLocale, "%.2f", rounded)
            .trimEnd('0')
            .trimEnd(',')
        "${text}h"
    }
}

fun formatHoursInput(hours: Double): String {
    if (hours <= 0.0) return ""
    val rounded = Math.round(hours * 100.0) / 100.0
    return if (abs(rounded - rounded.toLong()) < 0.001) {
        rounded.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", rounded)
            .trimEnd('0')
            .trimEnd('.')
    }
}

fun formatPercentEs(percent: Double): String {
    val rounded = Math.round(percent * 100.0) / 100.0
    return String.format(SpanishLocale, "%.2f %%", rounded)
}

fun formatSeniorityText(info: SeniorityInfo): String {
    if (!info.hasStarted) {
        return when (info.daysUntilStart) {
            0L -> "Comienza hoy"
            1L -> "Comienza mañana"
            else -> "Comienza en ${info.daysUntilStart} días"
        }
    }
    val parts = mutableListOf<String>()
    if (info.elapsedYears > 0) {
        parts += if (info.elapsedYears == 1) "1 año" else "${info.elapsedYears} años"
    }
    if (info.elapsedMonths > 0) {
        parts += if (info.elapsedMonths == 1) "1 mes" else "${info.elapsedMonths} meses"
    }
    if (info.elapsedDays > 0 || parts.isEmpty()) {
        parts += if (info.elapsedDays == 1) "1 día" else "${info.elapsedDays} días"
    }
    return parts.joinToString(", ")
}

fun formatDaysRemainingText(daysRemaining: Long): String {
    return when {
        daysRemaining > 1L -> "Quedan $daysRemaining días de contrato"
        daysRemaining == 1L -> "Queda 1 día de contrato"
        daysRemaining == 0L -> "El contrato finaliza hoy"
        daysRemaining == -1L -> "Finalizado hace 1 día"
        else -> "Finalizado hace ${abs(daysRemaining)} días"
    }
}

fun parseSpanishDecimal(raw: String): Double? {
    val cleaned = raw.trim().replace(',', '.')
    if (cleaned.isEmpty()) return null
    return cleaned.toDoubleOrNull()
}
