package com.localbeats.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localbeats.player.data.Song
import com.localbeats.player.ui.SelectionState
import com.localbeats.player.ui.SongActions
import com.localbeats.player.ui.components.SelectionTopBar
import com.localbeats.player.ui.components.SongRow
import com.localbeats.player.ui.components.SortButton
import com.localbeats.player.ui.theme.AppColors

@Composable
fun LibraryScreen(
    songs: List<Song>,                 // already sorted; playback uses this exact order
    scanning: Boolean,
    currentId: String?,
    actions: SongActions,
    selection: SelectionState,
    onStartSelection: () -> Unit,
    onSortClick: () -> Unit,
    onRescan: () -> Unit,
    onPlay: (Int) -> Unit,
    onShuffle: () -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        if (selection.active) {
            SelectionTopBar(
                count = selection.ids.size,
                allSelected = songs.isNotEmpty() && selection.ids.size == songs.size,
                onCancel = selection.onCancel,
                onToggleAll = selection.onToggleAll
            )
        } else {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Your Library", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("${songs.size} songs", color = AppColors.TextSecondary, fontSize = 13.sp)
                }
                IconButton(onClick = onStartSelection, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Default.CheckCircleOutline, "Select songs", tint = Color.White)
                }
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(12.dp).size(24.dp),
                        color = AppColors.Green, strokeWidth = 2.dp
                    )
                } else {
                    IconButton(onClick = onRescan) {
                        Icon(Icons.Default.Refresh, "Rescan library", tint = Color.White)
                    }
                }
                Box(
                    Modifier.padding(horizontal = 4.dp).size(48.dp).clip(CircleShape)
                        .background(AppColors.Green).clickable(enabled = songs.isNotEmpty(), onClick = onShuffle),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Shuffle, "Shuffle play", tint = Color.Black) }
            }
            Row(Modifier.padding(horizontal = 4.dp)) { SortButton(onClick = onSortClick) }
        }

        if (songs.isEmpty() && !scanning) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("No MP3 or M4A files found", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Copy some music onto your phone, then tap the refresh icon above to rescan.",
                    color = AppColors.TextSecondary, textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(songs, key = { _, s -> s.id }) { index, song ->
                    SongRow(
                        song = song,
                        isCurrent = song.id.toString() == currentId,
                        actions = actions,
                        onClick = { onPlay(index) },
                        selection = selection
                    )
                }
            }
        }
    }
}
