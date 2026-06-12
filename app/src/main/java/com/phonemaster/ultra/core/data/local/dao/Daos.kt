package com.phonemaster.ultra.core.data.local.dao

import androidx.room.*
import com.phonemaster.ultra.core.data.local.entities.*
import kotlinx.coroutines.flow.Flow

// ─── App Lock DAO ─────────────────────────────────────────────────────────────
@Dao
interface AppLockDao {
    @Query("SELECT * FROM locked_apps ORDER BY app_name ASC")
    fun getAllLockedApps(): Flow<List<LockedAppEntity>>

    @Query("SELECT * FROM locked_apps WHERE package_name = :pkg LIMIT 1")
    suspend fun getLockedApp(pkg: String): LockedAppEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM locked_apps WHERE package_name = :pkg AND is_locked = 1)")
    suspend fun isAppLocked(pkg: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLockedApp(app: LockedAppEntity)

    @Query("UPDATE locked_apps SET is_locked = :locked WHERE package_name = :pkg")
    suspend fun setLocked(pkg: String, locked: Boolean)

    @Query("DELETE FROM locked_apps WHERE package_name = :pkg")
    suspend fun deleteLockedApp(pkg: String)

    @Query("SELECT package_name FROM locked_apps WHERE is_locked = 1")
    suspend fun getAllLockedPackages(): List<String>
}

// ─── Call Blocker DAO ─────────────────────────────────────────────────────────
@Dao
interface BlockedNumberDao {
    @Query("SELECT * FROM blocked_numbers ORDER BY blocked_at DESC")
    fun getAllBlockedNumbers(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_numbers WHERE number = :number)")
    suspend fun isNumberBlocked(number: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(number: BlockedNumberEntity)

    @Query("DELETE FROM blocked_numbers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM blocked_numbers WHERE number = :number")
    suspend fun deleteByNumber(number: String)

    @Query("DELETE FROM blocked_numbers")
    suspend fun deleteAll()
}

// ─── Vault DAO ────────────────────────────────────────────────────────────────
@Dao
interface VaultFileDao {
    @Query("SELECT * FROM vault_files ORDER BY added_at DESC")
    fun getAllVaultFiles(): Flow<List<VaultFileEntity>>

    @Query("SELECT * FROM vault_files WHERE file_type = :type ORDER BY added_at DESC")
    fun getVaultFilesByType(type: String): Flow<List<VaultFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: VaultFileEntity): Long

    @Query("DELETE FROM vault_files WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT SUM(size_bytes) FROM vault_files")
    suspend fun getTotalVaultSize(): Long?
}

// ─── Screen Time DAO ──────────────────────────────────────────────────────────
@Dao
interface ScreenTimeLimitDao {
    @Query("SELECT * FROM screen_time_limits")
    fun getAllLimits(): Flow<List<ScreenTimeLimitEntity>>

    @Query("SELECT * FROM screen_time_limits WHERE package_name = :pkg")
    suspend fun getLimitForApp(pkg: String): ScreenTimeLimitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLimit(limit: ScreenTimeLimitEntity)

    @Query("DELETE FROM screen_time_limits WHERE package_name = :pkg")
    suspend fun deleteLimit(pkg: String)
}
