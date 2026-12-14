package com.nova.music.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class Repository(private val ctx: Context, private val dao: NovaDao) {

    val songs: Flow<List<SongEntity>> = dao.songs()
    val recent: Flow<List<SongEntity>> = dao.recent()
    val albums: Flow<List<AlbumWithCount>> = dao.albums()

    fun album(id: Long): Flow<AlbumEntity?> = dao.album(id)
    fun albumSongs(id: Long): Flow<List<SongEntity>> = dao.albumSongs(id)
    suspend fun albumOnce(id: Long): AlbumEntity? = dao.albumOnce(id)
    suspend fun songsOfAlbum(id: Long): List<SongEntity> = dao.albumSongsOnce(id)

    data class ImportResult(val added: Int, val duplicates: Int, val failed: Int)

    private class Meta(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val cover: ByteArray?
    )

    private val supportedExt = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg")

    private fun isSupported(name: String?, mime: String?): Boolean {
        val ext = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return if (ext.isNotEmpty()) ext in supportedExt else mime?.startsWith("audio/") == true
    }

    // ------------------------------------------------------------ İçe aktarma
    suspend fun importUris(uris: List<Uri>): ImportResult = withContext(Dispatchers.IO) {
        var added = 0
        var dup = 0
        var failed = 0
        for (uri in uris) {
            try {
                val name = DocumentFile.fromSingleUri(ctx, uri)?.name
                val mime = ctx.contentResolver.getType(uri)
                if (!isSupported(name, mime)) {
                    failed++
                    continue
                }
                try {
                    ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: Exception) {
                    // Klasör (tree) altındaki belgeler için ayrı izin gerekmez.
                }
                val meta = readMeta(uri, name)
                if (meta == null) {
                    failed++
                    continue
                }
                if (dao.duplicateCount(uri.toString(), meta.title, meta.artist, meta.durationMs) > 0) {
                    dup++
                    continue
                }
                val cover = meta.cover?.let { saveBytes("covers", it) }
                val id = dao.insertSong(
                    SongEntity(
                        uri = uri.toString(),
                        title = meta.title,
                        artist = meta.artist,
                        albumName = meta.album,
                        durationMs = meta.durationMs,
                        coverPath = cover,
                        addedAt = System.currentTimeMillis()
                    )
                )
                if (id > 0) added++ else dup++
            } catch (e: Exception) {
                failed++
            }
        }
        ImportResult(added, dup, failed)
    }

    suspend fun importTree(tree: Uri): ImportResult = withContext(Dispatchers.IO) {
        try {
            ctx.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
        }
        val root = DocumentFile.fromTreeUri(ctx, tree)
        val found = mutableListOf<Uri>()
        fun walk(dir: DocumentFile) {
            for (f in dir.listFiles()) {
                if (f.isDirectory) walk(f)
                else if (isSupported(f.name, f.type)) found += f.uri
            }
        }
        if (root != null) walk(root)
        importUris(found)
    }

    private fun readMeta(uri: Uri, fileName: String?): Meta? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(ctx, uri)
            val dur = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
            if (dur <= 0) return null
            val title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                ?: fileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                ?: "Adsız"
            val artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                ?: r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)?.takeIf { it.isNotBlank() }
                ?: "Bilinmeyen sanatçı"
            val album = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }
                ?: "Bilinmeyen albüm"
            Meta(title, artist, album, dur, r.embeddedPicture)
        } catch (e: Exception) {
            null
        } finally {
            r.release()
        }
    }

    private fun saveBytes(folder: String, bytes: ByteArray): String? = try {
        val dir = File(ctx.filesDir, folder).apply { mkdirs() }
        val f = File(dir, UUID.randomUUID().toString() + ".img")
        f.writeBytes(bytes)
        f.absolutePath
    } catch (e: Exception) {
        null
    }

    suspend fun importAlbumCover(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(ctx.filesDir, "album_covers").apply { mkdirs() }
            val f = File(dir, UUID.randomUUID().toString() + ".img")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                f.outputStream().use { out -> input.copyTo(out) }
            } ?: return@withContext null
            f.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------ Bakım
    fun isAccessible(uri: String): Boolean = try {
        ctx.contentResolver.openFileDescriptor(Uri.parse(uri), "r")?.use { true } ?: false
    } catch (e: Exception) {
        false
    }

    suspend fun findInaccessible(): List<SongEntity> = withContext(Dispatchers.IO) {
        dao.allOnce().filter { !isAccessible(it.uri) }
    }

    suspend fun deleteSongs(songs: List<SongEntity>) = withContext(Dispatchers.IO) {
        songs.chunked(500).forEach { chunk -> dao.deleteSongs(chunk.map { it.id }) }
        songs.forEach { s ->
            s.coverPath?.let { File(it).delete() }
            try {
                ctx.contentResolver.releasePersistableUriPermission(Uri.parse(s.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
            }
        }
    }

    // ------------------------------------------------------------ Albümler
    suspend fun createAlbum(name: String, cover: String?, songIds: List<Long>): Long {
        val id = dao.insertAlbum(AlbumEntity(name = name.trim(), coverUri = cover, createdAt = System.currentTimeMillis()))
        dao.insertRefs(songIds.mapIndexed { i, s -> AlbumSongCrossRef(id, s, i) })
        return id
    }

    suspend fun updateAlbum(id: Long, name: String, cover: String?) {
        val old = dao.albumOnce(id)
        dao.updateAlbum(id, name.trim(), cover)
        if (old?.coverUri != null && old.coverUri != cover) withContext(Dispatchers.IO) { File(old.coverUri).delete() }
    }

    suspend fun addSongs(albumId: Long, ids: List<Long>) {
        val start = dao.maxPosition(albumId) + 1
        dao.insertRefs(ids.mapIndexed { i, s -> AlbumSongCrossRef(albumId, s, start + i) })
    }

    suspend fun removeSong(albumId: Long, songId: Long) = dao.removeRef(albumId, songId)

    suspend fun deleteAlbum(id: Long) {
        val old = dao.albumOnce(id)
        dao.deleteAlbum(id) // ilişkiler CASCADE ile silinir, müzik dosyaları/kayıtları silinmez
        old?.coverUri?.let { withContext(Dispatchers.IO) { File(it).delete() } }
    }

    suspend fun reorder(albumId: Long, orderedIds: List<Long>) = dao.reorder(albumId, orderedIds)
}
