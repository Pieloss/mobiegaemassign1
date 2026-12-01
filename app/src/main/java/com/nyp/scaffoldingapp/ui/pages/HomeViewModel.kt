package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val PLAYLIST_SIZE = 5

// Three outcomes for the song download: loading, done, or failed.
sealed interface UiState {
    object Loading : UiState
    data class Ready(val songs: List<Song>) : UiState
    data class Failed(val message: String) : UiState
}

class HomeViewModel : ViewModel() {
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    // Which mood the user tapped (null = still on the quadrant screen) and the playlist built for it.
    // They live here, not in the screen, so they survive rotation and tab changes.
    var selectedMood by mutableStateOf<Mood?>(null)
        private set
    var playlist by mutableStateOf<List<Song>>(emptyList())
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            try {
                _state.value = UiState.Ready(SongApi.fetchSongs())
            } catch (e: Exception) {
                _state.value = UiState.Failed("Could not load songs. Check your connection and try again.")
            }
        }
    }

    // Songs are downloaded once. Picking a mood just filters them locally and keeps a few.
    fun pickMood(mood: Mood) {
        val ready = _state.value as? UiState.Ready ?: return
        selectedMood = mood
        playlist = ready.songs.filter { it.mood == mood }.shuffled().take(PLAYLIST_SIZE)
    }

    fun clearMood() {
        selectedMood = null
        playlist = emptyList()
    }
}