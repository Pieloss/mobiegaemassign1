package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.ui.graphics.Color

// The four moods. Add or change one here and the home screen follows.
enum class Mood
    (
    val label: String,
    val emoji: String,
    val color: Color,
    val apiName: String // the exact text used in the "mood" field of your JSON
    )
{
    HAPPY("Happy", "😄", Color(0xFFFFB300), "happy"),
    CALM("Calm", "😌", Color(0xFF26A69A), "calm"),
    ENERGETIC("Energetic", "⚡", Color(0xFFE53935), "energetic"),
    SAD("Sad", "🌧️", Color(0xFF5C6BC0), "sad");

    companion object {
        // Turns the JSON text ("happy") into a Mood. Returns null for anything unknown.
        fun fromApi(name: String): Mood? =
            entries.firstOrNull { it.apiName.equals(name, ignoreCase = true) }
    }
}

// The app's own version of a song. The rest of the app never sees JSON, only this.
data class Song(
    val id: Int,
    val title: String,
    val artist: String,
    val mood: Mood,
    val durationSec: Int = 180 // optional "durationSec" key in the JSON; 3:00 if it is missing
)