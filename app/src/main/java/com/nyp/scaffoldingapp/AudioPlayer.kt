package com.nyp.scaffoldingapp

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

//one shared MediaPlayer for Home and Playlist with optional crossfade between songs
object AudioPlayer {
    private var appContext: Context? = null
    private var player: MediaPlayer? = null
    private var loadedSongId = -1

    private var owner: Any? = null
    private var onPreempted: (() -> Unit)? = null

    // Set from the Settings page in seconds 0 = no crossfade.
    var crossfadeSec: Int = 0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var fadeJob: Job? = null
    private var fadingOut: MediaPlayer? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    //call ts BEFORE play(). If someone else was playing, they are told to stop.
    fun claim(newOwner: Any, onPreempted: () -> Unit) {
        if (owner != null && owner !== newOwner) this.onPreempted?.invoke()
        owner = newOwner
        this.onPreempted = onPreempted
    }

    //start `song` at positionMs into its declared duration Also works as seek
    //if a different song is playing right now crossfade into this one
    fun play(song: Song, positionMs: Long = 0L, fade: Boolean = false) {
        val ctx = appContext
        if (ctx == null) {
            Log.e("AudioPlayer", "init() was never called in MainActivity")
            return
        }

        //same song already loaded just seek and resume
        if (loadedSongId == song.id && player != null) {
            cancelFade()
            player?.setVolume(1f, 1f)
            player?.let { seekAndStart(it, positionMs) }
            return
        }

        val old = player
        val shouldFade = fade && crossfadeSec > 0 && old != null && old.isPlaying

        val p = MediaPlayer.create(ctx, song.audioKey)
        if (p == null) {
            Log.e("AudioPlayer", "Could not load audio for song ${song.id} (audioKey=${song.audioKey})")
            return
        }
        p.isLooping = true//if the audio file is shorter than the declared duration

        cancelFade()
        player = p
        loadedSongId = song.id

        if (shouldFade && old != null) {
            p.setVolume(0f, 0f)
            seekAndStart(p, positionMs)
            crossfade(old, p)
        } else {
            old?.let { releaseQuietly(it) }
            seekAndStart(p, positionMs)
        }
    }

    fun pause() {
        cancelFade()
        player?.setVolume(1f, 1f)
        player?.takeIf { it.isPlaying }?.pause()
    }

    fun stop() {
        cancelFade()
        player?.let { releaseQuietly(it) }
        player = null
        loadedSongId = -1
    }

    // ---------- helpers ----------

    private fun seekAndStart(p: MediaPlayer, positionMs: Long) {
        val length = p.duration
        if (length > 0) p.seekTo((positionMs % length).toInt())
        p.start()
    }

    //old fades 1 -> 0 while new fades 0 -> 1 over crossfadeSec seconds
    private fun crossfade(old: MediaPlayer, new: MediaPlayer) {
        fadingOut = old
        val totalMs = crossfadeSec * 1000L
        fadeJob = scope.launch {
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalMs) {
                delay(stepMs)
                elapsed += stepMs
                val t = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
                runCatching { old.setVolume(1f - t, 1f - t) }
                runCatching { new.setVolume(t, t) }
            }
            releaseQuietly(old)
            fadingOut = null
        }
    }

    private fun cancelFade() {
        fadeJob?.cancel()
        fadeJob = null
        fadingOut?.let { releaseQuietly(it) }
        fadingOut = null
    }

    private fun releaseQuietly(p: MediaPlayer) {
        runCatching { p.release() }
    }
}