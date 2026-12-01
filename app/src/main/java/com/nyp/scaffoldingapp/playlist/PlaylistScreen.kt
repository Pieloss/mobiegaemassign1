package com.nyp.scaffoldingapp.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PlaylistHeader(songCount: Int, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text("Your Playlist", style = MaterialTheme.typography.headlineMedium)
        Text(
            "$songCount ${if (songCount == 1) "song" else "songs"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PlaylistScreen(
    modifier: Modifier = Modifier,
    vm: PlaylistViewModel = viewModel()
) {
    val state by vm.state.collectAsState()
    val song = vm.currentSong

    BackHandler(enabled = song != null) {
        vm.closeSong()
    }

    if (song != null) {
        NowPlayingScreen(
            song = song,
            isPlaying = vm.isPlaying,
            onTogglePlay = { vm.togglePlay() },
            onNext = { vm.next() },
            onPrevious = { vm.previous() },
            modifier = modifier
        )
    } else {
        when (val current = state) {
            is PlaylistUiState.Loading -> LoadingSkeleton(modifier)
            is PlaylistUiState.Ready -> SongList(
                songs = current.songs,
                onSongClick = { vm.openSong(it) },
                modifier = modifier
            )
            is PlaylistUiState.Failed -> ErrorView(current.message, { vm.load() }, modifier)
        }
    }
}

@Composable
fun SongList(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    if (songs.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No songs yet", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item { PlaylistHeader(songs.size) }
            items(songs, key = { it.id }) { song ->
                SongRow(song, onClick = { onSongClick(song) })
            }
        }
    }
}

@Composable
fun LoadingSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        repeat(6) {
            Box(
                Modifier
                    .padding(vertical = 12.dp)
                    .height(20.dp)
                    .fillMaxWidth(0.6f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("Retry") }
    }
}