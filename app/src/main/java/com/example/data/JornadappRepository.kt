package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.AppDatabase
import com.example.data.local.ContractConfigDao
import com.example.data.local.ContractConfigEntity
import com.example.data.local.SavedPayslipDao
import com.example.data.local.SavedPayslipEntity
import com.example.data.local.WorkLogDao
import com.example.data.local.WorkLogEntity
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JornadappRepository(
    private val database: AppDatabase?,
    private val contractConfigDao: ContractConfigDao,
    private val workLogDao: WorkLogDao,
    private val savedPayslipDao: SavedPayslipDao
) {
    val contractConfig: Flow<ContractConfig?> = contractConfigDao.observeConfig().map { entity ->
        entity?.toDomain()
    }

    val dailyInputsByEpochDay: Flow<Map<Long, DailyWorkInput>> = workLogDao.observeAllLogs().map { logs ->
        logs.associate {
            it.dateEpochDay to DailyWorkInput(
                hours = it.hours,
                exemptAllowance = it.exemptAllowance,
                shiftType = WorkShiftType.fromStored(it.shiftType),
                nightHours = it.nightHours
            )
        }
    }

    val savedPayslips: Flow<List<SavedPayslip>> = savedPayslipDao.observeAllPayslips().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun saveContractConfig(config: ContractConfig) {
        contractConfigDao.upsertConfig(config.toEntity())
    }

    suspend fun saveDayLog(
        date: WorkDate,
        hours: Double,
        exemptAllowance: Double = 0.0,
        shiftType: WorkShiftType = WorkShiftType.MORNING,
        nightHours: Double = 0.0
    ) {
        val cleanHours = hours.coerceIn(0.0, 24.0)
        val cleanExempt = exemptAllowance.coerceAtLeast(0.0)
        val cleanNight = nightHours.coerceIn(0.0, cleanHours)
        if (cleanHours <= 0.0 && cleanExempt <= 0.0) {
            workLogDao.deleteLogByDate(date.toEpochDay())
        } else {
            workLogDao.upsertLog(
                WorkLogEntity(
                    dateEpochDay = date.toEpochDay(),
                    hours = cleanHours,
                    exemptAllowance = cleanExempt,
                    shiftType = shiftType.name,
                    nightHours = cleanNight
                )
            )
        }
    }

    suspend fun batchSaveDayLogs(entries: List<Pair<WorkDate, DailyWorkInput>>) {
        val toUpsert = mutableListOf<WorkLogEntity>()
        entries.forEach { (date, input) ->
            val cleanHours = input.hours.coerceIn(0.0, 24.0)
            val cleanExempt = input.exemptAllowance.coerceAtLeast(0.0)
            val cleanNight = input.nightHours.coerceIn(0.0, cleanHours)
            if (cleanHours > 0.0 || cleanExempt > 0.0) {
                toUpsert += WorkLogEntity(
                    dateEpochDay = date.toEpochDay(),
                    hours = cleanHours,
                    exemptAllowance = cleanExempt,
                    shiftType = input.shiftType.name,
                    nightHours = cleanNight
                )
            }
        }
        if (toUpsert.isNotEmpty()) {
            workLogDao.upsertLogs(toUpsert)
        }
    }

    suspend fun clearWorkHours(date: WorkDate) {
        workLogDao.deleteLogByDate(date.toEpochDay())
    }

    suspend fun savePayslipRecord(payslip: SavedPayslip): Long {
        return savedPayslipDao.upsertPayslip(payslip.toEntity())
    }

    suspend fun deleteSavedPayslip(id: Long) {
        savedPayslipDao.deleteById(id)
    }

    suspend fun restoreBackupPayload(payload: JornadappBackupPayload) {
        val writeBlock: suspend () -> Unit = {
            payload.contractConfig?.let { contractConfigDao.upsertConfig(it.toEntity()) }
            workLogDao.deleteAllLogs()
            val logEntities = payload.dailyInputsByEpochDay.entries.mapNotNull { (epochDay, input) ->
                val cleanHours = input.hours.coerceIn(0.0, 24.0)
                val cleanExempt = input.exemptAllowance.coerceAtLeast(0.0)
                if (cleanHours <= 0.0 && cleanExempt <= 0.0) null else WorkLogEntity(
                    dateEpochDay = epochDay,
                    hours = cleanHours,
                    exemptAllowance = cleanExempt,
                    shiftType = input.shiftType.name,
                    nightHours = input.nightHours.coerceIn(0.0, cleanHours)
                )
            }
            if (logEntities.isNotEmpty()) {
                workLogDao.upsertLogs(logEntities)
            }
            savedPayslipDao.deleteAllPayslips()
            val payslipEntities = payload.savedPayslips.map { it.copy(id = 0).toEntity() }
            if (payslipEntities.isNotEmpty()) {
                savedPayslipDao.insertAll(payslipEntities)
            }
        }
        if (database != null) {
            database.withTransaction { writeBlock() }
        } else {
            writeBlock()
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: JornadappRepository? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN hasFixedProductionBonus INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN fixedProductionBonus REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN overtimeAsProductionBonus INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN autoIrpfEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN familySituation TEXT NOT NULL DEFAULT 'SIN_HIJOS'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN ssModality TEXT NOT NULL DEFAULT 'INDEFINIDO_FIJO_DISCONTINUO'")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN ssCcPercent REAL NOT NULL DEFAULT 4.70")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN ssUnemploymentPercent REAL NOT NULL DEFAULT 1.55")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN ssFpPercent REAL NOT NULL DEFAULT 0.10")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN ssMeiPercent REAL NOT NULL DEFAULT 0.15")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN overtimeSsType TEXT NOT NULL DEFAULT 'ESTRUCTURAL_NORMAL'")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN hasExemptAllowances INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN monthlyExemptAllowance REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE work_logs ADD COLUMN exemptAllowance REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    UPDATE contract_config
                    SET ssModality = CASE WHEN contractType = 'TEMPORAL' THEN 'TEMPORAL_PRODUCCION' ELSE 'INDEFINIDO_FIJO_DISCONTINUO' END,
                        ssUnemploymentPercent = CASE WHEN contractType = 'TEMPORAL' THEN 1.60 ELSE 1.55 END
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN lastCalibrationEpochDay INTEGER")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN dailyHoursLimit REAL NOT NULL DEFAULT 8.0")
                db.execSQL(
                    """
                    UPDATE contract_config
                    SET dailyHoursLimit = CASE WHEN weeklyHoursLimit > 0 THEN weeklyHoursLimit / 5.0 ELSE 8.0 END
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN shiftRegime TEXT NOT NULL DEFAULT 'SINGLE_MORNING'")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN morningStartMinutes INTEGER NOT NULL DEFAULT 360")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN morningEndMinutes INTEGER NOT NULL DEFAULT 840")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN afternoonStartMinutes INTEGER NOT NULL DEFAULT 840")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN afternoonEndMinutes INTEGER NOT NULL DEFAULT 1320")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN nightStartMinutes INTEGER NOT NULL DEFAULT 1320")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN nightEndMinutes INTEGER NOT NULL DEFAULT 360")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN nightWindowStartMinutes INTEGER NOT NULL DEFAULT 1320")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN nightWindowEndMinutes INTEGER NOT NULL DEFAULT 360")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN nightBonusMode TEXT NOT NULL DEFAULT 'PERCENTAGE'")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN nightBonusValue REAL NOT NULL DEFAULT 25.0")

                db.execSQL("ALTER TABLE work_logs ADD COLUMN shiftType TEXT NOT NULL DEFAULT 'MORNING'")
                db.execSQL("ALTER TABLE work_logs ADD COLUMN nightHours REAL NOT NULL DEFAULT 0.0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_payslips (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        year INTEGER NOT NULL,
                        month INTEGER NOT NULL,
                        fileName TEXT NOT NULL,
                        savedEpochDay INTEGER NOT NULL,
                        grossAmount REAL,
                        netAmount REAL,
                        irpfAmount REAL,
                        irpfPercent REAL,
                        ssAmount REAL,
                        productionBonusAmount REAL,
                        overtimeAmount REAL,
                        nightBonusAmount REAL,
                        exemptAllowancesAmount REAL,
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN overtimeHandlingMode TEXT NOT NULL DEFAULT 'ALL_OVERTIME'")
                db.execSQL("ALTER TABLE contract_config ADD COLUMN monthlyOvertimeCapHours REAL NOT NULL DEFAULT 6.0")
                db.execSQL(
                    """
                    UPDATE contract_config
                    SET overtimeHandlingMode = CASE WHEN overtimeAsProductionBonus = 1 THEN 'ALL_PRODUCTION_BONUS' ELSE 'ALL_OVERTIME' END
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE contract_config ADD COLUMN initialShift TEXT NOT NULL DEFAULT 'MORNING'")
            }
        }

        fun getInstance(context: Context): JornadappRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val db = Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        "jornadapp.db"
                    )
                        .addMigrations(
                            MIGRATION_1_2,
                            MIGRATION_2_3,
                            MIGRATION_3_4,
                            MIGRATION_4_5,
                            MIGRATION_5_6,
                            MIGRATION_6_7,
                            MIGRATION_7_8
                        )
                        .build()
                    JornadappRepository(
                        database = db,
                        contractConfigDao = db.contractConfigDao(),
                        workLogDao = db.workLogDao(),
                        savedPayslipDao = db.savedPayslipDao()
                    ).also { INSTANCE = it }
                }
            }
        }
    }
}

private fun ContractConfigEntity.toDomain(): ContractConfig {
    return ContractConfig(
        contractType = ContractType.fromStored(contractType),
        startDate = WorkDate.fromEpochDay(startDateEpochDay),
        endDate = endDateEpochDay?.let { WorkDate.fromEpochDay(it) },
        pagasCount = pagasCount,
        dailyHoursLimit = dailyHoursLimit,
        normalHourRate = normalHourRate,
        extraHourRate = extraHourRate,
        irpfPercent = irpfPercent,
        ssPercent = ssPercent,
        hasFixedProductionBonus = hasFixedProductionBonus,
        fixedProductionBonus = fixedProductionBonus,
        overtimeAsProductionBonus = overtimeAsProductionBonus,
        overtimeHandlingMode = if (overtimeAsProductionBonus && overtimeHandlingMode == "ALL_OVERTIME") {
            OvertimeHandlingMode.ALL_PRODUCTION_BONUS
        } else {
            OvertimeHandlingMode.fromStored(overtimeHandlingMode)
        },
        monthlyOvertimeCapHours = monthlyOvertimeCapHours,
        autoIrpfEnabled = autoIrpfEnabled,
        familySituation = FamilySituation.fromStored(familySituation),
        ssModality = SsContractModality.fromStored(ssModality),
        ssCcPercent = ssCcPercent,
        ssUnemploymentPercent = ssUnemploymentPercent,
        ssFpPercent = ssFpPercent,
        ssMeiPercent = ssMeiPercent,
        overtimeSsType = OvertimeSsType.fromStored(overtimeSsType),
        hasExemptAllowances = hasExemptAllowances,
        monthlyExemptAllowance = monthlyExemptAllowance,
        lastCalibrationDate = lastCalibrationEpochDay?.let { WorkDate.fromEpochDay(it) },
        shiftRegime = ShiftRegime.fromStored(shiftRegime),
        morningStartMinutes = morningStartMinutes,
        morningEndMinutes = morningEndMinutes,
        afternoonStartMinutes = afternoonStartMinutes,
        afternoonEndMinutes = afternoonEndMinutes,
        nightStartMinutes = nightStartMinutes,
        nightEndMinutes = nightEndMinutes,
        nightWindowStartMinutes = nightWindowStartMinutes,
        nightWindowEndMinutes = nightWindowEndMinutes,
        nightBonusMode = NightBonusMode.fromStored(nightBonusMode),
        nightBonusValue = nightBonusValue,
        initialShift = WorkShiftType.fromStored(initialShift)
    )
}

private fun ContractConfig.toEntity(): ContractConfigEntity {
    return ContractConfigEntity(
        id = 1,
        contractType = contractType.name,
        startDateEpochDay = startDate.toEpochDay(),
        endDateEpochDay = endDate?.toEpochDay(),
        pagasCount = pagasCount,
        weeklyHoursLimit = dailyHoursLimit * 5.0,
        dailyHoursLimit = dailyHoursLimit,
        normalHourRate = normalHourRate,
        extraHourRate = extraHourRate,
        irpfPercent = irpfPercent,
        ssPercent = effectiveBaseSsPercent,
        hasFixedProductionBonus = hasFixedProductionBonus,
        fixedProductionBonus = fixedProductionBonus,
        overtimeAsProductionBonus = effectiveOvertimeHandlingMode == OvertimeHandlingMode.ALL_PRODUCTION_BONUS,
        overtimeHandlingMode = effectiveOvertimeHandlingMode.name,
        monthlyOvertimeCapHours = effectiveMonthlyOvertimeCap,
        autoIrpfEnabled = autoIrpfEnabled,
        familySituation = familySituation.name,
        ssModality = ssModality.name,
        ssCcPercent = effectiveCcPercent,
        ssUnemploymentPercent = effectiveUnemploymentPercent,
        ssFpPercent = effectiveFpPercent,
        ssMeiPercent = effectiveMeiPercent,
        overtimeSsType = overtimeSsType.name,
        hasExemptAllowances = hasExemptAllowances,
        monthlyExemptAllowance = monthlyExemptAllowance,
        lastCalibrationEpochDay = lastCalibrationDate?.toEpochDay(),
        shiftRegime = shiftRegime.name,
        morningStartMinutes = morningStartMinutes,
        morningEndMinutes = morningEndMinutes,
        afternoonStartMinutes = afternoonStartMinutes,
        afternoonEndMinutes = afternoonEndMinutes,
        nightStartMinutes = nightStartMinutes,
        nightEndMinutes = nightEndMinutes,
        nightWindowStartMinutes = nightWindowStartMinutes,
        nightWindowEndMinutes = nightWindowEndMinutes,
        nightBonusMode = nightBonusMode.name,
        nightBonusValue = nightBonusValue,
        initialShift = effectiveInitialShift.name
    )
}

private fun SavedPayslipEntity.toDomain(): SavedPayslip {
    return SavedPayslip(
        id = id,
        year = year,
        month = month,
        fileName = fileName,
        savedDate = WorkDate.fromEpochDay(savedEpochDay),
        grossAmount = grossAmount,
        netAmount = netAmount,
        irpfAmount = irpfAmount,
        irpfPercent = irpfPercent,
        ssAmount = ssAmount,
        productionBonusAmount = productionBonusAmount,
        overtimeAmount = overtimeAmount,
        nightBonusAmount = nightBonusAmount,
        exemptAllowancesAmount = exemptAllowancesAmount,
        notes = notes
    )
}

private fun SavedPayslip.toEntity(): SavedPayslipEntity {
    return SavedPayslipEntity(
        id = id,
        year = year,
        month = month,
        fileName = fileName,
        savedEpochDay = savedDate.toEpochDay(),
        grossAmount = grossAmount,
        netAmount = netAmount,
        irpfAmount = irpfAmount,
        irpfPercent = irpfPercent,
        ssAmount = ssAmount,
        productionBonusAmount = productionBonusAmount,
        overtimeAmount = overtimeAmount,
        nightBonusAmount = nightBonusAmount,
        exemptAllowancesAmount = exemptAllowancesAmount,
        notes = notes
    )
}
