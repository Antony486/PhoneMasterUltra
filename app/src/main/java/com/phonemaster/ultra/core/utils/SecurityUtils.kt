package com.phonemaster.ultra.core.utils

import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object SecurityUtils {

    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH = 32

    fun hashPin(pin: String, salt: String? = null): String {
        val actualSalt = salt ?: generateSalt()
        val combined = "$pin:$actualSalt"
        var hash = combined.toByteArray()
        repeat(ITERATIONS) {
            val digest = MessageDigest.getInstance("SHA-256")
            hash = digest.digest(hash)
        }
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        return "$actualSalt:$hashB64"
    }

    fun verifyPin(pin: String, stored: String): Boolean {
        return try {
            val parts = stored.split(":")
            if (parts.size < 2) return false
            val salt = parts[0]
            val newHash = hashPin(pin, salt)
            constantTimeEquals(newHash, stored)
        } catch (e: Exception) {
            false
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].code xor b[i].code)
        }
        return result == 0
    }

    private fun generateSalt(): String {
        val random = SecureRandom()
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun normalizePhonenumber(number: String): String {
        return number.replace(Regex("[^0-9+]"), "")
    }
}

object FormatUtils {
    fun formatBytes(bytes: Long): String = when {
        bytes < 1024            -> "$bytes B"
        bytes < 1024 * 1024     -> "%.1f KB".format(bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
        else                    -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
    }

    fun formatDuration(ms: Long): String {
        val seconds = ms / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24
        return when {
            days > 0    -> "${days}d ${hours % 24}h"
            hours > 0   -> "${hours}h ${minutes % 60}m"
            minutes > 0 -> "${minutes}m"
            else        -> "${seconds}s"
        }
    }

    fun formatPercent(value: Float): String = "%.0f%%".format(value * 100)
}
