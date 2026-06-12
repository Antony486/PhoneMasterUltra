package com.phonemaster.ultra.ui.screens.booster

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.MemoryRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

enum class BoosterPhase { IDLE, BOOSTING, DONE }

data class BoosterState(
    val phase: BoosterPhase = BoosterPhase.IDLE,
    val memoryInfo: MemoryInfo? = null,
    val processes: List<RunningProcess> = emptyList(),
    val freedBytes: Long = 0L,
    val isLoading: Boolean = true,
)

class BoosterViewModel(private val repo: MemoryRepository) : ViewModel() {
    private val _state = MutableStateFlow(BoosterState())
    val state: StateFlow<BoosterState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val mem  = repo.getMemoryInfo()
                val procs = repo.getRunningProcesses()
                _state.update { it.copy(memoryInfo = mem, processes = procs, isLoading = false) }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }

    fun boost() {
        viewModelScope.launch {
            _state.update { it.copy(phase = BoosterPhase.BOOSTING) }
            val freed = repo.boostMemory()
            load()
            _state.update { it.copy(phase = BoosterPhase.DONE, freedBytes = freed) }
        }
    }

    fun killProcess(pkg: String) {
        viewModelScope.launch { repo.killProcess(pkg); load() }
    }

    fun reset() = _state.update { it.copy(phase = BoosterPhase.IDLE, freedBytes = 0L) }
}

@Composable
fun BoosterScreen(onBack: () -> Unit, viewModel: BoosterViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("RAM Booster", onBack = onBack)

        if (state.isLoading) { LoadingScreen(); return@Column }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            val mem = state.memoryInfo
            if (mem != null) {
                PmCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgress(
                            progress = mem.usedPercent,
                            color    = when {
                                mem.usedPercent < 0.6f -> colors.accentGreen
                                mem.usedPercent < 0.8f -> colors.accentYellow
                                else                   -> colors.accentRed
                            },
                            size  = 130.dp, label = "RAM Used",
                            value = FormatUtils.formatPercent(mem.usedPercent),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RamStat("Total",     FormatUtils.formatBytes(mem.totalRam))
                            RamStat("Used",      FormatUtils.formatBytes(mem.usedRam))
                            RamStat("Free",      FormatUtils.formatBytes(mem.availableRam))
                            RamStat("Processes", mem.runningApps.toString())
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            when (state.phase) {
                BoosterPhase.IDLE -> {
                    BoostButton { viewModel.boost() }
                }
                BoosterPhase.BOOSTING -> {
                    val inf = rememberInfiniteTransition(label = "spin")
                    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1000)), label = "angle")
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.RocketLaunch, null, tint = colors.accentOrange,
                                modifier = Modifier.size(64.dp).rotate(angle))
                            Spacer(Modifier.height(12.dp))
                            Text("Boosting…", color = colors.textPrimary, style = PhoneMasterTheme.typography.titleMedium)
                        }
                    }
                }
                BoosterPhase.DONE -> {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CheckCircle, null, tint = colors.accentGreen, modifier = Modifier.size(64.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Boost Complete!", color = colors.textPrimary, style = PhoneMasterTheme.typography.titleLarge)
                            Text("Freed ${FormatUtils.formatBytes(state.freedBytes)}", color = colors.accentGreen)
                            Spacer(Modifier.height(16.dp))
                            OutlinedButton(onClick = { viewModel.reset() }) { Text("Boost Again") }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader("Running Processes")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.processes.take(20).forEach { proc ->
                    ProcessItem(proc = proc, onKill = { viewModel.killProcess(proc.packageName) })
                }
            }
        }
    }
}

@Composable
private fun BoostButton(onClick: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(120.dp),
            shape    = CircleShape,
            colors   = ButtonDefaults.buttonColors(containerColor = colors.accentOrange),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.RocketLaunch, null, modifier = Modifier.size(32.dp))
                Text("BOOST", style = PhoneMasterTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RamStat(label: String, value: String) {
    val colors = PhoneMasterTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.width(70.dp))
        Text(value, style = PhoneMasterTheme.typography.labelSmall, color = colors.textPrimary)
    }
}

@Composable
private fun ProcessItem(proc: RunningProcess, onKill: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(10.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(proc.appName.firstOrNull()?.uppercase() ?: "?", color = colors.primary, style = PhoneMasterTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(proc.appName, style = PhoneMasterTheme.typography.bodySmall, color = colors.textPrimary, maxLines = 1)
                Text(FormatUtils.formatBytes(proc.memoryKb * 1024), style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
            }
            IconButton(onClick = onKill, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, "Kill", tint = colors.accentRed, modifier = Modifier.size(16.dp))
            }
        }
    }
}
