package com.phonemaster.ultra.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.admin.PhoneMasterDeviceAdminManager
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class SettingsState(
    val isDarkTheme: Boolean = true,
    val isBiometricEnabled: Boolean = false,
    val isAppLockEnabled: Boolean = false,
    val isForegroundServiceEnabled: Boolean = true,
    val isAdminActive: Boolean = false,
)

class SettingsViewModel(
    private val prefs: PreferencesManager,
    private val adminManager: PhoneMasterDeviceAdminManager,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                prefs.isDarkTheme,
                prefs.isBiometricEnabled,
                prefs.isAppLockEnabled,
            ) { dark, biometric, appLock ->
                _state.update {
                    it.copy(
                        isDarkTheme        = dark,
                        isBiometricEnabled = biometric,
                        isAppLockEnabled   = appLock,
                        isAdminActive      = adminManager.isAdminActive,
                    )
                }
            }.collect()
        }
    }

    fun setDarkTheme(v: Boolean) { viewModelScope.launch { prefs.setDarkTheme(v) } }
    fun setBiometric(v: Boolean) { viewModelScope.launch { prefs.setBiometricEnabled(v) } }
    fun setAppLock(v: Boolean)   { viewModelScope.launch { prefs.setAppLockEnabled(v) } }
    fun getAdminIntent()         = adminManager.getActivationIntent()
    fun isAdminActive()          = adminManager.isAdminActive
}

@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = koinViewModel()) {
    val state   by viewModel.state.collectAsState()
    val colors  = PhoneMasterTheme.colors
    val context = LocalContext.current

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Settings", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {

            SectionHeader("Appearance")
            SettingsToggle("Dark Theme", "Use dark color scheme", Icons.Default.DarkMode, state.isDarkTheme) {
                viewModel.setDarkTheme(it)
            }

            Spacer(Modifier.height(4.dp))
            SectionHeader("Security")
            SettingsToggle("App Lock", "Enable app locking feature", Icons.Default.Lock, state.isAppLockEnabled) {
                viewModel.setAppLock(it)
            }
            SettingsToggle("Biometric Unlock", "Use fingerprint to unlock", Icons.Default.Fingerprint, state.isBiometricEnabled) {
                viewModel.setBiometric(it)
            }

            Spacer(Modifier.height(4.dp))
            SectionHeader("Protection")
            SettingsAction(
                title = "Device Admin",
                desc  = if (state.isAdminActive) "Active — app protected" else "Inactive — tap to activate",
                icon  = Icons.Default.AdminPanelSettings,
                iconTint = if (state.isAdminActive) colors.accentGreen else colors.accentOrange,
                onClick = {
                    context.startActivity(viewModel.getAdminIntent().apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    })
                },
                trailing = {
                    if (state.isAdminActive) Icon(Icons.Default.CheckCircle, null, tint = colors.accentGreen, modifier = Modifier.size(20.dp))
                    else Icon(Icons.Default.ChevronRight, null, tint = colors.textHint)
                },
            )

            Spacer(Modifier.height(4.dp))
            SectionHeader("Phone Settings")
            // Quick shortcuts to Android settings
            SettingsAction("WiFi", "Manage wireless networks", Icons.Default.Wifi, onClick = {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Bluetooth", "Manage Bluetooth devices", Icons.Default.Bluetooth, onClick = {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Apps", "Manage installed apps", Icons.Default.Apps, onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Battery", "Battery usage settings", Icons.Default.BatteryFull, onClick = {
                context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Storage", "Device storage settings", Icons.Default.Storage, onClick = {
                context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Security", "Device security settings", Icons.Default.Security, onClick = {
                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Accessibility", "Accessibility services", Icons.Default.Accessibility, onClick = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Notifications", "Notification settings", Icons.Default.Notifications, onClick = {
                context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_SETTINGS").also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("Developer Options", "Android developer settings", Icons.Default.Code, onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })
            SettingsAction("All Settings", "Open Android Settings", Icons.Default.Settings, onClick = {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).also { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            })

            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Phone Master Ultra", style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("Version 1.0.0", style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Built with ❤ in Kotlin + Jetpack Compose", style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsToggle(
    title: String, desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean, onToggle: (Boolean) -> Unit,
) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = colors.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                Text(desc, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Switch(checked = checked, onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = colors.primary, checkedTrackColor = colors.primary.copy(alpha = 0.3f)))
        }
    }
}

@Composable
private fun SettingsAction(
    title: String, desc: String = "",
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color = PhoneMasterTheme.colors.primary,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit) = {
        Icon(Icons.Default.ChevronRight, null, tint = PhoneMasterTheme.colors.textHint)
    },
) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface, onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                if (desc.isNotEmpty()) Text(desc, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            }
            trailing()
        }
    }
}
