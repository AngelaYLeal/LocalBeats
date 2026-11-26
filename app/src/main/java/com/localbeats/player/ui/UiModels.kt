package com.localbeats.player.ui

import android.net.Uri
import androidx.media3.common.Player
import com.localbeats.player.data.Song

data class NowPlayingInfo(
    val mediaId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artUri: Uri?
)

data class QueueEntry(
    val index: Int,          // position in the player's playlist
    val info: NowPlayingInfo,
    val queued: Boolean      // true = added with swipe / "Add to Queue" / "Play Next"
)

data class PlayerUi(
    val current: NowPlayingInfo? = null,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val upNext: List<QueueEntry> = emptyList()
)

data class PlaylistUi(
    val id: Long,
    val name: String,
    val songs: List<Song>,
    val isSystem: Boolean = false,
    val coverPath: String? = null
)

enum class SortMode(val label: String) {
    CUSTOM("Custom Order"),
    RECENT("Recently Added"),
    TITLE("Title (A–Z)"),
    ARTIST("Artist")
}

fun List<Song>.sortedByMode(mode: SortMode): List<Song> = when (mode) {
    SortMode.CUSTOM -> this
    SortMode.RECENT -> sortedWith(
        compareByDescending<Song> { it.dateAddedSec }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    )
    SortMode.TITLE -> sortedWith(compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.title })
    SortMode.ARTIST -> sortedWith(
        compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    )
}

/** Everything a track row can do, bundled so every list passes the same thing. */
class SongActions(
    val likedIds: Set<Long>,
    val onQueue: (Song) -> Unit,
    val onPlayNext: (Song) -> Unit,
    val onAddToPlaylist: (Song) -> Unit,
    val onToggleLike: (Song) -> Unit
)

/** Multi-select state shared by Library and Search. */
class SelectionState(
    val active: Boolean,
    val ids: Set<Long>,
    val onLongPress: (Song) -> Unit,
    val onToggle: (Song) -> Unit,
    val onCancel: () -> Unit,
    val onToggleAll: () -> Unit
)
