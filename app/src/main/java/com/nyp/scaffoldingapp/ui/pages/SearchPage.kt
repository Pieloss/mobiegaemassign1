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


private val sampleSongs = listOf(
    Song(1, "Song 1", "Artist 1"),
    Song(2, "Song 2", "Artist 2"),
    Song(3, "Song 3", "Artist 3")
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
    }
}

