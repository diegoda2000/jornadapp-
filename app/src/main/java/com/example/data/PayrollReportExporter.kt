package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.domain.ContractConfig
import com.example.domain.MonthlyPayrollSummary
import com.example.ui.util.formatCurrencyEs
import com.example.ui.util.formatHoursCompact
import com.example.ui.util.formatPercentEs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.Locale

object PayrollReportExporter {

    suspend fun writeMonthlyCsvToUri(
        context: Context,
        uri: Uri,
        config: ContractConfig,
        summary: MonthlyPayrollSummary
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val csv = buildMonthlyCsvContent(config, summary)
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("No se pudo abrir el archivo de destino.")
            stream.use { out ->
                // UTF-8 BOM para apertura directa con tildes y € en Excel España
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                OutputStreamWriter(out, StandardCharsets.UTF_8).use { writer ->
                    writer.write(csv)
                    writer.flush()
                }
            }
        }
    }

    internal fun buildMonthlyCsvContent(
        config: ContractConfig,
        summary: MonthlyPayrollSummary
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Jornadapp - Parte Mensual de Horas y Nómina Estimada")
        sb.appendLine("Mes;${summary.yearMonth.formatSpanishTitle()}")
        sb.appendLine("Contrato;${config.ssModality.displayName};${config.pagasCount} pagas;Jornada diaria ${formatNum(config.dailyHoursLimit)} h")
        sb.appendLine()
        sb.appendLine("Fecha;Día;Turno;Horas Totales;Horas Normales;Horas Extras;Horas Nocturnas;Dietas Exentas (EUR)")

        summary.dayBreakdowns.values
            .filter { it.inSelectedMonth && (it.hasHours || it.hasExemptAllowance) }
            .sortedBy { it.date }
            .forEach { day ->
                val dayLabel = day.date.formatLongSpanish().replace(";", ",")
                sb.appendLine(
                    listOf(
                        day.date.formatShort(),
                        dayLabel,
                        day.shiftType.displayName,
                        formatNum(day.totalHours),
                        formatNum(day.normalHours),
                        formatNum(day.extraHours),
                        formatNum(day.nightHours),
                        formatNum(day.exemptAllowance)
                    ).joinToString(";")
                )
            }

        sb.appendLine()
        sb.appendLine("Resumen Mensual;Importe / Valor")
        sb.appendLine("Total horas trabajadas;${formatNum(summary.totalHours)} h")
        sb.appendLine("Horas normales;${formatNum(summary.normalHours)} h (${formatNum(summary.normalPayAmount)} EUR)")
        sb.appendLine("Horas extras;${formatNum(summary.realOvertimeHours)} h (${formatNum(summary.overtimePayAmount)} EUR)")
        if (summary.productivityOvertimeHours > 0.001) {
            sb.appendLine("Plus de producción / productividad (${formatNum(summary.productivityOvertimeHours)} h extra);${formatNum(summary.totalProductionBonusAmount)} EUR")
        } else {
            sb.appendLine("Plus de producción;${formatNum(summary.totalProductionBonusAmount)} EUR")
        }
        sb.appendLine("Horas extras anuales (${summary.yearMonth.year});${formatNum(summary.annualRealOvertimeHours)} / ${summary.annualOvertimeLimitHours.toInt()} h")
        sb.appendLine("Plus de nocturnidad (${formatNum(summary.nightHours)} h);${formatNum(summary.nightBonusAmount)} EUR")
        sb.appendLine("Salario Bruto;${formatNum(summary.grossSalary)} EUR")
        sb.appendLine("Retención IRPF (${formatNum(summary.irpfDetails.effectivePercent)} %);-${formatNum(summary.irpfAmount)} EUR")
        sb.appendLine("Seguridad Social (${formatNum(summary.ssBreakdown.effectivePercentOnGross)} %);-${formatNum(summary.ssAmount)} EUR")
        sb.appendLine("Dietas / km exentos;+${formatNum(summary.exemptAllowancesAmount)} EUR")
        sb.appendLine("Salario Neto Estimado;${formatNum(summary.netSalary)} EUR")
        return sb.toString()
    }

    suspend fun writeMonthlyPdfToUri(
        context: Context,
        uri: Uri,
        config: ContractConfig,
        summary: MonthlyPayrollSummary
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val document = PdfDocument()
            try {
                val pageWidth = 595
                val pageHeight = 842
                val margin = 40f

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 42, 74)
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(80, 95, 115)
                    textSize = 10f
                }
                val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(20, 75, 140)
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 35, 42)
                    textSize = 9.5f
                }
                val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(20, 24, 30)
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val positivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(12, 128, 70)
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(210, 218, 228)
                    strokeWidth = 1f
                }

                var pageNumber = 1
                var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                var canvas: Canvas = page.canvas
                var y = 44f

                fun startNewPage() {
                    document.finishPage(page)
                    pageNumber += 1
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 44f
                }

                // Header
                canvas.drawText("Jornadapp · Parte de Horas y Nómina Estimada", margin, y, titlePaint)
                y += 16f
                canvas.drawText(
                    "${summary.yearMonth.formatSpanishTitle()}  ·  ${config.ssModality.displayName}  ·  ${config.pagasCount} pagas",
                    margin,
                    y,
                    subtitlePaint
                )
                y += 8f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 18f

                // Summary box
                canvas.drawText("RESUMEN ECONÓMICO MENSUAL", margin, y, sectionPaint)
                y += 15f

                val summaryRows = buildList {
                    add("Horas totales / normales / extras / nocturnas" to "${formatHoursCompact(summary.totalHours)} (${formatHoursCompact(summary.normalHours)} norm · ${formatHoursCompact(summary.extraHours)} ext · ${formatHoursCompact(summary.nightHours)} noc)")
                    add("Salario horas normales" to formatCurrencyEs(summary.normalPayAmount))
                    if (summary.overtimePayAmount > 0.001 || summary.realOvertimeHours > 0.001) {
                        add("Horas extras (${formatHoursCompact(summary.realOvertimeHours)})" to formatCurrencyEs(summary.overtimePayAmount))
                    }
                    if (summary.totalProductionBonusAmount > 0.001) {
                        val prodLabel = if (summary.productivityOvertimeHours > 0.001) {
                            "Plus de producción / productividad (${formatHoursCompact(summary.productivityOvertimeHours)} extra)"
                        } else {
                            "Plus de producción"
                        }
                        add(prodLabel to formatCurrencyEs(summary.totalProductionBonusAmount))
                    }
                    add("Horas extras anuales (${summary.yearMonth.year})" to "${formatHoursCompact(summary.annualRealOvertimeHours)} / ${summary.annualOvertimeLimitHours.toInt()} h")
                    if (summary.nightBonusAmount > 0.001 || summary.nightHours > 0.001) {
                        add("Plus de nocturnidad (${formatHoursCompact(summary.nightHours)})" to formatCurrencyEs(summary.nightBonusAmount))
                    }
                    add("Salario Bruto Mensual" to formatCurrencyEs(summary.grossSalary))
                    add("Retención IRPF (${formatPercentEs(summary.irpfDetails.effectivePercent)})" to "- ${formatCurrencyEs(summary.irpfAmount)}")
                    add("Seguridad Social (${formatPercentEs(summary.ssBreakdown.effectivePercentOnGross)} s/bruto)" to "- ${formatCurrencyEs(summary.ssAmount)}")
                    if (summary.exemptAllowancesAmount > 0.001) {
                        add("Dietas / km exentos" to "+ ${formatCurrencyEs(summary.exemptAllowancesAmount)}")
                    }
                }

                summaryRows.forEach { (label, value) ->
                    canvas.drawText(label, margin, y, bodyPaint)
                    val valueWidth = boldBodyPaint.measureText(value)
                    canvas.drawText(value, pageWidth - margin - valueWidth, y, boldBodyPaint)
                    y += 14f
                }

                y += 4f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 16f
                canvas.drawText("SALARIO NETO ESTIMADO", margin, y, positivePaint)
                val netStr = formatCurrencyEs(summary.netSalary)
                canvas.drawText(netStr, pageWidth - margin - positivePaint.measureText(netStr), y, positivePaint)
                y += 22f

                // Daily table
                canvas.drawText("REGISTRO DIARIO DEL MES", margin, y, sectionPaint)
                y += 14f

                fun drawTableHeader() {
                    canvas.drawText("Fecha", margin, y, boldBodyPaint)
                    canvas.drawText("Turno", margin + 88f, y, boldBodyPaint)
                    canvas.drawText("Total", margin + 175f, y, boldBodyPaint)
                    canvas.drawText("Norm.", margin + 235f, y, boldBodyPaint)
                    canvas.drawText("Extra", margin + 295f, y, boldBodyPaint)
                    canvas.drawText("Noct.", margin + 355f, y, boldBodyPaint)
                    canvas.drawText("Exento", margin + 425f, y, boldBodyPaint)
                    y += 6f
                    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                    y += 12f
                }

                drawTableHeader()

                val loggedDays = summary.dayBreakdowns.values
                    .filter { it.inSelectedMonth && (it.hasHours || it.hasExemptAllowance) }
                    .sortedBy { it.date }

                if (loggedDays.isEmpty()) {
                    canvas.drawText("No hay jornadas registradas en este mes.", margin, y, subtitlePaint)
                } else {
                    loggedDays.forEach { day ->
                        if (y > pageHeight - 50f) {
                            startNewPage()
                            drawTableHeader()
                        }
                        canvas.drawText(day.date.formatShort(), margin, y, bodyPaint)
                        canvas.drawText(day.shiftType.displayName, margin + 88f, y, bodyPaint)
                        canvas.drawText(formatHoursCompact(day.totalHours), margin + 175f, y, bodyPaint)
                        canvas.drawText(formatHoursCompact(day.normalHours), margin + 235f, y, bodyPaint)
                        canvas.drawText(formatHoursCompact(day.extraHours), margin + 295f, y, bodyPaint)
                        canvas.drawText(formatHoursCompact(day.nightHours), margin + 355f, y, bodyPaint)
                        canvas.drawText(formatCurrencyEs(day.exemptAllowance), margin + 425f, y, bodyPaint)
                        y += 14f
                    }
                }

                document.finishPage(page)
                val out = context.contentResolver.openOutputStream(uri)
                    ?: error("No se pudo abrir el archivo PDF de destino.")
                out.use { document.writeTo(it) }
            } finally {
                document.close()
            }
        }
    }

    suspend fun writeTextToUri(
        context: Context,
        uri: Uri,
        content: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("No se pudo escribir el archivo.")
            out.use { stream ->
                OutputStreamWriter(stream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(content)
                    writer.flush()
                }
            }
        }
    }

    suspend fun readTextFromUri(
        context: Context,
        uri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("No se pudo abrir el archivo seleccionado.")
            input.use { stream ->
                stream.bufferedReader(StandardCharsets.UTF_8).readText()
            }
        }
    }

    private fun formatNum(value: Double): String = String.format(Locale("es", "ES"), "%.2f", value)
}
