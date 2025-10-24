package com.example.myapplication

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MusicRepository(application)
    private val driveRepository = DriveRepository(application)
    private val player = MusicPlayer(application)
    
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs
    
    private val _driveSongs = MutableStateFlow<List<Song>>(emptyList())
    val driveSongs: StateFlow<List<Song>> = _driveSongs
    
    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists
    
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying
    
    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress
    
    private val _isRepeat = MutableStateFlow(false)
    val isRepeat: StateFlow<Boolean> = _isRepeat
    
    private val _isLoop = MutableStateFlow(false)
    val isLoop: StateFlow<Boolean> = _isLoop
    
    init {
        player.onComplete = { playNext() }
        startProgressUpdate()
    }
    
    private fun startProgressUpdate() {
        viewModelScope.launch {
            while (true) {
                if (_isPlaying.value) {
                    val duration = player.getDuration()
                    if (duration > 0) {
                        _progress.value = player.getCurrentPosition().toFloat() / duration
                    }
                }
                kotlinx.coroutines.delay(100)
            }
        }
    }
    
    fun loadSongs() {
        viewModelScope.launch {
            _songs.value = repository.loadSongs()
        }
    }
    
    fun loadDriveSongs(account: com.google.android.gms.auth.api.signin.GoogleSignInAccount) {
        viewModelScope.launch {
            _driveSongs.value = driveRepository.loadDriveSongs(account)
        }
    }
    
    fun getSignInOptions() = driveRepository.getSignInOptions()
    
    fun playSong(song: Song) {
        player.play(song)
        _currentSong.value = song
        _isPlaying.value = true
        _progress.value = 0f
    }
    
    fun togglePlayPause() {
        if (_isPlaying.value) {
            player.pause()
            _isPlaying.value = false
        } else {
            player.resume()
            _isPlaying.value = true
        }
    }
    
    fun seekTo(position: Float) {
        val duration = player.getDuration()
        player.seekTo((position * duration).toInt())
        _progress.value = position
    }
    
    fun playNext() {
        val current = _currentSong.value ?: return
        val index = _songs.value.indexOfFirst { it.id == current.id }
        if (index != -1) {
            if (_isRepeat.value) {
                playSong(current)
            } else if (index < _songs.value.size - 1) {
                playSong(_songs.value[index + 1])
            } else if (_isLoop.value && _songs.value.isNotEmpty()) {
                playSong(_songs.value[0])
            }
        }
    }
    
    fun playPrevious() {
        val current = _currentSong.value ?: return
        val index = _songs.value.indexOfFirst { it.id == current.id }
        if (index > 0) {
            playSong(_songs.value[index - 1])
        }
    }
    
    fun toggleRepeat() {
        _isRepeat.value = !_isRepeat.value
    }
    
    fun toggleLoop() {
        _isLoop.value = !_isLoop.value
    }
    
    fun createPlaylist(name: String) {
        val newPlaylist = Playlist(id = UUID.randomUUID().toString(), name = name)
        _playlists.value = _playlists.value + newPlaylist
    }
    
    fun addSongToPlaylist(playlistId: String, song: Song) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(songs = playlist.songs + song)
            } else playlist
        }
    }
    
    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
