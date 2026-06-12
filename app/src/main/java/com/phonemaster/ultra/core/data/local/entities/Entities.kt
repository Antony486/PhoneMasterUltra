package com.phonemaster.ultra.core.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "locked_apps", indices = [Index("package_name", unique = true)])
data class LockedAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo("package_name") val packageName: String,
    @ColumnInfo("app_name") val appName: String,
    @ColumnInfo("is_locked") val isLocked: Boolean = true,
    @ColumnInfo("use_biometric") val useBiometric: Boolean = false,
    @ColumnInfo("created_at") val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "blocked_numbers", indices = [Index("number", unique = true)])
data class BlockedNumberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo("number") val number: String,
    @ColumnInfo("name") val name: String? = null,
    @ColumnInfo("reason") val reason: String = "Manual block",
    @ColumnInfo("blocked_at") val blockedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "vault_files")
data class VaultFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo("original_path") val originalPath: String,
    @ColumnInfo("vault_path") val vaultPath: String,
    @ColumnInfo("name") val name: String,
    @ColumnInfo("size_bytes") val sizeBytes: Long,
    @ColumnInfo("file_type") val fileType: String,
    @ColumnInfo("added_at") val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo("thumbnail") val thumbnail: String? = null,
)

@Entity(tableName = "screen_time_limits")
data class ScreenTimeLimitEntity(
    @PrimaryKey @ColumnInfo("package_name") val packageName: String,
    @ColumnInfo("daily_limit_ms") val dailyLimitMs: Long,
    @ColumnInfo("is_enabled") val isEnabled: Boolean = true,
)
