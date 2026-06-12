package com.phonemaster.ultra.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phonemaster.ultra.core.data.PreferencesManager
import com.phonemaster.ultra.core.domain.repository.AppLockRepository
import com.phonemaster.ultra.core.utils.SecurityUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AuthState(
    val isPinSet: Boolean = false,
    val isUnlocked: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,
)

class AuthViewModel(
    private val prefs: PreferencesManager,
    private val appLockRepo: AppLockRepository,
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private var storedPinHash: String? = null

    init {
        viewModelScope.launch {
            combine(prefs.isPinSet, prefs.pinHash) { set, hash ->
                storedPinHash = hash
                _authState.update { it.copy(isPinSet = set, isLoading = false) }
            }.collect()
        }
    }

    fun verifyPin(pin: String) {
        val hash = storedPinHash ?: return
        viewModelScope.launch {
            val valid = SecurityUtils.verifyPin(pin, hash)
            if (valid) {
                prefs.resetWrongPinCount()
                _authState.update { it.copy(isUnlocked = true, error = null) }
            } else {
                val count = prefs.incrementWrongPinCount()
                _authState.update { it.copy(error = "Wrong PIN ($count attempts)") }
            }
        }
    }

    fun lock() {
        _authState.update { it.copy(isUnlocked = false) }
    }

    fun clearError() {
        _authState.update { it.copy(error = null) }
    }
}
