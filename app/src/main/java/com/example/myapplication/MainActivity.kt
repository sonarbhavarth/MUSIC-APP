package com.example.myapplication

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.common.api.ApiException
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MusicViewModel by viewModels()
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.loadSongs()
    }
    
    private lateinit var driveSignInLauncher: ActivityResultLauncher<android.content.Intent>
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        driveSignInLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                val account = task.getResult(ApiException::class.java)
                account?.let { viewModel.loadDriveSongs(it) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        setContent {
            MyApplicationTheme {
                MusicApp(viewModel) { signInToDrive() }
            }
        }
        requestPermission()
    }
    
    private fun signInToDrive() {
        val account = GoogleSignIn.getLastSignedInAccount(this)
        if (account != null) {
            viewModel.loadDriveSongs(account)
        } else {
            val signInOptions = viewModel.getSignInOptions()
            val client = GoogleSignIn.getClient(this, signInOptions)
            driveSignInLauncher.launch(client.signInIntent)
        }
    }
    
    private fun requestPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        permissionLauncher.launch(permission)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicApp(viewModel: MusicViewModel, onDriveSignIn: () -> Unit) {
    val songs by viewModel.songs.collectAsState()
    val driveSongs by viewModel.driveSongs.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isRepeat by viewModel.isRepeat.collectAsState()
    val isLoop by viewModel.isLoop.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showPlayerPage by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var songToAdd by remember { mutableStateOf<Song?>(null) }
    
    LaunchedEffect(Unit) {
        viewModel.loadSongs()
    }
    
    if (showPlayerPage && currentSong != null) {
        MusicPlayerPage(
            song = currentSong!!,
            isPlaying = isPlaying,
            progress = progress,
            isRepeat = isRepeat,
            isLoop = isLoop,
            onBack = { showPlayerPage = false },
            onPlayPause = { viewModel.togglePlayPause() },
            onNext = { viewModel.playNext() },
            onPrevious = { viewModel.playPrevious() },
            onSeek = { viewModel.seekTo(it) },
            onRepeat = { viewModel.toggleRepeat() },
            onLoop = { viewModel.toggleLoop() }
        )
        return
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    if (isSearching && selectedTab == 0) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search songs...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    } else {
                        Text("Music Player")
                    }
                },
                actions = {
                    if (selectedTab == 0) {
                        IconButton(onClick = { 
                            isSearching = !isSearching
                            if (!isSearching) searchQuery = ""
                        }) {
                            Icon(if (isSearching) Icons.Default.Close else Icons.Default.Search, "Search")
                        }
                    }
                    IconButton(onClick = { viewModel.loadSongs() }) {
                        Icon(Icons.Default.Refresh, "Sync")
                    }
                    if (selectedTab == 1) {
                        IconButton(onClick = onDriveSignIn) {
                            Icon(Icons.Default.Refresh, "Load Drive")
                        }
                    }
                    if (selectedTab == 2) {
                        IconButton(onClick = { showPlaylistDialog = true }) {
                            Icon(Icons.Default.Add, "Add Playlist")
                        }
                    }
                }
            )
        },
        bottomBar = {
            Column {
                currentSong?.let { song ->
                    NowPlayingBar(song, isPlaying, { viewModel.togglePlayPause() }) { showPlayerPage = true }
                }
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, "Local") },
                        label = { Text("Local") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.AccountCircle, "Drive") },
                        label = { Text("Drive") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Menu, "Playlists") },
                        label = { Text("Playlists") }
                    )
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> {
                val filteredSongs = if (searchQuery.isBlank()) {
                    songs
                } else {
                    songs.filter { 
                        it.title.contains(searchQuery, ignoreCase = true) || 
                        it.artist.contains(searchQuery, ignoreCase = true)
                    }
                }
                SongsList(
                    songs = filteredSongs,
                    modifier = Modifier.padding(padding),
                    onSongClick = { 
                        viewModel.playSong(it)
                        showPlayerPage = true
                    },
                    onSongLongClick = {
                        songToAdd = it
                        showAddToPlaylistDialog = true
                    }
                )
            }
            1 -> {
                if (driveSongs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.AccountCircle,
                                null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                "No Drive music loaded",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onDriveSignIn) {
                                Text("Sign in to Google Drive")
                            }
                        }
                    }
                } else {
                    SongsList(
                        songs = driveSongs,
                        modifier = Modifier.padding(padding),
                        onSongClick = { 
                            viewModel.playSong(it)
                            showPlayerPage = true
                        },
                        onSongLongClick = {
                            songToAdd = it
                            showAddToPlaylistDialog = true
                        }
                    )
                }
            }
            2 -> {
                if (selectedPlaylist != null) {
                    PlaylistDetailScreen(
                        playlist = selectedPlaylist!!,
                        modifier = Modifier.padding(padding),
                        onBack = { selectedPlaylist = null },
                        onSongClick = {
                            viewModel.playSong(it)
                            showPlayerPage = true
                        }
                    )
                } else {
                    PlaylistsScreen(
                        playlists = playlists,
                        modifier = Modifier.padding(padding),
                        onPlaylistClick = { selectedPlaylist = it }
                    )
                }
            }
        }
    }
    
    if (showPlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showPlaylistDialog = false },
            onCreate = { name ->
                viewModel.createPlaylist(name)
                showPlaylistDialog = false
            }
        )
    }
    
    if (showAddToPlaylistDialog && songToAdd != null) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showAddToPlaylistDialog = false },
            onSelect = { playlist ->
                viewModel.addSongToPlaylist(playlist.id, songToAdd!!)
                showAddToPlaylistDialog = false
            }
        )
    }
}

@Composable
fun SongsList(
    songs: List<Song>,
    modifier: Modifier,
    onSongClick: (Song) -> Unit,
    onSongLongClick: ((Song) -> Unit)? = null
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(songs) { song ->
            ListItem(
                headlineContent = { Text(song.title, maxLines = 1) },
                supportingContent = { 
                    Text(
                        "${song.artist} • ${formatTime(song.duration)}",
                        maxLines = 1
                    ) 
                },
                leadingContent = { 
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            null,
                            modifier = Modifier.padding(10.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                trailingContent = if (onSongLongClick != null) {
                    { 
                        IconButton(onClick = { onSongLongClick(song) }) {
                            Icon(Icons.Default.Add, "Add to playlist")
                        }
                    }
                } else null,
                modifier = Modifier.clickable { onSongClick(song) }
            )
        }
    }
}

@Composable
fun PlaylistsScreen(playlists: List<Playlist>, modifier: Modifier, onPlaylistClick: (Playlist) -> Unit) {
    if (playlists.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Menu,
                    null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "No playlists yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxSize()) {
            items(playlists) { playlist ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable { onPlaylistClick(playlist) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                Icons.Default.Menu,
                                null,
                                modifier = Modifier.padding(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${playlist.songs.size} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NowPlayingBar(song: Song, isPlaying: Boolean, onPlayPauseClick: () -> Unit, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.Star,
                    null,
                    modifier = Modifier.padding(10.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
                Text(
                    song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            FilledIconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    if (isPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                    "Play/Pause",
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerPage(
    song: Song,
    isPlaying: Boolean,
    progress: Float,
    isRepeat: Boolean,
    isLoop: Boolean,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onRepeat: () -> Unit,
    onLoop: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Now Playing") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = { }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Card(
                modifier = Modifier.size(280.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(140.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(40.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            Slider(
                value = progress,
                onValueChange = onSeek,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime((progress * song.duration).toLong()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatTime(song.duration),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(32.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onRepeat, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Refresh,
                        "Repeat",
                        modifier = Modifier.size(28.dp),
                        tint = if (isRepeat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledIconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, "Previous", modifier = Modifier.size(32.dp))
                }
                FilledIconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(72.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                        "Play/Pause",
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                FilledIconButton(
                    onClick = onNext,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(Icons.Default.ArrowForward, "Next", modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = onLoop, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Star,
                        "Loop",
                        modifier = Modifier.size(28.dp),
                        tint = if (isLoop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

fun formatTime(millis: Long): String {
    val seconds = (millis / 1000) % 60
    val minutes = (millis / 1000) / 60
    return String.format("%d:%02d", minutes, seconds)
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    modifier: Modifier,
    onBack: () -> Unit,
    onSongClick: (Song) -> Unit
) {
    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Back")
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(playlist.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${playlist.songs.size} songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (playlist.songs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No songs in this playlist",
                    color = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            SongsList(
                songs = playlist.songs,
                modifier = Modifier,
                onSongClick = onSongClick
            )
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelect: (Playlist) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            if (playlists.isEmpty()) {
                Text("No playlists available. Create one first.")
            } else {
                LazyColumn {
                    items(playlists) { playlist ->
                        TextButton(
                            onClick = { onSelect(playlist) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(playlist.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Playlist") },
        text = {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist Name") }
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onCreate(name) }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}