package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EntryType {
  DUE,
  PAID,
}

enum class AuditAction {
  CUSTOMER_ADDED,
  DUE_ADDED,
  PAYMENT_RECEIVED,
  ENTRY_EDITED,
  ENTRY_DELETED,
  CUSTOMER_DELETED,
  BACKUP_RESTORED,
}

@Entity(tableName = "customers")
data class CustomerEntity(
  @PrimaryKey val customerId: String,
  val name: String,
  val createdAt: Long,
  val updatedAt: Long,
  val createdBy: String,
)

@Entity(
  tableName = "ledger_entries",
  foreignKeys =
    [
      ForeignKey(
        entity = CustomerEntity::class,
        parentColumns = ["customerId"],
        childColumns = ["customerId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("customerId"), Index("monthKey")],
)
data class LedgerEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val customerId: String,
  val type: EntryType,
  val amountTk: Double,
  val note: String = "",
  val monthKey: String,
  val timestamp: Long,
  val operatorName: String,
)

@Entity(tableName = "audit_logs", indices = [Index("timestamp"), Index("customerId")])
data class AuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val action: AuditAction,
  val customerId: String,
  val customerName: String,
  val amountTk: Double,
  val previousBalanceTk: Double? = null,
  val newBalanceTk: Double? = null,
  val operatorName: String,
  val summary: String,
  val timestamp: Long,
)

@Entity(tableName = "staff_profiles")
data class StaffProfileEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val role: String,
  val isActive: Boolean,
  val createdAt: Long,
)
