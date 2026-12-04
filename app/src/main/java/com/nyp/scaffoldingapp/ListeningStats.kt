package com.nyp.scaffoldingapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class PlaylistStat(val name: String, val seconds: Int)

//every page reports into "this;" StatsScreen reads from it
object ListeningStats {
    var songSeconds by mutableStateOf<Map<Int, Int>>(emptyMap())//songId -> seconds listened
        private set
    var playlistSeconds by mutableStateOf<Map<String, Int>>(emptyMap())//playlist name -> seconds
        private set
    var totalSeconds by mutableIntStateOf(0)
        private set
    var likedIds by mutableStateOf<Set<Int>>(emptySet())//the ehart gets shared with every page so they can all use it
        private set

    val topSong: Song?
        get() {
            val id = songSeconds.maxByOrNull { it.value }?.key ?: return null
            return SongStore.songs.firstOrNull { it.id == id }
        }

    val topPlaylist: PlaylistStat?
        get() = playlistSeconds.maxByOrNull { it.value }?.let { PlaylistStat(it.key, it.value) }

    fun secondsFor(songId: Int): Int = songSeconds[songId] ?: 0

    //call once per second of playback
    fun addListen(songId: Int, playlistName: String, seconds: Int = 1) {
        songSeconds = songSeconds + (songId to ((songSeconds[songId] ?: 0) + seconds))
        playlistSeconds = playlistSeconds + (playlistName to ((playlistSeconds[playlistName] ?: 0) + seconds))
        totalSeconds += seconds
    }

    fun toggleLike(songId: Int) {
        likedIds = if (songId in likedIds) likedIds - songId else likedIds + songId
    }
}