package com.localbeats.player.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.localbeats.player.data.Song
import com.localbeats.player.ui.PlaylistUi
import com.localbeats.player.ui.SongActions
import com.localbeats.player.ui.SortMode
import com.localbeats.player.ui.components.AddSongsSheet
import com.localbeats.player.ui.components.ConfirmDialog
import com.localbeats.player.ui.components.NameDialog
import com.localbeats.player.ui.components.PlaylistCover
import com.localbeats.player.ui.components.SongRow
import com.localbeats.player.ui.components.SongRowHeight
import com.localbeats.player.ui.components.SortButton
import com.localbeats.player.ui.components.SortSheet
import com.localbeats.player.ui.sortedByMode
import com.localbeats.player.ui.theme.AppColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistUi>,
    library: List<Song>,
    openId: Long?,
    currentId: String?,
    actions: SongActions,
    onOpen: (Long?) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onSetCover: (Long, Uri) -> Unit,
    onRemoveCover: (Long) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onRemoveSong: (Long, Long) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onReorder: (Long, List<Song>) -> Unit
) {
    val open = playlists.firstOrNull { it.id == openId }
    if (open != null) {
        PlaylistDetail(
            playlist = open, library = library, currentId = currentId, actions = actions,
            onBack = { onOpen(null) }, onRename = onRename, onDelete = onDelete,
            onSetCover = onSetCover, onRemoveCover = onRemoveCover, onPlay = onPlay, onShuffle = onShuffle,
            onRemoveSong = onRemoveSong, onAddSongToPlaylist = onAddSongToPlaylist, onReorder = onReorder
        )
    } else {
        PlaylistList(playlists, onOpen, onCreate, onRename, onDelete)
    }
}

@Composable
private fun PlaylistList(
    playlists: List<PlaylistUi>,
    onOpen: (Long?) -> Unit,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<PlaylistUi?>(null) }
    var deleting by remember { mutableStateOf<PlaylistUi?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Playlists", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(AppColors.Green).clickable { showCreate = true },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Add, "New playlist", tint = Color.Black) }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(playlists, key = { it.id }) { p ->
                var menu by remember { mutableStateOf(false) }
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(p.id) }
                        .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaylistCover(p, Modifier.size(56.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(
                            (if (p.isSystem) "Pinned · " else "") + "${p.songs.size} songs",
                            color = AppColors.TextSecondary, fontSize = 13.sp
                        )
                    }
                    if (!p.isSystem) {
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More", tint = AppColors.TextSecondary) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                                    onClick = { menu = false; renaming = p }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    leadingIcon = { Icon(Icons.Default.Delete, null) },
                                    onClick = { menu = false; deleting = p }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        NameDialog("New playlist", "", "Create", { onCreate(it); showCreate = false }, { showCreate = false })
    }
    renaming?.let { p ->
        NameDialog("Rename playlist", p.name, "Save", { onRename(p.id, it); renaming = null }, { renaming = null })
    }
    deleting?.let { p ->
        ConfirmDialog(
            "Delete playlist?", "\"${p.name}\" will be removed. Your music files are not touched.", "Delete",
            { onDelete(p.id); deleting = null }, { deleting = null }
        )
    }
}

@Composable
private fun PlaylistDetail(
    playlist: PlaylistUi,
    library: List<Song>,
    currentId: String?,
    actions: SongActions,
    onBack: () -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onSetCover: (Long, Uri) -> Unit,
    onRemoveCover: (Long) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onRemoveSong: (Long, Long) -> Unit,
    onAddSongToPlaylist: (Long, Long) -> Unit,
    onReorder: (Long, List<Song>) -> Unit
) {
    var sort by rememberSaveable(playlist.id) { mutableStateOf(SortMode.CUSTOM) }
    var showSort by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSetCover(playlist.id, uri)
    }
    fun pickCover() {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // ---- drag-to-reorder state (only used in Custom Order) ----
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val rowPx = with(LocalDensity.current) { SongRowHeight.toPx() }
    var ordered by remember(playlist.id) { mutableStateOf(playlist.songs) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playlist.songs) { if (draggingId == null) ordered = playlist.songs }
    val currentPlaylist by rememberUpdatedState(playlist)
    val currentOnReorder by rememberUpdatedState(onReorder)

    val sortedSongs = remember(playlist.songs, sort) { playlist.songs.sortedByMode(sort) }
    val canReorder = sort == SortMode.CUSTOM
    val displayed = if (canReorder) ordered else sortedSongs

    fun finishDrag() {
        val changed = ordered.map { it.id } != currentPlaylist.songs.map { it.id }
        draggingId = null
        dragDy = 0f
        if (changed) currentOnReorder(currentPlaylist.id, ordered)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item(key = "header") {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
                        Spacer(Modifier.weight(1f))
                        if (!playlist.isSystem) {
                            Box {
                                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, "Playlist options", tint = Color.White) }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                                        onClick = { menuOpen = false; showRename = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Change Cover Image") },
                                        leadingIcon = { Icon(Icons.Default.Image, null) },
                                        onClick = { menuOpen = false; pickCover() }
                                    )
                                    if (playlist.coverPath != null) {
                                        DropdownMenuItem(
                                            text = { Text("Remove Custom Cover") },
                                            leadingIcon = { Icon(Icons.Default.Delete, null) },
                                            onClick = { menuOpen = false; onRemoveCover(playlist.id) }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Delete playlist") },
                                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                                        onClick = { menuOpen = false; showDelete = true }
                                    )
                                }
                            }
                        }
                    }
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlaylistCover(
                            playlist,
                            Modifier.size(120.dp).clickable(enabled = !playlist.isSystem) { pickCover() },
                            corner = 8.dp
                        )
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(playlist.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${playlist.songs.size} songs", color = AppColors.TextSecondary, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(AppColors.Green)
                                .clickable(enabled = displayed.isNotEmpty()) { onPlay(displayed, 0) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.PlayArrow, "Play", tint = Color.Black, modifier = Modifier.size(32.dp)) }
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { onShuffle(displayed) }, enabled = displayed.isNotEmpty()) {
                            Icon(Icons.Default.Shuffle, "Shuffle", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        SortButton(onClick = { showSort = true })
                    }
                    Spacer(Modifier.height(8.dp))
                    if (playlist.songs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showAdd = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, AppColors.TextSecondary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add to this playlist", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (playlist.songs.isEmpty()) {
                item(key = "empty") {
                    Column(
                        Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("This playlist is empty", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Pick some songs to get started.", color = AppColors.TextSecondary, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { showAdd = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Green, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add to this playlist", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            itemsIndexed(displayed, key = { _, s -> s.id }) { index, song ->
                val isDragging = draggingId == song.id
                SongRow(
                    song = song,
                    isCurrent = song.id.toString() == currentId,
                    actions = actions,
                    onClick = { onPlay(displayed, index) },
                    modifier = if (isDragging) {
                        Modifier.zIndex(1f).graphicsLayer { translationY = dragDy }
                    } else {
                        Modifier.animateItem()
                    },
                    onRemoveFromPlaylist = { onRemoveSong(playlist.id, song.id) },
                    dragHandle = if (canReorder) ({
                        Icon(
                            Icons.Default.DragHandle, "Drag to reorder", tint = AppColors.TextSecondary,
                            modifier = Modifier
                                .size(40.dp)
                                .padding(8.dp)
                                .pointerInput(song.id) {
                                    detectDragGestures(
                                        onDragStart = { draggingId = song.id; dragDy = 0f },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragDy += amount.y
                                            val cur = ordered.indexOfFirst { it.id == song.id }
                                            if (cur >= 0) {
                                                val target = (cur + (dragDy / rowPx).roundToInt()).coerceIn(0, ordered.lastIndex)
                                                if (target != cur) {
                                                    val m = ordered.toMutableList()
                                                    m.add(target, m.removeAt(cur))
                                                    ordered = m
                                                    dragDy -= (target - cur) * rowPx
                                                }
                                            }
                                            // auto-scroll near the edges of the list
                                            val info = listState.layoutInfo
                                            val item = info.visibleItemsInfo.firstOrNull { it.key == song.id }
                                            if (item != null) {
                                                val top = item.offset + dragDy
                                                val bottom = top + item.size
                                                val step = when {
                                                    top < info.viewportStartOffset + rowPx * 0.5f -> -28f
                                                    bottom > info.viewportEndOffset - rowPx * 0.5f -> 28f
                                                    else -> 0f
                                                }
                                                if (step != 0f) {
                                                    scope.launch { dragDy += listState.scrollBy(step) }
                                                }
                                            }
                                        },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { finishDrag() }
                                    )
                                }
                        )
                    }) else null
                )
            }
        }
    }

    if (showSort) {
        SortSheet(
            current = sort, showCustomOrder = true,
            onPick = { sort = it; showSort = false },
            onDismiss = { showSort = false }
        )
    }
    if (showAdd) {
        AddSongsSheet(
            playlistName = playlist.name,
            library = library,
            existingIds = playlist.songs.map { it.id }.toSet(),
            onAdd = { onAddSongToPlaylist(playlist.id, it.id) },
            onDismiss = { showAdd = false }
        )
    }
    if (showRename) {
        NameDialog("Rename playlist", playlist.name, "Save", { onRename(playlist.id, it); showRename = false }, { showRename = false })
    }
    if (showDelete) {
        ConfirmDialog(
            "Delete playlist?", "\"${playlist.name}\" will be removed. Your music files are not touched.", "Delete",
            { showDelete = false; onDelete(playlist.id) }, { showDelete = false }
        )
    }
}
