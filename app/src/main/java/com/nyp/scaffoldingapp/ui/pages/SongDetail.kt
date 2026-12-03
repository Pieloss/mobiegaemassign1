package com.nyp.scaffoldingapp.ui.pages

import android.app.Application
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.Song
import com.nyp.scaffoldingapp.SongStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

// Using AndroidViewModel because context is needed for the media player
class SongDetailViewModel(application: Application) : AndroidViewModel(application) {
    private var playbackJob: Job? = null // To track the coroutine for cancelling

    var sliderPosition by mutableFloatStateOf(0f)
        private set

    fun updateSliderPosition(newPosition: Float) {
        sliderPosition = newPosition.coerceIn(0f, 1f)
    }

    var isPlaying by mutableStateOf(false)
        private set

    fun togglePauseButtonStatus() {
        isPlaying = !isPlaying
        if (isPlaying) mediaPlayer?.start() // Resume
        else mediaPlayer?.pause() // Pause
        updatePlaybackTimer()
    }

    var isScrubbing by mutableStateOf(false)
        private set

    fun toggleIsScrubbing(newFlag: Boolean) {
        isScrubbing = newFlag

        if (isScrubbing) mediaPlayer?.pause() // Scrubbing
        else if (isPlaying) mediaPlayer?.start() // No longer scrubbing AND is playing
    }

    var currentSongId by mutableIntStateOf(-1)
        private set

    fun updateCurrentSongId(newId: Int) {
        currentSongId = newId
        updateSliderPosition(0.0f)
        loadAudioForSong(song)
        updatePlaybackTimer()
    }

    // Duration calculations
    val song: Song by derivedStateOf {
        SongStore.songs.find { it.id == currentSongId } ?: Song.EMPTY
    }

    val progress: Double by derivedStateOf {
        sliderPosition.coerceIn(0f, 1f).toDouble()
    }

    val elapsedDuration: Duration by derivedStateOf {
        song.duration * progress
    }

    val remainingDuration: Duration by derivedStateOf {
        song.duration - elapsedDuration
    }

    private var elapsedMs = 0L // For the song duration
    private var mediaPlayer : MediaPlayer? = null

    private fun updatePlaybackTimer() {
        playbackJob?.cancel()
        val totalMs = song.duration.inWholeMilliseconds
        if (!isPlaying || song == Song.EMPTY || totalMs <= 0L) return

        playbackJob = viewModelScope.launch {
            val tickMs = 100L

            while (isActive && isPlaying) {
                delay(tickMs.milliseconds) // The slider bar updates every delay
                if (isScrubbing) continue

                // If the media player is playing, increment elapsed
                if (mediaPlayer?.isPlaying == true) {
                    elapsedMs += tickMs
                }

                // If the elapsed time has reached the song's duration, song has ended
                if (elapsedMs >= totalMs) {
                    endSong()
                    break
                }

                sliderPosition = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) // Update slider
            }
        }
    }

    private fun endSong() {
        isPlaying = false
        mediaPlayer?.pause()
        mediaPlayer?.seekTo(0)
        elapsedMs = 0L
        updateSliderPosition(0.0f)
    }

    fun loadAudioForSong(song: Song) {
        // Stop media player and reset variables
        isPlaying = false
        mediaPlayer?.stop()
        mediaPlayer?.release()
        elapsedMs = 0L
        updateSliderPosition(0.0f)

        val context = getApplication<Application>().applicationContext
        val player = MediaPlayer.create(context, song.audioKey) ?: return // Return if player is null

        // If audio has finished but specified song duration hasn't ended, play the audio again (like looping)
        player.setOnCompletionListener { mp ->
            if (isPlaying && elapsedMs < song.duration.inWholeMilliseconds) {
                mp.seekTo(0)
                mp.start()
            }
        }

        mediaPlayer = player // Save the player
        player.start() // Start player
        isPlaying = true
    }

    fun seekAudioTo(newSliderPosition: Float) {
        // Get the total song duration
        val totalSongMs = song.duration.inWholeMilliseconds
        if (song == Song.EMPTY || totalSongMs <= 0L) return

        val clampedPos = newSliderPosition.coerceIn(0f, 1f) // Clamp new slider position
        val targetElapsedMs = (clampedPos * totalSongMs).toLong() // Of the song duration
        elapsedMs = targetElapsedMs

        val player = mediaPlayer ?: return // Return if player is null

        // Get the current duration of the player
        val audioDurationMs = try {
            player.duration
        } catch (_: IllegalStateException) {
            -1 // Fallback value
        }

        // Calculate the ms to seek to
        val seekMs = if (audioDurationMs > 0) {
            // Modulo to get the remainder, which is the ms to seek to
            // E.g. if song duration is 100s and raw audio is only 50s long, scrubbing to 60s gives 10s as a remainder (60 % 50)
            // Which means the player should seek to 10s into the next loop of the song
            (targetElapsedMs % audioDurationMs.toLong()).toInt()
        } else {
            -1
        }

        // Seek to if seekMs is valid
        if (seekMs >= 0) {
            player.seekTo(seekMs)
        }
    }

    private fun releaseMediaPlayer() {
        playbackJob?.cancel()
        playbackJob = null
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: IllegalStateException) { // Ignore if it's already stopped or not prepared
            } finally {
                player.release()
            }
        }
        mediaPlayer = null
    }

    override fun onCleared() {
        super.onCleared() // Runs the parent class's onCleared
        releaseMediaPlayer()
    }
}

@Composable
fun SongDetailPage(modifier: Modifier = Modifier, songId: Int, onBack: () -> Unit, vm: SongDetailViewModel = viewModel()) {
    // Back handler
    BackHandler(enabled = true) {
        onBack()
    }

    // If it's a different song, update song id (and to reset slider)
    if (songId != vm.currentSongId) {
        vm.updateCurrentSongId(songId)
    }

    if (songId== -1) {
        NoSongMessage("No song currently selected.")
    }
    else {
        val song = SongStore.songs.find { it.id == songId } ?: Song.EMPTY

        if (song.id == -1) {
            NoSongMessage("Unable to show song details.")
        }
        else {
            ShowSongDetails(song, onBack, vm = vm)
        }
    }
}

@Composable
fun NoSongMessage(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class) // To get rid of the warning when modifying thumb parameter in the slider
@Composable
fun ShowSongDetails(song: Song, onBack: () -> Unit, modifier: Modifier = Modifier, vm: SongDetailViewModel) {
    Column(modifier = modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp)) {

        // Top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            IconButton(
                onClick = { onBack() },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrowback),
                    contentDescription = "Arrow Back Icon"
                )
            }

            Text(
                text = "Song Details",
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Spacer(Modifier.height(24.dp))

        // Cover
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.0f),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp)
            ) {
                Image(
                    painter = painterResource(id = song.coverImage),
                    contentDescription = "${song.name} cover art",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Song name and artist
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                // Song name
                Text(
                    text = song.name,
                    style = MaterialTheme.typography.titleLarge
                )
                // Artist name
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Progress bar
        Slider(
            value = vm.sliderPosition,
            onValueChange = {
                vm.updateSliderPosition(it)
                vm.toggleIsScrubbing(true)
            },
            onValueChangeFinished = {
                vm.toggleIsScrubbing(false)
                vm.seekAudioTo(vm.sliderPosition)
            },
            valueRange = 0f..1f,
            // Change the draggable part to a circle
            thumb = {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(6.dp), // Make the track thinner
                    thumbTrackGapSize = 0.dp, // Remove the gap around the thumb
                    drawStopIndicator = {} // Hide the stop indicator at the end of the bar
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween // Elapsed is at the front, remaining at the back
        ) {
            // Elapsed duration
            Text(
                text = formatDuration(vm.elapsedDuration),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Remaining duration
            Text(
                text = formatDuration(vm.remainingDuration),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        // Pause button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Button(
                onClick = { vm.togglePauseButtonStatus() },
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp), // Remove padding to stop the icon from shrinking to fit with padding
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight()
            ) {
                Icon(
                    painter = painterResource(
                        id = if (vm.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = if (vm.isPlaying) "Pause Icon" else "Play Icon"
                )
            }
        }
    }
}

private fun formatDuration(duration: Duration): String {
    val minutes = duration.inWholeMinutes
    val seconds = duration.inWholeSeconds % 60 // Modulo to get the remainder seconds

    // Locale.US to make sure numbers are formatted using western digits
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
