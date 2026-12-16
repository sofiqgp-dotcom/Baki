package com.example

import com.example.data.backup.BackupSerializer
import com.example.data.local.AuditAction
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.StaffProfileEntity
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun sanitizers_enforce_strict_three_box_rules() {
    assertEquals("123456", Formatters.sanitizeSixDigitId("12a34-5678"))
    assertEquals("Karim Traders", Formatters.sanitizeTextOnlyName("Karim123 Traders99!"))
    assertEquals("1500.50", Formatters.sanitizeNumericTk("Tk1500.509abc"))
  }

  @Test
  fun formatTk_formats_cleanly() {
    assertEquals("Tk 1,500", Formatters.formatTk(1500.0))
    assertEquals("Tk 1,250.5", Formatters.formatTk(1250.5))
  }

  @Test
  fun backupSerializer_roundTrip_and_csvEscape() {
    val now = 1_765_000_000_000L
    val customers =
      listOf(
        CustomerEntity(
          customerId = "102456",
          name = "Rahim Store",
          createdAt = now,
          updatedAt = now,
          createdBy = "Owner",
        )
      )
    val entries =
      listOf(
        LedgerEntryEntity(
          id = 1L,
          customerId = "102456",
          type = EntryType.DUE,
          amountTk = 2500.0,
          note = "=SUM(A1)",
          monthKey = "2026-12",
          timestamp = now,
          operatorName = "Owner",
        )
      )
    val logs =
      listOf(
        AuditLogEntity(
          id = 1L,
          action = AuditAction.CUSTOMER_ADDED,
          customerId = "102456",
          customerName = "Rahim Store",
          amountTk = 2500.0,
          previousBalanceTk = 0.0,
          newBalanceTk = 2500.0,
          operatorName = "Owner",
          summary = "Added Rahim Store",
          timestamp = now,
        )
      )
    val staff =
      listOf(StaffProfileEntity(id = 1L, name = "Owner", role = "Owner", isActive = true, createdAt = now))

    val json = BackupSerializer.toJson("Owner", customers, entries, logs, staff)
    val decoded = BackupSerializer.fromJson(json).getOrThrow()
    assertEquals(1, decoded.customers.size)
    assertEquals("102456", decoded.customers.first().customerId)
    assertEquals(2500.0, decoded.entries.first().amountTk, 0.001)

    val csv = BackupSerializer.toLedgerCsv(customers, entries)
    assertTrue(csv.contains("'=SUM(A1)"))
  }
}
