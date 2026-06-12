package com.phonemaster.ultra.ui.screens.security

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
import com.phonemaster.ultra.admin.PhoneMasterDeviceAdminManager
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.SecurityRepository
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

data class SecurityState(
    val score: Int = 0,
    val issues: List<SecurityIssue> = emptyList(),
    val appPermissions: List<AppPermissionInfo> = emptyList(),
    val isLoading: Boolean = true,
    val isAdminActive: Boolean = false,
)

class SecurityViewModel(
    private val repo: SecurityRepository,
    private val adminManager: PhoneMasterDeviceAdminManager,
) : ViewModel() {

    private val _state = MutableStateFlow(SecurityState())
    val state: StateFlow<SecurityState> = _state.asStateFlow()

    init { scan() }

    fun scan() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            runCatching {
                val score  = repo.getOverallSecurityScore()
                val issues = repo.scanSecurity()
                val perms  = repo.scanAppPermissions()
                _state.update {
                    it.copy(
                        score          = score,
                        issues         = issues,
                        appPermissions = perms,
                        isAdminActive  = adminManager.isAdminActive,
                        isLoading      = false,
                    )
                }
            }.onFailure { _state.update { s -> s.copy(isLoading = false) } }
        }
    }

    fun getAdminActivationIntent() = adminManager.getActivationIntent()
}

@Composable
fun SecurityScreen(onBack: () -> Unit, viewModel: SecurityViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors
    var showAdminIntent by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Security", onBack = onBack, actions = {
            IconButton(onClick = { viewModel.scan() }) {
                Icon(Icons.Default.Refresh, "Rescan", tint = colors.textPrimary)
            }
        })

        if (state.isLoading) { LoadingScreen("Scanning security…"); return@Column }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                // Score card
                PmCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        val scoreColor = when {
                            state.score >= 80 -> colors.accentGreen
                            state.score >= 50 -> colors.accentYellow
                            else              -> colors.accentRed
                        }
                        CircularProgress(
                            progress = state.score / 100f,
                            size = 130.dp, color = scoreColor,
                            label = "Security Score",
                            value = "${state.score}",
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when {
                                state.score >= 80 -> "Your device is secure"
                                state.score >= 50 -> "Some issues found"
                                else              -> "Security risks detected"
                            },
                            style = PhoneMasterTheme.typography.bodyMedium,
                            color = scoreColor,
                        )
                    }
                }
            }

            // Device Admin card
            item {
                Surface(
                    shape  = RoundedCornerShape(14.dp),
                    color  = if (state.isAdminActive) colors.accentGreen.copy(alpha = 0.1f) else colors.accentOrange.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, if (state.isAdminActive) colors.accentGreen else colors.accentOrange),
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (state.isAdminActive) Icons.Default.AdminPanelSettings else Icons.Default.Warning,
                            null,
                            tint = if (state.isAdminActive) colors.accentGreen else colors.accentOrange,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Device Admin Protection",
                                style = PhoneMasterTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Text(
                                if (state.isAdminActive) "Active — App protected from uninstall"
                                else "Inactive — Enable to prevent uninstall",
                                style = PhoneMasterTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        if (!state.isAdminActive) {
                            val context = androidx.compose.ui.platform.LocalContext.current
                            TextButton(onClick = {
                                context.startActivity(viewModel.getAdminActivationIntent().apply {
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                })
                            }) {
                                Text("Enable", color = colors.accentOrange)
                            }
                        }
                    }
                }
            }

            if (state.issues.isNotEmpty()) {
                item { SectionHeader("Security Issues (${state.issues.size})") }
                items(state.issues) { issue -> SecurityIssueCard(issue) }
            }

            if (state.appPermissions.isNotEmpty()) {
                item { SectionHeader("Risky Apps (${state.appPermissions.size})") }
                items(state.appPermissions.take(15)) { app -> PermissionRiskCard(app) }
            }
        }
    }
}

@Composable
private fun SecurityIssueCard(issue: SecurityIssue) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                when (issue.riskLevel) {
                    RiskLevel.CRITICAL -> Icons.Default.Error
                    RiskLevel.HIGH     -> Icons.Default.Warning
                    else               -> Icons.Default.Info
                },
                null,
                tint = when (issue.riskLevel) {
                    RiskLevel.CRITICAL -> colors.accentRed
                    RiskLevel.HIGH     -> colors.accentOrange
                    RiskLevel.MEDIUM   -> colors.accentYellow
                    else               -> colors.accent
                },
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(issue.title, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                    RiskBadge(issue.riskLevel)
                }
                Spacer(Modifier.height(4.dp))
                Text(issue.description, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                if (issue.fix != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("Fix: ${issue.fix}", style = PhoneMasterTheme.typography.labelSmall, color = colors.accentGreen)
                }
            }
        }
    }
}

@Composable
private fun PermissionRiskCard(app: AppPermissionInfo) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentRed.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Text(app.appName.firstOrNull()?.uppercase() ?: "?", color = colors.accentRed, style = PhoneMasterTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(app.appName, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                Text("${app.dangerousPermissions.size} sensitive permissions", style = PhoneMasterTheme.typography.labelSmall, color = colors.textSecondary)
            }
            RiskBadge(app.riskLevel)
        }
    }
}
