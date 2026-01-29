package com.example.locknote.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.locknote.data.PinRepository
import com.example.locknote.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

import kotlinx.coroutines.launch

class SettingsViewModel(
    private val pinRepository: PinRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _hasPin = MutableStateFlow(false)
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    private val _isPinPreferred = MutableStateFlow(false)
    val isPinPreferred: StateFlow<Boolean> = _isPinPreferred.asStateFlow()

    val shakeToLockEnabled: StateFlow<Boolean> = settingsRepository.shakeToLockEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val shakeSensitivity: StateFlow<Float> = settingsRepository.shakeSensitivity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 12.0f)

    init {
        refreshPinState()
    }

    fun refreshPinState() {
        _hasPin.value = pinRepository.hasPin()
        _isPinPreferred.value = pinRepository.isPinPreferred()
    }

    fun setPinPreferred(preferred: Boolean) {
        pinRepository.setPinPreferred(preferred)
        refreshPinState()
    }
    
    fun clearPin() {
        pinRepository.clearPin()
        refreshPinState()
    }

    fun setShakeToLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShakeToLockEnabled(enabled)
        }
    }

    fun setShakeSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            settingsRepository.setShakeSensitivity(sensitivity)
        }
    }
}
