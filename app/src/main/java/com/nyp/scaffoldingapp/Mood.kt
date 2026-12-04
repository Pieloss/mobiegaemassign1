package com.nyp.scaffoldingapp

import androidx.compose.ui.graphics.Color

enum class Mood(val label: String, val emoji: String, val color: Color, val apiName: String) {
    HAPPY("Happy", "😄", Color(0xFFFFB300), "happy"),
    CALM("Calm", "😌", Color(0xFF26A69A), "calm"),
    ENERGETIC("Energetic", "⚡", Color(0xFFE53935), "energetic"),
    SAD("Sad", "🌧️", Color(0xFF5C6BC0), "sad");

    companion object {
        fun fromApi(name: String): Mood? =
            entries.firstOrNull { it.apiName.equals(name, ignoreCase = true) }
    }
}