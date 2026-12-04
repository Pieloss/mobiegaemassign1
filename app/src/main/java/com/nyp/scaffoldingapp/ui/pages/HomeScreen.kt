package com.nyp.scaffoldingapp.ui.pages

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import com.nyp.scaffoldingapp.Mood
import com.nyp.scaffoldingapp.Song
import com.nyp.scaffoldingapp.ui.UiState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

// ---------- The screen: decides which view to show ----------

@Composable
fun HomeScreen(modifier: Modifier = Modifier, vm: HomeViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val mood = vm.selectedMood
    var showStats by rememberSaveable { mutableStateOf(false) }

    // Back from a playlist returns to the mood picker. Back from the picker exits the app.
    BackHandler(enabled = mood != null) { vm.clearMood() }
    // Declared last, so it takes priority: Back from stats returns to Home.
    BackHandler(enabled = showStats) { showStats = false }

    if (showStats) {
        Column(modifier.fillMaxSize()) {
            TextButton(onClick = { showStats = false }) { Text("← Back") }
            StatsScreen(modifier = Modifier.weight(1f), vm = vm)
        }
    } else {
        when (val current = state) {
            is UiState.Loading -> QuadrantSkeleton(modifier)
            is UiState.Failed -> ErrorView(current.message, onRetry = vm::load, modifier = modifier)
            is UiState.Ready -> if (mood == null) {
                MoodPicker(
                    history = vm.moodHistory,
                    onPick = vm::pickMood,
                    onSurprise = vm::surpriseMe,
                    onOpenStats = { showStats = true },
                    modifier = modifier
                )
            } else {
                PlaylistView(mood, vm, onBack = vm::clearMood, modifier = modifier)
            }
        }
    }
}

// ---------- View 1: greeting, mood history, the four quadrants, Surprise me ----------

@Composable
private fun MoodHeader(history: List<Mood>) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }

    Column(Modifier.padding(16.dp)) {
        Text(greeting, style = MaterialTheme.typography.titleMedium)
        Text(
            "How are you feeling today?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Only shown once the user has picked at least one mood.
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Recent:", style = MaterialTheme.typography.bodyMedium)
                history.takeLast(5).forEach { mood -> MoodChip(mood) }
                Spacer(Modifier.weight(1f))
                Text("${history.size} check-ins", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MoodChip(mood: Mood) {
    Box(
        modifier = Modifier.size(28.dp).clip(CircleShape).background(mood.color),
        contentAlignment = Alignment.Center
    ) {
        Text(mood.emoji, fontSize = 14.sp)
    }
}

@Composable
fun MoodPicker(
    history: List<Mood>,
    onPick: (Mood) -> Unit,
    onSurprise: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        MoodHeader(history)

        // weight(1f): the quadrants take only the space LEFT OVER, so the header and button stay visible.
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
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

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = onSurprise, modifier = Modifier.weight(1f)) {
                Text("🎲  Surprise me")
            }
            OutlinedButton(onClick = onOpenStats, modifier = Modifier.weight(1f)) {
                Text("📊  My Wrapped")
            }
        }
    }
}

@Composable
private fun MoodTile(mood: Mood, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // 1. Press: the tile shrinks with a little bounce while held.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "press"
    )

    // 2. Entrance: each tile rises into place and fades in, one after another (ordinal = 0..3).
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(mood.ordinal * 60L)
        appear.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
    }

    // 3. Passive: the emoji floats and tilts forever. Different speed per mood so they don't move in lockstep.
    val infinite = rememberInfiniteTransition(label = "float")
    val bob by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000 + mood.ordinal * 250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    Button(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = mood.color, contentColor = Color.White),
        modifier = modifier
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 48.dp.toPx()   // starts 48dp low
            }
            .scale(scale)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                mood.emoji,
                fontSize = 48.sp,
                modifier = Modifier.graphicsLayer {
                    translationY = bob * 6.dp.toPx()   // floats up to 6dp up and down
                    rotationZ = bob * 6f               // tilts up to 6 degrees each way
                }
            )
            Text(mood.label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// Grey placeholder blocks shown while the songs load, so the screen does not jump afterwards.
@Composable
private fun QuadrantSkeleton(modifier: Modifier = Modifier) {
    val grey = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier.fillMaxSize()) {
        MoodHeader(history = emptyList())
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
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
        // Stands in for the Surprise me button.
        Box(
            Modifier.fillMaxWidth().padding(12.dp).height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(grey)
        )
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

// ---------- View 2: the short playlist with a player ----------

// Takes the whole ViewModel because it needs six values and six actions from it.
@Composable
fun PlaylistView(mood: Mood, vm: HomeViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val songs = vm.playlist

    Column(modifier.fillMaxSize().background(mood.color.copy(alpha = 0.12f))) {
        TextButton(onClick = onBack) { Text("<- Change mood") }

        if (songs.isEmpty()) {
            Text(
                "No ${mood.label.lowercase()} songs yet.",
                modifier = Modifier.padding(24.dp)
            )
        } else {
            val pagerState = rememberPagerState(pageCount = { songs.size })
            val scope = rememberCoroutineScope()

            // The pager decides which song is showing. When it settles on a page, tell the ViewModel.
            LaunchedEffect(pagerState.settledPage) { vm.selectSong(pagerState.settledPage) }

            // reverseLayout = true flips the direction, so swiping RIGHT moves to the next song.
            HorizontalPager(
                state = pagerState,
                reverseLayout = true,
                contentPadding = PaddingValues(horizontal = 32.dp),
                pageSpacing = 16.dp,
                key = { songs[it].id },
                modifier = Modifier.weight(1f)
            ) { page ->
                SongCard(songs[page], isPlaying = vm.isPlaying && page == pagerState.currentPage)
            }

            val current = vm.currentSong
            if (current != null) {
                PlayerControls(
                    song = current,
                    color = mood.color,
                    isPlaying = vm.isPlaying,
                    positionSec = vm.positionSec,
                    liked = current.id in vm.likedIds,
                    hasPrevious = pagerState.currentPage > 0,
                    hasNext = pagerState.currentPage < songs.lastIndex,
                    onPlayPause = vm::togglePlay,
                    onSeek = vm::seekTo,
                    onPrevious = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    onNext = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                    onLike = { vm.toggleLike(current.id) }
                )
            }

            Text(
                "${pagerState.currentPage + 1} / ${songs.size}   ·   swipe right for the next song",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun SongCard(song: Song, isPlaying: Boolean, modifier: Modifier = Modifier) {
    // The note swells while this song is playing.
    val noteScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "note"
    )

    Card(
        modifier = modifier.fillMaxSize().padding(vertical = 24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = song.mood?.color ?: MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(song.coverImage),
                contentDescription = "${song.name} cover art",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .scale(noteScale)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                song.name,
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

// The duration bar (a Slider, so you can drag to seek), the times, and the buttons.
@Composable
private fun PlayerControls(
    song: Song,
    color: Color,
    isPlaying: Boolean,
    positionSec: Int,
    liked: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onLike: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Slider(
            value = positionSec.toFloat(),
            onValueChange = { onSeek(it.toInt()) },
            valueRange = 0f..song.durationSec.toFloat(),
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(positionSec), style = MaterialTheme.typography.bodySmall)
            Text(formatTime(song.durationSec), style = MaterialTheme.typography.bodySmall)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ){

            // The transport buttons are centered on their own. The heart sits at the right edge of the same Box, so it can't push them off-center.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(onClick = onNext, enabled = hasNext) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
                    }

                    Button(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    IconButton(onClick = onPrevious, enabled = hasPrevious) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
                    }
                }

                IconButton(onClick = onLike, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(
                        imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (liked) "Unlike" else "Like",
                        tint = Color(0xFFE53935)
                    )
                }
            }
        }
    }
}

// 185 seconds -> "3:05"
private fun formatTime(totalSec: Int): String = "%d:%02d".format(totalSec / 60, totalSec % 60)