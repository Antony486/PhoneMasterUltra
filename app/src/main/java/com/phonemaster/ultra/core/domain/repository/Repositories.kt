package com.phonemaster.ultra.core.domain.repository

import com.phonemaster.ultra.core.domain.model.*
import kotlinx.coroutines.flow.Flow

interface AppLockRepository {
    fun getLockedApps(): Flow<List<LockedApp>>
    suspend fun isAppLocked(packageName: String): Boolean
    suspend fun lockApp(app: LockedApp)
    suspend fun unlockApp(packageName: String)
    suspend fun setLocked(packageName: String, locked: Boolean)
    suspend fun getAllLockedPackages(): List<String>
}

interface CallBlockerRepository {
    fun getBlockedNumbers(): Flow<List<BlockedNumber>>
    suspend fun isNumberBlocked(number: String): Boolean
    suspend fun blockNumber(number: BlockedNumber)
    suspend fun unblockById(id: Long)
    suspend fun unblockNumber(number: String)
    suspend fun clearAll()
}

interface VaultRepository {
    fun getVaultFiles(): Flow<List<VaultFile>>
    fun getVaultFilesByType(type: VaultFileType): Flow<List<VaultFile>>
    suspend fun addFile(file: VaultFile): Long
    suspend fun removeFile(id: Long)
    suspend fun getTotalSize(): Long
}

interface StorageRepository {
    suspend fun getStorageInfo(): StorageInfo
    suspend fun getLargeFiles(minSizeBytes: Long = 10 * 1024 * 1024L): List<StorageFile>
    suspend fun getDuplicateFiles(): Map<String, List<StorageFile>>
}

interface CleanerRepository {
    suspend fun scanJunk(): List<JunkFile>
    suspend fun deleteJunkFiles(files: List<JunkFile>): Long
}

interface BatteryRepository {
    suspend fun getBatteryInfo(): BatteryInfo
    suspend fun getAppBatteryUsage(): List<Pair<String, Float>>
}

interface MemoryRepository {
    suspend fun getMemoryInfo(): MemoryInfo
    suspend fun getRunningProcesses(): List<RunningProcess>
    suspend fun killProcess(packageName: String)
    suspend fun boostMemory(): Long
}

interface DataUsageRepository {
    suspend fun getAppDataUsage(days: Int = 30): List<AppDataUsage>
    suspend fun getTotalDataUsage(days: Int = 30): Pair<Long, Long>
}

interface WifiRepository {
    suspend fun scanNetworks(): List<WifiNetwork>
    suspend fun getConnectedNetwork(): WifiNetwork?
    suspend fun getCurrentSignalStrength(): Int
}

interface AppRepository {
    suspend fun getInstalledApps(): List<AppInfo>
    suspend fun getSystemApps(): List<AppInfo>
    suspend fun getUserApps(): List<AppInfo>
    suspend fun uninstallApp(packageName: String)
    suspend fun clearAppCache(packageName: String): Long
    suspend fun getAppSize(packageName: String): Long
}

interface ScreenTimeRepository {
    suspend fun getUsageStats(days: Int = 1): List<AppUsageStat>
    suspend fun getTodayUsage(): List<AppUsageStat>
    suspend fun getTotalScreenTime(days: Int = 1): Long
    fun getLimits(): Flow<Map<String, Long>>
    suspend fun setLimit(packageName: String, limitMs: Long)
    suspend fun removeLimit(packageName: String)
}

interface SecurityRepository {
    suspend fun scanSecurity(): List<SecurityIssue>
    suspend fun scanAppPermissions(): List<AppPermissionInfo>
    suspend fun getOverallSecurityScore(): Int
}
