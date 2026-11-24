package com.nyp.scaffoldingapp.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import kotlin.time.Duration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import kotlin.time.Duration.Companion.seconds
@Composable
fun SongRow(song: Song, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(song.name, style = MaterialTheme.typography.bodyLarge)
            Text(song.artist, style = MaterialTheme.typography.bodySmall)
        }
        Text(song.durationMs.toString())
    }
}

fun Duration.format(): String {
    val total = inWholeSeconds
    return "%d:%02d".format(total / 60, total % 60)
}