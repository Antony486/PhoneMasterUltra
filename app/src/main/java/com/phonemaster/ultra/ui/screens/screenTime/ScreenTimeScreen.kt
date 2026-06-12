package com.phonemaster.ultra.ui.screens.screenTime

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
import com.phonemaster.ultra.core.domain.model.AppUsageStat
import com.phonemaster.ultra.core.domain.repository.ScreenTimeRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class ScreenTimeState(
    val stats: List<AppUsageStat> = emptyList(),
    val totalToday: Long = 0L,
    val isLoading: Boolean = true,
    val selectedDays: Int = 1,
)

class ScreenTimeViewModel(private val repo: ScreenTimeRepository) : ViewModel() {
    private val _state = MutableStateFlow(ScreenTimeState())
    val state: StateFlow<ScreenTimeState> = _state.asStateFlow()

    init { load(1) }

    fun load(days: Int) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, selectedDays = days) }
            runCatching {
                val stats = repo.getUsageStats(days)
                val total = stats.sumOf { it.totalTimeMs }
                _state.update { it.copy(stats = stats, totalToday = total, isLoading = false) }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }
}

@Composable
fun ScreenTimeScreen(onBack: () -> Unit, viewModel: ScreenTimeViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Screen Time", onBack = onBack)

        // Day selector
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "Today", 7 to "7 Days", 30 to "30 Days").forEach { (days, label) ->
                FilterChip(
                    selected = state.selectedDays == days,
                    onClick  = { viewModel.load(days) },
                    label    = { Text(label) },
                    colors   = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primary,
                        selectedLabelColor     = colors.onPrimary,
                    ),
                )
            }
        }

        if (state.isLoading) { LoadingScreen(); return@Column }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                PmCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(FormatUtils.formatDuration(state.totalToday), style = PhoneMasterTheme.typography.headlineSmall, color = colors.primary)
                            Text("Total Screen Time", style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${state.stats.size}", style = PhoneMasterTheme.typography.headlineSmall, color = colors.accent)
                            Text("Apps Used", style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionHeader("App Usage")
                Spacer(Modifier.height(8.dp))
            }
            if (state.stats.isEmpty()) {
                item { EmptyState(Icons.Default.Timer, "No usage data", "Grant Usage Stats permission in Settings") }
            } else {
                items(state.stats, key = { it.packageName }) { stat ->
                    UsageStatItem(stat, state.totalToday)
                }
            }
        }
    }
}

@Composable
private fun UsageStatItem(stat: AppUsageStat, total: Long) {
    val colors = PhoneMasterTheme.colors
    val percent = if (total > 0) stat.totalTimeMs.toFloat() / total else 0f

    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Text(stat.appName.firstOrNull()?.uppercase() ?: "?", color = colors.primary, style = PhoneMasterTheme.typography.labelMedium)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stat.appName, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("${stat.launchCount} launches", style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Text(FormatUtils.formatDuration(stat.totalTimeMs), style = PhoneMasterTheme.typography.labelMedium, color = colors.primary)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress    = { percent },
                modifier    = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                color       = colors.primary,
                trackColor  = colors.surfaceVariant,
            )
        }
    }
}
