package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "contract_config")
data class ContractConfigEntity(
    @PrimaryKey val id: Int = 1,
    val contractType: String,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long?,
    val pagasCount: Int,
    val weeklyHoursLimit: Double,
    val dailyHoursLimit: Double = 8.0,
    val normalHourRate: Double,
    val extraHourRate: Double,
    val irpfPercent: Double,
    val ssPercent: Double,
    val hasFixedProductionBonus: Boolean = false,
    val fixedProductionBonus: Double = 0.0,
    val overtimeAsProductionBonus: Boolean = false,
    val overtimeHandlingMode: String = "ALL_OVERTIME",
    val monthlyOvertimeCapHours: Double = 6.0,
    val autoIrpfEnabled: Boolean = true,
    val familySituation: String = "SIN_HIJOS",
    val ssModality: String = "INDEFINIDO_FIJO_DISCONTINUO",
    val ssCcPercent: Double = 4.70,
    val ssUnemploymentPercent: Double = 1.55,
    val ssFpPercent: Double = 0.10,
    val ssMeiPercent: Double = 0.15,
    val overtimeSsType: String = "ESTRUCTURAL_NORMAL",
    val hasExemptAllowances: Boolean = false,
    val monthlyExemptAllowance: Double = 0.0,
    val lastCalibrationEpochDay: Long? = null,
    val shiftRegime: String = "SINGLE_MORNING",
    val morningStartMinutes: Int = 360,
    val morningEndMinutes: Int = 840,
    val afternoonStartMinutes: Int = 840,
    val afternoonEndMinutes: Int = 1320,
    val nightStartMinutes: Int = 1320,
    val nightEndMinutes: Int = 360,
    val nightWindowStartMinutes: Int = 1320,
    val nightWindowEndMinutes: Int = 360,
    val nightBonusMode: String = "PERCENTAGE",
    val nightBonusValue: Double = 25.0,
    val initialShift: String = "MORNING"
)

@Entity(tableName = "work_logs")
data class WorkLogEntity(
    @PrimaryKey val dateEpochDay: Long,
    val hours: Double,
    val exemptAllowance: Double = 0.0,
    val shiftType: String = "MORNING",
    val nightHours: Double = 0.0
)

@Entity(tableName = "saved_payslips")
data class SavedPayslipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val year: Int,
    val month: Int,
    val fileName: String,
    val savedEpochDay: Long,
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
)

@Dao
interface ContractConfigDao {
    @Query("SELECT * FROM contract_config WHERE id = 1")
    fun observeConfig(): Flow<ContractConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: ContractConfigEntity)
}

@Dao
interface WorkLogDao {
    @Query("SELECT * FROM work_logs ORDER BY dateEpochDay ASC")
    fun observeAllLogs(): Flow<List<WorkLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: WorkLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<WorkLogEntity>)

    @Query("DELETE FROM work_logs WHERE dateEpochDay = :epochDay")
    suspend fun deleteLogByDate(epochDay: Long)

    @Query("DELETE FROM work_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface SavedPayslipDao {
    @Query("SELECT * FROM saved_payslips ORDER BY year DESC, month DESC, savedEpochDay DESC, id DESC")
    fun observeAllPayslips(): Flow<List<SavedPayslipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayslip(payslip: SavedPayslipEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payslips: List<SavedPayslipEntity>)

    @Query("DELETE FROM saved_payslips WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_payslips")
    suspend fun deleteAllPayslips()
}

@Database(
    entities = [
        ContractConfigEntity::class,
        WorkLogEntity::class,
        SavedPayslipEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contractConfigDao(): ContractConfigDao
    abstract fun workLogDao(): WorkLogDao
    abstract fun savedPayslipDao(): SavedPayslipDao
}
