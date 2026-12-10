package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [VaultAppEntity::class], version = 1, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {
  abstract fun vaultAppDao(): VaultAppDao

  companion object {
    @Volatile private var INSTANCE: VaultDatabase? = null

    fun getInstance(context: Context): VaultDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                VaultDatabase::class.java,
                "html_vault_db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
