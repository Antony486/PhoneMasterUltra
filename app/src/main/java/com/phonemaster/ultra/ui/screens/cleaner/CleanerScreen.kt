package com.phonemaster.ultra.ui.screens.cleaner

import androidx.compose.animation.*
import androidx.compose.foundation.*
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
import com.phonemaster.ultra.core.domain.repository.CleanerRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// ─── ViewModel ────────────────────────────────────────────────────────────────
enum class CleanerPhase { IDLE, SCANNING, RESULTS, CLEANING, DONE }

data class CleanerState(
    val phase: CleanerPhase = CleanerPhase.IDLE,
    val junkFiles: List<JunkFile> = emptyList(),
    val selectedFiles: Set<String> = emptySet(),
    val freedBytes: Long = 0L,
    val error: String? = null,
)

class CleanerViewModel(private val repo: CleanerRepository) : ViewModel() {

    private val _state = MutableStateFlow(CleanerState())
    val state: StateFlow<CleanerState> = _state.asStateFlow()

    fun scan() {
        viewModelScope.launch {
            _state.update { it.copy(phase = CleanerPhase.SCANNING) }
            runCatching {
                val files = repo.scanJunk()
                _state.update {
                    it.copy(
                        phase         = CleanerPhase.RESULTS,
                        junkFiles     = files,
                        selectedFiles = files.map { f -> f.path }.toSet(),
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(phase = CleanerPhase.IDLE, error = e.message) }
            }
        }
    }

    fun toggleFile(path: String) {
        _state.update { s ->
            val sel = s.selectedFiles.toMutableSet()
            if (sel.contains(path)) sel.remove(path) else sel.add(path)
            s.copy(selectedFiles = sel)
        }
    }

    fun toggleAll(select: Boolean) {
        _state.update { s ->
            s.copy(
                selectedFiles = if (select) s.junkFiles.map { it.path }.toSet() else emptySet()
            )
        }
    }

    fun clean() {
        viewModelScope.launch {
            val toDelete = _state.value.junkFiles.filter { it.path in _state.value.selectedFiles }
            _state.update { it.copy(phase = CleanerPhase.CLEANING) }
            runCatching {
                val freed = repo.deleteJunkFiles(toDelete)
                _state.update { it.copy(phase = CleanerPhase.DONE, freedBytes = freed) }
            }.onFailure { e ->
                _state.update { it.copy(phase = CleanerPhase.RESULTS, error = e.message) }
            }
        }
    }

    fun reset() = _state.update { CleanerState() }
}

// ─── Screen ───────────────────────────────────────────────────────────────────
@Composable
fun CleanerScreen(
    onBack: () -> Unit,
    viewModel: CleanerViewModel = koinViewModel(),
) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Junk Cleaner", onBack = onBack)

        when (state.phase) {
            CleanerPhase.IDLE     -> CleanerIdle { viewModel.scan() }
            CleanerPhase.SCANNING -> LoadingScreen("Scanning for junk files…")
            CleanerPhase.CLEANING -> LoadingScreen("Cleaning…")
            CleanerPhase.RESULTS  -> CleanerResults(state, viewModel)
            CleanerPhase.DONE     -> CleanerDone(state.freedBytes) { viewModel.reset() }
        }
    }
}

@Composable
private fun CleanerIdle(onScan: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Default.CleaningServices, null, tint = colors.accentGreen, modifier = Modifier.size(80.dp))
            Spacer(Modifier.height(24.dp))
            Text("Clean Your Phone", style = PhoneMasterTheme.typography.headlineSmall, color = colors.textPrimary)
            Text(
                "Scan for junk files, cache, APKs, and temp files",
                style = PhoneMasterTheme.typography.bodyMedium, color = colors.textSecondary,
            )
            Spacer(Modifier.height(32.dp))
            Button(onClick = onScan, colors = ButtonDefaults.buttonColors(containerColor = colors.accentGreen)) {
                Icon(Icons.Default.Search, null)
                Spacer(Modifier.width(8.dp))
                Text("Scan Now")
            }
        }
    }
}

@Composable
private fun CleanerResults(state: CleanerState, vm: CleanerViewModel) {
    val colors = PhoneMasterTheme.colors
    val totalSelected = state.junkFiles
        .filter { it.path in state.selectedFiles }
        .sumOf { it.sizeBytes }

    Column(Modifier.fillMaxSize()) {
        // Summary
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
        ) {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("${state.junkFiles.size} items found", style = PhoneMasterTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(FormatUtils.formatBytes(state.junkFiles.sumOf { it.sizeBytes }), style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Selected: ${FormatUtils.formatBytes(totalSelected)}", style = PhoneMasterTheme.typography.labelMedium, color = colors.accentGreen)
                    Row {
                        TextButton(onClick = { vm.toggleAll(true) }) { Text("All", color = colors.primary) }
                        TextButton(onClick = { vm.toggleAll(false) }) { Text("None", color = colors.textSecondary) }
                    }
                }
            }
        }

        // Group by category
        val grouped = state.junkFiles.groupBy { it.category }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            grouped.forEach { (cat, files) ->
                item {
                    Text(
                        cat.name,
                        style = PhoneMasterTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                items(files, key = { it.path }) { junk ->
                    JunkFileItem(
                        junk       = junk,
                        isSelected = state.selectedFiles.contains(junk.path),
                        onToggle   = { vm.toggleFile(junk.path) },
                    )
                }
            }
        }

        // Clean button
        Box(Modifier.padding(16.dp)) {
            Button(
                onClick  = { vm.clean() },
                enabled  = state.selectedFiles.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = colors.accentGreen),
                shape    = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Default.Delete, null)
                Spacer(Modifier.width(8.dp))
                Text("Clean ${FormatUtils.formatBytes(totalSelected)}")
            }
        }
    }
}

@Composable
private fun JunkFileItem(junk: JunkFile, isSelected: Boolean, onToggle: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    val catColor = when (junk.category) {
        JunkCategory.CACHE     -> colors.accent
        JunkCategory.RESIDUAL  -> colors.accentOrange
        JunkCategory.TEMP      -> colors.accentYellow
        JunkCategory.APK       -> colors.primary
        JunkCategory.LOG       -> colors.textSecondary
        JunkCategory.THUMBNAIL -> colors.accentGreen
    }
    Surface(shape = RoundedCornerShape(10.dp), color = colors.surface) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = colors.accentGreen),
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(junk.name, style = PhoneMasterTheme.typography.bodySmall, color = colors.textPrimary, maxLines = 1)
                Text(junk.path, style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint, maxLines = 1)
            }
            Text(FormatUtils.formatBytes(junk.sizeBytes), style = PhoneMasterTheme.typography.labelSmall, color = catColor)
        }
    }
}

@Composable
private fun CleanerDone(freedBytes: Long, onReset: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Default.CheckCircle, null, tint = colors.accentGreen, modifier = Modifier.size(80.dp))
            Spacer(Modifier.height(16.dp))
            Text("Clean Complete!", style = PhoneMasterTheme.typography.headlineSmall, color = colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text("Freed ${FormatUtils.formatBytes(freedBytes)}", style = PhoneMasterTheme.typography.titleMedium, color = colors.accentGreen)
            Spacer(Modifier.height(32.dp))
            OutlinedButton(onClick = onReset) { Text("Scan Again") }
        }
    }
}
