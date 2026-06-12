package com.phonemaster.ultra.ui.screens.privacy

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.domain.model.*
import com.phonemaster.ultra.core.domain.repository.VaultRepository
import com.phonemaster.ultra.core.utils.SecurityUtils
import com.phonemaster.ultra.ui.components.*
import com.phonemaster.ultra.ui.theme.PhoneMasterTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import org.koin.androidx.compose.koinViewModel

data class VaultState(
    val isUnlocked: Boolean = false,
    val files: List<VaultFile> = emptyList(),
    val pin: String = "",
    val pinError: String? = null,
    val isSetupMode: Boolean = false,
    val firstPin: String = "",
    val totalSize: Long = 0L,
    val isLoading: Boolean = false,
)

class PrivacyVaultViewModel(
    private val vaultRepo: VaultRepository,
    private val prefs: PreferencesManager,
    private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(VaultState())
    val state: StateFlow<VaultState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.isVaultPinSet.collect { set ->
                _state.update { it.copy(isSetupMode = !set) }
            }
        }
    }

    fun setPin(pin: String) = _state.update { it.copy(pin = pin) }

    fun submitPin() {
        val pin = _state.value.pin
        viewModelScope.launch {
            val hash = prefs.vaultPinHash.firstOrNull()
            if (hash != null && SecurityUtils.verifyPin(pin, hash)) {
                _state.update { it.copy(isUnlocked = true, pin = "", pinError = null) }
                loadFiles()
            } else {
                _state.update { it.copy(pinError = "Wrong PIN", pin = "") }
            }
        }
    }

    fun setupFirstPin(pin: String) {
        if (pin.length < 4) { _state.update { it.copy(pinError = "PIN must be 4+ digits") }; return }
        _state.update { it.copy(firstPin = pin, pin = "") }
    }

    fun confirmSetupPin(pin: String) {
        val first = _state.value.firstPin
        if (pin != first) { _state.update { it.copy(pinError = "PINs don't match", pin = "") }; return }
        viewModelScope.launch {
            prefs.saveVaultPin(SecurityUtils.hashPin(pin))
            _state.update { it.copy(isSetupMode = false, isUnlocked = true, pin = "", firstPin = "") }
            loadFiles()
        }
    }

    private fun loadFiles() {
        viewModelScope.launch {
            vaultRepo.getVaultFiles().collect { files ->
                val size = vaultRepo.getTotalSize()
                _state.update { it.copy(files = files, totalSize = size) }
            }
        }
    }

    fun addImageFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val fileName = UUID.randomUUID().toString()
                val vaultDir = File(context.filesDir, "vault").also { it.mkdirs() }
                val vaultFile = File(vaultDir, "$fileName.vault")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    vaultFile.outputStream().use { output -> input.copyTo(output) }
                }
                val size = vaultFile.length()
                vaultRepo.addFile(
                    VaultFile(
                        originalPath = uri.toString(),
                        vaultPath    = vaultFile.absolutePath,
                        name         = fileName,
                        sizeBytes    = size,
                        type         = VaultFileType.IMAGE,
                    )
                )
            }
        }
    }

    fun removeFile(id: Long) {
        viewModelScope.launch {
            val file = _state.value.files.find { it.id == id }
            file?.let {
                File(it.vaultPath).delete()
                vaultRepo.removeFile(id)
            }
        }
    }

    fun lock() = _state.update { it.copy(isUnlocked = false) }
}

@Composable
fun PrivacyVaultScreen(
    onBack: () -> Unit,
    viewModel: PrivacyVaultViewModel = koinViewModel(),
) {
    val state  by viewModel.state.collectAsState()
    val colors = PhoneMasterTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
        PmTopBar("Privacy Vault", onBack = onBack, actions = {
            if (state.isUnlocked) {
                IconButton(onClick = { viewModel.lock() }) {
                    Icon(Icons.Default.Lock, "Lock", tint = colors.textPrimary)
                }
            }
        })

        when {
            state.isSetupMode -> VaultSetupScreen(state, viewModel)
            !state.isUnlocked -> VaultLoginScreen(state, viewModel)
            else              -> VaultContentScreen(state, viewModel)
        }
    }
}

@Composable
private fun VaultSetupScreen(state: VaultState, vm: PrivacyVaultViewModel) {
    val colors = PhoneMasterTheme.colors
    var pin by remember { mutableStateOf("") }
    val isConfirmStep = state.firstPin.isNotEmpty()

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(Icons.Default.VpnLock, null, tint = colors.primary, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(16.dp))
            Text(if (isConfirmStep) "Confirm Vault PIN" else "Create Vault PIN", style = PhoneMasterTheme.typography.headlineSmall, color = colors.textPrimary)
            Spacer(Modifier.height(8.dp))
            Text("This PIN protects your private files", style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(40.dp))
            PinPad(pin = pin, onDigit = { pin = it }, onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                onSubmit = {
                    if (isConfirmStep) vm.confirmSetupPin(pin) else vm.setupFirstPin(pin)
                    pin = ""
                })
            Spacer(Modifier.height(16.dp))
            AnimatedVisibility(state.pinError != null) {
                Text(state.pinError ?: "", color = colors.accentRed, style = PhoneMasterTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun VaultLoginScreen(state: VaultState, vm: PrivacyVaultViewModel) {
    val colors = PhoneMasterTheme.colors
    var pin by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(Icons.Default.VpnLock, null, tint = colors.primary, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(16.dp))
            Text("Privacy Vault", style = PhoneMasterTheme.typography.headlineSmall, color = colors.textPrimary)
            Text("Enter your vault PIN", style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(40.dp))
            PinPad(pin = pin, onDigit = { pin = it }, onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                onSubmit = { vm.setPin(pin); vm.submitPin(); pin = "" })
            Spacer(Modifier.height(16.dp))
            AnimatedVisibility(state.pinError != null) {
                Text(state.pinError ?: "", color = colors.accentRed, style = PhoneMasterTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun VaultContentScreen(state: VaultState, vm: PrivacyVaultViewModel) {
    val colors = PhoneMasterTheme.colors
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.addImageFromUri(it) }
    }

    Column(Modifier.fillMaxSize()) {
        // Stats bar
        Surface(color = colors.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${state.files.size} files hidden", style = PhoneMasterTheme.typography.bodySmall, color = colors.textSecondary)
                Text(com.phonemaster.ultra.core.utils.FormatUtils.formatBytes(state.totalSize), style = PhoneMasterTheme.typography.labelMedium, color = colors.primary)
            }
        }

        if (state.files.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Default.Photo, "No files in vault", "Add photos and videos to protect them")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.files, key = { it.id }) { file ->
                    VaultFileThumb(file) { vm.removeFile(file.id) }
                }
            }
        }

        Box(Modifier.padding(16.dp)) {
            Button(
                onClick  = { launcher.launch("image/*") },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = colors.primary),
                shape    = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Add to Vault")
            }
        }
    }
}

@Composable
private fun VaultFileThumb(file: VaultFile, onDelete: () -> Unit) {
    val colors = PhoneMasterTheme.colors
    var showDelete by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceVariant)
            .clickable { showDelete = !showDelete },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            when (file.type) {
                VaultFileType.IMAGE    -> Icons.Default.Photo
                VaultFileType.VIDEO    -> Icons.Default.Videocam
                VaultFileType.AUDIO    -> Icons.Default.AudioFile
                VaultFileType.DOCUMENT -> Icons.Default.Description
            },
            null, tint = colors.textSecondary, modifier = Modifier.size(32.dp),
        )
        if (showDelete) {
            Box(Modifier.fillMaxSize().background(colors.accentRed.copy(alpha = 0.7f)).clickable { onDelete() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Delete, "Delete", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
    }
}

private val Color = androidx.compose.ui.graphics.Color
