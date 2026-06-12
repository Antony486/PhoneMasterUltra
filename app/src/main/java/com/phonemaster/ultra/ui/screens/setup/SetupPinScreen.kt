package com.phonemaster.ultra.ui.screens.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.utils.SecurityUtils
import com.phonemaster.ultra.ui.components.PinPad
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

// ─── ViewModel ────────────────────────────────────────────────────────────────
data class SetupPinState(
    val step: Int = 1, // 1 = enter, 2 = confirm
    val firstPin: String = "",
    val error: String? = null,
    val success: Boolean = false,
)

class SetupPinViewModel(private val prefs: PreferencesManager) : ViewModel() {
    private val _state = MutableStateFlow(SetupPinState())
    val state: StateFlow<SetupPinState> = _state.asStateFlow()

    fun submitFirst(pin: String) {
        if (pin.length < 4) {
            _state.update { it.copy(error = "PIN must be at least 4 digits") }
            return
        }
        _state.update { it.copy(step = 2, firstPin = pin, error = null) }
    }

    fun submitConfirm(pin: String) {
        val first = _state.value.firstPin
        if (pin != first) {
            _state.update { it.copy(step = 1, firstPin = "", error = "PINs don't match. Try again.") }
            return
        }
        viewModelScope.launch {
            val hash = SecurityUtils.hashPin(pin)
            prefs.savePin(hash)
            _state.update { it.copy(success = true) }
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}

// ─── Screen ───────────────────────────────────────────────────────────────────
@Composable
fun SetupPinScreen(
    onPinSet: () -> Unit,
    viewModel: SetupPinViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var pin by remember { mutableStateOf("") }
    val colors = PhoneMasterTheme.colors

    LaunchedEffect(state.success) { if (state.success) onPinSet() }
    LaunchedEffect(state.step) { pin = "" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(Icons.Default.Lock, null, tint = colors.primary, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                if (state.step == 1) "Create PIN" else "Confirm PIN",
                style = PhoneMasterTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Text(
                if (state.step == 1) "Set a PIN to secure Phone Master Ultra"
                else "Re-enter your PIN to confirm",
                style = PhoneMasterTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(48.dp))
            PinPad(
                pin = pin,
                onDigit = { pin = it },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                onSubmit = {
                    if (state.step == 1) viewModel.submitFirst(pin)
                    else viewModel.submitConfirm(pin)
                    pin = ""
                },
            )
            Spacer(Modifier.height(24.dp))
            AnimatedVisibility(visible = state.error != null) {
                Text(
                    state.error ?: "",
                    color = colors.accentRed,
                    style = PhoneMasterTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
