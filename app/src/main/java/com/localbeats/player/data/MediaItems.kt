package com.localbeats.player.data

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

const val EXTRA_QUEUED = "queued"

fun Song.toMediaItem(queued: Boolean = false): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(uri) // our loaders read the embedded cover from the audio file itself
                .setDurationMs(durationMs)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .setExtras(Bundle().apply { putBoolean(EXTRA_QUEUED, queued) })
                .build()
        )
        .build()
