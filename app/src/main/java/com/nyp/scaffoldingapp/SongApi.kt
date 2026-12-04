package com.nyp.scaffoldingapp

import androidx.annotation.DrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Duration.Companion.milliseconds

object SongApi {
    private const val ENDPOINT = "https://wph35d.mockapi.dog/"
    private const val TIMEOUT_MS = 10_000

    // Main-safe: switches to the IO thread itself, so it can be called from anywhere.
    suspend fun fetchSongs(): List<Song> = withContext(Dispatchers.IO) {
        // 1: open an HttpURLConnection to ENDPOINT.
        //         Set requestMethod to "GET", and connectTimeout / readTimeout to TIMEOUT_MS.
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        // 2: read connection.inputStream as text.
        //         Call connection.disconnect() in a finally block.
        try {
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            // 3: return parse(body)
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): List<Song> {
        // 1: Turn the text into a json
        val rootJson = JSONObject(body)

        // 2: Get the songs array from the json
        val jsonArray = rootJson.getJSONArray("songs")
        val songList = mutableListOf<Song>()

        // 3: Loop through the array
        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(i)

            // Add each song to the list
            songList.add(
                Song(
                    id = item.getInt("id"),
                    name = item.getString("name"),
                    artist = item.getString("artist"),
                    duration = item.getLong("durationMs").milliseconds,
                    coverImage = coverResForKey(item.getString("coverKey")),
                    audioKey = audioResForKey(item.getString("audioKey")),
                    mood = Mood.fromApi(item.optString("mood"))
                )

            )
        }

        // 4. Return the list
        return songList
    }

    // Helper to map the key to its cover image
    @DrawableRes
    fun coverResForKey(key: String?): Int = when (key) { // when key is sort of like a switch statement
        "cover_1" -> R.drawable.cover_1
        "cover_2" -> R.drawable.cover_2
        "cover_3" -> R.drawable.cover_3
        "cover_4" -> R.drawable.cover_4
        "cover_5" -> R.drawable.cover_5
        "cover_6" -> R.drawable.cover_6
        "cover_7" -> R.drawable.cover_7
        else -> R.drawable.cover_1 // fallback
    }

    // Helper to map the key to its audio
    @DrawableRes
    fun audioResForKey(key: String?): Int = when (key) { // when key is sort of like a switch statement
        "audio_1" -> R.raw.audio_1
        "audio_2" -> R.raw.audio_2
        "audio_3" -> R.raw.audio_3
        "audio_4" -> R.raw.audio_4
        "audio_5" -> R.raw.audio_5
        "audio_6" -> R.raw.audio_6
        "audio_7" -> R.raw.audio_7
        else -> R.raw.audio_1 // fallback
    }
}
