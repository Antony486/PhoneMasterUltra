package com.phonemaster.ultra.core.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.phonemaster.ultra.core.data.local.dao.*
import com.phonemaster.ultra.core.data.local.entities.*

@Database(
    entities = [
        LockedAppEntity::class,
        BlockedNumberEntity::class,
        VaultFileEntity::class,
        ScreenTimeLimitEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PhoneMasterDatabase : RoomDatabase() {
    abstract fun appLockDao(): AppLockDao
    abstract fun blockedNumberDao(): BlockedNumberDao
    abstract fun vaultFileDao(): VaultFileDao
    abstract fun screenTimeLimitDao(): ScreenTimeLimitDao

    companion object {
        const val DATABASE_NAME = "phone_master_db"
    }
}
