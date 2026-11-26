package com.localbeats.player.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localbeats.player.data.Song
import com.localbeats.player.ui.SelectionState
import com.localbeats.player.ui.SongActions
import com.localbeats.player.ui.theme.AppColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Fixed row height: the playlist drag-to-reorder maths relies on it. */
val SongRowHeight = 64.dp

@Composable
fun SelectCircle(selected: Boolean) {
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(
                if (selected) Modifier.background(AppColors.Green)
                else Modifier.border(2.dp, AppColors.TextSecondary, CircleShape)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Icon(Icons.Default.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
    }
}

/**
 * One track row.
 *
 * Swipe-to-queue is a deliberate gesture: a custom pointer handler only claims a touch when it is
 * clearly horizontal (to the right, at least 2x more horizontal than vertical). Vertical scrolling is
 * never captured, the green background only appears after 24dp of horizontal drag, and the song is
 * queued only if the row is dragged past 45% of its width.
 */
@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    actions: SongActions,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    selection: SelectionState? = null,
    dragHandle: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val selectionMode = selection?.active == true
    val selected = selection?.ids?.contains(song.id) == true
    val isLiked = song.id in actions.likedIds

    val latestQueue by rememberUpdatedState(actions.onQueue)
    val latestSong by rememberUpdatedState(song)

    var dragX by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableIntStateOf(0) }
    var snapJob by remember { mutableStateOf<Job?>(null) }
    val revealPx = with(density) { 24.dp.toPx() }
    val showGreen by remember { derivedStateOf { dragX > revealPx } }
    var menuOpen by remember { mutableStateOf(false) }

    val click: () -> Unit = if (selectionMode) ({ selection?.onToggle?.invoke(song) }) else onClick
    val longClick: (() -> Unit)? = selection?.let { sel ->
        {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            sel.onLongPress(song)
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width }
            .pointerInput(!selectionMode) {
                if (selectionMode) return@pointerInput
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    snapJob?.cancel()
                    var totalX = 0f
                    var totalY = 0f
                    var decided = false
                    var horizontal = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break          // a scroll (or something else) took over
                        if (!change.pressed) break            // finger lifted
                        val delta = change.positionChange()
                        totalX += delta.x
                        totalY += delta.y
                        if (!decided && (abs(totalX) > slop * 1.5f || abs(totalY) > slop * 1.5f)) {
                            decided = true
                            horizontal = totalX > 0f && abs(totalX) > abs(totalY) * 2f
                            if (!horizontal) break            // leave the touch to vertical scrolling
                        }
                        if (decided && horizontal) {
                            dragX = (dragX + delta.x).coerceAtLeast(0f)
                            change.consume()
                        }
                    }
                    if (decided && horizontal) {
                        if (widthPx > 0 && dragX >= widthPx * 0.45f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestQueue(latestSong)
                        }
                        val from = dragX
                        snapJob = scope.launch {
                            animate(from, 0f, animationSpec = tween(220)) { v, _ -> dragX = v }
                        }
                    }
                }
            }
    ) {
        // Green "Add to Queue" background, only visible once the drag exceeds 24dp.
        Box(
            Modifier
                .matchParentSize()
                .background(if (showGreen) AppColors.Green else Color.Transparent)
                .padding(start = 24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (showGreen) {
                Icon(
                    Icons.AutoMirrored.Filled.QueueMusic, "Add to queue",
                    tint = Color.Black, modifier = Modifier.size(28.dp)
                )
            }
        }

        Row(
            Modifier
                .offset { IntOffset(dragX.roundToInt(), 0) }
                .fillMaxWidth()
                .height(SongRowHeight)
                .background(AppColors.Background)
                .combinedClickable(onClick = click, onLongClick = longClick)
                .padding(start = 16.dp, end = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                SelectCircle(selected)
                Spacer(Modifier.width(12.dp))
            }
            AlbumArt(song.uri, Modifier.size(52.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (isCurrent) AppColors.Green else AppColors.TextPrimary,
                    fontSize = 16.sp, fontWeight = FontWeight.Medium
                )
                Text(
                    song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = AppColors.TextSecondary, fontSize = 13.sp
                )
            }
            if (!selectionMode) {
                dragHandle?.invoke()
                HeartButton(
                    liked = isLiked,
                    onToggle = { actions.onToggleLike(song) },
                    modifier = Modifier.size(40.dp)
                )
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.MoreVert, "More", tint = AppColors.TextSecondary)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Play Next") },
                            leadingIcon = { Icon(Icons.Default.PlaylistPlay, null) },
                            onClick = { menuOpen = false; actions.onPlayNext(song) }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Queue") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) },
                            onClick = { menuOpen = false; actions.onQueue(song) }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to playlist") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) },
                            onClick = { menuOpen = false; actions.onAddToPlaylist(song) }
                        )
                        if (onRemoveFromPlaylist != null) {
                            DropdownMenuItem(
                                text = { Text("Remove from this playlist") },
                                leadingIcon = { Icon(Icons.Default.Delete, null) },
                                onClick = { menuOpen = false; onRemoveFromPlaylist() }
                            )
                        }
                    }
                }
            }
        }
    }
}
