package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.ui.graphics.Color

// The four moods. Add or change one here and the home screen follows.
enum class Mood(
    val label: String,
    val emoji: String,
    val color: Color,
    val apiName: String // the exact text used in the "mood" field of your JSON
) {
    HAPPY("Happy", "😄", Color(0xFFFFB300), "happy"),
    CALM("Calm", "😌", Color(0xFF26A69A), "calm"),
    ENERGETIC("Energetic", "⚡", Color(0xFFE53935), "energetic"),
    SAD("Sad", "🌧️", Color(0xFF5C6BC0), "sad");

    companion object {
        fun fromApi(name: String): Mood? =
            entries.firstOrNull { it.apiName.equals(name, ignoreCase = true) }
    }
}

data class Song(
    val id: Int,
    val title: String,
    val artist: String,
    val mood: Mood
)