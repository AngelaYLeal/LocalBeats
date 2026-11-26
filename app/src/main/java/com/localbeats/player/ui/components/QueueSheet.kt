package com.localbeats.player.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localbeats.player.ui.NowPlayingInfo
import com.localbeats.player.ui.PlayerUi
import com.localbeats.player.ui.QueueEntry
import com.localbeats.player.ui.theme.AppColors

@Composable
fun QueueSheet(
    ui: PlayerUi,
    onDismiss: () -> Unit,
    onRemove: (QueueEntry) -> Unit,
    onClear: () -> Unit,
    onPlayEntry: (QueueEntry) -> Unit
) {
    val queued = ui.upNext.filter { it.queued }
    val rest = ui.upNext.filter { !it.queued }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
        contentColor = Color.White
    ) {
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "h-now") { SectionHeader("Now Playing") }
            if (ui.current != null) {
                item(key = "now") { QueueRow(ui.current, highlight = true) }
            } else {
                item(key = "now-empty") {
                    Text("Nothing is playing", color = AppColors.TextSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }

            item(key = "h-queue") {
                Row(
                    Modifier.fillMaxWidth().padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader("Next in Queue")
                    if (queued.isNotEmpty()) {
                        TextButton(onClick = onClear) { Text("Clear queue", color = AppColors.Green) }
                    }
                }
            }
            if (queued.isEmpty()) {
                item(key = "queue-empty") {
                    Text(
                        "Swipe a song to the right to add it here.",
                        color = AppColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            items(queued, key = { "q-${it.index}" }) { entry ->
                QueueRow(
                    entry.info,
                    modifier = Modifier.clickable { onPlayEntry(entry) },
                    trailing = {
                        IconButton(onClick = { onRemove(entry) }) {
                            Icon(Icons.Default.Close, "Remove from queue", tint = AppColors.TextSecondary)
                        }
                    }
                )
            }

            item(key = "h-next") { SectionHeader("Next From") }
            if (rest.isEmpty()) {
                item(key = "next-empty") {
                    Text("No more tracks", color = AppColors.TextSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            items(rest, key = { "r-${it.index}" }) { entry ->
                QueueRow(entry.info, modifier = Modifier.clickable { onPlayEntry(entry) })
            }
        }
    }
}

@Composable
private fun QueueRow(
    info: NowPlayingInfo,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(info.artUri, Modifier.size(48.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                info.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (highlight) AppColors.Green else Color.White,
                fontSize = 15.sp, fontWeight = FontWeight.Medium
            )
            Text(info.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = AppColors.TextSecondary, fontSize = 13.sp)
        }
        if (trailing != null) trailing()
    }
}
