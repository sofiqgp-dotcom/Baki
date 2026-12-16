package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities =
    [
      CustomerEntity::class,
      LedgerEntryEntity::class,
      AuditLogEntity::class,
      StaffProfileEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(LedgerConverters::class)
abstract class DueBookDatabase : RoomDatabase() {
  abstract fun ledgerDao(): LedgerDao

  companion object {
    @Volatile private var INSTANCE: DueBookDatabase? = null

    fun getInstance(context: Context): DueBookDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                DueBookDatabase::class.java,
                "duebook_ledger.db",
              )
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
