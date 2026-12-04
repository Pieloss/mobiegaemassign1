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
import com.nyp.scaffoldingapp.AudioPlayer
import com.nyp.scaffoldingapp.ListeningStats
import com.nyp.scaffoldingapp.Mood
import com.nyp.scaffoldingapp.Song
import com.nyp.scaffoldingapp.SongStore
import com.nyp.scaffoldingapp.ui.UiState

private const val PLAYLIST_SIZE = 5
private const val MAX_HISTORY = 50

class HomeViewModel : ViewModel() {
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    var selectedMood by mutableStateOf<Mood?>(null)
        private set
    var playlist by mutableStateOf<List<Song>>(emptyList())
        private set

    var moodHistory by mutableStateOf<List<Mood>>(emptyList())   // every mood picked, oldest first
        private set

    val likedIds: Set<Int>
        get() = ListeningStats.likedIds

    //the mood picked most often or null if nothing has been picked yet
    val favoriteMood: Mood?
        get() = moodHistory.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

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
                _state.value = UiState.Ready(SongStore.load())
            } catch (e: Exception) {
                _state.value = UiState.Failed("Could not load songs. Check your connection and try again.")
            }
        }
    }

    fun pickMood(mood: Mood) {
        val ready = _state.value as? UiState.Ready ?: return
        stopPlayback()
        selectedMood = mood
        playlist = ready.songs.filter { it.mood == mood }.shuffled().take(PLAYLIST_SIZE)
        currentIndex = 0
        moodHistory = (moodHistory + mood).takeLast(MAX_HISTORY)
    }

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

    //if another page starts playing then Home stops itself (timer and button included)
    private fun claimAudio() = AudioPlayer.claim(this) {
        isPlaying = false
        tickJob?.cancel()
        AudioPlayer.stop()
    }

    //the pager tells us which song is showing and moving to another song restarts the bar and the sound
    fun selectSong(index: Int) {
        if (index == currentIndex || index !in playlist.indices) return
        currentIndex = index
        positionSec = 0
        val song = currentSong ?: return
        if (isPlaying) AudioPlayer.play(song, 0L, fade = true)
    }

    fun togglePlay() {
        val song = currentSong ?: return
        if (isPlaying) {
            isPlaying = false
            tickJob?.cancel()
            AudioPlayer.pause()
        } else {
            if (positionSec >= song.durationSec) positionSec = 0//start over if finished
            isPlaying = true
            claimAudio()
            AudioPlayer.play(song, positionSec * 1000L)
            startTicking()
        }
    }

    fun seekTo(sec: Int) {
        val song = currentSong ?: return
        positionSec = sec.coerceIn(0, song.durationSec)
        if (isPlaying) AudioPlayer.play(song, positionSec * 1000L)
    }

    fun toggleLike(songId: Int) = ListeningStats.toggleLike(songId)

    //once per second move the bar forward then report the listening and stop at the end of the song
    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val song = currentSong ?: break
                positionSec += 1
                ListeningStats.addListen(song.id, "${selectedMood?.label ?: "Mood"} mix")
                if (positionSec >= song.durationSec) {
                    positionSec = song.durationSec
                    isPlaying = false
                    AudioPlayer.stop()
                    break
                }
            }
        }
    }

    private fun stopPlayback() {
        if (isPlaying) AudioPlayer.stop()//only silence the player if Home was playing
        tickJob?.cancel()
        tickJob = null
        isPlaying = false
        positionSec = 0
    }
}