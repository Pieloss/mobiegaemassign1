package com.nyp.scaffoldingapp

import kotlin.time.Duration

data class Song(
    val id: Int,
    val name: String,
    val artist: String,
    val duration: Duration,
    val coverImage: Int,
    val audioKey: Int,
    val mood: Mood? = null
) {
    //counts playback in whole seconds so it can keep using durationSec
    val durationSec: Int get() = duration.inWholeSeconds.toInt()

    // Function to determine if a search matches a song
    fun doesMatchSearchQuery(query: String): Boolean {
        val matchingCombinations = listOf(
            "$name $artist",
            "$name$artist",
            "$artist $name",
            "$artist$name"
        )
        return matchingCombinations.any {
            it.contains(query, ignoreCase = true)
        }
    }

    companion object {
        val EMPTY = Song(
            id = -1,
            name = "",
            artist = "",
            duration = Duration.ZERO,
            coverImage = -1,
            audioKey = -1
        )
    }
}