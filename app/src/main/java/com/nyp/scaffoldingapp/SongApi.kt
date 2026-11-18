package com.nyp.scaffoldingapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Duration.Companion.milliseconds

object SongApi {
    private const val ENDPOINT = "https://yhfdn3.mockapi.dog/"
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
                    duration = item.getLong("durationMs").milliseconds
                )
            )
        }

        // 4. Return the list
        return songList
    }
}
