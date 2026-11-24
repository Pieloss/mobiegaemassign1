package com.nyp.scaffoldingapp.playlist

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException

class PlaylistViewModel : ViewModel() {

    private val _state = MutableStateFlow<PlaylistUiState>(PlaylistUiState.Loading)
    val state: StateFlow<PlaylistUiState> = _state

    init { load() }   // the first fetch starts when the ViewModel is created

    fun load() {
        viewModelScope.launch {
            _state.value = PlaylistUiState.Loading
            try {
                _state.value = PlaylistUiState.Ready(PlaylistApi.fetchSongs())
            } catch (e: SocketTimeoutException) {
                _state.value = PlaylistUiState.Failed("The server took too long to answer. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Playlist", "Load failed", e)   // NEW: for you, not the user
                _state.value = PlaylistUiState.Failed("No connection. Check your network and try again.")
            }
        }
    }
}