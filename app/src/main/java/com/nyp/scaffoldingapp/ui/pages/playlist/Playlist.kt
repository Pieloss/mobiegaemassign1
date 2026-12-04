package com.nyp.scaffoldingapp.ui.pages.playlist

import com.nyp.scaffoldingapp.Song

data class Playlist(
    val id: String,
    val name: String,
    val description: String,
    val songs: List<Song>
)

fun buildPlaylists(songs: List<Song>, favouriteIds: Set<Int>): List<Playlist> {
    val byArtist = songs.groupBy { it.artist }.map { (artist, list) ->
        Playlist("artist:$artist", artist, "Songs by $artist", list)
    }
    return listOf(
        Playlist("all", "All Songs", "Everything in your library", songs),
        Playlist("liked", "Liked Songs", "Songs you've hearted", songs.filter { it.id in favouriteIds })
    ) + byArtist
}