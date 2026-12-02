package com.nyp.scaffoldingapp.ui

import com.nyp.scaffoldingapp.Song

sealed interface UiState {
    object Loading : UiState
    data class Ready(val songs: List<Song>) : UiState
    data class Failed(val message: String) : UiState
}
