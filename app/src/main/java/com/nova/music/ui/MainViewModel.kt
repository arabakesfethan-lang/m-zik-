package com.nova.music.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.music.NovaApp
import com.nova.music.data.AlbumEntity
import com.nova.music.data.Repository
import com.nova.music.data.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale

enum class SortMode(val label: String) { TITLE("Ad"), ARTIST("Sanatçı"), DATE("Eklenme") }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val nova = app as NovaApp
    val repo: Repository = nova.repo
    val player = nova.player

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val allSongs: StateFlow<List<SongEntity>> =
        repo.songs.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val albums = repo.albums.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val recent = repo.recent.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val query = MutableStateFlow("")
    val sort = MutableStateFlow(SortMode.DATE)

    private val collator = Collator.getInstance(Locale("tr", "TR"))
    private val byTitle = Comparator<SongEntity> { a, b -> collator.compare(a.title, b.title) }
    private val byArtist = Comparator<SongEntity> { a, b ->
        val c = collator.compare(a.artist, b.artist)
        if (c != 0) c else collator.compare(a.title, b.title)
    }

    val visibleSongs: StateFlow<List<SongEntity>> = combine(allSongs, query, sort) { songs, q, s ->
        val needle = q.trim()
        val filtered = if (needle.isEmpty()) songs else songs.filter {
            it.title.contains(needle, true) || it.artist.contains(needle, true) || it.albumName.contains(needle, true)
        }
        when (s) {
            SortMode.TITLE -> filtered.sortedWith(byTitle)
            SortMode.ARTIST -> filtered.sortedWith(byArtist)
            SortMode.DATE -> filtered.sortedByDescending { it.addedAt }
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val missing = MutableStateFlow<List<SongEntity>?>(null)

    fun say(text: String) { _messages.tryEmit(text) }

    // ---- İçe aktarma ----
    fun importFiles(uris: List<Uri>) {
        viewModelScope.launch {
            say("${uris.size} dosya aktarılıyor…")
            report(repo.importUris(uris))
        }
    }

    fun importFolder(tree: Uri) {
        viewModelScope.launch {
            say("Klasör taranıyor…")
            report(repo.importTree(tree))
        }
    }

    private fun report(r: Repository.ImportResult) {
        val parts = mutableListOf<String>()
        if (r.added > 0) parts += "${r.added} müzik eklendi"
        if (r.duplicates > 0) parts += "${r.duplicates} müzik zaten kütüphanede"
        if (r.failed > 0) parts += "${r.failed} dosya desteklenmiyor veya okunamadı"
        say(if (parts.isEmpty()) "Aktarılacak müzik bulunamadı" else parts.joinToString(" • "))
    }

    // ---- Müzik ----
    fun deleteSong(song: SongEntity) {
        viewModelScope.launch {
            repo.deleteSongs(listOf(song))
            say("“${song.title}” kütüphaneden silindi (dosya telefonda duruyor)")
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            say("Dosyalar kontrol ediliyor…")
            val m = repo.findInaccessible()
            if (m.isEmpty()) say("Kütüphane güncel: tüm dosyalara erişilebiliyor") else missing.value = m
        }
    }

    fun removeMissing() {
        val m = missing.value ?: return
        viewModelScope.launch {
            repo.deleteSongs(m)
            missing.value = null
            say("${m.size} erişilemeyen kayıt kaldırıldı")
        }
    }

    // ---- Albüm ----
    fun addToAlbum(albumId: Long, ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repo.addSongs(albumId, ids)
            say("Albüme eklendi")
        }
    }

    fun removeFromAlbum(albumId: Long, songId: Long) {
        viewModelScope.launch { repo.removeSong(albumId, songId) }
    }

    fun deleteAlbum(albumId: Long) {
        viewModelScope.launch {
            repo.deleteAlbum(albumId)
            say("Albüm silindi (müzikler kütüphanede duruyor)")
        }
    }

    fun move(albumId: Long, songs: List<SongEntity>, from: Int, to: Int) {
        if (to !in songs.indices) return
        val ids = songs.map { it.id }.toMutableList()
        val x = ids.removeAt(from)
        ids.add(to, x)
        viewModelScope.launch { repo.reorder(albumId, ids) }
    }

    fun playAlbum(album: AlbumEntity, shuffle: Boolean) {
        viewModelScope.launch {
            val s = repo.songsOfAlbum(album.id)
            if (s.isEmpty()) {
                say("Bu albümde henüz müzik yok")
            } else if (shuffle) {
                player.playShuffled(s, album.coverUri)
            } else {
                player.playQueue(s, 0, false, album.coverUri)
            }
        }
    }
}
