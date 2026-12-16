package com.example.data.local

import androidx.room.TypeConverter

class LedgerConverters {
  @TypeConverter fun fromEntryType(value: EntryType): String = value.name

  @TypeConverter fun toEntryType(value: String): EntryType = EntryType.valueOf(value)

  @TypeConverter fun fromAuditAction(value: AuditAction): String = value.name

  @TypeConverter fun toAuditAction(value: String): AuditAction = AuditAction.valueOf(value)
}
