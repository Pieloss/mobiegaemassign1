package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.Song
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


private val sampleSongs = listOf(
    Song(1, "Song 1", "Artist 1", 2.minutes + 15.seconds + 420.milliseconds),
    Song(2, "Song 2", "Artist 2", 3.minutes + 30.seconds + 900.milliseconds),
    Song(3, "Song 3", "Artist 2", 2.minutes + 45.seconds + 123.milliseconds),
    Song(4, "Song 4", "Artist 3", 3.minutes + 12.seconds + 550.milliseconds),
    Song(5, "Song 5", "Artist 3", 4.minutes + 5.seconds + 80.milliseconds),
    Song(6, "Song 6", "Artist 3", 2.minutes + 58.seconds + 740.milliseconds),
    Song(7, "Song 7", "Artist 4", 3.minutes + 42.seconds + 210.milliseconds),
    Song(8, "Song 8", "Artist 4", 5.minutes + 10.seconds + 990.milliseconds),
    Song(9, "Song 9", "Artist 4", 3.minutes + 45.seconds + 600.milliseconds),
    Song(10, "Song 10", "Artist 4", 2.minutes + 30.seconds + 810.milliseconds),
    Song(11, "Song 11", "Artist 5", 4.minutes + 12.seconds + 450.milliseconds),
    Song(12, "Song 12", "Artist 5", 3.minutes + 55.seconds + 300.milliseconds),
    Song(13, "Song 13", "Artist 5", 2.minutes + 19.seconds + 950.milliseconds),
    Song(14, "Song 14", "Artist 5", 3.minutes + 42.seconds + 150.milliseconds),
    Song(15, "Song 15", "Artist 5", 1.minutes + 58.seconds + 620.milliseconds)
)

class SearchViewModel : ViewModel() {
    private val songs = sampleSongs.toMutableStateList()
    var searchQuery by mutableStateOf("")
        private set // public get private set searchQuery

    fun updateSearchQuery(newQuery: String) {
        searchQuery = newQuery
    }

    val songsToShow by derivedStateOf { // derivedStateOf triggers recomposition of ui only when the result actually changed

        // If user hasn't searched anything, show all songs
        if (searchQuery.isBlank()) {
            songs
        }
        // Else filter to the ones that match query
        else {
            songs.filter {
                it.doesMatchSearchQuery(searchQuery)
            }
        }
    }
}


@Composable
fun SearchPage(modifier: Modifier = Modifier, vm: SearchViewModel = viewModel()) {
    Column(modifier
        .fillMaxSize()
        .padding(16.dp)) {

        Text(text = "Search",  style = MaterialTheme.typography.headlineLarge)

        Spacer(Modifier.height(12.dp))

        // Search bar
        OutlinedTextField(
            value = vm.searchQuery,
            onValueChange = { vm.updateSearchQuery(it) },
            placeholder = { Text("Search for songs") },
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = "Search Icon"
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        if (vm.songsToShow.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Nothing matches your search.")
            }
        }
        else {
            // Song list
            LazyColumn(Modifier.weight(1f)) {
                items(vm.songsToShow, key = { it.id }) { song ->
                    SongRow(song)
                }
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

