package com.nyp.scaffoldingapp.ui.pages.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

enum class AudioQuality(val label: String) {
    LOW("Low"), NORMAL("Normal"), HIGH("High")
}

class SettingsViewModel : ViewModel() {
    var notifications by mutableStateOf(true)
    var darkMode by mutableStateOf(true)
    var crossfade by mutableFloatStateOf(0f)
    var quality by mutableStateOf(AudioQuality.NORMAL)
    var displayName by mutableStateOf("")
    val nameError: String?                  // NEW
        get() = when {
            displayName.isEmpty() -> null
            displayName.length < 3 -> "Name must be at least 3 characters"
            else -> null
        }

    fun resetToDefaults() {
        notifications = true
        darkMode = true
        crossfade = 0f
        quality = AudioQuality.NORMAL
        displayName = ""
    }
}