package com.localbeats.player

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.localbeats.player.data.AudioArtFetcher
import com.localbeats.player.data.AudioArtKeyer

class MusicApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(AudioArtKeyer())
                add(AudioArtFetcher.Factory(this@MusicApp))
            }
            .crossfade(true)
            .build()
}
