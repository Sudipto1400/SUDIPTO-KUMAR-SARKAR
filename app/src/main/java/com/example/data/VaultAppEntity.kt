package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_apps")
data class VaultAppEntity(
  @PrimaryKey val id: String,
  val title: String,
  val icon: String,
  val description: String,
  val code: String,
  val allowStorage: Boolean,
  val isFavorite: Boolean,
  val createdAt: Long,
  val updatedAt: Long,
  val openedAt: Long,
)
