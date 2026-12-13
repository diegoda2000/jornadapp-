package com.example.domain

import java.text.Normalizer
import kotlin.math.abs

data class ParsedPayslipData(
    val rawText: String,
    val pagasCount: Int,
    val pagasEvidence: String,
    val baseSalaryAmount: Double?,
    val detectedNormalHours: Double?,
    val normalHourRate: Double?,
    val fixedProductionBonus: Double?,
    val overtimeAmount: Double?,
    val extraHourRate: Double?,
    val nightBonusAmount: Double? = null,
    val detectedNightHours: Double? = null,
    val nightHourlyBonusRate: Double? = null,
    val irpfPercent: Double?,
    val irpfAmount: Double? = null,
    val ssCcPercent: Double?,
    val ssUnemploymentPercent: Double?,
    val ssFpPercent: Double?,
    val ssMeiPercent: Double?,
    val ssTotalAmount: Double? = null,
    val inferredSsModality: SsContractModality?,
    val exemptAllowancesAmount: Double?,
    val totalGrossAmount: Double? = null,
    val totalNetAmount: Double? = null,
    val detectedMonth: Int? = null,
    val detectedYear: Int? = null
) {
    val hasAnyDetectedMetric: Boolean
        get() = baseSalaryAmount != null ||
            normalHourRate != null ||
            fixedProductionBonus != null ||
            overtimeAmount != null ||
            extraHourRate != null ||
            nightBonusAmount != null ||
            nightHourlyBonusRate != null ||
            irpfPercent != null ||
            ssCcPercent != null ||
            ssUnemploymentPercent != null ||
            ssFpPercent != null ||
            ssMeiPercent != null ||
            exemptAllowancesAmount != null ||
            totalGrossAmount != null ||
            totalNetAmount != null
}

object PayslipParser {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val PERCENT_REGEX = Regex("(\\d{1,2}(?:[.,]\\d{1,2})?)\\s*%")
    private val HOURS_REGEX = Regex("(\\d{1,3}(?:[.,]\\d{1,2})?)\\s*(?:h|hs|hrs|horas)\\b", RegexOption.IGNORE_CASE)
    private val DAYS_REGEX = Regex("(\\d{1,2}(?:[.,]\\d{1,2})?)\\s*(?:d|dias|dia)\\b", RegexOption.IGNORE_CASE)
    private val NUMBER_TOKEN_REGEX = Regex("\\b\\d{1,3}(?:\\.\\d{3})*(?:,\\d{1,2})\\b|\\b\\d+(?:[.,]\\d{1,2})?\\b")

    fun parse(rawText: String, currentConfig: ContractConfig? = null): ParsedPayslipData {
        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val normalizedFull = normalize(rawText)

        // 1. Sistema de pagas (12 vs 14)
        val hasProrrataKeywords = listOf(
            "prorrata pagas",
            "prorrata de pagas",
            "prorrata extra",
            "p.p. extras",
            "p. p. extras",
            "p.p.extras",
            "pp extras",
            "prorrateo"
        ).any { normalizedFull.contains(it) }

        val pagasCount = if (hasProrrataKeywords) 12 else 14
        val pagasEvidence = if (hasProrrataKeywords) {
            "Detectada mención a prorrata de pagas extras → 12 pagas"
        } else {
            "Sin prorrata de pagas extras detectada → 14 pagas"
        }

        // 2. Salario base + horas/días -> precio hora normal
        var baseSalaryAmount: Double? = null
        var detectedNormalHours: Double? = null
        var explicitNormalRate: Double? = null

        val explicitWorkedHoursSummary = extractWorkedHoursSummary(lines)

        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if (normLine.contains("salario base") &&
                !normLine.contains("base de cotizacion") &&
                !normLine.contains("base cotizacion")
            ) {
                val combined = buildWindow(lines, i, 1)
                val normCombined = normalize(combined)

                val lineHours = extractFirstMatch(HOURS_REGEX, normLine)
                    ?: extractFirstMatch(HOURS_REGEX, normCombined)
                val lineDays = extractFirstMatch(DAYS_REGEX, normLine)

                val numbers = extractAmountsWithoutPercents(lines[i]).ifEmpty {
                    if (i + 1 < lines.size) extractAmountsWithoutPercents(lines[i + 1]) else emptyList()
                }

                // Prefer largest plausible monthly base salary if multiple numbers (e.g. units, rate, total)
                val candidateAmount = when {
                    numbers.size >= 3 -> numbers.lastOrNull()
                    numbers.size == 2 && lineHours != null -> {
                        val first = numbers[0]
                        val second = numbers[1]
                        if (abs(first - lineHours) < 0.05) second else maxOf(first, second)
                    }
                    else -> numbers.lastOrNull()
                }

                if (candidateAmount != null && candidateAmount > 0.0) {
                    baseSalaryAmount = candidateAmount
                }

                // Check if explicit hourly rate exists alongside hours: e.g. "160 h x 12,50 € = 2.000,00 €"
                if (lineHours != null && lineHours > 0.0) {
                    detectedNormalHours = lineHours
                    if (numbers.size >= 2) {
                        val rateCandidate = numbers.firstOrNull { n ->
                            abs(n - lineHours) > 0.05 && n in 3.0..200.0 &&
                                (candidateAmount == null || abs(n - candidateAmount) > 0.05)
                        }
                        if (rateCandidate != null && candidateAmount != null &&
                            abs(rateCandidate * lineHours - candidateAmount) <= maxOf(2.0, candidateAmount * 0.03)
                        ) {
                            explicitNormalRate = rateCandidate
                        }
                    }
                } else if (lineDays != null && lineDays > 0.0) {
                    val weeklyLimit = currentConfig?.weeklyHoursLimit ?: 40.0
                    detectedNormalHours = if (lineDays >= 28.0) {
                        weeklyLimit * 52.0 / 12.0
                    } else {
                        lineDays * (weeklyLimit / 5.0)
                    }
                }
                break
            }
        }

        if (detectedNormalHours == null) {
            detectedNormalHours = explicitWorkedHoursSummary
        }
        val effectiveHoursForRate = detectedNormalHours ?: run {
            if (baseSalaryAmount != null && currentConfig != null && currentConfig.weeklyHoursLimit > 0.0) {
                currentConfig.weeklyHoursLimit * 52.0 / 12.0
            } else {
                null
            }
        }
        val computedNormalRate = explicitNormalRate ?: if (
            baseSalaryAmount != null &&
            effectiveHoursForRate != null &&
            effectiveHoursForRate > 0.0
        ) {
            round2(baseSalaryAmount / effectiveHoursForRate)
        } else {
            null
        }

        // 3. Plus de producción / Incentivos / Actividad
        var fixedBonusTotal = 0.0
        var foundFixedBonus = false
        val bonusKeywords = listOf(
            "plus produccion",
            "plus de produccion",
            "prima produccion",
            "incentivo",
            "incentivos",
            "plus actividad",
            "complemento actividad"
        )
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if (bonusKeywords.any { normLine.contains(it) }) {
                val amount = extractLineAmount(lines, i)
                if (amount != null && amount > 0.0) {
                    fixedBonusTotal += amount
                    foundFixedBonus = true
                }
            }
        }
        val fixedProductionBonus = if (foundFixedBonus) round2(fixedBonusTotal) else null

        // 4. Horas extras (€)
        var overtimeAmountTotal = 0.0
        var foundOvertime = false
        var detectedExtraHourRate: Double? = null
        val overtimeKeywords = listOf(
            "horas extra",
            "hora extra",
            "h. extra",
            "h.extra",
            "horas extraordinarias"
        )
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if (overtimeKeywords.any { normLine.contains(it) } &&
                !normLine.contains("cotizacion adicional") &&
                !normLine.contains("base horas extra")
            ) {
                val lineAmounts = extractAmountsWithoutPercents(lines[i])
                val lineHours = extractFirstMatch(HOURS_REGEX, normLine)
                val amount = lineAmounts.lastOrNull() ?: if (i + 1 < lines.size) {
                    extractAmountsWithoutPercents(lines[i + 1]).lastOrNull()
                } else null

                if (amount != null && amount > 0.0) {
                    overtimeAmountTotal += amount
                    foundOvertime = true
                    if (lineHours != null && lineHours > 0.0) {
                        val rateCandidate = round2(amount / lineHours)
                        if (rateCandidate in 4.0..300.0) {
                            detectedExtraHourRate = rateCandidate
                        }
                    }
                }
            }
        }
        val overtimeAmount = if (foundOvertime) round2(overtimeAmountTotal) else null

        // 4b. Nocturnidad / Plus nocturno (€ y €/h)
        var nightBonusTotal = 0.0
        var foundNightBonus = false
        var detectedNightHoursTotal = 0.0
        var detectedNightRate: Double? = null
        val nightKeywords = listOf(
            "plus de nocturnidad",
            "plus nocturnidad",
            "plus nocturno",
            "nocturnidad",
            "horas nocturnas",
            "hora nocturna",
            "complemento nocturno"
        )
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if (nightKeywords.any { normLine.contains(it) }) {
                val lineAmounts = extractAmountsWithoutPercents(lines[i])
                val lineHours = extractFirstMatch(HOURS_REGEX, normLine)
                val amount = lineAmounts.lastOrNull() ?: if (i + 1 < lines.size) {
                    extractAmountsWithoutPercents(lines[i + 1]).lastOrNull()
                } else null

                if (amount != null && amount > 0.0) {
                    nightBonusTotal += amount
                    foundNightBonus = true
                    if (lineHours != null && lineHours > 0.0) {
                        detectedNightHoursTotal += lineHours
                        val rateCandidate = round2(amount / lineHours)
                        if (rateCandidate in 0.20..100.0) {
                            detectedNightRate = rateCandidate
                        }
                    }
                }
            }
        }
        val nightBonusAmount = if (foundNightBonus) round2(nightBonusTotal) else null
        val detectedNightHours = if (detectedNightHoursTotal > 0.0) round2(detectedNightHoursTotal) else null

        // 5. IRPF (% e importe €)
        var irpfPercent: Double? = null
        var irpfAmount: Double? = null
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if ((normLine.contains("irpf") ||
                    normLine.contains("i.r.p.f") ||
                    normLine.contains("retencion")) &&
                !normLine.contains("sin retencion") &&
                !normLine.contains("base irpf") &&
                !normLine.contains("base sujeta")
            ) {
                if (irpfPercent == null) {
                    irpfPercent = extractPercentFromLineOrNext(lines, i, maxValid = 55.0)
                }
                if (irpfAmount == null) {
                    val amt = extractLineAmount(lines, i)
                    if (amt != null && amt > 0.0) {
                        irpfAmount = round2(amt)
                    }
                }
                if (irpfPercent != null && irpfAmount != null) break
            }
        }

        // 6. Seguridad Social (%)
        var ssCcPercent: Double? = null
        var ssUnemploymentPercent: Double? = null
        var ssFpPercent: Double? = null
        var ssMeiPercent: Double? = null

        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            when {
                ssCcPercent == null && (normLine.contains("contingencias comunes") ||
                    normLine.contains("cont. comunes") ||
                    normLine.contains("c. comunes")) &&
                    !normLine.contains("base") -> {
                    ssCcPercent = extractPercentFromLineOrNext(lines, i, maxValid = 20.0)
                }
                ssUnemploymentPercent == null && normLine.contains("desempleo") &&
                    !normLine.contains("base") -> {
                    ssUnemploymentPercent = extractPercentFromLineOrNext(lines, i, maxValid = 15.0)
                }
                ssFpPercent == null && (normLine.contains("formacion profesional") ||
                    normLine.contains("form. profesional") ||
                    normLine.contains("f. profesional") ||
                    Regex("\\bf\\.?\\s*p\\.?\\b").containsMatchIn(normLine)) &&
                    !normLine.contains("base") -> {
                    ssFpPercent = extractPercentFromLineOrNext(lines, i, maxValid = 10.0)
                }
                ssMeiPercent == null && (Regex("\\bm\\.?\\s*e\\.?\\s*i\\.?\\b").containsMatchIn(normLine) ||
                    normLine.contains("equidad intergeneracional")) &&
                    !normLine.contains("base") -> {
                    ssMeiPercent = extractPercentFromLineOrNext(lines, i, maxValid = 10.0)
                }
            }
        }

        val inferredSsModality = inferSsModality(
            cc = ssCcPercent,
            unemployment = ssUnemploymentPercent,
            fp = ssFpPercent,
            mei = ssMeiPercent,
            currentContractType = currentConfig?.contractType
        )

        // 7. Conceptos exentos (Dietas, Kilometraje, Plus transporte)
        var exemptTotal = 0.0
        var foundExempt = false
        val exemptKeywords = listOf(
            "dieta",
            "dietas",
            "kilometraje",
            "plus transporte",
            "plus de transporte",
            "locomocion",
            "gastos de viaje"
        )
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if (exemptKeywords.any { normLine.contains(it) }) {
                val amount = extractLineAmount(lines, i)
                if (amount != null && amount > 0.0) {
                    exemptTotal += amount
                    foundExempt = true
                }
            }
        }
        val exemptAllowancesAmount = if (foundExempt) round2(exemptTotal) else null

        // 8. Totales de nómina (Bruto, SS total €, Neto/Líquido) y Periodo (Mes/Año)
        val ssAmounts = mutableListOf<Double>()
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            val isSsLine = (normLine.contains("contingencias comunes") ||
                normLine.contains("cont. comunes") ||
                normLine.contains("c. comunes") ||
                normLine.contains("desempleo") ||
                normLine.contains("formacion profesional") ||
                normLine.contains("form. profesional") ||
                normLine.contains("f. profesional") ||
                Regex("\\bf\\.?\\s*p\\.?\\b").containsMatchIn(normLine) ||
                Regex("\\bm\\.?\\s*e\\.?\\s*i\\.?\\b").containsMatchIn(normLine) ||
                normLine.contains("equidad intergeneracional")) &&
                !normLine.contains("base")
            if (isSsLine) {
                extractLineAmount(lines, i)?.let { if (it > 0.0) ssAmounts += it }
            }
        }
        val explicitTotalSs = findAmountByKeywords(
            lines = lines,
            keywords = listOf("total aportaciones", "total seguridad social", "total ss", "aportacion trabajador")
        )
        val ssTotalAmount = explicitTotalSs ?: if (ssAmounts.isNotEmpty()) round2(ssAmounts.sum()) else null

        val totalGrossAmount = findAmountByKeywords(
            lines = lines,
            keywords = listOf("total devengado", "total devengos", "total bruto", "importe bruto", "salario bruto")
        )
        val totalNetAmount = findAmountByKeywords(
            lines = lines,
            keywords = listOf("liquido a percibir", "total a percibir", "neto a percibir", "total liquido", "importe liquido")
        )
        val (detectedMonth, detectedYear) = extractPayslipPeriod(normalizedFull)

        return ParsedPayslipData(
            rawText = rawText,
            pagasCount = pagasCount,
            pagasEvidence = pagasEvidence,
            baseSalaryAmount = baseSalaryAmount?.let { round2(it) },
            detectedNormalHours = detectedNormalHours?.let { round2(it) },
            normalHourRate = computedNormalRate,
            fixedProductionBonus = fixedProductionBonus,
            overtimeAmount = overtimeAmount,
            extraHourRate = detectedExtraHourRate,
            nightBonusAmount = nightBonusAmount,
            detectedNightHours = detectedNightHours,
            nightHourlyBonusRate = detectedNightRate,
            irpfPercent = irpfPercent,
            irpfAmount = irpfAmount,
            ssCcPercent = ssCcPercent,
            ssUnemploymentPercent = ssUnemploymentPercent,
            ssFpPercent = ssFpPercent,
            ssMeiPercent = ssMeiPercent,
            ssTotalAmount = ssTotalAmount,
            inferredSsModality = inferredSsModality,
            exemptAllowancesAmount = exemptAllowancesAmount,
            totalGrossAmount = totalGrossAmount,
            totalNetAmount = totalNetAmount,
            detectedMonth = detectedMonth,
            detectedYear = detectedYear
        )
    }

    private fun findAmountByKeywords(lines: List<String>, keywords: List<String>): Double? {
        for (i in lines.indices) {
            val normLine = normalize(lines[i])
            if (keywords.any { normLine.contains(it) }) {
                val amt = extractLineAmount(lines, i)
                if (amt != null && amt > 0.0) return round2(amt)
            }
        }
        return null
    }

    private fun extractPayslipPeriod(normalizedFull: String): Pair<Int?, Int?> {
        val datePattern = Regex("(0?[1-9]|[12]\\d|3[01])[/\\-.](0?[1-9]|1[0-2])[/\\-.](20\\d{2})")
        val dateMatch = datePattern.find(normalizedFull)
        if (dateMatch != null) {
            val m = dateMatch.groupValues[2].toIntOrNull()
            val y = dateMatch.groupValues[3].toIntOrNull()
            if (m in 1..12 && y != null) return m to y
        }

        val spanishMonths = listOf(
            "enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
        )
        for ((idx, monthName) in spanishMonths.withIndex()) {
            val match = Regex("\\b$monthName\\b(?:\\s+de)?\\s+(20\\d{2})").find(normalizedFull)
            if (match != null) {
                val y = match.groupValues[1].toIntOrNull()
                if (y != null) return (idx + 1) to y
            }
        }
        return null to null
    }

    private fun inferSsModality(
        cc: Double?,
        unemployment: Double?,
        fp: Double?,
        mei: Double?,
        currentContractType: ContractType?
    ): SsContractModality? {
        if (cc == null && unemployment == null && fp == null && mei == null) return null

        val standardCc = cc == null || abs(cc - 4.70) < 0.02
        val standardFp = fp == null || abs(fp - 0.10) < 0.02
        val standardMei = mei == null || abs(mei - 0.15) < 0.02

        if (standardCc && standardFp && standardMei && unemployment != null) {
            return when {
                abs(unemployment - 1.60) < 0.02 -> SsContractModality.TEMPORAL_PRODUCCION
                abs(unemployment - 1.55) < 0.02 -> {
                    if (currentContractType == ContractType.TEMPORAL) {
                        SsContractModality.TEMPORAL_SUSTITUCION_FORMATIVO
                    } else {
                        SsContractModality.INDEFINIDO_FIJO_DISCONTINUO
                    }
                }
                else -> SsContractModality.PERSONALIZADO
            }
        }
        return if (!standardCc || !standardFp || !standardMei) {
            SsContractModality.PERSONALIZADO
        } else {
            null
        }
    }

    private fun extractWorkedHoursSummary(lines: List<String>): Double? {
        for (line in lines) {
            val norm = normalize(line)
            if (norm.contains("horas trabajadas") ||
                norm.contains("total horas") ||
                norm.contains("horas ordinarias") ||
                norm.contains("horas normales")
            ) {
                val h = extractFirstMatch(HOURS_REGEX, norm)
                    ?: extractAmountsWithoutPercents(line).firstOrNull { it in 1.0..300.0 }
                if (h != null && h > 0.0) return h
            }
        }
        return null
    }

    private fun buildWindow(lines: List<String>, index: Int, extraAfter: Int): String {
        val end = minOf(lines.lastIndex, index + extraAfter)
        return lines.subList(index, end + 1).joinToString(" ")
    }

    private fun extractPercentFromLineOrNext(lines: List<String>, index: Int, maxValid: Double): Double? {
        val current = extractPercent(lines[index], maxValid)
        if (current != null) return current
        if (index + 1 < lines.size) {
            val next = extractPercent(lines[index + 1], maxValid)
            if (next != null) return next
        }
        return null
    }

    private fun extractPercent(line: String, maxValid: Double): Double? {
        val match = PERCENT_REGEX.find(line) ?: return null
        val value = parseSpanishNumber(match.groupValues[1]) ?: return null
        return if (value in 0.0..maxValid) round2(value) else null
    }

    private fun extractLineAmount(lines: List<String>, index: Int): Double? {
        val onCurrent = extractAmountsWithoutPercents(lines[index]).lastOrNull()
        if (onCurrent != null) return onCurrent
        if (index + 1 < lines.size) {
            return extractAmountsWithoutPercents(lines[index + 1]).lastOrNull()
        }
        return null
    }

    private fun extractAmountsWithoutPercents(line: String): List<Double> {
        val withoutPercents = PERCENT_REGEX.replace(line, " ")
        return NUMBER_TOKEN_REGEX.findAll(withoutPercents)
            .mapNotNull { parseSpanishNumber(it.value) }
            .toList()
    }

    private fun extractFirstMatch(regex: Regex, input: String): Double? {
        val m = regex.find(input) ?: return null
        return parseSpanishNumber(m.groupValues[1])
    }

    internal fun parseSpanishNumber(raw: String): Double? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        val normalized = when {
            s.contains(',') && s.contains('.') -> {
                // e.g. 1.450,25 -> 1450.25
                s.replace(".", "").replace(',', '.')
            }
            s.contains(',') -> {
                // e.g. 1450,25 -> 1450.25
                s.replace(',', '.')
            }
            s.count { it == '.' } > 1 -> {
                // e.g. 1.000.000 -> 1000000
                s.replace(".", "")
            }
            s.contains('.') -> {
                val afterDot = s.substringAfter('.')
                if (afterDot.length == 3 && s.substringBefore('.').length in 1..3) {
                    // Spanish thousands separator like "1.450" -> 1450
                    s.replace(".", "")
                } else {
                    s
                }
            }
            else -> s
        }
        return normalized.toDoubleOrNull()
    }

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "").lowercase()
    }

    private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0
}
