package com.phonemaster.ultra.ui.screens.dataUsage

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.domain.model.AppDataUsage
import com.phonemaster.ultra.core.domain.repository.DataUsageRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class DataUsageState(
    val apps: List<AppDataUsage> = emptyList(),
    val totalRx: Long = 0L,
    val totalTx: Long = 0L,
    val isLoading: Boolean = true,
)

class DataUsageViewModel(private val repo: DataUsageRepository) : ViewModel() {
    private val _state = MutableStateFlow(DataUsageState())
    val state: StateFlow<DataUsageState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val apps = repo.getAppDataUsage()
                val (rx, tx) = repo.getTotalDataUsage()
                _state.update { it.copy(apps = apps, totalRx = rx, totalTx = tx, isLoading = false) }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }
}

@Composable
fun DataUsageScreen(onBack: () -> Unit, viewModel: DataUsageViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Data Usage", onBack = onBack)
        if (state.isLoading) { LoadingScreen(); return@Column }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                // Summary card
                PmCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        DataStat("Download", FormatUtils.formatBytes(state.totalRx), Icons.Default.Download, colors.accentGreen)
                        DataStat("Upload",   FormatUtils.formatBytes(state.totalTx), Icons.Default.Upload,   colors.primary)
                        DataStat("Total",    FormatUtils.formatBytes(state.totalRx + state.totalTx), Icons.Default.DataUsage, colors.accent)
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionHeader("Per-App Data Usage")
                Spacer(Modifier.height(8.dp))
            }
            items(state.apps, key = { it.packageName }) { app ->
                DataUsageItem(app)
            }
        }
    }
}

@Composable
private fun DataStat(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color) {
    val colors = PhoneMasterTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, style = PhoneMasterTheme.typography.labelMedium, color = colors.textPrimary)
        Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

@Composable
private fun DataUsageItem(app: AppDataUsage) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Text(app.appName.firstOrNull()?.uppercase() ?: "?", color = colors.accent, style = PhoneMasterTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(app.appName, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                Text("↓ ${FormatUtils.formatBytes(app.rxBytes)}  ↑ ${FormatUtils.formatBytes(app.txBytes)}", style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
            }
            Text(FormatUtils.formatBytes(app.totalBytes), style = PhoneMasterTheme.typography.labelMedium, color = colors.accent)
        }
    }
}
