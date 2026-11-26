package com.localbeats.player.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localbeats.player.data.Song
import com.localbeats.player.ui.PlaylistUi
import com.localbeats.player.ui.SelectionState
import com.localbeats.player.ui.SongActions
import com.localbeats.player.ui.components.PlaylistCover
import com.localbeats.player.ui.components.SectionHeader
import com.localbeats.player.ui.components.SelectionTopBar
import com.localbeats.player.ui.components.SongRow
import com.localbeats.player.ui.theme.AppColors

@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    songs: List<Song>,
    playlists: List<PlaylistUi>,
    currentId: String?,
    actions: SongActions,
    selection: SelectionState,
    onPlay: (Int) -> Unit,
    onOpenPlaylist: (Long) -> Unit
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
            Text(
                "Search", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp)
            )
        }
        TextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Songs, artists, albums, playlists", color = AppColors.TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, "Clear", tint = Color.White) }
                }
            },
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

        when {
            query.isBlank() -> Hint("Find anything in your library.")
            songs.isEmpty() && playlists.isEmpty() -> Hint("No results for \"${query.trim()}\".")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (playlists.isNotEmpty() && !selection.active) {
                    item(key = "h-playlists") { SectionHeader("Playlists") }
                    items(playlists, key = { "p-${it.id}" }) { p ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpenPlaylist(p.id) }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaylistCover(p, Modifier.size(52.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(p.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                Text("Playlist · ${p.songs.size} songs", color = AppColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                }
                if (songs.isNotEmpty()) {
                    item(key = "h-songs") { SectionHeader("Songs") }
                    itemsIndexed(songs, key = { _, s -> "s-${s.id}" }) { index, song ->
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
}

@Composable
private fun Hint(text: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Text(text, color = AppColors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 32.dp))
    }
}
