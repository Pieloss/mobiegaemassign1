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

enum class SortOption(val label: String) {
    DEFAULT("Default"), NAME("A-Z"), DURATION("Duration")
}

class PlaylistViewModel : ViewModel() {

    private val _state = MutableStateFlow<PlaylistUiState>(PlaylistUiState.Loading)
    val state: StateFlow<PlaylistUiState> = _state

    init { load() }   // the first fetch starts when the ViewModel is created

    fun load() {
        viewModelScope.launch {
            _state.value = PlaylistUiState.Loading
            try {
                _state.value = PlaylistUiState.Ready(PlaylistApi.fetchSongs())
            } catch (e: SocketTimeoutException) {
                _state.value = PlaylistUiState.Failed("The server took too long to answer. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Playlist", "Load failed", e)   // NEW: for you, not the user
                _state.value = PlaylistUiState.Failed("No connection. Check your network and try again.")
            }
        }
    }

    var currentSong by mutableStateOf<Song?>(null)
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var favouriteIds by mutableStateOf(setOf<Int>())
        private set

    var progressSeconds by mutableFloatStateOf(0f)
        private set

    private var tickJob: Job? = null

    var sortOption by mutableStateOf(SortOption.DEFAULT)
        private set

    var openPlaylistId by mutableStateOf<String?>(null)
        private set

    fun openSong(song: Song) {
        currentSong = song
        isPlaying = true
        progressSeconds = 0f
        startTicking()
    }

    fun closeSong() {
        currentSong = null
        isPlaying = false
        stopTicking()
    }

    fun togglePlay() {
        isPlaying = !isPlaying
        if (isPlaying) startTicking() else stopTicking()
    }

    fun next() {
        val songs = (state.value as? PlaylistUiState.Ready)?.songs ?: return
        val index = songs.indexOfFirst { it.id == currentSong?.id }
        if (index != -1) {
            currentSong = songs[(index + 1) % songs.size]
            progressSeconds = 0f
        }
    }

    fun previous() {
        val songs = (state.value as? PlaylistUiState.Ready)?.songs ?: return
        val index = songs.indexOfFirst { it.id == currentSong?.id }
        if (index != -1) {
            currentSong = songs[(index + 1) % songs.size]
            progressSeconds = 0f
        }
    }

    fun toggleFavourite(song: Song) {
        favouriteIds = if (song.id in favouriteIds) {
            favouriteIds - song.id
        } else {
            favouriteIds + song.id
        }
    }

    fun seekTo(value: Float) {
        progressSeconds = value
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val song = currentSong ?: break
                if (progressSeconds + 1f >= song.durationMs.inWholeSeconds) {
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

    fun setSort(option: SortOption) {
        sortOption = option
    }

    fun openPlaylist(id: String) { openPlaylistId = id }

    fun closePlaylist() { openPlaylistId = null }
}