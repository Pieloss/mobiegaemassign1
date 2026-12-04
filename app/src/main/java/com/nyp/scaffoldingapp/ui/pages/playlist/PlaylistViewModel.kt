package com.nyp.scaffoldingapp.ui.pages.playlist

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.nyp.scaffoldingapp.AudioPlayer
import com.nyp.scaffoldingapp.Song
import com.nyp.scaffoldingapp.SongStore
import com.nyp.scaffoldingapp.ui.UiState
import com.nyp.scaffoldingapp.ListeningStats

enum class SortOption(val label: String) {
    DEFAULT("Default"), NAME("A-Z"), DURATION("Duration")
}

class PlaylistViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    init { load() }   // the first fetch starts when the ViewModel is created

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            try {
                _state.value = UiState.Ready(SongStore.load())
            } catch (e: SocketTimeoutException) {
                _state.value = UiState.Failed("The server took too long to answer. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Playlist", "Load failed", e)   // for you, not the user
                _state.value = UiState.Failed("No connection. Check your network and try again.")
            }
        }
    }

    var currentSong by mutableStateOf<Song?>(null)
        private set

    var isPlaying by mutableStateOf(false)
        private set

    val favouriteIds: Set<Int>
        get() = ListeningStats.likedIds

    var progressSeconds by mutableFloatStateOf(0f)
        private set

    private var tickJob: Job? = null

    var sortOption by mutableStateOf(SortOption.DEFAULT)
        private set

    var openPlaylistId by mutableStateOf<String?>(null)
        private set
    // The songs of the playlist that was open when playback started, in the order shown on screen.
    private var queue: List<Song> = emptyList()

    private fun buildQueue(): List<Song> {
        val all = (state.value as? UiState.Ready)?.songs ?: return emptyList()
        val songs = buildPlaylists(all, favouriteIds)
            .firstOrNull { it.id == openPlaylistId }?.songs ?: all
        return when (sortOption) {
            SortOption.DEFAULT -> songs
            SortOption.NAME -> songs.sortedBy { it.name.uppercase() }
            SortOption.DURATION -> songs.sortedBy { it.duration }
        }
    }
    fun openSong(song: Song) {
        queue = buildQueue()
        currentSong = song
        isPlaying = true
        progressSeconds = 0f
        claimAudio()
        AudioPlayer.play(song)
        startTicking()
    }

    fun closeSong() {
        currentSong = null
        if (isPlaying) AudioPlayer.stop()
        isPlaying = false
        AudioPlayer.stop()
        stopTicking()
    }

    fun togglePlay() {
        isPlaying = !isPlaying
        if (isPlaying) {
            claimAudio()
            currentSong?.let { AudioPlayer.play(it, (progressSeconds * 1000).toLong()) }
            startTicking()
        } else {
            AudioPlayer.pause()
            stopTicking()
        }
    }

    fun next() {
        val index = queue.indexOfFirst { it.id == currentSong?.id }
        if (index != -1) switchTo(queue[(index + 1) % queue.size])
    }

    fun previous() {
        val index = queue.indexOfFirst { it.id == currentSong?.id }
        if (index != -1) switchTo(queue[(index - 1 + queue.size) % queue.size])
    }

    fun toggleFavourite(song: Song) = ListeningStats.toggleLike(song.id)

    fun seekTo(value: Float) {
        progressSeconds = value
        if (isPlaying) currentSong?.let { AudioPlayer.play(it, (value * 1000).toLong()) }  // NEW
    }

    private fun switchTo(song: Song) {
        currentSong = song
        progressSeconds = 0f
        if (isPlaying) AudioPlayer.play(song, 0L, fade = true)
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val song = currentSong ?: break
                ListeningStats.addListen(song.id, playlistLabel(openPlaylistId))
                val switchAt = (song.duration.inWholeSeconds - AudioPlayer.crossfadeSec).coerceAtLeast(1)
                if (progressSeconds + 1f >= switchAt) {
                    next()
                } else {
                    progressSeconds += 1f
                }
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun claimAudio() = AudioPlayer.claim(this) {
        isPlaying = false
        stopTicking()
        AudioPlayer.stop()
    }

    fun setSort(option: SortOption) {
        sortOption = option
    }

    fun openPlaylist(id: String) { openPlaylistId = id }

    fun closePlaylist() { openPlaylistId = null }

    private fun playlistLabel(id: String?): String = when {
        id == null -> "Library"
        id == "all" -> "All Songs"
        id == "liked" -> "Liked Songs"
        id.startsWith("artist:") -> id.removePrefix("artist:")
        else -> id
    }
}