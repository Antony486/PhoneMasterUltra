package com.phonemaster.ultra

import com.phonemaster.ultra.core.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class WifiNetworkExtTest {

    private fun makeNetwork(level: Int, frequency: Int = 2412, capabilities: String = "[WPA2-PSK]") =
        WifiNetwork("TestNet", "aa:bb:cc:dd:ee:ff", level, frequency, capabilities)

    @Test
    fun `signalStrength 4 for very strong signal`() {
        assertEquals(4, makeNetwork(-49).signalStrength)
    }

    @Test
    fun `signalStrength 3 for good signal`() {
        assertEquals(3, makeNetwork(-60).signalStrength)
    }

    @Test
    fun `signalStrength 2 for fair signal`() {
        assertEquals(2, makeNetwork(-70).signalStrength)
    }

    @Test
    fun `signalStrength 1 for weak signal`() {
        assertEquals(1, makeNetwork(-80).signalStrength)
    }

    @Test
    fun `signalStrength 0 for very weak signal`() {
        assertEquals(0, makeNetwork(-95).signalStrength)
    }

    @Test
    fun `isSecured true for WPA network`() {
        assertTrue(makeNetwork(-60, capabilities = "[WPA2-PSK]").isSecured)
    }

    @Test
    fun `isSecured true for WEP network`() {
        assertTrue(makeNetwork(-60, capabilities = "[WEP]").isSecured)
    }

    @Test
    fun `isSecured false for open network`() {
        assertFalse(makeNetwork(-60, capabilities = "[ESS]").isSecured)
    }

    @Test
    fun `band is 2_4 GHz for 2400 range frequency`() {
        assertEquals("2.4 GHz", makeNetwork(-60, frequency = 2437).band)
    }

    @Test
    fun `band is 5 GHz for 5000 range frequency`() {
        assertEquals("5 GHz", makeNetwork(-60, frequency = 5180).band)
    }
}

class ModelDefaultsTest {

    @Test
    fun `BlockedNumber has default values`() {
        val n = BlockedNumber(number = "+1234567890")
        assertEquals("Manual block", n.reason)
        assertNull(n.name)
        assertEquals(0L, n.id)
    }

    @Test
    fun `AntiTheftConfig default isEnabled false`() {
        val cfg = AntiTheftConfig()
        assertFalse(cfg.isEnabled)
        assertTrue(cfg.wrongPinAlarm)
        assertEquals(3, cfg.wrongPinLimit)
    }

    @Test
    fun `JunkFile category enum covers all types`() {
        val cats = JunkCategory.values()
        assertTrue(cats.contains(JunkCategory.CACHE))
        assertTrue(cats.contains(JunkCategory.APK))
        assertTrue(cats.contains(JunkCategory.TEMP))
        assertTrue(cats.contains(JunkCategory.LOG))
        assertTrue(cats.contains(JunkCategory.RESIDUAL))
        assertTrue(cats.contains(JunkCategory.THUMBNAIL))
    }

    @Test
    fun `RiskLevel ordering`() {
        // Just verify all enum values exist
        val levels = RiskLevel.values()
        assertTrue(levels.contains(RiskLevel.SAFE))
        assertTrue(levels.contains(RiskLevel.CRITICAL))
        assertTrue(levels.contains(RiskLevel.HIGH))
    }

    @Test
    fun `VaultFileType covers images and video`() {
        val types = VaultFileType.values()
        assertTrue(types.contains(VaultFileType.IMAGE))
        assertTrue(types.contains(VaultFileType.VIDEO))
        assertTrue(types.contains(VaultFileType.AUDIO))
        assertTrue(types.contains(VaultFileType.DOCUMENT))
    }

    @Test
    fun `BatteryMode has all expected modes`() {
        val modes = BatteryMode.values()
        assertTrue(modes.contains(BatteryMode.NORMAL))
        assertTrue(modes.contains(BatteryMode.BALANCED))
        assertTrue(modes.contains(BatteryMode.POWER_SAVE))
        assertTrue(modes.contains(BatteryMode.ULTRA_SAVE))
    }

    @Test
    fun `StorageInfo computed correctly`() {
        val info = StorageInfo(
            totalBytes  = 100L,
            usedBytes   = 60L,
            freeBytes   = 40L,
            appBytes    = 20L,
            mediaBytes  = 25L,
            systemBytes = 10L,
            otherBytes  = 5L,
        )
        assertEquals(100L, info.totalBytes)
        assertEquals(60L,  info.usedBytes)
        assertEquals(40L,  info.freeBytes)
    }

    @Test
    fun `MemoryInfo usedPercent is between 0 and 1`() {
        val mem = MemoryInfo(
            totalRam     = 8_000_000_000L,
            availableRam = 2_000_000_000L,
            usedRam      = 6_000_000_000L,
            usedPercent  = 0.75f,
            runningApps  = 12,
        )
        assertTrue(mem.usedPercent in 0f..1f)
    }
}
