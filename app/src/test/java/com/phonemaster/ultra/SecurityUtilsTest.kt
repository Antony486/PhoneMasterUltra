package com.phonemaster.ultra

import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.core.utils.SecurityUtils
import org.junit.Assert.*
import org.junit.Test

class SecurityUtilsTest {

    @Test
    fun `hashPin returns non-empty string`() {
        val hash = SecurityUtils.hashPin("1234")
        assertTrue(hash.isNotEmpty())
    }

    @Test
    fun `hashPin result contains salt separator`() {
        val hash = SecurityUtils.hashPin("1234")
        assertTrue(hash.contains(":"))
    }

    @Test
    fun `verifyPin returns true for correct PIN`() {
        val hash = SecurityUtils.hashPin("5678")
        assertTrue(SecurityUtils.verifyPin("5678", hash))
    }

    @Test
    fun `verifyPin returns false for wrong PIN`() {
        val hash = SecurityUtils.hashPin("5678")
        assertFalse(SecurityUtils.verifyPin("1111", hash))
    }

    @Test
    fun `same PIN produces different hashes due to random salt`() {
        val hash1 = SecurityUtils.hashPin("1234")
        val hash2 = SecurityUtils.hashPin("1234")
        assertNotEquals(hash1, hash2)
    }

    @Test
    fun `both hashes verify correctly with the same PIN`() {
        val hash1 = SecurityUtils.hashPin("1234")
        val hash2 = SecurityUtils.hashPin("1234")
        assertTrue(SecurityUtils.verifyPin("1234", hash1))
        assertTrue(SecurityUtils.verifyPin("1234", hash2))
    }

    @Test
    fun `normalizePhonenumber strips spaces and dashes`() {
        val result = SecurityUtils.normalizePhonenumber("+1 (555) 123-4567")
        assertEquals("+15551234567", result)
    }

    @Test
    fun `normalizePhonenumber keeps plus sign`() {
        val result = SecurityUtils.normalizePhonenumber("+254712345678")
        assertEquals("+254712345678", result)
    }

    @Test
    fun `verifyPin returns false for empty hash`() {
        assertFalse(SecurityUtils.verifyPin("1234", ""))
    }

    @Test
    fun `verifyPin returns false for malformed hash`() {
        assertFalse(SecurityUtils.verifyPin("1234", "notahash"))
    }
}

class FormatUtilsTest {

    @Test
    fun `formatBytes returns B for small sizes`() {
        assertEquals("512 B", FormatUtils.formatBytes(512))
    }

    @Test
    fun `formatBytes returns KB for kilobyte range`() {
        val result = FormatUtils.formatBytes(1024)
        assertTrue(result.contains("KB"))
    }

    @Test
    fun `formatBytes returns MB for megabyte range`() {
        val result = FormatUtils.formatBytes(1024L * 1024)
        assertTrue(result.contains("MB"))
    }

    @Test
    fun `formatBytes returns GB for gigabyte range`() {
        val result = FormatUtils.formatBytes(1024L * 1024 * 1024)
        assertTrue(result.contains("GB"))
    }

    @Test
    fun `formatDuration returns seconds for short times`() {
        val result = FormatUtils.formatDuration(5_000)
        assertEquals("5s", result)
    }

    @Test
    fun `formatDuration returns minutes`() {
        val result = FormatUtils.formatDuration(90_000)
        assertEquals("1m", result)
    }

    @Test
    fun `formatDuration returns hours and minutes`() {
        val result = FormatUtils.formatDuration(3_690_000)
        assertEquals("1h 1m", result)
    }

    @Test
    fun `formatPercent returns correct format`() {
        assertEquals("75%", FormatUtils.formatPercent(0.75f))
    }

    @Test
    fun `formatPercent rounds correctly`() {
        assertEquals("33%", FormatUtils.formatPercent(0.334f))
    }
}
