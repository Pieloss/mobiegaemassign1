package com.nyp.scaffoldingapp

object SongStore {
    var songs: List<Song> = emptyList()

    // Fetch from the API and remember the result, so every page can read SongStore.songs
    suspend fun load(): List<Song> = SongApi.fetchSongs().also { songs = it }
}