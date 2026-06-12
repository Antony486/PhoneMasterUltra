package com.phonemaster.ultra.ui.screens.applock

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.domain.model.AppInfo
import com.phonemaster.ultra.core.domain.model.LockedApp
import com.phonemaster.ultra.core.domain.repository.AppLockRepository
import com.phonemaster.ultra.core.domain.repository.AppRepository
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.utils.SecurityUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// ─── Overlay Activity ─────────────────────────────────────────────────────────
class AppLockOverlayActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "package_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: run { finish(); return }

        setContent {
            PhoneMasterTheme {
                AppLockOverlayScreen(
                    packageName = pkg,
                    onUnlocked  = { finish() },
                    onBack      = {
                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(homeIntent)
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun AppLockOverlayScreen(
    packageName: String,
    onUnlocked: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthOverlayViewModel = koinViewModel(),
) {
    val colors = PhoneMasterTheme.colors
    var pin by remember { mutableStateOf("") }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.unlocked) { if (state.unlocked) onUnlocked() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(Icons.Default.Lock, null, tint = colors.primary, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(8.dp))
            Text("App Locked", style = PhoneMasterTheme.typography.headlineSmall, color = colors.textPrimary)
            Text(packageName, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(40.dp))
            PinPad(pin = pin,
                onDigit = { pin = it },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                onSubmit = { viewModel.verify(pin); pin = "" },
            )
            Spacer(Modifier.height(16.dp))
            AnimatedVisibility(state.error != null) {
                Text(state.error ?: "", color = colors.accentRed, style = PhoneMasterTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(32.dp))
            TextButton(onClick = onBack) {
                Text("Go Home", color = colors.textSecondary)
            }
        }
    }
}

// ─── Simple overlay auth VM ───────────────────────────────────────────────────
data class OverlayAuthState(val unlocked: Boolean = false, val error: String? = null)

class AuthOverlayViewModel(private val prefs: PreferencesManager) : ViewModel() {
    private val _state = MutableStateFlow(OverlayAuthState())
    val state: StateFlow<OverlayAuthState> = _state.asStateFlow()
    private var hash: String? = null

    init {
        viewModelScope.launch { prefs.pinHash.collect { hash = it } }
    }

    fun verify(pin: String) {
        val h = hash ?: return
        if (SecurityUtils.verifyPin(pin, h)) _state.update { it.copy(unlocked = true) }
        else _state.update { it.copy(error = "Wrong PIN") }
    }
}

// ─── App Lock ViewModel ───────────────────────────────────────────────────────
data class AppLockUiState(
    val installedApps: List<AppInfo> = emptyList(),
    val lockedPackages: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val isServiceEnabled: Boolean = false,
)

class AppLockViewModel(
    private val appLockRepo: AppLockRepository,
    private val appRepo: AppRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AppLockUiState())
    val state: StateFlow<AppLockUiState> = _state.asStateFlow()

    init { load() }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val apps = appRepo.getUserApps()
            appLockRepo.getLockedApps().collect { locked ->
                _state.update {
                    it.copy(
                        installedApps  = apps,
                        lockedPackages = locked.filter { a -> a.isLocked }.map { a -> a.packageName }.toSet(),
                        isLoading      = false,
                    )
                }
            }
        }
    }

    fun toggleLock(app: AppInfo) {
        viewModelScope.launch {
            val isLocked = _state.value.lockedPackages.contains(app.packageName)
            if (isLocked) {
                appLockRepo.unlockApp(app.packageName)
            } else {
                appLockRepo.lockApp(LockedApp(app.packageName, app.appName, true))
            }
        }
    }

    fun setSearch(q: String) = _state.update { it.copy(searchQuery = q) }
}

// ─── App Lock Screen ──────────────────────────────────────────────────────────
@Composable
fun AppLockScreen(
    onBack: () -> Unit,
    viewModel: AppLockViewModel = koinViewModel(),
) {
    val state   by viewModel.state.collectAsState()
    val colors  = PhoneMasterTheme.colors
    val context = LocalContext.current

    val filtered = remember(state.installedApps, state.searchQuery) {
        if (state.searchQuery.isEmpty()) state.installedApps
        else state.installedApps.filter {
            it.appName.contains(state.searchQuery, ignoreCase = true)
        }
    }

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("App Lock", onBack = onBack)

        // Service status banner
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape    = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            color    = colors.primary.copy(alpha = 0.15f),
        ) {
            Row(
                Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Info, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Accessibility Service required for App Lock",
                    style = PhoneMasterTheme.typography.bodySmall,
                    color = colors.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) {
                    Text("Enable", style = PhoneMasterTheme.typography.labelSmall, color = colors.primary)
                }
            }
        }

        // Search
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
                cursorColor          = colors.primary,
                focusedTextColor     = colors.textPrimary,
                unfocusedTextColor   = colors.textPrimary,
            ),
        )

        Spacer(Modifier.height(8.dp))

        if (state.isLoading) {
            LoadingScreen("Loading apps…")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    val isLocked = state.lockedPackages.contains(app.packageName)
                    AppLockItem(app = app, isLocked = isLocked, onToggle = { viewModel.toggleLock(app) })
                }
            }
        }
    }
}

@Composable
private fun AppLockItem(app: AppInfo, isLocked: Boolean, onToggle: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = colors.surface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // App icon placeholder
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    app.appName.firstOrNull()?.uppercase() ?: "?",
                    style = PhoneMasterTheme.typography.titleMedium,
                    color = colors.primary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.appName, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                Text(app.packageName, style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint, maxLines = 1)
            }
            Switch(
                checked = isLocked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor  = colors.primary,
                    checkedTrackColor  = colors.primary.copy(alpha = 0.3f),
                    uncheckedThumbColor= colors.textHint,
                    uncheckedTrackColor= colors.surfaceVariant,
                ),
            )
        }
    }
}
