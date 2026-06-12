package com.phonemaster.ultra.ui.screens.antiTheft

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.admin.PhoneMasterDeviceAdminManager
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.domain.model.AntiTheftConfig
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

class AntiTheftViewModel(
    private val prefs: PreferencesManager,
    private val adminManager: PhoneMasterDeviceAdminManager,
) : ViewModel() {

    private val _config = MutableStateFlow(AntiTheftConfig())
    val config: StateFlow<AntiTheftConfig> = _config.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.antiTheftConfig.collect { cfg -> _config.value = cfg }
        }
    }

    fun save(update: AntiTheftConfig.() -> AntiTheftConfig) {
        viewModelScope.launch {
            val updated = _config.value.update()
            prefs.saveAntiTheftConfig(updated)
            _config.value = updated
        }
    }

    fun isAdminActive() = adminManager.isAdminActive
    fun getActivationIntent() = adminManager.getActivationIntent()
    fun lockScreen() = adminManager.lockScreen()
}

@Composable
fun AntiTheftScreen(onBack: () -> Unit, viewModel: AntiTheftViewModel = koinViewModel()) {
    val config by viewModel.config.collectAsState()
    val colors = PhoneMasterTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Anti-Theft", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            // Master toggle
            PmCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Anti-Theft Protection", style = PhoneMasterTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(if (config.isEnabled) "Active — device is protected" else "Disabled — enable for protection",
                            style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Switch(checked = config.isEnabled, onCheckedChange = { viewModel.save { copy(isEnabled = it) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.accentRed, checkedTrackColor = colors.accentRed.copy(alpha = 0.3f)))
                }
            }

            // Feature toggles
            AntiTheftToggle(
                title   = "Wrong PIN Alarm",
                desc    = "Sound alarm after ${config.wrongPinLimit} wrong PIN attempts",
                checked = config.wrongPinAlarm,
                enabled = config.isEnabled,
                onToggle= { viewModel.save { copy(wrongPinAlarm = it) } },
                icon    = Icons.Default.VolumeUp,
            )

            // Wrong PIN limit slider
            if (config.wrongPinAlarm) {
                PmCard {
                    Text("Wrong Attempt Limit: ${config.wrongPinLimit}", style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                    Slider(
                        value = config.wrongPinLimit.toFloat(),
                        onValueChange = { viewModel.save { copy(wrongPinLimit = it.toInt()) } },
                        valueRange = 1f..10f, steps = 8,
                        colors = SliderDefaults.colors(thumbColor = colors.accentRed, activeTrackColor = colors.accentRed),
                    )
                }
            }

            AntiTheftToggle(
                title   = "Take Selfie on Wrong PIN",
                desc    = "Captures a photo when wrong PIN is entered",
                checked = config.takeSelfieOnWrongPin,
                enabled = config.isEnabled,
                onToggle= { viewModel.save { copy(takeSelfieOnWrongPin = it) } },
                icon    = Icons.Default.CameraFront,
            )

            AntiTheftToggle(
                title   = "Fake Shutdown",
                desc    = "Screen goes dark but device stays active",
                checked = config.fakePoweroff,
                enabled = config.isEnabled,
                onToggle= { viewModel.save { copy(fakePoweroff = it) } },
                icon    = Icons.Default.PowerSettingsNew,
            )

            // Device admin
            Surface(
                shape  = RoundedCornerShape(14.dp),
                color  = if (viewModel.isAdminActive()) colors.accentGreen.copy(alpha = 0.1f) else colors.surface,
                border = if (viewModel.isAdminActive()) BorderStroke(1.dp, colors.accentGreen) else BorderStroke(1.dp, colors.divider),
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AdminPanelSettings, null,
                        tint = if (viewModel.isAdminActive()) colors.accentGreen else colors.textSecondary,
                        modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Device Admin", style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(if (viewModel.isAdminActive()) "App is protected from uninstall"
                             else "Activate to lock down the app",
                             style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (!viewModel.isAdminActive()) {
                        TextButton(onClick = {
                            context.startActivity(viewModel.getActivationIntent().apply {
                                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                            })
                        }) { Text("Activate", color = colors.accentOrange) }
                    } else {
                        Icon(Icons.Default.CheckCircle, null, tint = colors.accentGreen)
                    }
                }
            }

            // Lock screen now button
            if (viewModel.isAdminActive()) {
                Button(
                    onClick  = { viewModel.lockScreen() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = colors.accentRed),
                    shape    = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Default.Lock, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Lock Screen Now")
                }
            }
        }
    }
}

@Composable
private fun AntiTheftToggle(
    title: String, desc: String,
    checked: Boolean, enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(14.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (checked) colors.accentRed else colors.textSecondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                Text(desc, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Switch(
                checked = checked, onCheckedChange = onToggle, enabled = enabled,
                colors = SwitchDefaults.colors(checkedThumbColor = colors.accentRed, checkedTrackColor = colors.accentRed.copy(alpha = 0.3f)),
            )
        }
    }
}
