package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.Song
import com.nyp.scaffoldingapp.SongApi
import com.nyp.scaffoldingapp.SongStore
import com.nyp.scaffoldingapp.ui.UiState
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.net.SocketTimeoutException
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration

class SearchViewModel : ViewModel() {

    // Private and mutable inside; public and read-only outside.
    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state

    init { load() }

    fun load() {
        // launch a coroutine in viewModelScope
        viewModelScope.launch {
            // Set state to loading
            _state.value = UiState.Loading
            try {
                // Try fetch songs
                val songs = SongApi.fetchSongs()
                SongStore.songs = songs // Store the songs so other scripts can also access (e.g. SongDetail)
                _state.value = UiState.Ready(songs)
            } catch (e: SocketTimeoutException) { // 1. Too slow
                _state.value = UiState.Failed("The server took too long to answer. Try again.")
            } catch (e: CancellationException) { // 2. the ViewModel is closing
                throw e
            } catch (e: Exception) { // 3. Everything else
                // Catch a failure, and set state to failed
                _state.value = UiState.Failed("No connection. Check your network and try again.")
            }
        }
    }

    var searchQuery by mutableStateOf("")
        private set // public get private set searchQuery

    fun updateSearchQuery(newQuery: String) {
        searchQuery = newQuery
    }

    // derivedStateOf triggers recomposition of ui only when the result actually changed
    val songsToShow by derivedStateOf {

        val currentState = state.value

        // 1. If not in ready state, there are no songs to show (empty list)
        // 1a. as? -> Try to convert current state to ready (if fail pass null to next step)
        // 1b. ?.songs -> If current state IS ready (not null), try to get the songs from it
        // 1c. ?: -> If final result is null (aka 1a or 1b failed), assign empty list to allSongs
        val allSongs = (currentState as? UiState.Ready)?.songs ?: emptyList()

        // 2. Filter based on search query
        if (searchQuery.isBlank()) {
            allSongs
        } else {
            allSongs.filter { it.doesMatchSearchQuery(searchQuery) }
        }
    }
}


@Composable
fun SearchPage(modifier: Modifier = Modifier, onSongClick: (Int) -> Unit = {}, vm: SearchViewModel = viewModel()) {
    // Subscribe: whenever the ViewModel sets a new state, this screen recomposes.
    val state by vm.state.collectAsState()

    when (val current = state) {
        is UiState.Loading -> Skeleton(vm)
        is UiState.Ready -> SongContent(current.songs, onSongClick = onSongClick, vm = vm)
        is UiState.Failed -> ErrorMessage(current.message, onRetry = vm::load)
    }
}

@Composable
private fun Skeleton(vm: SearchViewModel, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()
                    .padding(16.dp)) {

        SearchPageHeader()
        Spacer(Modifier.height(12.dp))
        SearchBar(vm)
        Spacer(Modifier.height(12.dp))

        // Grey boxes
        LazyColumn(
            userScrollEnabled = false,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(10) {
                Box(
                    Modifier
                        .height(56.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
    }
}

@Composable
private fun SongContent(songs: List<Song>, vm: SearchViewModel, onSongClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier
        .fillMaxSize()
        .padding(16.dp)) {

        SearchPageHeader()
        Spacer(Modifier.height(12.dp))
        SearchBar(vm)
        Spacer(Modifier.height(12.dp))

        // If songs to show is empty, show text to let user know
        if (vm.songsToShow.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Nothing matches your search.")
            }
        }
        // Else show the list of songs
        else {
            LazyColumn(Modifier.weight(1f)) {
                items(vm.songsToShow, key = { it.id }) { song ->
                    SongRow(song, onSongClick)
                }
            }
        }
    }
}

@Composable
private fun ErrorMessage(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Show error message
        Text(message, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(20.dp))

        // Button to retry loading
        Button(
            onClick = {
                onRetry()
            },
            modifier = Modifier.fillMaxWidth(0.5f).height(56.dp)
        ) {
            Text("Retry")
        }
    }
}

@Composable
private fun SearchPageHeader(modifier: Modifier = Modifier) {
    Text(text = "Search",  style = MaterialTheme.typography.headlineLarge)
}

@Composable
private fun SearchBar(vm: SearchViewModel, modifier: Modifier = Modifier) {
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
}

@Composable
private fun SongRow(song: Song, onSongClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onSongClick(song.id) },
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Song cover
        Surface(
            modifier = Modifier.size(56.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Image(
                painter = painterResource(id = song.coverImage),
                contentDescription = "${song.name} cover art",
                modifier = Modifier.fillMaxSize()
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
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Artist name
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(12.dp))

        // Duration
        Text(text = formatDuration(song.duration))
    }
}

private fun formatDuration(duration: Duration): String {
    val minutes = duration.inWholeMinutes
    val seconds = duration.inWholeSeconds % 60 // Modulo to get the remainder seconds

    // Locale.US to make sure numbers are formatted using western digits
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

