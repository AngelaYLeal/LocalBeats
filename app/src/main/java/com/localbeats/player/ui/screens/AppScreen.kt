package com.localbeats.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localbeats.player.data.LIKED_PLAYLIST_ID
import com.localbeats.player.data.Song
import com.localbeats.player.ui.MusicViewModel
import com.localbeats.player.ui.SelectionState
import com.localbeats.player.ui.SongActions
import com.localbeats.player.ui.SortMode
import com.localbeats.player.ui.components.AddToPlaylistDialog
import com.localbeats.player.ui.components.BatchActionBar
import com.localbeats.player.ui.components.MiniPlayer
import com.localbeats.player.ui.components.NameDialog
import com.localbeats.player.ui.components.QueueSheet
import com.localbeats.player.ui.components.SortSheet
import com.localbeats.player.ui.sortedByMode
import com.localbeats.player.ui.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun AppScreen(vm: MusicViewModel) {
    val library by vm.library.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val likedIds by vm.likedIds.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val searchSongs by vm.searchSongs.collectAsStateWithLifecycle()
    val searchPlaylists by vm.searchPlaylists.collectAsStateWithLifecycle()
    val position = vm.position.collectAsStateWithLifecycle()
    val duration = vm.duration.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openPlaylistId by rememberSaveable { mutableStateOf<Long?>(null) }
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var librarySort by rememberSaveable { mutableStateOf(SortMode.RECENT) }
    var showLibrarySort by remember { mutableStateOf(false) }

    // Songs waiting for the "Add to playlist" picker (one song, or the whole multi-selection).
    var songsForPlaylist by remember { mutableStateOf<List<Song>?>(null) }
    var songsForNewPlaylist by remember { mutableStateOf<List<Song>?>(null) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }
    LaunchedEffect(tab) { exitSelection() }

    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    fun message(text: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text, duration = SnackbarDuration.Short)
        }
    }
    fun songsLabel(n: Int) = if (n == 1) "1 song" else "$n songs"

    val sortedLibrary = remember(library, librarySort) { library.sortedByMode(librarySort) }
    val visibleSongs = if (tab == 1) searchSongs else sortedLibrary
    val selectedSongs = visibleSongs.filter { it.id in selectedIds }
    val currentId = ui.current?.mediaId

    val actions = SongActions(
        likedIds = likedIds,
        onQueue = { vm.addToQueue(it); message("Added to queue") },
        onPlayNext = { vm.playNext(it); message("Playing \"${it.title}\" next") },
        onAddToPlaylist = { songsForPlaylist = listOf(it) },
        onToggleLike = { song ->
            val wasLiked = song.id in likedIds
            vm.toggleLike(song)
            message(if (wasLiked) "Removed from Liked Songs" else "Added to Liked Songs")
        }
    )
    val selection = SelectionState(
        active = selectionMode,
        ids = selectedIds,
        onLongPress = { song ->
            if (!selectionMode) {
                selectionMode = true
                selectedIds = setOf(song.id)
            } else {
                selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
            }
        },
        onToggle = { song ->
            selectedIds = if (song.id in selectedIds) selectedIds - song.id else selectedIds + song.id
        },
        onCancel = { exitSelection() },
        onToggleAll = {
            selectedIds = if (visibleSongs.isNotEmpty() && selectedIds.size == visibleSongs.size) emptySet()
            else visibleSongs.map { it.id }.toSet()
        }
    )

    BackHandler(enabled = nowPlayingOpen || selectionMode || (tab == 2 && openPlaylistId != null)) {
        when {
            nowPlayingOpen -> nowPlayingOpen = false
            selectionMode -> exitSelection()
            else -> openPlaylistId = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = AppColors.Background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(snackbar) { data ->
                    Snackbar(
                        data,
                        containerColor = AppColors.Elevated,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            },
            bottomBar = {
                Column {
                    if (selectionMode && selectedIds.isNotEmpty()) {
                        BatchActionBar(
                            onLikeSelected = {
                                val ids = selectedSongs.map { it.id }
                                vm.addSongsToPlaylist(LIKED_PLAYLIST_ID, ids) { added ->
                                    message(
                                        if (added > 0) "Added ${songsLabel(added)} to Liked Songs"
                                        else "Already in Liked Songs"
                                    )
                                }
                                exitSelection()
                            },
                            onAddToPlaylist = { songsForPlaylist = selectedSongs }
                        )
                    }
                    ui.current?.let { info ->
                        MiniPlayer(
                            info = info,
                            isPlaying = ui.isPlaying,
                            progress = {
                                val d = duration.value
                                if (d > 0) (position.value.toFloat() / d).coerceIn(0f, 1f) else 0f
                            },
                            onTogglePlay = vm::togglePlay,
                            onExpand = { nowPlayingOpen = true }
                        )
                    }
                    NavigationBar(containerColor = AppColors.Surface, contentColor = Color.White) {
                        val tabs = listOf(
                            "Home" to Icons.Default.Home,
                            "Search" to Icons.Default.Search,
                            "Playlists" to Icons.Default.LibraryMusic
                        )
                        tabs.forEachIndexed { i, (label, icon) ->
                            NavigationBarItem(
                                selected = tab == i,
                                onClick = {
                                    if (i == 2 && tab == 2) openPlaylistId = null
                                    tab = i
                                },
                                icon = { Icon(icon, label) },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = AppColors.TextSecondary,
                                    unselectedTextColor = AppColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (tab) {
                    0 -> LibraryScreen(
                        songs = sortedLibrary,
                        scanning = scanning,
                        currentId = currentId,
                        actions = actions,
                        selection = selection,
                        onStartSelection = { selectionMode = true },
                        onSortClick = { showLibrarySort = true },
                        onRescan = vm::rescan,
                        onPlay = { vm.playSongs(sortedLibrary, it) },
                        onShuffle = { vm.shufflePlay(sortedLibrary) }
                    )
                    1 -> SearchScreen(
                        query = query,
                        onQueryChange = vm::setQuery,
                        songs = searchSongs,
                        playlists = searchPlaylists,
                        currentId = currentId,
                        actions = actions,
                        selection = selection,
                        onPlay = { vm.playSongs(searchSongs, it) },
                        onOpenPlaylist = { openPlaylistId = it; tab = 2 }
                    )
                    else -> PlaylistsScreen(
                        playlists = playlists,
                        library = library,
                        openId = openPlaylistId,
                        currentId = currentId,
                        actions = actions,
                        onOpen = { openPlaylistId = it },
                        onCreate = { vm.createPlaylist(it) },
                        onRename = { id, name -> vm.renamePlaylist(id, name) },
                        onDelete = { id ->
                            if (openPlaylistId == id) openPlaylistId = null
                            vm.deletePlaylist(id)
                        },
                        onSetCover = { id, uri -> vm.setPlaylistCover(id, uri) },
                        onRemoveCover = { id -> vm.removePlaylistCover(id) },
                        onPlay = { list, index -> vm.playSongs(list, index) },
                        onShuffle = { vm.shufflePlay(it) },
                        onRemoveSong = { pid, sid -> vm.removeSongFromPlaylist(pid, sid) },
                        onAddSongToPlaylist = { pid, sid -> vm.addSongsToPlaylist(pid, listOf(sid)) },
                        onReorder = { pid, list -> vm.reorderPlaylist(pid, list) }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = nowPlayingOpen && ui.current != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            val liked = ui.current?.mediaId?.toLongOrNull()?.let { it in likedIds } == true
            NowPlayingScreen(
                ui = ui,
                position = position,
                duration = duration,
                isLiked = liked,
                onToggleLike = {
                    val song = library.firstOrNull { it.id.toString() == ui.current?.mediaId }
                    if (song != null) {
                        vm.toggleLike(song)
                        message(if (liked) "Removed from Liked Songs" else "Added to Liked Songs")
                    }
                },
                onCollapse = { nowPlayingOpen = false },
                onTogglePlay = vm::togglePlay,
                onNext = vm::next,
                onPrevious = vm::previous,
                onSeek = vm::seekTo,
                onShuffle = vm::toggleShuffle,
                onRepeat = vm::cycleRepeat,
                onOpenQueue = { queueOpen = true }
            )
        }
    }

    if (queueOpen) {
        QueueSheet(
            ui = ui,
            onDismiss = { queueOpen = false },
            onRemove = vm::removeFromQueue,
            onClear = vm::clearQueue,
            onPlayEntry = vm::playQueueEntry
        )
    }

    if (showLibrarySort) {
        SortSheet(
            current = librarySort,
            showCustomOrder = false,
            onPick = { librarySort = it; showLibrarySort = false },
            onDismiss = { showLibrarySort = false }
        )
    }

    songsForPlaylist?.let { songs ->
        AddToPlaylistDialog(
            playlists = playlists,
            onPick = { p ->
                vm.addSongsToPlaylist(p.id, songs.map { it.id }) { added ->
                    message(
                        when {
                            added == 0 -> "Already in ${p.name}"
                            songs.size == 1 -> "Added to ${p.name}"
                            else -> "Added ${songsLabel(added)} to ${p.name}"
                        }
                    )
                }
                songsForPlaylist = null
                if (selectionMode) exitSelection()
            },
            onNewPlaylist = { songsForNewPlaylist = songs; songsForPlaylist = null },
            onDismiss = { songsForPlaylist = null }
        )
    }
    songsForNewPlaylist?.let { songs ->
        NameDialog(
            title = "New playlist",
            initial = "",
            confirmText = "Create",
            onConfirm = { name ->
                vm.createPlaylist(name, songs.map { it.id }) { added ->
                    message(
                        if (songs.size == 1) "Added to $name" else "Added ${songsLabel(added)} to $name"
                    )
                }
                songsForNewPlaylist = null
                if (selectionMode) exitSelection()
            },
            onDismiss = { songsForNewPlaylist = null }
        )
    }
}
