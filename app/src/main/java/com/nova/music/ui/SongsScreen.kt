package com.nova.music.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.music.data.SongEntity
import com.nova.music.ui.theme.NovaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SongsScreen(vm: MainViewModel) {
    val songs by vm.visibleSongs.collectAsStateWithLifecycle()
    val total by vm.allSongs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val ui by vm.player.state.collectAsStateWithLifecycle()
    val importer = rememberImporter(vm)

    var info by remember { mutableStateOf<SongEntity?>(null) }
    var toDelete by remember { mutableStateOf<SongEntity?>(null) }
    var toAlbum by remember { mutableStateOf<SongEntity?>(null) }
    var importMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Müziklerim", style = MaterialTheme.typography.headlineMedium)
                Text("${total.size} müzik", color = NovaColors.TextSec)
            }
            Box {
                FilledTonalIconButton(onClick = { importMenu = true }) { Icon(Icons.Rounded.Add, "Müzik aktar") }
                DropdownMenu(expanded = importMenu, onDismissRequest = { importMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Dosya seç") },
                        leadingIcon = { Icon(Icons.Rounded.AudioFile, null) },
                        onClick = { importMenu = false; importer.files() }
                    )
                    DropdownMenuItem(
                        text = { Text("Klasör seç") },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                        onClick = { importMenu = false; importer.folder() }
                    )
                }
            }
        }

        if (total.isEmpty()) {
            EmptyState(
                Icons.Rounded.LibraryMusic,
                "Kütüphanen henüz boş",
                "İndirdiğin müzikleri telefonundan seçerek NOVA MUSIC'e aktar.",
                "Müzik Aktar", importer.files
            )
        } else {
            TextField(
                value = query, onValueChange = { vm.query.value = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                placeholder = { Text("Şarkı, sanatçı veya albüm ara", color = NovaColors.TextSec) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = NovaColors.TextSec) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Rounded.Close, "Temizle") }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = NovaColors.Card, unfocusedContainerColor = NovaColors.Card,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = NovaColors.Accent
                )
            )
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortMode.values().forEach { m ->
                    FilterChip(
                        selected = sort == m, onClick = { vm.sort.value = m }, label = { Text(m.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF2A2347), selectedLabelColor = NovaColors.Accent
                        )
                    )
                }
            }
            if (songs.isEmpty()) {
                EmptyState(Icons.Rounded.Search, "Sonuç bulunamadı", "Farklı bir arama deneyin.")
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                        SongRow(
                            s, current = ui.mediaId == s.id, playing = ui.isPlaying,
                            onClick = { vm.player.playQueue(songs, i) }
                        ) {
                            OverflowMenu(
                                listOf(
                                    MenuAction("Çal") { vm.player.playQueue(songs, i) },
                                    MenuAction("Çalma kuyruğuna ekle") { vm.player.enqueue(s) },
                                    MenuAction("Albüme ekle") { toAlbum = s },
                                    MenuAction("Bilgileri görüntüle") { info = s },
                                    MenuAction("Sil", danger = true) { toDelete = s }
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    info?.let { s ->
        val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(s.addedAt))
        AlertDialog(
            onDismissRequest = { info = null }, containerColor = NovaColors.Card,
            title = { Text(s.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("Sanatçı", s.artist)
                    InfoLine("Albüm", s.albumName)
                    InfoLine("Süre", formatTime(s.durationMs))
                    InfoLine("Eklenme", date)
                    InfoLine("Dosya", android.net.Uri.parse(s.uri).lastPathSegment ?: s.uri)
                }
            },
            confirmButton = { TextButton(onClick = { info = null }) { Text("Kapat") } }
        )
    }
    toDelete?.let { s ->
        ConfirmDialog(
            "Müzik silinsin mi?",
            "“${s.title}” kütüphaneden ve tüm albümlerden kaldırılacak. Telefondaki ses dosyası silinmez.",
            "Sil", onConfirm = { vm.deleteSong(s); toDelete = null }, onDismiss = { toDelete = null }
        )
    }
    toAlbum?.let { s ->
        AlertDialog(
            onDismissRequest = { toAlbum = null }, containerColor = NovaColors.Card,
            title = { Text("Albüme ekle") },
            text = {
                if (albums.isEmpty()) {
                    Text("Önce Albümler sekmesinden bir albüm oluştur.", color = NovaColors.TextSec)
                } else {
                    Column {
                        albums.forEach { a ->
                            TextButton(onClick = { vm.addToAlbum(a.album.id, listOf(s.id)); toAlbum = null }, modifier = Modifier.fillMaxWidth()) {
                                Text(a.album.name, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { toAlbum = null }) { Text("Kapat") } }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(label, color = NovaColors.TextSec, modifier = Modifier.width(80.dp))
        Text(value)
    }
}
