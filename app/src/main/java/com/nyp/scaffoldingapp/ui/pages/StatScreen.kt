package com.nyp.scaffoldingapp.ui.pages

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import kotlin.math.roundToInt
import com.nyp.scaffoldingapp.Mood
import com.nyp.scaffoldingapp.Song
import com.nyp.scaffoldingapp.ui.UiState
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nyp.scaffoldingapp.ListeningStats

// ---------- The screen: a "Wrapped" for the moods the user has picked ----------

// Calling viewModel() from the same Activity as HomeScreen returns the SAME HomeViewModel,
// so this page reads exactly what the home page records.
@Composable
fun StatsScreen(modifier: Modifier = Modifier, vm: HomeViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val songs = (state as? UiState.Ready)?.songs.orEmpty()
    val likedSongs = songs.filter { it.id in vm.likedIds }

    val history = vm.moodHistory
    val counts = history.groupingBy { it }.eachCount()   // e.g. {HAPPY=3, SAD=1}
    val topMood = vm.favoriteMood

    // flips to true once when the page appears, so the numbers count up and the bars grow.
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Your Mood Wrapped",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        val hasAnything = topMood != null || ListeningStats.totalSeconds > 0

        if (!hasAnything) {
            EmptyStats()
        } else {
            if (topMood != null) {
                TopMoodCard(topMood, picks = counts[topMood] ?: 0, started = started)
            }

            val checkIns by animateIntAsState(if (started) history.size else 0, tween(600), label = "checkIns")
            val listenSec by animateIntAsState(if (started) ListeningStats.totalSeconds else 0, tween(600), label = "listen")
            val liked by animateIntAsState(if (started) likedSongs.size else 0, tween(600), label = "liked")

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Check-ins", "$checkIns", Modifier.weight(1f))
                StatCard("Listened", formatListening(listenSec), Modifier.weight(1f))
                StatCard("Liked", "$liked", Modifier.weight(1f))
            }

            TopListens()

            if (topMood != null) {
                MoodBreakdown(counts, total = history.size, started = started)
            }
        }

        LikedSongs(likedSongs)
    }
}

// ---------- The big "top mood" card ----------

@Composable
private fun TopMoodCard(mood: Mood, picks: Int, started: Boolean) {
    // The emoji pops in with a bounce when the page appears.
    val emojiScale by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "emoji"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = mood.color)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "YOUR TOP MOOD",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
            Text(mood.emoji, fontSize = 80.sp, modifier = Modifier.scale(emojiScale))
            Text(
                mood.label,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                if (picks == 1) "picked once" else "picked $picks times",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

// ---------- Three small number cards ----------

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------- One bar per mood, as a share of all check-ins ----------

@Composable
private fun MoodBreakdown(counts: Map<Mood, Int>, total: Int, started: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Your moods", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Mood.entries.forEach { mood ->
                val fraction = if (total == 0) 0f else (counts[mood] ?: 0).toFloat() / total
                // Each bar grows from empty, a little later than the one above it.
                val animated by animateFloatAsState(
                    targetValue = if (started) fraction else 0f,
                    animationSpec = tween(700, delayMillis = mood.ordinal * 100),
                    label = "bar"
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(mood.emoji, fontSize = 24.sp, modifier = Modifier.width(36.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(animated)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(mood.color)
                        )
                    }
                    Text(
                        "${(fraction * 100).roundToInt()}%",
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp)
                    )
                }
            }
        }
    }
}

// ---------- Songs the user hearted ----------

@Composable
private fun LikedSongs(songs: List<Song>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Songs you liked", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (songs.isEmpty()) {
                Text("Tap the heart on a song and it will show up here.")
            } else {
                // A plain forEach, not a LazyColumn this page already scrolls, and a lazy list inside a scrolling Column crashes.
                songs.forEach { song ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(song.mood?.color ?: MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(song.coverImage),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column {
                            Text(song.name, fontWeight = FontWeight.Bold)
                            Text(song.artist, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

// ---------- Shown before the user has picked any mood ----------

@Composable
private fun EmptyStats() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🎧", fontSize = 56.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Nothing to unwrap yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Pick a mood on the Home page and play a few songs to build your Wrapped.",
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------- Most listened songs and playlist across every page ----------

@Composable
private fun TopListens() {
    val song = ListeningStats.topSong
    val playlist = ListeningStats.topPlaylist

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Most listened", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (song == null || playlist == null) {
                Text("Play a song on any page to see your top song and playlist here.")
            } else {
                TopRow(
                    lead = {
                        Image(
                            painter = painterResource(song.coverImage),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                        )
                    },
                    label = "Top song",
                    title = song.name,
                    detail = "${song.artist} · ${formatListening(ListeningStats.secondsFor(song.id))}"
                )
                TopRow(
                    lead = { Text("📻", fontSize = 32.sp, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center) },
                    label = "Top playlist",
                    title = playlist.name,
                    detail = formatListening(playlist.seconds)
                )
            }
        }
    }
}

@Composable
private fun TopRow(lead: @Composable () -> Unit, label: String, title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        lead()
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(title, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// 65 seconds -> "1m 05s", 40 seconds -> "40s"
private fun formatListening(sec: Int): String =
if (sec < 60) "${sec}s" else "${sec / 60}m ${"%02d".format(sec % 60)}s"