package com.phonemaster.ultra.ui.screens.storage

import androidx.compose.foundation.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import com.phonemaster.ultra.core.domain.repository.StorageRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class StorageUiState(
    val info: StorageInfo? = null,
    val largeFiles: List<StorageFile> = emptyList(),
    val isLoading: Boolean = true,
)

class StorageViewModel(private val repo: StorageRepository) : ViewModel() {
    private val _state = MutableStateFlow(StorageUiState())
    val state: StateFlow<StorageUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val info  = repo.getStorageInfo()
                val large = repo.getLargeFiles()
                _state.update { it.copy(info = info, largeFiles = large, isLoading = false) }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }
}

@Composable
fun StorageScreen(onBack: () -> Unit, viewModel: StorageViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Storage Analyzer", onBack = onBack)
        if (state.isLoading) { LoadingScreen(); return@Column }
        val info = state.info ?: return@Column

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            // Overview
            PmCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgress(
                        progress = if (info.totalBytes > 0) info.usedBytes.toFloat() / info.totalBytes else 0f,
                        color = colors.primary, size = 130.dp,
                        label = "Used", value = FormatUtils.formatBytes(info.usedBytes),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StorStat("Total",  FormatUtils.formatBytes(info.totalBytes),  colors.textSecondary)
                        StorStat("Free",   FormatUtils.formatBytes(info.freeBytes),   colors.accentGreen)
                        StorStat("Apps",   FormatUtils.formatBytes(info.appBytes),    colors.primary)
                        StorStat("Media",  FormatUtils.formatBytes(info.mediaBytes),  colors.accent)
                        StorStat("System", FormatUtils.formatBytes(info.systemBytes), colors.accentOrange)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            SectionHeader("Large Files (>10 MB)")
            Spacer(Modifier.height(8.dp))
            if (state.largeFiles.isEmpty()) {
                EmptyState(Icons.Default.Folder, "No large files found")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.largeFiles.take(30).forEach { file ->
                        Surface(shape = RoundedCornerShape(10.dp), color = colors.surface) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.InsertDriveFile, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(file.name, style = PhoneMasterTheme.typography.bodySmall, color = colors.textPrimary, maxLines = 1)
                                    Text(file.path, style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint, maxLines = 1)
                                }
                                Text(FormatUtils.formatBytes(file.sizeBytes), style = PhoneMasterTheme.typography.labelMedium, color = colors.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorStat(label: String, value: String, color: Color) {
    val colors = PhoneMasterTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).align(Alignment.CenterVertically).background(color, androidx.compose.foundation.shape.CircleShape))
        Text(label, style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
        Text(value, style = PhoneMasterTheme.typography.labelSmall, color = colors.textPrimary)
    }
}
