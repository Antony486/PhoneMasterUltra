package com.phonemaster.ultra.ui.screens.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.*
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.navigation.Screen
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// ─── ViewModel ────────────────────────────────────────────────────────────────
data class HomeState(
    val batteryLevel: Int = 0,
    val ramUsedPercent: Float = 0f,
    val storageUsedPercent: Float = 0f,
    val isCharging: Boolean = false,
    val isLoading: Boolean = true,
)

class HomeViewModel(
    private val batteryRepo: BatteryRepository,
    private val memoryRepo: MemoryRepository,
    private val storageRepo: StorageRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init { loadData() }

    fun loadData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val battery = batteryRepo.getBatteryInfo()
                val memory  = memoryRepo.getMemoryInfo()
                val storage = storageRepo.getStorageInfo()
                _state.update {
                    it.copy(
                        batteryLevel       = battery.level,
                        isCharging         = battery.isCharging,
                        ramUsedPercent     = memory.usedPercent,
                        storageUsedPercent = if (storage.totalBytes > 0)
                            storage.usedBytes.toFloat() / storage.totalBytes else 0f,
                        isLoading          = false,
                    )
                }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }
}

// ─── Feature definition ───────────────────────────────────────────────────────
data class Feature(
    val icon: ImageVector,
    val label: String,
    val route: String,
    val color: Color,
    val badge: String? = null,
)

@Composable
private fun featureList(): List<Feature> {
    val c = PhoneMasterTheme.colors
    return listOf(
        Feature(Icons.Default.Lock,             "App Lock",       Screen.AppLock.route,     c.primary),
        Feature(Icons.Default.CleaningServices, "Junk Cleaner",   Screen.Cleaner.route,     c.accentGreen),
        Feature(Icons.Default.BatteryFull,      "Battery",        Screen.Battery.route,     c.accentYellow),
        Feature(Icons.Default.Storage,          "Storage",        Screen.Storage.route,     c.accent),
        Feature(Icons.Default.RocketLaunch,     "Booster",        Screen.Booster.route,     c.accentOrange),
        Feature(Icons.Default.VpnLock,          "Privacy Vault",  Screen.Privacy.route,     c.primary),
        Feature(Icons.Default.PhoneMissed,      "Call Blocker",   Screen.CallBlocker.route, c.accentRed),
        Feature(Icons.Default.Wifi,             "WiFi Analyzer",  Screen.Wifi.route,        c.accent),
        Feature(Icons.Default.DataUsage,        "Data Usage",     Screen.DataUsage.route,   c.accentGreen),
        Feature(Icons.Default.Apps,             "App Manager",    Screen.AppManager.route,  c.accentOrange),
        Feature(Icons.Default.Timer,            "Screen Time",    Screen.ScreenTime.route,  c.accentYellow),
        Feature(Icons.Default.Security,         "Security",       Screen.Security.route,    c.primary),
        Feature(Icons.Default.PersonOff,        "Anti-Theft",     Screen.AntiTheft.route,   c.accentRed),
        Feature(Icons.Default.Monitor,          "Monitor",        Screen.Monitor.route,     c.accent),
        Feature(Icons.Default.Settings,         "Settings",       Screen.Settings.route,    c.textSecondary),
    )
}

// ─── Screen ───────────────────────────────────────────────────────────────────
@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state   by viewModel.state.collectAsState()
    val colors  = PhoneMasterTheme.colors
    val features = featureList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Phone Master", style = PhoneMasterTheme.typography.headlineMedium, color = colors.textPrimary)
                Text("Ultra", style = PhoneMasterTheme.typography.headlineSmall, color = colors.primary)
            }
            IconButton(onClick = { onNavigate(Screen.Settings.route) }) {
                Icon(Icons.Default.Settings, "Settings", tint = colors.textSecondary)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Status Cards Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatusMiniCard(
                    modifier = Modifier.weight(1f),
                    icon     = if (state.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                    label    = "Battery",
                    value    = "${state.batteryLevel}%",
                    color    = when {
                        state.batteryLevel > 60 -> colors.accentGreen
                        state.batteryLevel > 20 -> colors.accentYellow
                        else                    -> colors.accentRed
                    },
                    onClick  = { onNavigate(Screen.Battery.route) },
                )
                StatusMiniCard(
                    modifier = Modifier.weight(1f),
                    icon     = Icons.Default.Memory,
                    label    = "RAM",
                    value    = FormatUtils.formatPercent(state.ramUsedPercent),
                    color    = when {
                        state.ramUsedPercent < 0.6f -> colors.accentGreen
                        state.ramUsedPercent < 0.8f -> colors.accentYellow
                        else                        -> colors.accentRed
                    },
                    onClick  = { onNavigate(Screen.Booster.route) },
                )
                StatusMiniCard(
                    modifier = Modifier.weight(1f),
                    icon     = Icons.Default.Storage,
                    label    = "Storage",
                    value    = FormatUtils.formatPercent(state.storageUsedPercent),
                    color    = when {
                        state.storageUsedPercent < 0.7f -> colors.accentGreen
                        state.storageUsedPercent < 0.9f -> colors.accentYellow
                        else                            -> colors.accentRed
                    },
                    onClick  = { onNavigate(Screen.Storage.route) },
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionHeader("Features")
            Spacer(Modifier.height(12.dp))

            // Features grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 2000.dp),
                userScrollEnabled = false,
            ) {
                items(features) { feature ->
                    FeatureCard(
                        icon    = feature.icon,
                        label   = feature.label,
                        iconTint= feature.color,
                        onClick = { onNavigate(feature.route) },
                        badge   = feature.badge,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusMiniCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit,
) {
    val colors = PhoneMasterTheme.colors
    Surface(
        modifier = modifier,
        shape    = RoundedCornerShape(14.dp),
        color    = colors.surface,
        onClick  = onClick,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(value, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
            Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }
}
