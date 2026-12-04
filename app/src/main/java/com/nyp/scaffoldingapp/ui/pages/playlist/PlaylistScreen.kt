package com.nyp.scaffoldingapp.ui.pages.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.ui.UiState
import com.nyp.scaffoldingapp.Song

@Composable
fun PlaylistHeader(
    title: String,
    songCount: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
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

    BackHandler(enabled = song != null || vm.openPlaylistId != null) {
        if (song != null) vm.closeSong() else vm.closePlaylist()
    }

    if (song != null) {
        NowPlayingScreen(
            song = song,
            isPlaying = vm.isPlaying,
            onTogglePlay = { vm.togglePlay() },
            onNext = { vm.next() },
            onPrevious = { vm.previous() },
            modifier = modifier,
            progressSeconds = vm.progressSeconds,
            onSeek = { vm.seekTo(it) }
        )
    } else {
        when (val current = state) {
            is UiState.Loading -> LoadingSkeleton(modifier)
            is UiState.Ready -> {
                val playlists = buildPlaylists(current.songs, vm.favouriteIds)
                val open = playlists.firstOrNull { it.id == vm.openPlaylistId }
                if (open == null) {
                    PlaylistGrid(playlists, onPlaylistClick = { vm.openPlaylist(it.id) }, modifier = modifier)
                } else {
                    SongList(
                        title = open.name,
                        songs = open.songs,
                        favouriteIds = vm.favouriteIds,
                        sortOption = vm.sortOption,
                        onSortChange = { vm.setSort(it) },
                        onFavouriteClick = { vm.toggleFavourite(it) },
                        onSongClick = { vm.openSong(it) },
                        modifier = modifier
                    )
                }
            }
            is UiState.Failed -> ErrorView(current.message, { vm.load() }, modifier)
        }
    }
}

@Composable
fun SongList(
    title: String,
    songs: List<Song>,
    favouriteIds: Set<Int>,
    sortOption: SortOption,
    onSortChange: (SortOption) -> Unit,
    onFavouriteClick: (Song) -> Unit,
    onSongClick: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedSongs = when (sortOption) {
        SortOption.DEFAULT -> songs
        SortOption.NAME -> songs.sortedBy { it.name.uppercase() }
        SortOption.DURATION -> songs.sortedBy { it.duration }
    }

    if (songs.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No songs yet", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item { PlaylistHeader(title, songs.size) }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SortOption.entries.forEach { option ->
                        FilterChip(
                            selected = option == sortOption,
                            onClick = { onSortChange(option) },
                            label = { Text(option.label) }
                        )
                    }
                }
            }
            items(sortedSongs, key = { it.id }) { song ->
                SongRow(song = song,
                    isFavourite = song.id in favouriteIds,
                    onFavouriteClick = { onFavouriteClick(song) },
                    onClick = { onSongClick(song) }
                )
            }
        }
    }
}

@Composable
fun PlaylistGrid(
    playlists: List<Playlist>,
    onPlaylistClick: (Playlist) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Your Library", style = MaterialTheme.typography.headlineMedium)
        }
        items(playlists, key = { it.id }) { playlist ->
            PlaylistTile(playlist, onClick = { onPlaylistClick(playlist) })
        }
    }
}

@Composable
fun PlaylistTile(playlist: Playlist, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clickable(onClick = onClick)) {
        val firstSong = playlist.songs.firstOrNull()
        if (firstSong != null) {
            Image(
                painter = painterResource(firstSong.coverImage),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    playlist.name.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(playlist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${playlist.songs.size} songs",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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