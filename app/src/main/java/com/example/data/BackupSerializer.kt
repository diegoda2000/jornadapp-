package com.example.data

import com.example.domain.ContractConfig
import com.example.domain.ContractType
import com.example.domain.DailyWorkInput
import com.example.domain.FamilySituation
import com.example.domain.NightBonusMode
import com.example.domain.NightTimeUtils
import com.example.domain.OvertimeHandlingMode
import com.example.domain.OvertimeSsType
import com.example.domain.SavedPayslip
import com.example.domain.ShiftRegime
import com.example.domain.SsContractModality
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import org.json.JSONArray
import org.json.JSONObject

data class JornadappBackupPayload(
    val contractConfig: ContractConfig?,
    val dailyInputsByEpochDay: Map<Long, DailyWorkInput>,
    val savedPayslips: List<SavedPayslip>
)

object BackupSerializer {

    private const val SCHEMA_VERSION = 1

    fun serialize(payload: JornadappBackupPayload): String {
        val root = JSONObject().apply {
            put("app", "Jornadapp")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtEpochDay", WorkDate.today().toEpochDay())
            put("contractConfig", payload.contractConfig?.let { serializeConfig(it) } ?: JSONObject.NULL)
            put("workLogs", JSONArray().apply {
                payload.dailyInputsByEpochDay.entries
                    .sortedBy { it.key }
                    .forEach { (epochDay, input) ->
                        put(
                            JSONObject().apply {
                                put("epochDay", epochDay)
                                put("hours", input.hours)
                                put("exemptAllowance", input.exemptAllowance)
                                put("shiftType", input.shiftType.name)
                                put("nightHours", input.nightHours)
                            }
                        )
                    }
            })
            put("savedPayslips", JSONArray().apply {
                payload.savedPayslips.forEach { payslip ->
                    put(
                        JSONObject().apply {
                            put("year", payslip.year)
                            put("month", payslip.month)
                            put("fileName", payslip.fileName)
                            put("savedEpochDay", payslip.savedDate.toEpochDay())
                            putOptDouble("grossAmount", payslip.grossAmount)
                            putOptDouble("netAmount", payslip.netAmount)
                            putOptDouble("irpfAmount", payslip.irpfAmount)
                            putOptDouble("irpfPercent", payslip.irpfPercent)
                            putOptDouble("ssAmount", payslip.ssAmount)
                            putOptDouble("productionBonusAmount", payslip.productionBonusAmount)
                            putOptDouble("overtimeAmount", payslip.overtimeAmount)
                            putOptDouble("nightBonusAmount", payslip.nightBonusAmount)
                            putOptDouble("exemptAllowancesAmount", payslip.exemptAllowancesAmount)
                            put("notes", payslip.notes)
                        }
                    )
                }
            })
        }
        return root.toString(2)
    }

    fun deserialize(rawJson: String): Result<JornadappBackupPayload> {
        return runCatching {
            val root = JSONObject(rawJson)
            require(root.optString("app") == "Jornadapp") {
                "El archivo seleccionado no es una copia de seguridad válida de Jornadapp."
            }

            val configObj = root.optJSONObject("contractConfig")
            val config = configObj?.let { deserializeConfig(it) }

            val logsMap = linkedMapOf<Long, DailyWorkInput>()
            val logsArr = root.optJSONArray("workLogs") ?: JSONArray()
            for (i in 0 until logsArr.length()) {
                val item = logsArr.getJSONObject(i)
                val epochDay = item.getLong("epochDay")
                val hours = item.optDouble("hours", 0.0).coerceIn(0.0, 24.0)
                val exempt = item.optDouble("exemptAllowance", 0.0).coerceAtLeast(0.0)
                val shiftType = WorkShiftType.fromStored(item.optString("shiftType", "MORNING"))
                val nightHours = item.optDouble("nightHours", 0.0).coerceIn(0.0, hours)
                logsMap[epochDay] = DailyWorkInput(
                    hours = hours,
                    exemptAllowance = exempt,
                    shiftType = shiftType,
                    nightHours = nightHours
                )
            }

            val payslips = mutableListOf<SavedPayslip>()
            val payslipsArr = root.optJSONArray("savedPayslips") ?: JSONArray()
            for (i in 0 until payslipsArr.length()) {
                val item = payslipsArr.getJSONObject(i)
                val year = item.getInt("year").coerceIn(1970, 2100)
                val month = item.getInt("month").coerceIn(1, 12)
                val fileName = item.optString("fileName", "Nómina")
                val savedEpochDay = item.optLong("savedEpochDay", WorkDate.today().toEpochDay())
                payslips += SavedPayslip(
                    id = 0,
                    year = year,
                    month = month,
                    fileName = fileName,
                    savedDate = WorkDate.fromEpochDay(savedEpochDay),
                    grossAmount = item.optNullableDouble("grossAmount"),
                    netAmount = item.optNullableDouble("netAmount"),
                    irpfAmount = item.optNullableDouble("irpfAmount"),
                    irpfPercent = item.optNullableDouble("irpfPercent"),
                    ssAmount = item.optNullableDouble("ssAmount"),
                    productionBonusAmount = item.optNullableDouble("productionBonusAmount"),
                    overtimeAmount = item.optNullableDouble("overtimeAmount"),
                    nightBonusAmount = item.optNullableDouble("nightBonusAmount"),
                    exemptAllowancesAmount = item.optNullableDouble("exemptAllowancesAmount"),
                    notes = item.optString("notes", "")
                )
            }

            JornadappBackupPayload(
                contractConfig = config,
                dailyInputsByEpochDay = logsMap,
                savedPayslips = payslips
            )
        }
    }

    private fun serializeConfig(config: ContractConfig): JSONObject {
        return JSONObject().apply {
            put("contractType", config.contractType.name)
            put("startDateEpochDay", config.startDate.toEpochDay())
            if (config.endDate != null) {
                put("endDateEpochDay", config.endDate.toEpochDay())
            } else {
                put("endDateEpochDay", JSONObject.NULL)
            }
            put("pagasCount", config.pagasCount)
            put("dailyHoursLimit", config.dailyHoursLimit)
            put("normalHourRate", config.normalHourRate)
            put("extraHourRate", config.extraHourRate)
            put("irpfPercent", config.irpfPercent)
            put("ssPercent", config.ssPercent)
            put("hasFixedProductionBonus", config.hasFixedProductionBonus)
            put("fixedProductionBonus", config.fixedProductionBonus)
            put("overtimeAsProductionBonus", config.effectiveOvertimeHandlingMode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS)
            put("overtimeHandlingMode", config.effectiveOvertimeHandlingMode.name)
            put("monthlyOvertimeCapHours", config.effectiveMonthlyOvertimeCap)
            put("autoIrpfEnabled", config.autoIrpfEnabled)
            put("familySituation", config.familySituation.name)
            put("ssModality", config.ssModality.name)
            put("ssCcPercent", config.ssCcPercent)
            put("ssUnemploymentPercent", config.ssUnemploymentPercent)
            put("ssFpPercent", config.ssFpPercent)
            put("ssMeiPercent", config.ssMeiPercent)
            put("overtimeSsType", config.overtimeSsType.name)
            put("hasExemptAllowances", config.hasExemptAllowances)
            put("monthlyExemptAllowance", config.monthlyExemptAllowance)
            if (config.lastCalibrationDate != null) {
                put("lastCalibrationEpochDay", config.lastCalibrationDate.toEpochDay())
            } else {
                put("lastCalibrationEpochDay", JSONObject.NULL)
            }
            put("shiftRegime", config.shiftRegime.name)
            put("morningStartMinutes", config.morningStartMinutes)
            put("morningEndMinutes", config.morningEndMinutes)
            put("afternoonStartMinutes", config.afternoonStartMinutes)
            put("afternoonEndMinutes", config.afternoonEndMinutes)
            put("nightStartMinutes", config.nightStartMinutes)
            put("nightEndMinutes", config.nightEndMinutes)
            put("nightWindowStartMinutes", config.nightWindowStartMinutes)
            put("nightWindowEndMinutes", config.nightWindowEndMinutes)
            put("nightBonusMode", config.nightBonusMode.name)
            put("nightBonusValue", config.nightBonusValue)
            put("initialShift", config.effectiveInitialShift.name)
        }
    }

    private fun deserializeConfig(obj: JSONObject): ContractConfig {
        val contractType = ContractType.fromStored(obj.optString("contractType", "INDEFINIDO"))
        val ssModality = SsContractModality.fromStored(
            obj.optString("ssModality", SsContractModality.defaultForContractType(contractType).name)
        )
        return ContractConfig(
            contractType = contractType,
            startDate = WorkDate.fromEpochDay(obj.getLong("startDateEpochDay")),
            endDate = if (obj.isNull("endDateEpochDay")) null else WorkDate.fromEpochDay(obj.getLong("endDateEpochDay")),
            pagasCount = if (obj.optInt("pagasCount", 12) == 14) 14 else 12,
            dailyHoursLimit = obj.optDouble("dailyHoursLimit", 8.0).coerceIn(1.0, 24.0),
            normalHourRate = obj.getDouble("normalHourRate").coerceAtLeast(0.01),
            extraHourRate = obj.optDouble("extraHourRate", 0.0).coerceAtLeast(0.0),
            irpfPercent = obj.optDouble("irpfPercent", 12.0).coerceIn(0.0, 60.0),
            ssPercent = obj.optDouble("ssPercent", ssModality.defaultTotalPercent),
            hasFixedProductionBonus = obj.optBoolean("hasFixedProductionBonus", false),
            fixedProductionBonus = obj.optDouble("fixedProductionBonus", 0.0).coerceAtLeast(0.0),
            overtimeAsProductionBonus = obj.optBoolean("overtimeAsProductionBonus", false),
            overtimeHandlingMode = if (obj.has("overtimeHandlingMode")) {
                OvertimeHandlingMode.fromStored(obj.optString("overtimeHandlingMode", "ALL_OVERTIME"))
            } else if (obj.optBoolean("overtimeAsProductionBonus", false)) {
                OvertimeHandlingMode.ALL_PRODUCTION_BONUS
            } else {
                OvertimeHandlingMode.ALL_OVERTIME
            },
            monthlyOvertimeCapHours = obj.optDouble("monthlyOvertimeCapHours", 6.0).coerceAtLeast(0.0),
            autoIrpfEnabled = obj.optBoolean("autoIrpfEnabled", true),
            familySituation = FamilySituation.fromStored(obj.optString("familySituation", "SIN_HIJOS")),
            ssModality = ssModality,
            ssCcPercent = obj.optDouble("ssCcPercent", ssModality.defaultCcPercent),
            ssUnemploymentPercent = obj.optDouble("ssUnemploymentPercent", ssModality.defaultUnemploymentPercent),
            ssFpPercent = obj.optDouble("ssFpPercent", ssModality.defaultFpPercent),
            ssMeiPercent = obj.optDouble("ssMeiPercent", ssModality.defaultMeiPercent),
            overtimeSsType = OvertimeSsType.fromStored(obj.optString("overtimeSsType", "ESTRUCTURAL_NORMAL")),
            hasExemptAllowances = obj.optBoolean("hasExemptAllowances", false),
            monthlyExemptAllowance = obj.optDouble("monthlyExemptAllowance", 0.0).coerceAtLeast(0.0),
            lastCalibrationDate = if (obj.isNull("lastCalibrationEpochDay")) null else WorkDate.fromEpochDay(obj.getLong("lastCalibrationEpochDay")),
            shiftRegime = ShiftRegime.fromStored(obj.optString("shiftRegime", "SINGLE_MORNING")),
            morningStartMinutes = obj.optInt("morningStartMinutes", NightTimeUtils.DEFAULT_MORNING_START),
            morningEndMinutes = obj.optInt("morningEndMinutes", NightTimeUtils.DEFAULT_MORNING_END),
            afternoonStartMinutes = obj.optInt("afternoonStartMinutes", NightTimeUtils.DEFAULT_AFTERNOON_START),
            afternoonEndMinutes = obj.optInt("afternoonEndMinutes", NightTimeUtils.DEFAULT_AFTERNOON_END),
            nightStartMinutes = obj.optInt("nightStartMinutes", NightTimeUtils.DEFAULT_NIGHT_START),
            nightEndMinutes = obj.optInt("nightEndMinutes", NightTimeUtils.DEFAULT_NIGHT_END),
            nightWindowStartMinutes = obj.optInt("nightWindowStartMinutes", NightTimeUtils.DEFAULT_NIGHT_WINDOW_START),
            nightWindowEndMinutes = obj.optInt("nightWindowEndMinutes", NightTimeUtils.DEFAULT_NIGHT_WINDOW_END),
            nightBonusMode = NightBonusMode.fromStored(obj.optString("nightBonusMode", "PERCENTAGE")),
            nightBonusValue = obj.optDouble("nightBonusValue", 25.0).coerceAtLeast(0.0),
            initialShift = WorkShiftType.fromStored(obj.optString("initialShift", "MORNING"))
        )
    }

    private fun JSONObject.putOptDouble(key: String, value: Double?) {
        if (value != null && !value.isNaN()) {
            put(key, value)
        } else {
            put(key, JSONObject.NULL)
        }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (isNull(key) || !has(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN()) null else v
    }
}
