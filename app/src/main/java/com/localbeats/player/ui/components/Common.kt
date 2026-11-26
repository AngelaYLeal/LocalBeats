package com.localbeats.player.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.localbeats.player.data.AudioArt
import com.localbeats.player.ui.PlaylistUi
import com.localbeats.player.ui.theme.AppColors
import java.io.File

fun formatTime(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** Clean vector fallback artwork used when a file has no embedded cover. */
@Composable
fun FallbackArt() {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF3A3A3A), Color(0xFF1E1E1E)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.MusicNote, contentDescription = null,
            tint = Color(0xFF8A8A8A), modifier = Modifier.fillMaxSize(0.5f)
        )
    }
}

/** Album art: fallback is always drawn underneath; the real cover fades in on top when found. */
@Composable
fun AlbumArt(uri: Uri?, modifier: Modifier = Modifier, corner: Dp = 4.dp) {
    Box(modifier.clip(RoundedCornerShape(corner)).background(AppColors.Elevated)) {
        FallbackArt()
        if (uri != null) {
            AsyncImage(
                model = AudioArt(uri),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Purple-blue gradient heart cover of the built-in "Liked Songs" playlist. */
@Composable
fun LikedCover(modifier: Modifier = Modifier, corner: Dp = 4.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFFC4EFD9)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.fillMaxSize(0.45f))
    }
}

/** Playlist cover: Liked heart, custom picked image, first track's art, or the music-note fallback. */
@Composable
fun PlaylistCover(playlist: PlaylistUi, modifier: Modifier = Modifier, corner: Dp = 4.dp) {
    val path = playlist.coverPath
    when {
        playlist.isSystem -> LikedCover(modifier, corner)
        path != null -> Box(modifier.clip(RoundedCornerShape(corner)).background(AppColors.Elevated)) {
            FallbackArt()
            AsyncImage(
                model = File(path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        else -> AlbumArt(playlist.songs.firstOrNull()?.uri, modifier, corner)
    }
}

@Composable
fun HeartButton(liked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, iconSize: Dp = 24.dp) {
    val haptic = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggle()
        },
        modifier = modifier
    ) {
        Icon(
            if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (liked) "Remove from Liked Songs" else "Add to Liked Songs",
            tint = if (liked) AppColors.Green else AppColors.TextSecondary,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppColors.TextPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )
}
