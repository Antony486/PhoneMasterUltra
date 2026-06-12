package com.phonemaster.ultra.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.phonemaster.ultra.core.domain.model.AntiTheftConfig
import com.phonemaster.ultra.core.domain.model.BatteryMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "phone_master_prefs")

class PreferencesManager(private val context: Context) {

    // ─── Keys ─────────────────────────────────────────────────────────────────
    private object Keys {
        val PIN_HASH          = stringPreferencesKey("pin_hash")
        val PIN_SET           = booleanPreferencesKey("pin_set")
        val APP_LOCK_ENABLED  = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val DARK_THEME        = booleanPreferencesKey("dark_theme")
        val BATTERY_MODE      = stringPreferencesKey("battery_mode")
        val ANTI_THEFT_ENABLED         = booleanPreferencesKey("anti_theft_enabled")
        val ANTI_THEFT_WRONG_PIN_ALARM = booleanPreferencesKey("anti_theft_wrong_pin_alarm")
        val ANTI_THEFT_WRONG_LIMIT     = intPreferencesKey("anti_theft_wrong_limit")
        val ANTI_THEFT_FAKE_POWEROFF   = booleanPreferencesKey("anti_theft_fake_poweroff")
        val ANTI_THEFT_SELFIE          = booleanPreferencesKey("anti_theft_selfie")
        val ANTI_THEFT_EMAIL           = stringPreferencesKey("anti_theft_email")
        val DEVICE_ADMIN_ACTIVE        = booleanPreferencesKey("device_admin_active")
        val FOREGROUND_SERVICE_ENABLED = booleanPreferencesKey("foreground_service_enabled")
        val WRONG_PIN_COUNT            = intPreferencesKey("wrong_pin_count")
        val VAULT_PIN_HASH             = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SET              = booleanPreferencesKey("vault_pin_set")
    }

    // ─── PIN ──────────────────────────────────────────────────────────────────
    suspend fun savePin(hash: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_SET] = true
        }
    }

    val pinHash: Flow<String?> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.PIN_HASH] }

    val isPinSet: Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.PIN_SET] ?: false }

    suspend fun incrementWrongPinCount(): Int {
        var newCount = 0
        context.dataStore.edit { prefs ->
            newCount = (prefs[Keys.WRONG_PIN_COUNT] ?: 0) + 1
            prefs[Keys.WRONG_PIN_COUNT] = newCount
        }
        return newCount
    }

    suspend fun resetWrongPinCount() {
        context.dataStore.edit { prefs -> prefs[Keys.WRONG_PIN_COUNT] = 0 }
    }

    // ─── App Lock ─────────────────────────────────────────────────────────────
    val isAppLockEnabled: Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.APP_LOCK_ENABLED] ?: false }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    val isBiometricEnabled: Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.BIOMETRIC_ENABLED] ?: false }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    // ─── Battery ──────────────────────────────────────────────────────────────
    val batteryMode: Flow<BatteryMode> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { BatteryMode.valueOf(it[Keys.BATTERY_MODE] ?: BatteryMode.NORMAL.name) }

    suspend fun setBatteryMode(mode: BatteryMode) {
        context.dataStore.edit { it[Keys.BATTERY_MODE] = mode.name }
    }

    // ─── Anti-Theft ───────────────────────────────────────────────────────────
    val antiTheftConfig: Flow<AntiTheftConfig> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            AntiTheftConfig(
                isEnabled        = prefs[Keys.ANTI_THEFT_ENABLED] ?: false,
                wrongPinAlarm    = prefs[Keys.ANTI_THEFT_WRONG_PIN_ALARM] ?: true,
                wrongPinLimit    = prefs[Keys.ANTI_THEFT_WRONG_LIMIT] ?: 3,
                fakePoweroff     = prefs[Keys.ANTI_THEFT_FAKE_POWEROFF] ?: false,
                takeSelfieOnWrongPin = prefs[Keys.ANTI_THEFT_SELFIE] ?: false,
                trustedEmail     = prefs[Keys.ANTI_THEFT_EMAIL] ?: "",
            )
        }

    suspend fun saveAntiTheftConfig(config: AntiTheftConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ANTI_THEFT_ENABLED]         = config.isEnabled
            prefs[Keys.ANTI_THEFT_WRONG_PIN_ALARM] = config.wrongPinAlarm
            prefs[Keys.ANTI_THEFT_WRONG_LIMIT]     = config.wrongPinLimit
            prefs[Keys.ANTI_THEFT_FAKE_POWEROFF]   = config.fakePoweroff
            prefs[Keys.ANTI_THEFT_SELFIE]           = config.takeSelfieOnWrongPin
            prefs[Keys.ANTI_THEFT_EMAIL]            = config.trustedEmail
        }
    }

    // ─── Device Admin ─────────────────────────────────────────────────────────
    val isDeviceAdminActive: Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.DEVICE_ADMIN_ACTIVE] ?: false }

    suspend fun setDeviceAdminActive(active: Boolean) {
        context.dataStore.edit { it[Keys.DEVICE_ADMIN_ACTIVE] = active }
    }

    // ─── Theme ────────────────────────────────────────────────────────────────
    val isDarkTheme: Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.DARK_THEME] ?: true }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    // ─── Vault PIN ────────────────────────────────────────────────────────────
    suspend fun saveVaultPin(hash: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VAULT_PIN_HASH] = hash
            prefs[Keys.VAULT_PIN_SET] = true
        }
    }

    val vaultPinHash: Flow<String?> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.VAULT_PIN_HASH] }

    val isVaultPinSet: Flow<Boolean> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.VAULT_PIN_SET] ?: false }
}
