package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [CoolOffItem::class], version = 3, exportSchema = false)
abstract class CoolOffDatabase : RoomDatabase() {
  abstract fun coolOffDao(): CoolOffDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE cooling_items ADD COLUMN reflectionAnswer TEXT NOT NULL DEFAULT 'NONE'"
        )
        db.execSQL(
          "ALTER TABLE cooling_items ADD COLUMN reflectedAtMillis INTEGER"
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE cooling_items ADD COLUMN isSubscription INTEGER NOT NULL DEFAULT 0"
        )
      }
    }

    @Volatile
    private var INSTANCE: CoolOffDatabase? = null

    fun getInstance(context: Context): CoolOffDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          CoolOffDatabase::class.java,
          "cooloff_vault.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .build()
          .also { INSTANCE = it }
      }
  }
}
