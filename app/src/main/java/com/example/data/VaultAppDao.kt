package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultAppDao {
  @Query("SELECT * FROM vault_apps ORDER BY isFavorite DESC, updatedAt DESC")
  fun observeAllApps(): Flow<List<VaultAppEntity>>

  @Query("SELECT * FROM vault_apps")
  suspend fun getAllAppsOnce(): List<VaultAppEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertApp(app: VaultAppEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertApps(apps: List<VaultAppEntity>)

  @Query("DELETE FROM vault_apps WHERE id = :id")
  suspend fun deleteAppById(id: String)
}
