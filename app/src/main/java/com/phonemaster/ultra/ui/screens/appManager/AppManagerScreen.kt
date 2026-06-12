package com.phonemaster.ultra.ui.screens.appManager

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.domain.model.AppInfo
import com.phonemaster.ultra.core.domain.repository.AppRepository
import com.phonemaster.ultra.core.utils.FormatUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

enum class AppFilter { ALL, USER, SYSTEM }

data class AppManagerState(
    val apps: List<AppInfo> = emptyList(),
    val filter: AppFilter = AppFilter.USER,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val sortBy: String = "name",
)

class AppManagerViewModel(
    private val repo: AppRepository,
    private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(AppManagerState())
    val state: StateFlow<AppManagerState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val apps = repo.getInstalledApps()
                _state.update { it.copy(apps = apps, isLoading = false) }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }

    fun setFilter(f: AppFilter) = _state.update { it.copy(filter = f) }
    fun setSearch(q: String)    = _state.update { it.copy(searchQuery = q) }
    fun setSortBy(s: String)    = _state.update { it.copy(sortBy = s) }

    fun openAppInfo(packageName: String) {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}

@Composable
fun AppManagerScreen(onBack: () -> Unit, viewModel: AppManagerViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    val filtered = remember(state.apps, state.filter, state.searchQuery, state.sortBy) {
        var list = when (state.filter) {
            AppFilter.ALL    -> state.apps
            AppFilter.USER   -> state.apps.filter { !it.isSystemApp }
            AppFilter.SYSTEM -> state.apps.filter { it.isSystemApp }
        }
        if (state.searchQuery.isNotEmpty()) {
            list = list.filter { it.appName.contains(state.searchQuery, ignoreCase = true) }
        }
        when (state.sortBy) {
            "size"    -> list.sortedByDescending { it.sizeBytes }
            "install" -> list.sortedByDescending { it.installTime }
            else      -> list.sortedBy { it.appName }
        }
    }

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("App Manager", onBack = onBack)

        // Filter tabs
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppFilter.values().forEach { f ->
                FilterChip(
                    selected = state.filter == f,
                    onClick  = { viewModel.setFilter(f) },
                    label    = { Text(f.name) },
                    colors   = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primary,
                        selectedLabelColor     = colors.onPrimary,
                    ),
                )
            }
        }

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::setSearch,
            placeholder = { Text("Search apps…", color = colors.textHint) },
            leadingIcon  = { Icon(Icons.Default.Search, null, tint = colors.textHint) },
            modifier     = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine   = true,
            colors       = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = colors.primary,
                unfocusedBorderColor = colors.divider,
                focusedTextColor     = colors.textPrimary,
                unfocusedTextColor   = colors.textPrimary,
            ),
        )

        Spacer(Modifier.height(4.dp))
        Text(
            "${filtered.size} apps",
            style = PhoneMasterTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        if (state.isLoading) { LoadingScreen(); return@Column }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.packageName }) { app ->
                AppManagerItem(app = app,
                    onAppInfo  = { viewModel.openAppInfo(app.packageName) },
                    onUninstall= { viewModel.uninstallApp(app.packageName) },
                )
            }
        }
    }
}

@Composable
private fun AppManagerItem(app: AppInfo, onAppInfo: () -> Unit, onUninstall: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(colors.primary.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Text(app.appName.firstOrNull()?.uppercase() ?: "?", color = colors.primary, style = PhoneMasterTheme.typography.titleMedium)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.appName, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                    Text("v${app.versionName} • ${FormatUtils.formatBytes(app.sizeBytes)}", style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
                }
                if (app.isSystemApp) {
                    Surface(shape = RoundedCornerShape(4.dp), color = colors.accent.copy(alpha = 0.2f)) {
                        Text("System", style = PhoneMasterTheme.typography.labelSmall, color = colors.accent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = colors.textHint)
            }
            if (expanded) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAppInfo, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Info, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Info")
                    }
                    if (!app.isSystemApp) {
                        OutlinedButton(
                            onClick = onUninstall, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accentRed),
                            border = BorderStroke(1.dp, colors.accentRed),
                        ) {
                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Uninstall")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
