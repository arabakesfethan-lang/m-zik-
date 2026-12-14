package com.nova.music.player

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.nova.music.data.SongEntity
import java.io.File

fun SongEntity.toMediaItem(fallbackCover: String? = null): MediaItem {
    val art = coverPath ?: fallbackCover
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(Uri.parse(uri))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(albumName)
                .setArtworkUri(art?.let { Uri.fromFile(File(it)) })
                .build()
        )
        .build()
}
