package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupSerializer
import com.example.data.JornadappBackupPayload
import com.example.domain.ContractConfig
import com.example.domain.ContractType
import com.example.domain.DailyWorkInput
import com.example.domain.NightBonusMode
import com.example.domain.OvertimeHandlingMode
import com.example.domain.SavedPayslip
import com.example.domain.ShiftRegime
import com.example.domain.WorkDate
import com.example.domain.WorkShiftType
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Jornadapp", appName)
  }

  @Test
  fun backupSerializer_roundtripsConfigWorkLogsAndPayslips() {
    val config = ContractConfig(
      contractType = ContractType.INDEFINIDO,
      startDate = WorkDate(2026, 2, 1),
      endDate = null,
      pagasCount = 14,
      dailyHoursLimit = 8.0,
      normalHourRate = 14.5,
      extraHourRate = 21.0,
      irpfPercent = 15.0,
      ssPercent = 6.50,
      overtimeHandlingMode = OvertimeHandlingMode.MIXED_CAP,
      monthlyOvertimeCapHours = 6.0,
      shiftRegime = ShiftRegime.THREE_SHIFTS,
      initialShift = WorkShiftType.NIGHT,
      nightBonusMode = NightBonusMode.FIXED_EURO_PER_HOUR,
      nightBonusValue = 3.25
    )
    val logs = mapOf(
      WorkDate(2026, 2, 2).toEpochDay() to DailyWorkInput(
        hours = 8.0,
        exemptAllowance = 12.5,
        shiftType = WorkShiftType.NIGHT,
        nightHours = 8.0
      )
    )
    val payslips = listOf(
      SavedPayslip(
        id = 1L,
        year = 2026,
        month = 2,
        fileName = "nomina_feb.pdf",
        savedDate = WorkDate(2026, 3, 2),
        grossAmount = 2400.0,
        netAmount = 1910.0,
        irpfAmount = 320.0,
        irpfPercent = 13.33,
        ssAmount = 170.0,
        productionBonusAmount = null,
        overtimeAmount = null,
        nightBonusAmount = 208.0,
        exemptAllowancesAmount = 50.0
      )
    )

    val json = BackupSerializer.serialize(JornadappBackupPayload(config, logs, payslips))
    val restored = BackupSerializer.deserialize(json).getOrThrow()
    val restoredConfig = restored.contractConfig!!

    assertEquals(config.normalHourRate, restoredConfig.normalHourRate, 0.001)
    assertEquals(OvertimeHandlingMode.MIXED_CAP, restoredConfig.overtimeHandlingMode)
    assertEquals(6.0, restoredConfig.monthlyOvertimeCapHours, 0.001)
    assertEquals(ShiftRegime.THREE_SHIFTS, restoredConfig.shiftRegime)
    assertEquals(WorkShiftType.NIGHT, restoredConfig.initialShift)
    assertEquals(NightBonusMode.FIXED_EURO_PER_HOUR, restoredConfig.nightBonusMode)
    assertEquals(3.25, restoredConfig.nightBonusValue, 0.001)
    assertEquals(1, restored.dailyInputsByEpochDay.size)
    val restoredLog = restored.dailyInputsByEpochDay[WorkDate(2026, 2, 2).toEpochDay()]!!
    assertEquals(WorkShiftType.NIGHT, restoredLog.shiftType)
    assertEquals(8.0, restoredLog.nightHours, 0.001)
    assertEquals(1, restored.savedPayslips.size)
    assertEquals(1910.0, restored.savedPayslips.first().netAmount!!, 0.001)
  }
}
