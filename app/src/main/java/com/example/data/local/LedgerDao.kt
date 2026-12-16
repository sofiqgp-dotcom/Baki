package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CustomerSummaryRow(
  val customerId: String,
  val name: String,
  val createdAt: Long,
  val updatedAt: Long,
  val createdBy: String,
  val totalDueTk: Double,
  val totalPaidTk: Double,
  val entryCount: Int,
) {
  val balanceDueTk: Double
    get() = totalDueTk - totalPaidTk
}

data class LedgerEntryWithCustomer(
  val id: Long,
  val customerId: String,
  val customerName: String,
  val type: EntryType,
  val amountTk: Double,
  val note: String,
  val monthKey: String,
  val timestamp: Long,
  val operatorName: String,
)

data class MonthlySummaryRow(
  val monthKey: String,
  val totalDueTk: Double,
  val totalPaidTk: Double,
  val transactionCount: Int,
  val activeCustomers: Int,
) {
  val netBalanceTk: Double
    get() = totalDueTk - totalPaidTk
}

data class MonthlyCustomerBreakdownRow(
  val customerId: String,
  val customerName: String,
  val monthDueTk: Double,
  val monthPaidTk: Double,
  val entryCount: Int,
) {
  val monthNetTk: Double
    get() = monthDueTk - monthPaidTk
}

@Dao
interface LedgerDao {
  @Query(
    """
    SELECT c.customerId, c.name, c.createdAt, c.updatedAt, c.createdBy,
           COALESCE(SUM(CASE WHEN e.type = 'DUE' THEN e.amountTk ELSE 0 END), 0.0) AS totalDueTk,
           COALESCE(SUM(CASE WHEN e.type = 'PAID' THEN e.amountTk ELSE 0 END), 0.0) AS totalPaidTk,
           COUNT(e.id) AS entryCount
    FROM customers c
    LEFT JOIN ledger_entries e ON c.customerId = e.customerId
    GROUP BY c.customerId
    ORDER BY c.updatedAt DESC
    """
  )
  fun observeCustomerSummaries(): Flow<List<CustomerSummaryRow>>

  @Query("SELECT * FROM customers WHERE customerId = :customerId LIMIT 1")
  suspend fun getCustomerById(customerId: String): CustomerEntity?

  @Query("SELECT * FROM customers ORDER BY updatedAt DESC")
  suspend fun getAllCustomersOnce(): List<CustomerEntity>

  @Query("SELECT * FROM ledger_entries WHERE customerId = :customerId ORDER BY timestamp DESC, id DESC")
  fun observeEntriesForCustomer(customerId: String): Flow<List<LedgerEntryEntity>>

  @Query("SELECT * FROM ledger_entries WHERE id = :entryId LIMIT 1")
  suspend fun getEntryById(entryId: Long): LedgerEntryEntity?

  @Query("SELECT * FROM ledger_entries ORDER BY timestamp DESC, id DESC")
  suspend fun getAllEntriesOnce(): List<LedgerEntryEntity>

  @Query(
    """
    SELECT COALESCE(SUM(CASE WHEN type = 'DUE' THEN amountTk ELSE 0 END), 0.0) -
           COALESCE(SUM(CASE WHEN type = 'PAID' THEN amountTk ELSE 0 END), 0.0)
    FROM ledger_entries
    WHERE customerId = :customerId
    """
  )
  suspend fun getCustomerBalanceOnce(customerId: String): Double

  @Query(
    """
    SELECT e.id, e.customerId, c.name AS customerName, e.type, e.amountTk, e.note,
           e.monthKey, e.timestamp, e.operatorName
    FROM ledger_entries e
    INNER JOIN customers c ON e.customerId = c.customerId
    WHERE e.monthKey = :monthKey
    ORDER BY e.timestamp DESC, e.id DESC
    """
  )
  fun observeEntriesForMonth(monthKey: String): Flow<List<LedgerEntryWithCustomer>>

  @Query(
    """
    SELECT monthKey,
           COALESCE(SUM(CASE WHEN type = 'DUE' THEN amountTk ELSE 0 END), 0.0) AS totalDueTk,
           COALESCE(SUM(CASE WHEN type = 'PAID' THEN amountTk ELSE 0 END), 0.0) AS totalPaidTk,
           COUNT(id) AS transactionCount,
           COUNT(DISTINCT customerId) AS activeCustomers
    FROM ledger_entries
    GROUP BY monthKey
    ORDER BY monthKey DESC
    """
  )
  fun observeMonthlySummaries(): Flow<List<MonthlySummaryRow>>

  @Query(
    """
    SELECT c.customerId, c.name AS customerName,
           COALESCE(SUM(CASE WHEN e.type = 'DUE' THEN e.amountTk ELSE 0 END), 0.0) AS monthDueTk,
           COALESCE(SUM(CASE WHEN e.type = 'PAID' THEN e.amountTk ELSE 0 END), 0.0) AS monthPaidTk,
           COUNT(e.id) AS entryCount
    FROM ledger_entries e
    INNER JOIN customers c ON e.customerId = c.customerId
    WHERE e.monthKey = :monthKey
    GROUP BY c.customerId, c.name
    ORDER BY monthDueTk DESC, monthPaidTk DESC
    """
  )
  fun observeMonthlyCustomerBreakdown(monthKey: String): Flow<List<MonthlyCustomerBreakdownRow>>

  @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC, id DESC LIMIT 500")
  fun observeAuditLogs(): Flow<List<AuditLogEntity>>

  @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC, id DESC")
  suspend fun getAllAuditLogsOnce(): List<AuditLogEntity>

  @Query("SELECT * FROM staff_profiles ORDER BY id ASC")
  fun observeStaffProfiles(): Flow<List<StaffProfileEntity>>

  @Query("SELECT * FROM staff_profiles ORDER BY id ASC")
  suspend fun getAllStaffProfilesOnce(): List<StaffProfileEntity>

  @Query("SELECT * FROM staff_profiles WHERE isActive = 1 LIMIT 1")
  suspend fun getActiveStaffProfile(): StaffProfileEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertCustomer(customer: CustomerEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomers(customers: List<CustomerEntity>)

  @Update
  suspend fun updateCustomer(customer: CustomerEntity)

  @Query("UPDATE customers SET updatedAt = :updatedAt WHERE customerId = :customerId")
  suspend fun updateCustomerTimestamp(customerId: String, updatedAt: Long)

  @Query("DELETE FROM customers WHERE customerId = :customerId")
  suspend fun deleteCustomerById(customerId: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLedgerEntry(entry: LedgerEntryEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

  @Update
  suspend fun updateLedgerEntry(entry: LedgerEntryEntity)

  @Query("DELETE FROM ledger_entries WHERE id = :entryId")
  suspend fun deleteLedgerEntryById(entryId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditLog(auditLog: AuditLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStaffProfile(profile: StaffProfileEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStaffProfiles(profiles: List<StaffProfileEntity>)

  @Query("UPDATE staff_profiles SET isActive = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
  suspend fun setActiveStaffProfile(profileId: Long)

  @Query("DELETE FROM staff_profiles WHERE id = :profileId")
  suspend fun deleteStaffProfileById(profileId: Long)

  @Query("DELETE FROM ledger_entries")
  suspend fun clearAllEntries()

  @Query("DELETE FROM customers")
  suspend fun clearAllCustomers()

  @Query("DELETE FROM audit_logs")
  suspend fun clearAllAuditLogs()

  @Query("DELETE FROM staff_profiles")
  suspend fun clearAllStaffProfiles()

  @Transaction
  suspend fun clearAllLedgerData() {
    clearAllEntries()
    clearAllCustomers()
    clearAllAuditLogs()
  }
}
