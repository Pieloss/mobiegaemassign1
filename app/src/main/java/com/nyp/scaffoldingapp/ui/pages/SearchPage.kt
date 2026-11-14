package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.Song
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


private val sampleSongs = listOf(
    Song(1, "Song 1", "Artist 1", 2.minutes + 15.seconds + 420.milliseconds),
    Song(2, "Song 2", "Artist 2",3.minutes + 30.seconds + 900.milliseconds),
    Song(3, "Song 3", "Artist 3",2.minutes + 45.seconds + 123.milliseconds)
)

class PlannerViewModel : ViewModel() {
    val songs = sampleSongs.toMutableStateList()
}


@Composable
fun SearchPage(modifier: Modifier = Modifier, vm: PlannerViewModel = viewModel()) {
    Column(modifier
        .fillMaxSize()
        .padding(16.dp)) {

        Text(text = "Search",  style = MaterialTheme.typography.headlineLarge)

        // Search bar to be here

        Spacer(Modifier.height(12.dp))

        LazyColumn(Modifier.weight(1f)) {
            items(vm.songs, key = { it.id }) { song ->
                SongRow(song)
            }
        }
    }
}

@Composable
private fun SongRow(song: Song, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable {  },
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Placeholder for song cover (maybe)
        Surface(
            modifier = Modifier.size(56.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = "cover?"
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            // Song name
            Text(
                text = song.name,
                style = MaterialTheme.typography.bodyLarge
            )
            // Artist name
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.weight(1f)) // Push the duration to the end of the row

        // Duration
        Text(text = formatDuration(song.duration))
    }
}

fun formatDuration(duration: Duration): String {
    val minutes = duration.inWholeMinutes
    val seconds = duration.inWholeSeconds % 60 // Modulo to get the remainder seconds

    // Locale.US to make sure numbers are formatted using western digits
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

