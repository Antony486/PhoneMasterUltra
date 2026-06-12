package com.phonemaster.ultra.ui.screens.callBlocker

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.domain.model.BlockedNumber
import com.phonemaster.ultra.core.domain.repository.CallBlockerRepository
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import org.koin.androidx.compose.koinViewModel

data class CallBlockerState(
    val blockedNumbers: List<BlockedNumber> = emptyList(),
    val showAddDialog: Boolean = false,
    val newNumber: String = "",
    val newName: String = "",
    val newReason: String = "Manual block",
)

class CallBlockerViewModel(private val repo: CallBlockerRepository) : ViewModel() {
    private val _state = MutableStateFlow(CallBlockerState())
    val state: StateFlow<CallBlockerState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.getBlockedNumbers().collect { numbers ->
                _state.update { it.copy(blockedNumbers = numbers) }
            }
        }
    }

    fun showAddDialog() = _state.update { it.copy(showAddDialog = true) }
    fun hideAddDialog() = _state.update { it.copy(showAddDialog = false, newNumber = "", newName = "") }
    fun setNumber(n: String) = _state.update { it.copy(newNumber = n) }
    fun setName(n: String)   = _state.update { it.copy(newName = n) }

    fun addNumber() {
        val s = _state.value
        if (s.newNumber.isBlank()) return
        viewModelScope.launch {
            repo.blockNumber(BlockedNumber(number = s.newNumber.trim(), name = s.newName.trim().ifEmpty { null }))
            hideAddDialog()
        }
    }

    fun removeNumber(id: Long) {
        viewModelScope.launch { repo.unblockById(id) }
    }
}

@Composable
fun CallBlockerScreen(onBack: () -> Unit, viewModel: CallBlockerViewModel = koinViewModel()) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors
    val fmt    = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    if (state.showAddDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.hideAddDialog() },
            title = { Text("Block Number", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.newNumber,
                        onValueChange = viewModel::setNumber,
                        label = { Text("Phone Number") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = state.newName,
                        onValueChange = viewModel::setName,
                        label = { Text("Name (optional)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.addNumber() }) { Text("Block") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideAddDialog() }) { Text("Cancel") }
            },
            containerColor = colors.surface,
        )
    }

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Call Blocker", onBack = onBack, actions = {
            IconButton(onClick = { viewModel.showAddDialog() }) {
                Icon(Icons.Default.Add, "Add", tint = colors.textPrimary)
            }
        })

        if (state.blockedNumbers.isEmpty()) {
            EmptyState(
                Icons.Default.PhoneDisabled,
                "No blocked numbers",
                "Tap + to block a phone number",
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.blockedNumbers, key = { it.id }) { number ->
                    BlockedNumberItem(number, fmt) { viewModel.removeNumber(number.id) }
                }
            }
        }
    }
}

@Composable
private fun BlockedNumberItem(
    number: BlockedNumber,
    fmt: SimpleDateFormat,
    onRemove: () -> Unit,
) {
    val colors = PhoneMasterTheme.colors
    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(colors.accentRed.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.PhoneDisabled, null, tint = colors.accentRed, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(number.name ?: number.number, style = PhoneMasterTheme.typography.titleSmall, color = colors.textPrimary)
                if (number.name != null) Text(number.number, style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                Text("Blocked ${fmt.format(Date(number.blockedAt))}", style = PhoneMasterTheme.typography.labelSmall, color = colors.textHint)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, "Remove", tint = colors.accentRed)
            }
        }
    }
}
