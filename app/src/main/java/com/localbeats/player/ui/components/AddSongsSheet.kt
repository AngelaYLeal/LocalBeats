package com.localbeats.player.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localbeats.player.data.Song
import com.localbeats.player.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** "+ Add to this playlist": shows only songs that are NOT in the playlist; one tap adds instantly. */
@Composable
fun AddSongsSheet(
    playlistName: String,
    library: List<Song>,
    existingIds: Set<Long>,
    onAdd: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    val baseline = remember { existingIds }          // snapshot taken when the sheet opens
    var query by remember { mutableStateOf("") }
    var added by remember { mutableStateOf(setOf<Long>()) }
    var hidden by remember { mutableStateOf(setOf<Long>()) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val candidates = remember(library, baseline, query, hidden) {
        val q = query.trim()
        library.filter {
            it.id !in baseline && it.id !in hidden &&
                (q.isEmpty() || it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true))
        }
    }

    fun add(song: Song) {
        if (song.id in added) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onAdd(song)
        added = added + song.id
        scope.launch {
            delay(600)               // let the checkmark show briefly, then the row disappears
            hidden = hidden + song.id
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
        contentColor = Color.White
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Add to $playlistName", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) { Text("Done", color = AppColors.Green, fontWeight = FontWeight.Bold) }
        }
        TextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Search songs, artists, albums", color = AppColors.TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White) },
            shape = RoundedCornerShape(8.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = AppColors.Elevated,
                unfocusedContainerColor = AppColors.Elevated,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = AppColors.Green,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (candidates.isEmpty()) {
            Text(
                if (query.isBlank()) "Every song in your library is already in this playlist."
                else "No matching songs left to add.",
                color = AppColors.TextSecondary,
                modifier = Modifier.padding(24.dp)
            )
        }
        LazyColumn(Modifier.fillMaxWidth()) {
            items(candidates, key = { it.id }) { song ->
                val done = song.id in added
                Row(
                    Modifier.fillMaxWidth().clickable { add(song) }
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArt(song.uri, Modifier.size(48.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, color = AppColors.TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).border(
                            1.5.dp, if (done) AppColors.Green else AppColors.TextSecondary, CircleShape
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (done) Icons.Default.Check else Icons.Default.Add,
                            if (done) "Added" else "Add",
                            tint = if (done) AppColors.Green else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}
