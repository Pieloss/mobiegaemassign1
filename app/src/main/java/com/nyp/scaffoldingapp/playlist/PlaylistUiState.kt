package com.nyp.scaffoldingapp.playlist

sealed interface PlaylistUiState {
    object Loading : PlaylistUiState
    data class Ready(val songs: List<Song>) : PlaylistUiState
    data class Failed(val message: String) : PlaylistUiState
}