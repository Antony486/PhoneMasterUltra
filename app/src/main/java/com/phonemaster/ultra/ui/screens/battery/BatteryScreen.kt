package com.phonemaster.ultra.ui.screens.battery

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.BatteryRepository
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// ─── ViewModel ────────────────────────────────────────────────────────────────
data class BatteryUiState(
    val info: BatteryInfo? = null,
    val mode: BatteryMode = BatteryMode.NORMAL,
    val isLoading: Boolean = true,
)

class BatteryViewModel(
    private val repo: BatteryRepository,
    private val prefs: PreferencesManager,
) : ViewModel() {

    private val _state = MutableStateFlow(BatteryUiState())
    val state: StateFlow<BatteryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.batteryMode.collect { mode -> _state.update { it.copy(mode = mode) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val info = repo.getBatteryInfo()
                _state.update { it.copy(info = info, isLoading = false) }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }

    fun setMode(mode: BatteryMode) {
        viewModelScope.launch {
            prefs.setBatteryMode(mode)
            _state.update { it.copy(mode = mode) }
        }
    }
}

// ─── Screen ───────────────────────────────────────────────────────────────────
@Composable
fun BatteryScreen(
    onBack: () -> Unit,
    viewModel: BatteryViewModel = koinViewModel(),
) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Battery", onBack = onBack)

        if (state.isLoading) { LoadingScreen(); return@Column }

        val info = state.info ?: return@Column

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            // Big battery circle
            val battColor = when {
                info.level > 60 -> colors.accentGreen
                info.level > 20 -> colors.accentYellow
                else            -> colors.accentRed
            }
            PmCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgress(
                        progress = info.level / 100f,
                        size = 140.dp,
                        color = battColor,
                        label = if (info.isCharging) "Charging" else "Battery",
                        value = "${info.level}%",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BattStat("Temperature", "%.1f °C".format(info.temperature), Icons.Default.Thermostat)
                        BattStat("Voltage", "${info.voltage} mV", Icons.Default.ElectricBolt)
                        BattStat("Health", info.health, Icons.Default.FavoriteBorder)
                        if (!info.isCharging && info.estimatedHoursRemaining > 0)
                            BattStat("Est. Remaining", "%.1fh".format(info.estimatedHoursRemaining), Icons.Default.Schedule)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("Power Mode")
            Spacer(Modifier.height(12.dp))

            // Mode cards
            val modes = listOf(
                Triple(BatteryMode.NORMAL,    "Normal",     "Balanced performance and battery life"),
                Triple(BatteryMode.BALANCED,  "Balanced",   "Optimized for everyday usage"),
                Triple(BatteryMode.POWER_SAVE,"Power Save", "Extends battery by limiting performance"),
                Triple(BatteryMode.ULTRA_SAVE,"Ultra Save", "Maximum battery life, minimal features"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modes.forEach { (mode, label, desc) ->
                    ModeCard(
                        label    = label,
                        desc     = desc,
                        selected = state.mode == mode,
                        color    = when (mode) {
                            BatteryMode.NORMAL    -> colors.accent
                            BatteryMode.BALANCED  -> colors.accentGreen
                            BatteryMode.POWER_SAVE-> colors.accentYellow
                            BatteryMode.ULTRA_SAVE-> colors.accentRed
                        },
                        onClick  = { viewModel.setMode(mode) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BattStat(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val colors = PhoneMasterTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        Column {
            Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
            Text(value, style = PhoneMasterTheme.typography.labelMedium, color = colors.textPrimary)
        }
    }
}

@Composable
private fun ModeCard(label: String, desc: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) color.copy(alpha = 0.15f) else colors.surface,
        border = if (selected) BorderStroke(1.5.dp, color) else null,
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = PhoneMasterTheme.typography.titleSmall, color = if (selected) color else colors.textPrimary)
                Text(desc, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            }
            if (selected) Icon(Icons.Default.CheckCircle, null, tint = color, modifier = Modifier.size(20.dp))
        }
    }
}
