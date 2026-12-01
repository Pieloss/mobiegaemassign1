package com.nyp.scaffoldingapp.ui.pages

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

// ---------- The screen: decides which view to show ----------

@Composable
fun HomeScreen(modifier: Modifier = Modifier, vm: HomeViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val mood = vm.selectedMood

    // Back from a playlist returns to the mood picker. Back from the picker exits the app.
    BackHandler(enabled = mood != null) { vm.clearMood() }

    when (val current = state) {
        is UiState.Loading -> QuadrantSkeleton(modifier)
        is UiState.Failed -> ErrorView(current.message, onRetry = vm::load, modifier = modifier)
        is UiState.Ready -> if (mood == null) {
            MoodPicker(onPick = vm::pickMood, modifier = modifier)
        } else {
            PlaylistView(mood, vm.playlist, onBack = vm::clearMood, modifier = modifier)
        }
    }
}

// ---------- View 1: the four mood quadrants ----------

@Composable
private fun MoodTitle()
{
    Text(
        "How are you feeling today?",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(16.dp)
    )
}

@Composable
fun MoodPicker(onPick: (Mood) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        MoodTitle()
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mood.entries has 4 moods. chunked(2) makes two rows of two: this is the quadrant split.
            Mood.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { mood ->
                        MoodTile(mood, onClick = { onPick(mood) }, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodTile(mood: Mood, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // The tile shrinks slightly while pressed.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "press")

    Button(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = mood.color, contentColor = Color.White),
        modifier = modifier.scale(scale)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(mood.emoji, fontSize = 48.sp)
            Text(mood.label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// Grey placeholder blocks shown while the songs load, so the screen does not jump afterwards.
@Composable
private fun QuadrantSkeleton(modifier: Modifier = Modifier) {
    val grey = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier.fillMaxSize()) {
        MoodTitle()
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(2) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(2) {
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(24.dp))
                                .background(grey)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("Retry") }
    }
}

// ---------- View 2: the short playlist, swipe right for the next song ----------

@Composable
fun PlaylistView(mood: Mood, songs: List<Song>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(mood.color.copy(alpha = 0.12f))) {
        TextButton(onClick = onBack) { Text("<- Change mood") }

        if (songs.isEmpty()) {
            Text(
                "No ${mood.label.lowercase()} songs yet.",
                modifier = Modifier.padding(24.dp)
            )
        } else {
            val pagerState = rememberPagerState(pageCount = { songs.size })

            // reverseLayout = true flips the direction, so swiping RIGHT moves to the next song.
            HorizontalPager(
                state = pagerState,
                reverseLayout = true,
                contentPadding = PaddingValues(horizontal = 32.dp),
                pageSpacing = 16.dp,
                key = { songs[it].id },
                modifier = Modifier.weight(1f)
            ) { page ->
                SongCard(songs[page])
            }

            Text(
                "${pagerState.currentPage + 1} / ${songs.size}   ·   swipe right for the next song",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp)
            )
        }
    }
}

@Composable
private fun SongCard(song: Song, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxSize().padding(vertical = 24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = song.mood.color)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("♪", fontSize = 96.sp, color = Color.White)
            Spacer(Modifier.height(24.dp))
            Text(
                song.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                song.artist,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}