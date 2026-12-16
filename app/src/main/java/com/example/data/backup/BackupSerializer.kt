package com.example.data.backup

import com.example.data.local.AuditAction
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.EntryType
import com.example.data.local.LedgerEntryEntity
import com.example.data.local.StaffProfileEntity
import com.example.util.Formatters
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupCustomerDto(
  val customerId: String,
  val name: String,
  val createdAt: Long,
  val updatedAt: Long,
  val createdBy: String,
)

@JsonClass(generateAdapter = true)
data class BackupEntryDto(
  val id: Long,
  val customerId: String,
  val type: String,
  val amountTk: Double,
  val note: String,
  val monthKey: String,
  val timestamp: Long,
  val operatorName: String,
)

@JsonClass(generateAdapter = true)
data class BackupAuditDto(
  val id: Long,
  val action: String,
  val customerId: String,
  val customerName: String,
  val amountTk: Double,
  val previousBalanceTk: Double?,
  val newBalanceTk: Double?,
  val operatorName: String,
  val summary: String,
  val timestamp: Long,
)

@JsonClass(generateAdapter = true)
data class BackupStaffDto(
  val id: Long,
  val name: String,
  val role: String,
  val isActive: Boolean,
  val createdAt: Long,
)

@JsonClass(generateAdapter = true)
data class DueBookBackupPayload(
  val schemaVersion: Int = 1,
  val appName: String = "DueBook",
  val exportedAt: Long,
  val exportedBy: String,
  val customers: List<BackupCustomerDto>,
  val entries: List<BackupEntryDto>,
  val auditLogs: List<BackupAuditDto>,
  val staffProfiles: List<BackupStaffDto>,
)

object BackupSerializer {
  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val adapter = moshi.adapter(DueBookBackupPayload::class.java).indent("  ")

  fun toJson(
    exportedBy: String,
    customers: List<CustomerEntity>,
    entries: List<LedgerEntryEntity>,
    auditLogs: List<AuditLogEntity>,
    staffProfiles: List<StaffProfileEntity>,
  ): String {
    val payload =
      DueBookBackupPayload(
        exportedAt = System.currentTimeMillis(),
        exportedBy = exportedBy,
        customers =
          customers.map {
            BackupCustomerDto(
              customerId = it.customerId,
              name = it.name,
              createdAt = it.createdAt,
              updatedAt = it.updatedAt,
              createdBy = it.createdBy,
            )
          },
        entries =
          entries.map {
            BackupEntryDto(
              id = it.id,
              customerId = it.customerId,
              type = it.type.name,
              amountTk = it.amountTk,
              note = it.note,
              monthKey = it.monthKey,
              timestamp = it.timestamp,
              operatorName = it.operatorName,
            )
          },
        auditLogs =
          auditLogs.map {
            BackupAuditDto(
              id = it.id,
              action = it.action.name,
              customerId = it.customerId,
              customerName = it.customerName,
              amountTk = it.amountTk,
              previousBalanceTk = it.previousBalanceTk,
              newBalanceTk = it.newBalanceTk,
              operatorName = it.operatorName,
              summary = it.summary,
              timestamp = it.timestamp,
            )
          },
        staffProfiles =
          staffProfiles.map {
            BackupStaffDto(
              id = it.id,
              name = it.name,
              role = it.role,
              isActive = it.isActive,
              createdAt = it.createdAt,
            )
          },
      )
    return adapter.toJson(payload)
  }

  fun fromJson(json: String): Result<DueBookBackupPayload> {
    return runCatching {
      val parsed =
        adapter.fromJson(json) ?: throw IllegalArgumentException("Backup file is empty or invalid.")
      require(parsed.schemaVersion >= 1) { "Unsupported backup version." }
      parsed.customers.forEach { customer ->
        require(customer.customerId.matches(Regex("^\\d{6}$"))) {
          "Invalid 6-digit customer ID in backup: ${customer.customerId}"
        }
        require(customer.name.isNotBlank()) { "Customer name cannot be blank in backup." }
      }
      parsed.entries.forEach { entry ->
        EntryType.valueOf(entry.type)
        require(entry.amountTk.isFinite() && entry.amountTk >= 0.0) {
          "Invalid amount in backup."
        }
      }
      parsed.auditLogs.forEach { log -> AuditAction.valueOf(log.action) }
      parsed
    }
  }

  fun toLedgerCsv(
    customers: List<CustomerEntity>,
    entries: List<LedgerEntryEntity>,
  ): String {
    val customerNames = customers.associate { it.customerId to it.name }
    val sb = StringBuilder()
    sb.appendLine("EntryID,CustomerID,CustomerName,Type,AmountTk,Month,Timestamp,UpdatedBy,Note")
    entries.sortedByDescending { it.timestamp }.forEach { entry ->
      val name = customerNames[entry.customerId] ?: "Unknown"
      sb.append(entry.id)
        .append(',')
        .append(csvEscape(entry.customerId))
        .append(',')
        .append(csvEscape(name))
        .append(',')
        .append(entry.type.name)
        .append(',')
        .append(Formatters.formatPlainNumber(entry.amountTk))
        .append(',')
        .append(csvEscape(entry.monthKey))
        .append(',')
        .append(csvEscape(Formatters.formatDateTime(entry.timestamp)))
        .append(',')
        .append(csvEscape(entry.operatorName))
        .append(',')
        .append(csvEscape(entry.note))
        .appendLine()
    }
    return sb.toString()
  }

  private fun csvEscape(raw: String): String {
    val safe =
      if (raw.startsWith("=") || raw.startsWith("+") || raw.startsWith("-") || raw.startsWith("@")) {
        "'$raw"
      } else {
        raw
      }
    val escaped = safe.replace("\"", "\"\"")
    return "\"$escaped\""
  }
}
