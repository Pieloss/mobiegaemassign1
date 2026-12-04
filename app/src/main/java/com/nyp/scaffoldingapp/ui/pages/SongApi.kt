package com.nyp.scaffoldingapp.ui.pages

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

// The data layer: the only code that touches the network or knows the JSON field names.
object SongApi {
    private const val ENDPOINT = "https://wph35d.mockapi.dog/"
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchSongs(): List<Song> = withContext(Dispatchers.IO) {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    // JSON text -> list of Song. If your JSON field names differ, change them here and nowhere else.
    private fun parse(body: String): List<Song> {
        val array = JSONArray(body)
        return (0 until array.length()).mapNotNull { i ->
            val obj = array.getJSONObject(i)
            val mood = Mood.fromApi(obj.getString("mood")) ?: return@mapNotNull null // skip unknown moods
            Song(
                id = obj.getInt("id"),
                title = obj.getString("title"),
                artist = obj.getString("artist"),
                mood = mood,
                // optInt returns the default instead of crashing when the key is missing
                durationSec = obj.optInt("durationSec", 180).coerceAtLeast(1)
            )
        }
    }
}