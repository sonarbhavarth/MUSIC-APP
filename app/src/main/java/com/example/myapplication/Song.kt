package com.example.myapplication

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: String,
    val duration: Long
)

data class Playlist(
    val id: String,
    val name: String,
    val songs: List<Song> = emptyList()
)
