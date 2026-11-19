package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nyp.scaffoldingapp.Song

class SongDetailViewModel : ViewModel() {

}

@Composable
fun SongDetailPage(modifier: Modifier = Modifier, song: Song?, vm: SearchViewModel = viewModel()) {
    Text("hi the song passed is:$song")
}
