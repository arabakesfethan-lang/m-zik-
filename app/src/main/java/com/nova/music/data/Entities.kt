package com.nova.music.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "songs", indices = [Index(value = ["uri"], unique = true)])
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val title: String,
    val artist: String,
    val albumName: String,
    val durationMs: Long,
    val coverPath: String?,
    val addedAt: Long,
    val lastPlayedAt: Long = 0
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val coverUri: String?,
    val createdAt: Long
)

/** Çoktan çoğa ilişki: bir müzik birden fazla albümde olabilir. */
@Entity(
    tableName = "album_songs",
    primaryKeys = ["albumId", "songId"],
    foreignKeys = [
        ForeignKey(entity = AlbumEntity::class, parentColumns = ["id"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SongEntity::class, parentColumns = ["id"], childColumns = ["songId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("songId")]
)
data class AlbumSongCrossRef(
    val albumId: Long,
    val songId: Long,
    val position: Int
)

data class AlbumWithCount(
    @Embedded val album: AlbumEntity,
    val songCount: Int,
    val firstCover: String?
)
