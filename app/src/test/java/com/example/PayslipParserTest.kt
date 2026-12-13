package com.example

import com.example.domain.ContractConfig
import com.example.domain.ContractType
import com.example.domain.PayslipParser
import com.example.domain.SsContractModality
import com.example.domain.WorkDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PayslipParserTest {

    @Test
    fun parses12PagasTemporaryPayslip_withAllSpanishConceptsAndRates() {
        val sampleOcr = """
            EMPRESA LOGISTICA NORTE S.L.
            Periodo: 01/11/2026 - 30/11/2026
            DEVENGOS
            Salario base 160,00 h 12,50 2.000,00
            P.P. Extras 333,33
            Plus producción 180,00
            Horas extraordinarias 8,00 h 18,50 148,00
            Dietas 75,50
            Plus transporte 45,00
            DEDUCCIONES
            Contingencias comunes 4,70 % 118,12
            Desempleo 1,60 % 40,21
            Formación Profesional 0,10 % 2,51
            MEI 0,15 % 3,77
            Retención IRPF 11,50 % 306,05
        """.trimIndent()

        val parsed = PayslipParser.parse(sampleOcr)

        assertEquals(12, parsed.pagasCount)
        assertEquals(2000.0, parsed.baseSalaryAmount!!, 0.01)
        assertEquals(160.0, parsed.detectedNormalHours!!, 0.01)
        assertEquals(12.50, parsed.normalHourRate!!, 0.01)
        assertEquals(180.0, parsed.fixedProductionBonus!!, 0.01)
        assertEquals(148.0, parsed.overtimeAmount!!, 0.01)
        assertEquals(18.50, parsed.extraHourRate!!, 0.01)
        assertEquals(11.50, parsed.irpfPercent!!, 0.01)
        assertEquals(4.70, parsed.ssCcPercent!!, 0.01)
        assertEquals(1.60, parsed.ssUnemploymentPercent!!, 0.01)
        assertEquals(0.10, parsed.ssFpPercent!!, 0.01)
        assertEquals(0.15, parsed.ssMeiPercent!!, 0.01)
        assertEquals(SsContractModality.TEMPORAL_PRODUCCION, parsed.inferredSsModality)
        assertEquals(120.50, parsed.exemptAllowancesAmount!!, 0.01)
    }

    @Test
    fun parses14PagasIndefinitePayslip_whenNoProrationMentioned() {
        val currentConfig = ContractConfig(
            contractType = ContractType.INDEFINIDO,
            startDate = WorkDate(2025, 1, 1),
            endDate = null,
            pagasCount = 12,
            dailyHoursLimit = 8.0,
            normalHourRate = 10.0,
            extraHourRate = 15.0,
            irpfPercent = 12.0,
            ssPercent = 6.50
        )

        val sampleOcr = """
            NOMINA MENSUAL
            Total horas trabajadas: 168 h
            Salario base 1.848,00 €
            Incentivos 120,00 €
            Kilometraje 64,20 €
            C. Comunes 4,70% 92,49
            Desempleo 1,55% 30,50
            F.P. 0,10% 1,97
            M.E.I. 0,15% 2,95
            I.R.P.F. 14,25% 280,44
        """.trimIndent()

        val parsed = PayslipParser.parse(sampleOcr, currentConfig)

        assertEquals(14, parsed.pagasCount)
        assertEquals(1848.0, parsed.baseSalaryAmount!!, 0.01)
        assertEquals(168.0, parsed.detectedNormalHours!!, 0.01)
        assertEquals(11.0, parsed.normalHourRate!!, 0.01)
        assertEquals(120.0, parsed.fixedProductionBonus!!, 0.01)
        assertNull(parsed.overtimeAmount)
        assertEquals(14.25, parsed.irpfPercent!!, 0.01)
        assertEquals(4.70, parsed.ssCcPercent!!, 0.01)
        assertEquals(1.55, parsed.ssUnemploymentPercent!!, 0.01)
        assertEquals(0.10, parsed.ssFpPercent!!, 0.01)
        assertEquals(0.15, parsed.ssMeiPercent!!, 0.01)
        assertEquals(SsContractModality.INDEFINIDO_FIJO_DISCONTINUO, parsed.inferredSsModality)
        assertEquals(64.20, parsed.exemptAllowancesAmount!!, 0.01)
        assertNotNull(parsed.rawText)
    }

    @Test
    fun parsesNightBonusTotalsAndPeriod_fromPayslipText() {
        val sampleOcr = """
            INDUSTRIAS DEL METAL S.A.
            Liquidación octubre 2026
            Salario base 160,00 h 12,00 1.920,00
            Plus nocturnidad 12,00 h 2,75 33,00
            Total devengado 1.953,00
            Contingencias comunes 4,70 % 91,79
            Desempleo 1,55 % 30,27
            F.P. 0,10 % 1,95
            M.E.I. 0,15 % 2,93
            Retención IRPF 12,00 % 234,36
            Líquido a percibir 1.591,70
        """.trimIndent()

        val parsed = PayslipParser.parse(sampleOcr)

        assertEquals(10, parsed.detectedMonth)
        assertEquals(2026, parsed.detectedYear)
        assertEquals(33.0, parsed.nightBonusAmount!!, 0.01)
        assertEquals(12.0, parsed.detectedNightHours!!, 0.01)
        assertEquals(2.75, parsed.nightHourlyBonusRate!!, 0.01)
        assertEquals(1953.0, parsed.totalGrossAmount!!, 0.01)
        assertEquals(1591.70, parsed.totalNetAmount!!, 0.01)
        assertEquals(234.36, parsed.irpfAmount!!, 0.01)
        assertEquals(126.94, parsed.ssTotalAmount!!, 0.01)
    }
}
