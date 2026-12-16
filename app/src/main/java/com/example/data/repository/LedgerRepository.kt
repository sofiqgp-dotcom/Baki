package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.BackupSerializer
import com.example.data.local.AuditAction
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerSummaryRow
import com.example.data.local.DueBookDatabase
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.LedgerEntryWithCustomer
import com.example.data.local.MonthlyCustomerBreakdownRow
import com.example.data.local.MonthlySummaryRow
import com.example.data.local.StaffProfileEntity
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow

class LedgerRepository(private val database: DueBookDatabase) {
  private val dao = database.ledgerDao()

  val customerSummaries: Flow<List<CustomerSummaryRow>> = dao.observeCustomerSummaries()
  val monthlySummaries: Flow<List<MonthlySummaryRow>> = dao.observeMonthlySummaries()
  val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
  val staffProfiles: Flow<List<StaffProfileEntity>> = dao.observeStaffProfiles()

  fun observeCustomerEntries(customerId: String): Flow<List<LedgerEntryEntity>> =
    dao.observeEntriesForCustomer(customerId)

  fun observeEntriesForMonth(monthKey: String): Flow<List<LedgerEntryWithCustomer>> =
    dao.observeEntriesForMonth(monthKey)

  fun observeMonthlyCustomerBreakdown(monthKey: String): Flow<List<MonthlyCustomerBreakdownRow>> =
    dao.observeMonthlyCustomerBreakdown(monthKey)

  suspend fun ensureDefaultOperatorProfile() {
    val existing = dao.getAllStaffProfilesOnce()
    if (existing.isEmpty()) {
      dao.insertStaffProfile(
        StaffProfileEntity(
          name = "Owner",
          role = "Owner",
          isActive = true,
          createdAt = System.currentTimeMillis(),
        )
      )
    } else if (existing.none { it.isActive }) {
      dao.setActiveStaffProfile(existing.first().id)
    }
  }

  suspend fun addStaffProfile(name: String, role: String = "Staff"): Result<Unit> = runCatching {
    val cleanName = name.trim()
    require(cleanName.isNotEmpty()) { "Staff name cannot be empty." }
    val newId =
      dao.insertStaffProfile(
        StaffProfileEntity(
          name = cleanName,
          role = role,
          isActive = true,
          createdAt = System.currentTimeMillis(),
        )
      )
    dao.setActiveStaffProfile(newId)
  }

  suspend fun selectActiveStaffProfile(profileId: Long) {
    dao.setActiveStaffProfile(profileId)
  }

  suspend fun deleteStaffProfile(profileId: Long): Result<Unit> = runCatching {
    val all = dao.getAllStaffProfilesOnce()
    require(all.size > 1) { "At least one operator profile is required." }
    val target = all.firstOrNull { it.id == profileId } ?: return@runCatching
    dao.deleteStaffProfileById(profileId)
    if (target.isActive) {
      val fallback = dao.getAllStaffProfilesOnce().firstOrNull()
      if (fallback != null) {
        dao.setActiveStaffProfile(fallback.id)
      }
    }
  }

  suspend fun addCustomerWithInitialDue(
    customerId: String,
    rawName: String,
    initialDueTk: Double,
    operatorName: String,
  ): Result<Unit> = runCatching {
    require(customerId.matches(Regex("^\\d{6}$"))) { "Customer ID must be exactly 6 digits." }
    val cleanName = Formatters.sanitizeTextOnlyName(rawName).trim().replace(Regex("\\s+"), " ")
    require(cleanName.isNotEmpty()) { "Customer name must contain text only." }
    require(initialDueTk.isFinite() && initialDueTk > 0.0) {
      "Amount must be greater than 0 Tk."
    }

    val now = System.currentTimeMillis()
    val monthKey = Formatters.currentMonthKey(now)

    database.withTransaction {
      val existing = dao.getCustomerById(customerId)
      require(existing == null) {
        "Customer ID #$customerId already belongs to ${existing?.name}. Choose a different 6-digit ID or add due to that customer."
      }
      dao.insertCustomer(
        CustomerEntity(
          customerId = customerId,
          name = cleanName,
          createdAt = now,
          updatedAt = now,
          createdBy = operatorName,
        )
      )
      dao.insertLedgerEntry(
        LedgerEntryEntity(
          customerId = customerId,
          type = EntryType.DUE,
          amountTk = initialDueTk,
          note = "Opening due",
          monthKey = monthKey,
          timestamp = now,
          operatorName = operatorName,
        )
      )
      dao.insertAuditLog(
        AuditLogEntity(
          action = AuditAction.CUSTOMER_ADDED,
          customerId = customerId,
          customerName = cleanName,
          amountTk = initialDueTk,
          previousBalanceTk = 0.0,
          newBalanceTk = initialDueTk,
          operatorName = operatorName,
          summary = "Added customer $cleanName (#$customerId) with ${Formatters.formatTk(initialDueTk)} due",
          timestamp = now,
        )
      )
    }
  }

  suspend fun recordEntry(
    customerId: String,
    type: EntryType,
    amountTk: Double,
    note: String,
    operatorName: String,
    timestamp: Long = System.currentTimeMillis(),
  ): Result<Unit> = runCatching {
    require(amountTk.isFinite() && amountTk > 0.0) { "Amount must be greater than 0 Tk." }
    val cleanNote = note.trim()
    val monthKey = Formatters.currentMonthKey(timestamp)

    database.withTransaction {
      val customer =
        dao.getCustomerById(customerId)
          ?: throw IllegalArgumentException("Customer #$customerId not found.")
      val previousBalance = dao.getCustomerBalanceOnce(customerId)
      val newBalance =
        if (type == EntryType.DUE) previousBalance + amountTk else previousBalance - amountTk

      dao.insertLedgerEntry(
        LedgerEntryEntity(
          customerId = customerId,
          type = type,
          amountTk = amountTk,
          note = cleanNote,
          monthKey = monthKey,
          timestamp = timestamp,
          operatorName = operatorName,
        )
      )
      dao.updateCustomerTimestamp(customerId, timestamp)

      val action =
        if (type == EntryType.DUE) AuditAction.DUE_ADDED else AuditAction.PAYMENT_RECEIVED
      val verb = if (type == EntryType.DUE) "Added due" else "Received Tk paid"
      val noteSuffix = if (cleanNote.isNotEmpty()) " • $cleanNote" else ""
      dao.insertAuditLog(
        AuditLogEntity(
          action = action,
          customerId = customerId,
          customerName = customer.name,
          amountTk = amountTk,
          previousBalanceTk = previousBalance,
          newBalanceTk = newBalance,
          operatorName = operatorName,
          summary =
            "$verb ${Formatters.formatTk(amountTk)} (${Formatters.formatTk(previousBalance)} -> ${Formatters.formatTk(newBalance)})$noteSuffix",
          timestamp = timestamp,
        )
      )
    }
  }

  suspend fun updateEntry(
    entryId: Long,
    newAmountTk: Double,
    newNote: String,
    operatorName: String,
  ): Result<Unit> = runCatching {
    require(newAmountTk.isFinite() && newAmountTk > 0.0) { "Amount must be greater than 0 Tk." }
    val cleanNote = newNote.trim()
    val now = System.currentTimeMillis()

    database.withTransaction {
      val existing =
        dao.getEntryById(entryId) ?: throw IllegalArgumentException("Entry not found.")
      val customer =
        dao.getCustomerById(existing.customerId)
          ?: throw IllegalArgumentException("Customer not found.")
      val oldBalance = dao.getCustomerBalanceOnce(existing.customerId)
      dao.updateLedgerEntry(
        existing.copy(amountTk = newAmountTk, note = cleanNote, operatorName = operatorName)
      )
      dao.updateCustomerTimestamp(existing.customerId, now)
      val newBalance = dao.getCustomerBalanceOnce(existing.customerId)
      val typeLabel = if (existing.type == EntryType.DUE) "Due" else "Paid"
      dao.insertAuditLog(
        AuditLogEntity(
          action = AuditAction.ENTRY_EDITED,
          customerId = customer.customerId,
          customerName = customer.name,
          amountTk = newAmountTk,
          previousBalanceTk = oldBalance,
          newBalanceTk = newBalance,
          operatorName = operatorName,
          summary =
            "Edited $typeLabel entry from ${Formatters.formatTk(existing.amountTk)} to ${Formatters.formatTk(newAmountTk)}",
          timestamp = now,
        )
      )
    }
  }

  suspend fun deleteEntry(entryId: Long, operatorName: String): Result<Unit> = runCatching {
    val now = System.currentTimeMillis()
    database.withTransaction {
      val existing =
        dao.getEntryById(entryId) ?: throw IllegalArgumentException("Entry not found.")
      val customer =
        dao.getCustomerById(existing.customerId)
          ?: throw IllegalArgumentException("Customer not found.")
      val oldBalance = dao.getCustomerBalanceOnce(existing.customerId)
      dao.deleteLedgerEntryById(entryId)
      dao.updateCustomerTimestamp(existing.customerId, now)
      val newBalance = dao.getCustomerBalanceOnce(existing.customerId)
      val typeLabel = if (existing.type == EntryType.DUE) "Due" else "Paid"
      dao.insertAuditLog(
        AuditLogEntity(
          action = AuditAction.ENTRY_DELETED,
          customerId = customer.customerId,
          customerName = customer.name,
          amountTk = existing.amountTk,
          previousBalanceTk = oldBalance,
          newBalanceTk = newBalance,
          operatorName = operatorName,
          summary = "Deleted $typeLabel entry of ${Formatters.formatTk(existing.amountTk)}",
          timestamp = now,
        )
      )
    }
  }

  suspend fun deleteCustomer(customerId: String, operatorName: String): Result<Unit> = runCatching {
    val now = System.currentTimeMillis()
    database.withTransaction {
      val customer =
        dao.getCustomerById(customerId) ?: throw IllegalArgumentException("Customer not found.")
      val oldBalance = dao.getCustomerBalanceOnce(customerId)
      dao.deleteCustomerById(customerId)
      dao.insertAuditLog(
        AuditLogEntity(
          action = AuditAction.CUSTOMER_DELETED,
          customerId = customerId,
          customerName = customer.name,
          amountTk = oldBalance,
          previousBalanceTk = oldBalance,
          newBalanceTk = 0.0,
          operatorName = operatorName,
          summary =
            "Deleted customer ${customer.name} (#$customerId), prior balance ${Formatters.formatTk(oldBalance)}",
          timestamp = now,
        )
      )
    }
  }

  suspend fun exportBackupJson(operatorName: String): String {
    val customers = dao.getAllCustomersOnce()
    val entries = dao.getAllEntriesOnce()
    val logs = dao.getAllAuditLogsOnce()
    val staff = dao.getAllStaffProfilesOnce()
    return BackupSerializer.toJson(
      exportedBy = operatorName,
      customers = customers,
      entries = entries,
      auditLogs = logs,
      staffProfiles = staff,
    )
  }

  suspend fun exportLedgerCsv(): String {
    val customers = dao.getAllCustomersOnce()
    val entries = dao.getAllEntriesOnce()
    return BackupSerializer.toLedgerCsv(customers = customers, entries = entries)
  }

  suspend fun restoreBackupJson(json: String, operatorName: String): Result<Int> = runCatching {
    val payload = BackupSerializer.fromJson(json).getOrThrow()
    val now = System.currentTimeMillis()
    database.withTransaction {
      dao.clearAllLedgerData()
      dao.upsertCustomers(
        payload.customers.map {
          CustomerEntity(
            customerId = it.customerId,
            name = it.name,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt,
            createdBy = it.createdBy,
          )
        }
      )
      dao.insertLedgerEntries(
        payload.entries.map {
          LedgerEntryEntity(
            id = 0,
            customerId = it.customerId,
            type = EntryType.valueOf(it.type),
            amountTk = it.amountTk,
            note = it.note,
            monthKey = it.monthKey,
            timestamp = it.timestamp,
            operatorName = it.operatorName,
          )
        }
      )
      if (payload.staffProfiles.isNotEmpty()) {
        dao.clearAllStaffProfiles()
        dao.insertStaffProfiles(
          payload.staffProfiles.mapIndexed { idx, s ->
            StaffProfileEntity(
              id = 0,
              name = s.name,
              role = s.role,
              isActive = idx == 0,
              createdAt = s.createdAt,
            )
          }
        )
      }
      dao.insertAuditLogs(
        payload.auditLogs.map {
          AuditLogEntity(
            id = 0,
            action = AuditAction.valueOf(it.action),
            customerId = it.customerId,
            customerName = it.customerName,
            amountTk = it.amountTk,
            previousBalanceTk = it.previousBalanceTk,
            newBalanceTk = it.newBalanceTk,
            operatorName = it.operatorName,
            summary = it.summary,
            timestamp = it.timestamp,
          )
        }
      )
      dao.insertAuditLog(
        AuditLogEntity(
          action = AuditAction.BACKUP_RESTORED,
          customerId = "BACKUP",
          customerName = "Full Restore",
          amountTk = 0.0,
          previousBalanceTk = null,
          newBalanceTk = null,
          operatorName = operatorName,
          summary =
            "Restored ${payload.customers.size} customers and ${payload.entries.size} entries from backup",
          timestamp = now,
        )
      )
    }
    payload.customers.size
  }
}
