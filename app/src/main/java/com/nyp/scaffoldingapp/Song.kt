package com.nyp.scaffoldingapp

import kotlin.time.Duration

data class Song(val id: Int, val name: String, val artist: String, val duration: Duration, val coverImage: Int, val audioKey: Int) {

    // Function to determine if a search matches a song
    fun doesMatchSearchQuery(query: String) : Boolean {

        // Form the possible search combinations a song can have
        val matchingCombinations = listOf(
            "$name $artist", // With a space (e.g. song1 artist1)
            "$name$artist", // With no space (e.g. song1artist1)
            "$artist $name",
            "$artist$name"
        )

        // Does the query match any combination specified above?
        return matchingCombinations.any{
            it.contains(query, ignoreCase = true) // ignoreCase means uppercase is treated same as lowercase
        }
    }

    // Works like a static member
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