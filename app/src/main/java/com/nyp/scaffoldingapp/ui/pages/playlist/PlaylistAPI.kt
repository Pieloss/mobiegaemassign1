package com.nyp.scaffoldingapp.ui.pages.playlist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Duration.Companion.milliseconds

object PlaylistApi {
    private const val ENDPOINT = "https://as9ej0.mockapi.dog"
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

    private fun parse(body: String): List<Song> {
        val array = JSONObject(body).getJSONArray("songs")
        return List(array.length()) { i ->
            val item = array.getJSONObject(i)
            Song(
                id = item.getInt("id"),
                name = item.getString("name"),
                artist = item.getString("artist"),
                durationMs = item.getInt("durationMs").milliseconds,
                coverKey = item.getString("coverKey")
            )
        }
    }
}