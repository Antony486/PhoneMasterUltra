package com.phonemaster.ultra.ui.screens.auth

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.phonemaster.ultra.ui.components.PinPad
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit,
    viewModel: AuthViewModel = koinViewModel(),
) {
    val state by viewModel.authState.collectAsState()
    var pin by remember { mutableStateOf("") }
    val colors = PhoneMasterTheme.colors

    LaunchedEffect(state.isUnlocked) {
        if (state.isUnlocked) onAuthenticated()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                Icons.Default.Security,
                null,
                tint = colors.primary,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Phone Master Ultra",
                style = PhoneMasterTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Text(
                "Enter your PIN to continue",
                style = PhoneMasterTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(48.dp))
            PinPad(
                pin = pin,
                onDigit = { pin = it },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                onSubmit = {
                    viewModel.verifyPin(pin)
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
