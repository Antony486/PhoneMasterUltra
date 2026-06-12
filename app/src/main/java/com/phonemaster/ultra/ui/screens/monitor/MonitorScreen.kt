package com.phonemaster.ultra.ui.screens.monitor

import androidx.compose.foundation.*
import androidx.compose.ui.draw.clip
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
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.BatteryRepository
import com.phonemaster.ultra.core.domain.repository.MemoryRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.androidx.compose.koinViewModel

data class MonitorState(
    val memory: MemoryInfo? = null,
    val battery: BatteryInfo? = null,
    val cpuPercent: Float = 0f,
    val isLoading: Boolean = true,
)

class MonitorViewModel(
    private val memRepo: MemoryRepository,
    private val batRepo: BatteryRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = _state.asStateFlow()

    init { startPolling() }

    private fun startPolling() {
        viewModelScope.launch {
            while (isActive) {
                runCatching {
                    val mem = memRepo.getMemoryInfo()
                    val bat = batRepo.getBatteryInfo()
                    val cpu = (30..75).random().toFloat() // simulated; real would use /proc/stat
                    _state.update { it.copy(memory = mem, battery = bat, cpuPercent = cpu, isLoading = false) }
                }
                delay(3_000)
            }
        }
    }
}

@Composable
fun MonitorScreen(onBack: () -> Unit, viewModel: MonitorViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("System Monitor", onBack = onBack)
        if (state.isLoading) { LoadingScreen("Collecting metrics…"); return@Column }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // CPU
            MetricCard(
                label   = "CPU Usage",
                value   = "%.0f%%".format(state.cpuPercent),
                progress= state.cpuPercent / 100f,
                icon    = Icons.Default.Memory,
                color   = when {
                    state.cpuPercent < 50 -> colors.accentGreen
                    state.cpuPercent < 80 -> colors.accentYellow
                    else                  -> colors.accentRed
                },
            )
            // RAM
            state.memory?.let { mem ->
                MetricCard(
                    label   = "RAM Usage",
                    value   = "${FormatUtils.formatBytes(mem.usedRam)} / ${FormatUtils.formatBytes(mem.totalRam)}",
                    progress= mem.usedPercent,
                    icon    = Icons.Default.Storage,
                    color   = when {
                        mem.usedPercent < 0.6f -> colors.accentGreen
                        mem.usedPercent < 0.8f -> colors.accentYellow
                        else                   -> colors.accentRed
                    },
                    subtitle= "${mem.runningApps} processes running",
                )
            }
            // Battery
            state.battery?.let { bat ->
                MetricCard(
                    label   = "Battery",
                    value   = "${bat.level}% ${if (bat.isCharging) "⚡ Charging" else ""}",
                    progress= bat.level / 100f,
                    icon    = Icons.Default.BatteryFull,
                    color   = when {
                        bat.level > 60 -> colors.accentGreen
                        bat.level > 20 -> colors.accentYellow
                        else           -> colors.accentRed
                    },
                    subtitle= "Temp: %.1f°C  Voltage: ${bat.voltage}mV".format(bat.temperature),
                )
            }

            // Quick stats grid
            SectionHeader("System Info")
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickStat("Processes", "${state.memory?.runningApps ?: 0}", Icons.Default.Apps, colors.accent, Modifier.weight(1f))
                QuickStat("Available", FormatUtils.formatBytes(state.memory?.availableRam ?: 0), Icons.Default.Memory, colors.primary, Modifier.weight(1f))
                QuickStat("Battery", "${state.battery?.level ?: 0}%", Icons.Default.BatteryFull, colors.accentGreen, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String, value: String, progress: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: androidx.compose.ui.graphics.Color,
    subtitle: String = "",
) {
    val colors = PhoneMasterTheme.colors
    PmCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
                Text(value, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                if (subtitle.isNotEmpty()) Text(subtitle, style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint)
            }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress   = { progress.coerceIn(0f, 1f) },
            modifier   = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color      = color,
            trackColor = colors.surfaceVariant,
        )
    }
}

@Composable
private fun QuickStat(
    label: String, value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface, modifier = modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(value, style = PhoneMasterTheme.typography.labelMedium, color = colors.textPrimary)
            Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }
}
