package com.nova.music.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class NovaDao {
    // ---- Müzikler ----
    @Query("SELECT * FROM songs")
    abstract fun songs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs")
    abstract suspend fun allOnce(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 12")
    abstract fun recent(): Flow<List<SongEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSong(song: SongEntity): Long

    @Query("SELECT COUNT(*) FROM songs WHERE uri = :uri OR (title = :title AND artist = :artist AND durationMs = :dur)")
    abstract suspend fun duplicateCount(uri: String, title: String, artist: String, dur: Long): Int

    @Query("DELETE FROM songs WHERE id IN (:ids)")
    abstract suspend fun deleteSongs(ids: List<Long>)

    @Query("UPDATE songs SET lastPlayedAt = :time WHERE id = :id")
    abstract suspend fun markPlayed(id: Long, time: Long)

    @Query("SELECT * FROM songs WHERE id IN (:ids)")
    abstract suspend fun songsByIds(ids: List<Long>): List<SongEntity>

    // ---- Albümler ----
    @Query(
        "SELECT a.*, " +
            "(SELECT COUNT(*) FROM album_songs WHERE albumId = a.id) AS songCount, " +
            "(SELECT s.coverPath FROM album_songs x JOIN songs s ON s.id = x.songId " +
            "WHERE x.albumId = a.id AND s.coverPath IS NOT NULL ORDER BY x.position LIMIT 1) AS firstCover " +
            "FROM albums a ORDER BY a.createdAt DESC"
    )
    abstract fun albums(): Flow<List<AlbumWithCount>>

    @Query("SELECT * FROM albums WHERE id = :id")
    abstract fun album(id: Long): Flow<AlbumEntity?>

    @Query("SELECT * FROM albums WHERE id = :id")
    abstract suspend fun albumOnce(id: Long): AlbumEntity?

    @Insert
    abstract suspend fun insertAlbum(album: AlbumEntity): Long

    @Query("UPDATE albums SET name = :name, coverUri = :cover WHERE id = :id")
    abstract suspend fun updateAlbum(id: Long, name: String, cover: String?)

    @Query("DELETE FROM albums WHERE id = :id")
    abstract suspend fun deleteAlbum(id: Long)

    @Query("SELECT s.* FROM songs s JOIN album_songs x ON x.songId = s.id WHERE x.albumId = :albumId ORDER BY x.position")
    abstract fun albumSongs(albumId: Long): Flow<List<SongEntity>>

    @Query("SELECT s.* FROM songs s JOIN album_songs x ON x.songId = s.id WHERE x.albumId = :albumId ORDER BY x.position")
    abstract suspend fun albumSongsOnce(albumId: Long): List<SongEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertRefs(refs: List<AlbumSongCrossRef>)

    @Query("DELETE FROM album_songs WHERE albumId = :albumId AND songId = :songId")
    abstract suspend fun removeRef(albumId: Long, songId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM album_songs WHERE albumId = :albumId")
    abstract suspend fun maxPosition(albumId: Long): Int

    @Query("UPDATE album_songs SET position = :pos WHERE albumId = :albumId AND songId = :songId")
    abstract suspend fun setPosition(albumId: Long, songId: Long, pos: Int)

    @Transaction
    open suspend fun reorder(albumId: Long, orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> setPosition(albumId, id, index) }
    }
}
