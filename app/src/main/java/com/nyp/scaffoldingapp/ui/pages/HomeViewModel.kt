package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val PLAYLIST_SIZE = 5
private const val MAX_HISTORY = 50

// Three outcomes for the song download: loading, done, or failed.
sealed interface UiState {
    object Loading : UiState
    data class Ready(val songs: List<Song>) : UiState
    data class Failed(val message: String) : UiState
}

class HomeViewModel : ViewModel() {
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    // ---------- Mood picking ----------
    // Which mood the user tapped (null = still on the quadrant screen) and the playlist built for it.
    // They live here, not in the screen, so they survive rotation and tab changes.
    var selectedMood by mutableStateOf<Mood?>(null)
        private set
    var playlist by mutableStateOf<List<Song>>(emptyList())
        private set

    // ---------- Data your statistics screen can read (same ViewModel, same Activity) ----------
    var moodHistory by mutableStateOf<List<Mood>>(emptyList())   // every mood picked, oldest first
        private set
    var likedIds by mutableStateOf<Set<Int>>(emptySet())         // ids of songs the user hearted
        private set
    var totalListenSec by mutableStateOf(0)                      // seconds of "playback" so far
        private set

    // The mood picked most often, or null if nothing has been picked yet.
    val favoriteMood: Mood?
        get() = moodHistory.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

    // ---------- Playback (simulated: a timer, no sound) ----------
    // currentIndex / isPlaying / positionSec are all a real player would need to report,
    // so swapping in MediaPlayer later only means replacing startTicking().
    var currentIndex by mutableStateOf(0)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionSec by mutableStateOf(0)
        private set
    private var tickJob: Job? = null

    val currentSong: Song?
        get() = playlist.getOrNull(currentIndex)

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
        stopPlayback()
        selectedMood = mood
        playlist = ready.songs.filter { it.mood == mood }.shuffled().take(PLAYLIST_SIZE)
        currentIndex = 0
        moodHistory = (moodHistory + mood).takeLast(MAX_HISTORY)
    }

    // Picks a random mood that actually has songs, then behaves exactly like a normal tap.
    fun surpriseMe() {
        val ready = _state.value as? UiState.Ready ?: return
        val options = Mood.entries.filter { mood -> ready.songs.any { it.mood == mood } }
        if (options.isNotEmpty()) pickMood(options.random())
    }

    fun clearMood() {
        stopPlayback()
        selectedMood = null
        playlist = emptyList()
        currentIndex = 0
    }

    // ---------- Playback controls ----------

    // The pager tells us which song is showing. Moving to another song restarts the bar.
    fun selectSong(index: Int) {
        if (index == currentIndex || index !in playlist.indices) return
        currentIndex = index
        positionSec = 0
    }

    fun togglePlay() {
        val song = currentSong ?: return
        if (isPlaying) {
            isPlaying = false
            tickJob?.cancel()
        } else {
            if (positionSec >= song.durationSec) positionSec = 0   // finished last time: start over
            isPlaying = true
            startTicking()
        }
    }

    fun seekTo(sec: Int) {
        val song = currentSong ?: return
        positionSec = sec.coerceIn(0, song.durationSec)
    }

    fun toggleLike(songId: Int) {
        likedIds = if (songId in likedIds) likedIds - songId else likedIds + songId
    }

    // Once per second: move the bar forward, count listening time, stop at the end of the song.
    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val song = currentSong ?: break
                positionSec += 1
                totalListenSec += 1
                if (positionSec >= song.durationSec) {
                    positionSec = song.durationSec
                    isPlaying = false
                    break
                }
            }
        }
    }

    private fun stopPlayback() {
        tickJob?.cancel()
        tickJob = null
        isPlaying = false
        positionSec = 0
    }
}