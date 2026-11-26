package com.localbeats.player.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.localbeats.player.data.AppDatabase
import com.localbeats.player.data.LIKED_PLAYLIST_ID
import com.localbeats.player.data.LIKED_PLAYLIST_NAME
import com.localbeats.player.data.EXTRA_QUEUED
import com.localbeats.player.data.MediaStoreScanner
import com.localbeats.player.data.PlaylistEntity
import com.localbeats.player.data.Song
import com.localbeats.player.data.toMediaItem
import com.localbeats.player.service.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class MusicViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()
    private val scanner = MediaStoreScanner(app)

    // ---------------------------------------------------------------- library
    private val _library = MutableStateFlow<List<Song>>(emptyList())
    val library: StateFlow<List<Song>> = _library.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    fun rescan() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            try {
                _library.value = scanner.scan()
            } catch (e: Exception) {
                // Permission missing or storage unavailable: keep the old list.
            } finally {
                _scanning.value = false
            }
        }
    }

    // ----------------------------------------------------------------- search
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    fun setQuery(q: String) { _query.value = q }

    // -------------------------------------------------------------- playlists
    val playlists: StateFlow<List<PlaylistUi>> = combine(
        _library, dao.observePlaylists(), dao.observeEntries()
    ) { lib, lists, entries ->
        val byId = lib.associateBy { it.id }
        val grouped = entries.groupBy { it.playlistId }
        lists.map { p ->
            PlaylistUi(
                id = p.id,
                name = p.name,
                songs = grouped[p.id].orEmpty().sortedBy { it.orderIndex }.mapNotNull { byId[it.songId] },
                isSystem = p.isSystemDefault,
                coverPath = p.customCoverPath
            )
        }.sortedByDescending { it.isSystem } // "Liked Songs" is always pinned first
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Ids of every song in "Liked Songs". */
    val likedIds: StateFlow<Set<Long>> = dao.observeEntries()
        .map { entries -> entries.filter { it.playlistId == LIKED_PLAYLIST_ID }.map { it.songId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val searchSongs: StateFlow<List<Song>> = combine(_library, _query) { lib, q ->
        val s = q.trim()
        if (s.isEmpty()) emptyList()
        else lib.filter {
            it.title.contains(s, true) || it.artist.contains(s, true) || it.album.contains(s, true)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchPlaylists: StateFlow<List<PlaylistUi>> = combine(playlists, _query) { lists, q ->
        val s = q.trim()
        if (s.isEmpty()) emptyList() else lists.filter { it.name.contains(s, true) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun ensureLikedPlaylist() = viewModelScope.launch {
        dao.insertPlaylistIgnore(
            PlaylistEntity(id = LIKED_PLAYLIST_ID, name = LIKED_PLAYLIST_NAME, createdAt = 0L, isSystemDefault = true)
        )
    }

    fun toggleLike(song: Song) = viewModelScope.launch {
        if (song.id in likedIds.value) dao.removeEntry(LIKED_PLAYLIST_ID, song.id)
        else dao.addSong(LIKED_PLAYLIST_ID, song.id)
    }

    fun createPlaylist(name: String, songIds: List<Long> = emptyList(), onResult: (Int) -> Unit = {}) =
        viewModelScope.launch {
            val id = dao.insertPlaylist(PlaylistEntity(name = name.trim()))
            val added = if (songIds.isNotEmpty()) dao.addSongs(id, songIds) else 0
            onResult(added)
        }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>, onResult: (Int) -> Unit = {}) =
        viewModelScope.launch { onResult(dao.addSongs(playlistId, songIds)) }

    fun renamePlaylist(id: Long, name: String) = viewModelScope.launch { dao.rename(id, name.trim()) }

    fun deletePlaylist(id: Long) = viewModelScope.launch {
        val cover = dao.getCover(id)
        dao.deletePlaylist(id)
        if (cover != null) withContext(Dispatchers.IO) { File(cover).delete() }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        viewModelScope.launch { dao.removeEntry(playlistId, songId) }

    fun reorderPlaylist(playlistId: Long, ordered: List<Song>) =
        viewModelScope.launch { dao.reorder(playlistId, ordered.map { it.id }) }

    /** Copies the picked image into app-private storage so the permission never expires. */
    fun setPlaylistCover(id: Long, uri: Uri) = viewModelScope.launch {
        val path = withContext(Dispatchers.IO) { saveCover(id, uri) } ?: return@launch
        val old = dao.getCover(id)
        dao.setCover(id, path)
        if (old != null) withContext(Dispatchers.IO) { File(old).delete() }
    }

    fun removePlaylistCover(id: Long) = viewModelScope.launch {
        val old = dao.getCover(id)
        dao.setCover(id, null)
        if (old != null) withContext(Dispatchers.IO) { File(old).delete() }
    }

    private fun saveCover(id: Long, uri: Uri): String? {
        return try {
            val app = getApplication<Application>()
            val resolver = app.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 1024 && bounds.outHeight / (sample * 2) >= 1024) sample *= 2
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            val dir = File(app.filesDir, "playlist_covers").apply { mkdirs() }
            val file = File(dir, "playlist_${id}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    // ----------------------------------------------------------------- player
    private val _ui = MutableStateFlow(PlayerUi())
    val ui: StateFlow<PlayerUi> = _ui.asStateFlow()
    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position.asStateFlow()
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh()
    }

    init {
        ensureLikedPlaylist()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                refresh()
            } catch (e: Exception) {
                // Service could not start; UI simply stays idle.
            }
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            while (true) {
                delay(400)
                updateProgress()
            }
        }
    }

    private fun updateProgress() {
        val c = controller ?: return
        _position.value = c.currentPosition.coerceAtLeast(0L)
        val d = c.duration
        _duration.value = if (d == C.TIME_UNSET || d <= 0L) (c.mediaMetadata.durationMs ?: 0L) else d
    }

    private fun MediaItem.toInfo() = NowPlayingInfo(
        mediaId = mediaId,
        title = mediaMetadata.title?.toString() ?: "Unknown title",
        artist = mediaMetadata.artist?.toString() ?: "Unknown artist",
        album = mediaMetadata.albumTitle?.toString() ?: "",
        artUri = mediaMetadata.artworkUri
    )

    private fun MediaItem.isQueued() = mediaMetadata.extras?.getBoolean(EXTRA_QUEUED, false) == true

    private fun refresh() {
        val c = controller ?: return
        val item = c.currentMediaItem
        val upcoming = ArrayList<QueueEntry>()
        val timeline = c.currentTimeline
        if (item != null && !timeline.isEmpty) {
            val window = Timeline.Window()
            val shuffle = c.shuffleModeEnabled
            var idx = timeline.getNextWindowIndex(c.currentMediaItemIndex, Player.REPEAT_MODE_OFF, shuffle)
            while (idx != C.INDEX_UNSET && upcoming.size < 300) {
                timeline.getWindow(idx, window)
                upcoming.add(QueueEntry(idx, window.mediaItem.toInfo(), window.mediaItem.isQueued()))
                idx = timeline.getNextWindowIndex(idx, Player.REPEAT_MODE_OFF, shuffle)
            }
        }
        _ui.value = PlayerUi(
            current = item?.toInfo(),
            isPlaying = c.isPlaying,
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            upNext = upcoming
        )
        updateProgress()
    }

    /** Starts playing [songs] from [startIndex]. [shuffle] = null keeps the current shuffle setting. */
    fun playSongs(songs: List<Song>, startIndex: Int, shuffle: Boolean? = null) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        if (shuffle != null) c.shuffleModeEnabled = shuffle
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex.coerceIn(songs.indices), 0L)
        c.prepare()
        c.play()
    }

    fun shufflePlay(songs: List<Song>) {
        if (songs.isEmpty()) return
        playSongs(songs, Random.nextInt(songs.size), shuffle = true)
    }

    /** Swipe-to-queue: inserts the song right after the current track (and after earlier queued songs). */
    fun addToQueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            c.setMediaItem(song.toMediaItem(queued = true))
            c.prepare()
            return
        }
        val timeline = c.currentTimeline
        val window = Timeline.Window()
        var idx = c.currentMediaItemIndex + 1
        while (idx < c.mediaItemCount) {
            timeline.getWindow(idx, window)
            if (window.mediaItem.isQueued()) idx++ else break
        }
        c.addMediaItem(idx, song.toMediaItem(queued = true))
    }

    /** "Play Next": goes to the very front of the queue, ahead of anything already queued. */
    fun playNext(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        val wasEnded = c.playbackState == Player.STATE_ENDED
        val insertAt = c.currentMediaItemIndex + 1
        c.addMediaItem(insertAt, song.toMediaItem(queued = true))
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        if (wasEnded) {
            c.seekToDefaultPosition(insertAt)
            c.play()
        }
    }

    fun removeFromQueue(entry: QueueEntry) { controller?.removeMediaItem(entry.index) }

    fun clearQueue() {
        val c = controller ?: return
        _ui.value.upNext.filter { it.queued }.map { it.index }.sortedDescending()
            .forEach { c.removeMediaItem(it) }
    }

    fun playQueueEntry(entry: QueueEntry) {
        val c = controller ?: return
        c.seekToDefaultPosition(entry.index)
        c.play()
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition(0)
            c.play()
        }
    }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        _position.value = ms
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    override fun onCleared() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
