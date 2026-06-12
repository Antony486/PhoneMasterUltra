package com.phonemaster.ultra.ui.screens.wifi

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import com.phonemaster.ultra.core.domain.repository.WifiRepository
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class WifiState(
    val networks: List<WifiNetwork> = emptyList(),
    val connected: WifiNetwork? = null,
    val isScanning: Boolean = false,
)

class WifiViewModel(private val repo: WifiRepository) : ViewModel() {
    private val _state = MutableStateFlow(WifiState())
    val state: StateFlow<WifiState> = _state.asStateFlow()

    init { scan() }

    fun scan() {
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true) }
            runCatching {
                val networks   = repo.scanNetworks()
                val connected  = repo.getConnectedNetwork()
                _state.update { it.copy(networks = networks, connected = connected, isScanning = false) }
            }.onFailure { _state.update { s -> s.copy(isScanning = false) } }
        }
    }
}

@Composable
fun WifiAnalyzerScreen(onBack: () -> Unit, viewModel: WifiViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("WiFi Analyzer", onBack = onBack, actions = {
            IconButton(onClick = { viewModel.scan() }) {
                Icon(Icons.Default.Refresh, "Scan", tint = if (state.isScanning) colors.primary else colors.textPrimary)
            }
        })

        if (state.isScanning && state.networks.isEmpty()) { LoadingScreen("Scanning networks…"); return@Column }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.connected?.let { net ->
                item {
                    SectionHeader("Connected")
                    Spacer(Modifier.height(8.dp))
                    WifiNetworkCard(net, isConnected = true)
                    Spacer(Modifier.height(12.dp))
                    SectionHeader("Nearby Networks (${state.networks.size})")
                    Spacer(Modifier.height(8.dp))
                }
            }
            items(state.networks, key = { it.bssid }) { network ->
                WifiNetworkCard(network)
            }
        }
    }
}

@Composable
private fun WifiNetworkCard(network: WifiNetwork, isConnected: Boolean = false) {
    val colors = PhoneMasterTheme.colors
    val signalColor = when (network.signalStrength) {
        4    -> colors.accentGreen
        3    -> colors.accentGreen.copy(alpha = 0.7f)
        2    -> colors.accentYellow
        1    -> colors.accentOrange
        else -> colors.accentRed
    }
    Surface(
        shape  = RoundedCornerShape(14.dp),
        color  = if (isConnected) colors.accentGreen.copy(alpha = 0.1f) else colors.surface,
        border = if (isConnected) BorderStroke(1.dp, colors.accentGreen) else null,
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Wifi, null, tint = signalColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(network.ssid.ifEmpty { "Hidden Network" }, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(network.bssid, style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint)
                }
                if (isConnected) Surface(shape = RoundedCornerShape(4.dp), color = colors.accentGreen.copy(alpha = 0.2f)) {
                    Text("Connected", style = PhoneMasterTheme.typography.labelSmall, color = colors.accentGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WifiDetail("Signal", "${network.level} dBm")
                WifiDetail("Band",   network.band)
                WifiDetail("Freq",   "${network.frequency} MHz")
                WifiDetail("Security", if (network.isSecured) "Secured" else "Open")
            }
        }
    }
}

@Composable
private fun WifiDetail(label: String, value: String) {
    val colors = PhoneMasterTheme.colors
    Column {
        Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
        Text(value, style = PhoneMasterTheme.typography.labelMedium, color = colors.textPrimary)
    }
}
