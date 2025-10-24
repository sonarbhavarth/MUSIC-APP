package com.example.myapplication

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri

class MusicPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var currentSong: Song? = null
    var isPlaying = false
    var onComplete: (() -> Unit)? = null
    
    fun play(song: Song) {
        if (currentSong?.id == song.id && mediaPlayer != null) {
            mediaPlayer?.start()
            isPlaying = true
            return
        }
        
        release()
        currentSong = song
        mediaPlayer = MediaPlayer().apply {
            if (song.uri.startsWith("http")) {
                setDataSource(song.uri)
            } else {
                setDataSource(context, Uri.parse(song.uri))
            }
            prepareAsync()
            setOnPreparedListener { start() }
            setOnCompletionListener { onComplete?.invoke() }
        }
        isPlaying = true
    }
    
    fun pause() {
        mediaPlayer?.pause()
        isPlaying = false
    }
    
    fun resume() {
        mediaPlayer?.start()
        isPlaying = true
    }
    
    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0
    
    fun getDuration(): Int = mediaPlayer?.duration ?: 0
    
    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
    }
    
    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        isPlaying = false
    }
}
