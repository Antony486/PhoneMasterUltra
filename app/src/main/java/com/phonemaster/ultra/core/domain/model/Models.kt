package com.phonemaster.ultra.core.domain.model

import androidx.compose.ui.graphics.Color

// ─── App Info ─────────────────────────────────────────────────────────────────
data class AppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val installTime: Long,
    val lastUsedTime: Long,
    val sizeBytes: Long,
    val isSystemApp: Boolean,
    val icon: android.graphics.drawable.Drawable? = null,
)

// ─── App Lock ─────────────────────────────────────────────────────────────────
data class LockedApp(
    val packageName: String,
    val appName: String,
    val isLocked: Boolean = true,
    val useBiometric: Boolean = false,
)

// ─── Call Blocker ─────────────────────────────────────────────────────────────
data class BlockedNumber(
    val id: Long = 0,
    val number: String,
    val name: String? = null,
    val reason: String = "Manual block",
    val blockedAt: Long = System.currentTimeMillis(),
)

// ─── Junk File ────────────────────────────────────────────────────────────────
enum class JunkCategory { CACHE, RESIDUAL, TEMP, APK, LOG, THUMBNAIL }

data class JunkFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val category: JunkCategory,
    val isSelected: Boolean = true,
)

// ─── Storage ──────────────────────────────────────────────────────────────────
data class StorageInfo(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val appBytes: Long,
    val mediaBytes: Long,
    val systemBytes: Long,
    val otherBytes: Long,
)

data class StorageFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val lastModified: Long,
    val mimeType: String? = null,
)

// ─── Battery ──────────────────────────────────────────────────────────────────
enum class BatteryMode { NORMAL, BALANCED, POWER_SAVE, ULTRA_SAVE }

data class BatteryInfo(
    val level: Int,
    val temperature: Float,
    val voltage: Int,
    val isCharging: Boolean,
    val chargingType: String,
    val health: String,
    val estimatedHoursRemaining: Float,
)

// ─── RAM / Memory ─────────────────────────────────────────────────────────────
data class MemoryInfo(
    val totalRam: Long,
    val availableRam: Long,
    val usedRam: Long,
    val usedPercent: Float,
    val runningApps: Int,
)

data class RunningProcess(
    val pid: Int,
    val packageName: String,
    val appName: String,
    val memoryKb: Long,
    val icon: android.graphics.drawable.Drawable? = null,
)

// ─── Data Usage ───────────────────────────────────────────────────────────────
data class AppDataUsage(
    val packageName: String,
    val appName: String,
    val rxBytes: Long,
    val txBytes: Long,
    val totalBytes: Long,
    val icon: android.graphics.drawable.Drawable? = null,
)

// ─── WiFi ─────────────────────────────────────────────────────────────────────
data class WifiNetwork(
    val ssid: String,
    val bssid: String,
    val level: Int,
    val frequency: Int,
    val capabilities: String,
    val isConnected: Boolean = false,
)

val WifiNetwork.signalStrength: Int get() = when {
    level >= -50 -> 4
    level >= -65 -> 3
    level >= -75 -> 2
    level >= -85 -> 1
    else         -> 0
}

val WifiNetwork.isSecured: Boolean
    get() = capabilities.contains("WPA") || capabilities.contains("WEP")

val WifiNetwork.band: String
    get() = if (frequency >= 5000) "5 GHz" else "2.4 GHz"

// ─── Screen Time ──────────────────────────────────────────────────────────────
data class AppUsageStat(
    val packageName: String,
    val appName: String,
    val totalTimeMs: Long,
    val launchCount: Int,
    val lastTimeUsed: Long,
    val icon: android.graphics.drawable.Drawable? = null,
)

// ─── Security ─────────────────────────────────────────────────────────────────
enum class RiskLevel { SAFE, LOW, MEDIUM, HIGH, CRITICAL }

data class SecurityIssue(
    val title: String,
    val description: String,
    val riskLevel: RiskLevel,
    val fix: String? = null,
)

data class AppPermissionInfo(
    val packageName: String,
    val appName: String,
    val dangerousPermissions: List<String>,
    val riskLevel: RiskLevel,
    val icon: android.graphics.drawable.Drawable? = null,
)

// ─── Privacy Vault ────────────────────────────────────────────────────────────
enum class VaultFileType { IMAGE, VIDEO, AUDIO, DOCUMENT }

data class VaultFile(
    val id: Long = 0,
    val originalPath: String,
    val vaultPath: String,
    val name: String,
    val sizeBytes: Long,
    val type: VaultFileType,
    val addedAt: Long = System.currentTimeMillis(),
    val thumbnail: String? = null,
)

// ─── Anti-Theft ───────────────────────────────────────────────────────────────
data class AntiTheftConfig(
    val isEnabled: Boolean = false,
    val wrongPinAlarm: Boolean = true,
    val wrongPinLimit: Int = 3,
    val fakePoweroff: Boolean = false,
    val takeSelfieOnWrongPin: Boolean = false,
    val remoteWipeEnabled: Boolean = false,
    val trustedEmail: String = "",
)
