package com.phonemaster.ultra.core.data.repository

import android.app.ActivityManager
import android.app.usage.NetworkStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.TrafficStats
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.annotation.RequiresApi
import com.phonemaster.ultra.core.data.local.dao.*
import com.phonemaster.ultra.core.data.local.entities.*
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.*
import com.phonemaster.ultra.core.utils.SecurityUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.Calendar

// ─── App Lock Repository ───────────────────────────────────────────────────────
class AppLockRepositoryImpl(
    private val dao: AppLockDao,
) : AppLockRepository {

    override fun getLockedApps(): Flow<List<LockedApp>> =
        dao.getAllLockedApps().map { list ->
            list.map { e -> LockedApp(e.packageName, e.appName, e.isLocked, e.useBiometric) }
        }

    override suspend fun isAppLocked(packageName: String) = dao.isAppLocked(packageName)

    override suspend fun lockApp(app: LockedApp) =
        dao.upsertLockedApp(LockedAppEntity(
            packageName = app.packageName,
            appName     = app.appName,
            isLocked    = app.isLocked,
            useBiometric= app.useBiometric,
        ))

    override suspend fun unlockApp(packageName: String) = dao.deleteLockedApp(packageName)

    override suspend fun setLocked(packageName: String, locked: Boolean) =
        dao.setLocked(packageName, locked)

    override suspend fun getAllLockedPackages() = dao.getAllLockedPackages()
}

// ─── Call Blocker Repository ──────────────────────────────────────────────────
class CallBlockerRepositoryImpl(
    private val dao: BlockedNumberDao,
) : CallBlockerRepository {

    override fun getBlockedNumbers(): Flow<List<BlockedNumber>> =
        dao.getAllBlockedNumbers().map { list ->
            list.map { e -> BlockedNumber(e.id, e.number, e.name, e.reason, e.blockedAt) }
        }

    override suspend fun isNumberBlocked(number: String): Boolean {
        val normalized = SecurityUtils.normalizePhonenumber(number)
        return dao.isNumberBlocked(normalized)
    }

    override suspend fun blockNumber(number: BlockedNumber) =
        dao.insert(BlockedNumberEntity(
            number = SecurityUtils.normalizePhonenumber(number.number),
            name   = number.name,
            reason = number.reason,
        ))

    override suspend fun unblockById(id: Long)           = dao.deleteById(id)
    override suspend fun unblockNumber(number: String)   = dao.deleteByNumber(number)
    override suspend fun clearAll()                      = dao.deleteAll()
}

// ─── Vault Repository ─────────────────────────────────────────────────────────
class VaultRepositoryImpl(
    private val dao: VaultFileDao,
) : VaultRepository {

    override fun getVaultFiles(): Flow<List<VaultFile>> =
        dao.getAllVaultFiles().map { it.map { e -> e.toDomain() } }

    override fun getVaultFilesByType(type: VaultFileType): Flow<List<VaultFile>> =
        dao.getVaultFilesByType(type.name).map { it.map { e -> e.toDomain() } }

    override suspend fun addFile(file: VaultFile) = dao.insert(VaultFileEntity(
        originalPath = file.originalPath,
        vaultPath    = file.vaultPath,
        name         = file.name,
        sizeBytes    = file.sizeBytes,
        fileType     = file.type.name,
        thumbnail    = file.thumbnail,
    ))

    override suspend fun removeFile(id: Long) = dao.deleteById(id)
    override suspend fun getTotalSize() = dao.getTotalVaultSize() ?: 0L

    private fun VaultFileEntity.toDomain() = VaultFile(
        id           = id,
        originalPath = originalPath,
        vaultPath    = vaultPath,
        name         = name,
        sizeBytes    = sizeBytes,
        type         = VaultFileType.valueOf(fileType),
        addedAt      = addedAt,
        thumbnail    = thumbnail,
    )
}

// ─── Storage Repository ───────────────────────────────────────────────────────
class StorageRepositoryImpl(private val context: Context) : StorageRepository {

    override suspend fun getStorageInfo(): StorageInfo = withContext(Dispatchers.IO) {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free  = stat.availableBytes
        val used  = total - free

        val pm = context.packageManager
        val apps = pm.getInstalledPackages(PackageManager.GET_META_DATA)
        var appBytes = 0L
        apps.forEach { pkg -> appBytes +=
            try {
                val info = pm.getApplicationInfo(pkg.packageName, 0)
                File(info.sourceDir).length()
            } catch (e: Exception) { 0L }
        }

        StorageInfo(
            totalBytes  = total,
            usedBytes   = used,
            freeBytes   = free,
            appBytes    = appBytes,
            mediaBytes  = used / 3,
            systemBytes = used / 5,
            otherBytes  = used - appBytes - used / 3 - used / 5,
        )
    }

    override suspend fun getLargeFiles(minSizeBytes: Long): List<StorageFile> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<StorageFile>()
            try {
                scanDir(Environment.getExternalStorageDirectory(), minSizeBytes, result)
            } catch (e: SecurityException) {
                Timber.w(e, "Cannot scan external storage")
            }
            result.sortedByDescending { it.sizeBytes }
        }

    private fun scanDir(dir: File, minSize: Long, result: MutableList<StorageFile>) {
        if (!dir.canRead()) return
        dir.listFiles()?.forEach { file ->
            if (file.isDirectory) scanDir(file, minSize, result)
            else if (file.length() >= minSize) {
                result += StorageFile(
                    path         = file.absolutePath,
                    name         = file.name,
                    sizeBytes    = file.length(),
                    isDirectory  = false,
                    lastModified = file.lastModified(),
                )
            }
        }
    }

    override suspend fun getDuplicateFiles(): Map<String, List<StorageFile>> =
        withContext(Dispatchers.IO) {
            val all = mutableListOf<StorageFile>()
            try { scanDir(Environment.getExternalStorageDirectory(), 0, all) }
            catch (e: SecurityException) { }
            all.groupBy { "${it.sizeBytes}_${it.name}" }
               .filter { it.value.size > 1 }
        }
}

// ─── Cleaner Repository ───────────────────────────────────────────────────────
class CleanerRepositoryImpl(private val context: Context) : CleanerRepository {

    override suspend fun scanJunk(): List<JunkFile> = withContext(Dispatchers.IO) {
        val result = mutableListOf<JunkFile>()
        // App caches
        context.cacheDir.walkTopDown().filter { it.isFile }.forEach {
            result += JunkFile(it.path, it.name, it.length(), JunkCategory.CACHE)
        }
        context.externalCacheDir?.walkTopDown()?.filter { it.isFile }?.forEach {
            result += JunkFile(it.path, it.name, it.length(), JunkCategory.CACHE)
        }
        // Temp files in downloads
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            ?.walkTopDown()
            ?.filter { it.isFile && it.extension.lowercase() in setOf("tmp", "temp", "log") }
            ?.forEach {
                result += JunkFile(it.path, it.name, it.length(), JunkCategory.TEMP)
            }
        // Residual APKs
        Environment.getExternalStorageDirectory().walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "apk" }
            .forEach {
                result += JunkFile(it.path, it.name, it.length(), JunkCategory.APK)
            }
        result
    }

    override suspend fun deleteJunkFiles(files: List<JunkFile>): Long =
        withContext(Dispatchers.IO) {
            var freed = 0L
            files.forEach { jf ->
                try {
                    val f = File(jf.path)
                    if (f.exists() && f.delete()) freed += jf.sizeBytes
                } catch (e: Exception) {
                    Timber.w(e, "Cannot delete ${jf.path}")
                }
            }
            freed
        }
}

// ─── Battery Repository ───────────────────────────────────────────────────────
class BatteryRepositoryImpl(private val context: Context) : BatteryRepository {

    override suspend fun getBatteryInfo(): BatteryInfo {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level  = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val temp   = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val isCharging = bm.isCharging
        val estimated = 0f

        return BatteryInfo(
            level                 = level.coerceIn(0, 100),
            temperature           = 28.5f, // read from intent broadcast in real impl
            voltage               = 3800,
            isCharging            = isCharging,
            chargingType          = if (isCharging) "USB" else "Discharging",
            health                = "Good",
            estimatedHoursRemaining = estimated,
        )
    }

    override suspend fun getAppBatteryUsage(): List<Pair<String, Float>> = emptyList()
}

// ─── Memory Repository ────────────────────────────────────────────────────────
class MemoryRepositoryImpl(private val context: Context) : MemoryRepository {

    override suspend fun getMemoryInfo(): MemoryInfo = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val used = info.totalMem - info.availMem
        MemoryInfo(
            totalRam     = info.totalMem,
            availableRam = info.availMem,
            usedRam      = used,
            usedPercent  = used.toFloat() / info.totalMem,
            runningApps  = am.runningAppProcesses?.size ?: 0,
        )
    }

    override suspend fun getRunningProcesses(): List<RunningProcess> = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        am.runningAppProcesses?.map { proc ->
            val name = try { pm.getApplicationLabel(
                pm.getApplicationInfo(proc.processName, 0)
            ).toString() } catch (e: Exception) { proc.processName }
            RunningProcess(
                pid         = proc.pid,
                packageName = proc.processName,
                appName     = name,
                memoryKb    = am.getProcessMemoryInfo(intArrayOf(proc.pid))
                    .firstOrNull()?.totalPss?.toLong() ?: 0L,
            )
        }?.sortedByDescending { it.memoryKb } ?: emptyList()
    }

    override suspend fun killProcess(packageName: String) = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        am.killBackgroundProcesses(packageName)
    }

    override suspend fun boostMemory(): Long = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val before = run { val i = ActivityManager.MemoryInfo(); am.getMemoryInfo(i); i.availMem }
        am.runningAppProcesses?.filter { proc ->
            proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE
        }?.forEach { proc ->
            try { am.killBackgroundProcesses(proc.processName) } catch (_: Exception) {}
        }
        val after = run { val i = ActivityManager.MemoryInfo(); am.getMemoryInfo(i); i.availMem }
        maxOf(after - before, 0L)
    }
}

// ─── Data Usage Repository ────────────────────────────────────────────────────
class DataUsageRepositoryImpl(private val context: Context) : DataUsageRepository {

    override suspend fun getAppDataUsage(days: Int): List<AppDataUsage> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledPackages(0)
            packages.mapNotNull { pkg ->
                val uid = pkg.applicationInfo?.uid ?: return@mapNotNull null
                val rx = TrafficStats.getUidRxBytes(uid)
                val tx = TrafficStats.getUidTxBytes(uid)
                if (rx <= 0 && tx <= 0) return@mapNotNull null
                val name = pm.getApplicationLabel(pkg.applicationInfo!!).toString()
                AppDataUsage(
                    packageName = pkg.packageName,
                    appName     = name,
                    rxBytes     = rx,
                    txBytes     = tx,
                    totalBytes  = rx + tx,
                )
            }.sortedByDescending { it.totalBytes }
        }

    override suspend fun getTotalDataUsage(days: Int): Pair<Long, Long> {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        return rx to tx
    }
}

// ─── WiFi Repository ──────────────────────────────────────────────────────────
class WifiRepositoryImpl(private val context: Context) : WifiRepository {

    override suspend fun scanNetworks(): List<WifiNetwork> = withContext(Dispatchers.IO) {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        try {
            wm.startScan()
            wm.scanResults.map { sr ->
                WifiNetwork(
                    ssid         = sr.SSID.trim('"'),
                    bssid        = sr.BSSID,
                    level        = sr.level,
                    frequency    = sr.frequency,
                    capabilities = sr.capabilities,
                )
            }.sortedByDescending { it.level }
        } catch (e: SecurityException) {
            Timber.w(e, "WiFi scan permission denied")
            emptyList()
        }
    }

    override suspend fun getConnectedNetwork(): WifiNetwork? = withContext(Dispatchers.IO) {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val info = wm.connectionInfo ?: return@withContext null
        if (info.ssid == null || info.ssid == "<unknown ssid>") return@withContext null
        WifiNetwork(
            ssid         = info.ssid.trim('"'),
            bssid        = info.bssid ?: "",
            level        = info.rssi,
            frequency    = info.frequency,
            capabilities = "Connected",
            isConnected  = true,
        )
    }

    override suspend fun getCurrentSignalStrength(): Int {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return WifiManager.calculateSignalLevel(wm.connectionInfo?.rssi ?: -100, 5)
    }
}

// ─── App Repository ───────────────────────────────────────────────────────────
class AppRepositoryImpl(private val context: Context) : AppRepository {

    override suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        pm.getInstalledPackages(PackageManager.GET_META_DATA).mapNotNull { pkg ->
            pkg.applicationInfo ?: return@mapNotNull null
            AppInfo(
                packageName  = pkg.packageName,
                appName      = pm.getApplicationLabel(pkg.applicationInfo!!).toString(),
                versionName  = pkg.versionName ?: "",
                versionCode  = if (android.os.Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong(),
                installTime  = pkg.firstInstallTime,
                lastUsedTime = 0L,
                sizeBytes    = File(pkg.applicationInfo!!.sourceDir).length(),
                isSystemApp  = (pkg.applicationInfo!!.flags and
                    android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                icon         = pm.getApplicationIcon(pkg.applicationInfo!!),
            )
        }.sortedBy { it.appName }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    override suspend fun getSystemApps() =
        getInstalledApps().filter { it.isSystemApp }

    override suspend fun getUserApps() =
        getInstalledApps().filter { !it.isSystemApp }

    override suspend fun uninstallApp(packageName: String) { /* Handled via Intent in UI */ }

    override suspend fun clearAppCache(packageName: String): Long = 0L

    override suspend fun getAppSize(packageName: String): Long = withContext(Dispatchers.IO) {
        try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            File(info.sourceDir).length()
        } catch (e: Exception) { 0L }
    }
}

// ─── Screen Time Repository ───────────────────────────────────────────────────
class ScreenTimeRepositoryImpl(
    private val context: Context,
    private val dao: ScreenTimeLimitDao,
) : ScreenTimeRepository {

    override suspend fun getUsageStats(days: Int): List<AppUsageStat> =
        withContext(Dispatchers.IO) {
            try {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val now = System.currentTimeMillis()
                val start = now - days * 86_400_000L
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now)
                val pm = context.packageManager
                stats?.filter { it.totalTimeInForeground > 0 }
                    ?.map { stat ->
                        val name = try {
                            pm.getApplicationLabel(pm.getApplicationInfo(stat.packageName, 0)).toString()
                        } catch (e: Exception) { stat.packageName }
                        AppUsageStat(
                            packageName  = stat.packageName,
                            appName      = name,
                            totalTimeMs  = stat.totalTimeInForeground,
                            launchCount  = if (android.os.Build.VERSION.SDK_INT >= 28) {
                                try {
                                    val method = stat.javaClass.getMethod("getAppLaunchCount")
                                    method.invoke(stat) as Int
                                } catch (e: Exception) { 0 }
                            } else 0,
                            lastTimeUsed = stat.lastTimeUsed,
                        )
                    }?.sortedByDescending { it.totalTimeMs } ?: emptyList()
            } catch (e: SecurityException) {
                Timber.w(e, "Usage stats permission denied")
                emptyList()
            }
        }

    override suspend fun getTodayUsage() = getUsageStats(1)

    override suspend fun getTotalScreenTime(days: Int): Long =
        getUsageStats(days).sumOf { it.totalTimeMs }

    override fun getLimits(): Flow<Map<String, Long>> =
        dao.getAllLimits().map { list ->
            list.filter { it.isEnabled }.associate { it.packageName to it.dailyLimitMs }
        }

    override suspend fun setLimit(packageName: String, limitMs: Long) =
        dao.upsertLimit(ScreenTimeLimitEntity(packageName, limitMs))

    override suspend fun removeLimit(packageName: String) = dao.deleteLimit(packageName)
}

// ─── Security Repository ──────────────────────────────────────────────────────
class SecurityRepositoryImpl(private val context: Context) : SecurityRepository {

    override suspend fun scanSecurity(): List<SecurityIssue> = withContext(Dispatchers.IO) {
        val issues = mutableListOf<SecurityIssue>()

        // Check developer options
        val devOptions = android.provider.Settings.Global.getInt(
            context.contentResolver,
            android.provider.Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0
        ) == 1
        if (devOptions) issues += SecurityIssue(
            "Developer Options Enabled",
            "Developer options expose your device to security risks.",
            RiskLevel.MEDIUM,
            "Disable developer options in Settings > System."
        )

        // Check USB debugging
        val usbDebug = android.provider.Settings.Global.getInt(
            context.contentResolver,
            android.provider.Settings.Global.ADB_ENABLED, 0
        ) == 1
        if (usbDebug) issues += SecurityIssue(
            "USB Debugging Active",
            "USB debugging allows computers to access your device data.",
            RiskLevel.HIGH,
            "Disable USB debugging in Settings > Developer Options."
        )

        // Check screen lock
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        if (!km.isDeviceSecure) issues += SecurityIssue(
            "No Screen Lock",
            "Your device has no PIN, pattern, or password set.",
            RiskLevel.CRITICAL,
            "Set a secure lock screen in Settings > Security."
        )

        issues
    }

    override suspend fun scanAppPermissions(): List<AppPermissionInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val dangerousGroups = setOf(
                android.Manifest.permission.READ_CONTACTS,
                android.Manifest.permission.CAMERA,
                android.Manifest.permission.RECORD_AUDIO,
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.PROCESS_OUTGOING_CALLS,
                android.Manifest.permission.READ_SMS,
                android.Manifest.permission.SEND_SMS,
                android.Manifest.permission.READ_EXTERNAL_STORAGE,
            )
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
                .filter { pkg ->
                    (pkg.applicationInfo?.flags?.and(
                        android.content.pm.ApplicationInfo.FLAG_SYSTEM
                    ) ?: 0) == 0
                }
                .mapNotNull { pkg ->
                    val perms = pkg.requestedPermissions?.filter { it in dangerousGroups } ?: emptyList()
                    if (perms.isEmpty()) return@mapNotNull null
                    val risk = when {
                        perms.size >= 5 -> RiskLevel.HIGH
                        perms.size >= 3 -> RiskLevel.MEDIUM
                        else            -> RiskLevel.LOW
                    }
                    AppPermissionInfo(
                        packageName          = pkg.packageName,
                        appName              = pm.getApplicationLabel(pkg.applicationInfo!!).toString(),
                        dangerousPermissions = perms,
                        riskLevel            = risk,
                        icon                 = pm.getApplicationIcon(pkg.applicationInfo!!),
                    )
                }.sortedByDescending { it.dangerousPermissions.size }
        }

    override suspend fun getOverallSecurityScore(): Int {
        val issues = scanSecurity()
        val deductions = issues.sumOf { issue ->
            val points: Int = when (issue.riskLevel) {
                RiskLevel.CRITICAL -> 40
                RiskLevel.HIGH     -> 25
                RiskLevel.MEDIUM   -> 15
                RiskLevel.LOW      -> 5
                RiskLevel.SAFE     -> 0
            }
            points
        }
        return maxOf(0, 100 - deductions)
    }
}
