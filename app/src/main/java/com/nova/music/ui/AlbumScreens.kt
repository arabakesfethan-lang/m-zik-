package com.nova.music.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.music.data.SongEntity
import com.nova.music.ui.theme.NovaColors
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ Albümler listesi
@Composable
fun AlbumsScreen(vm: MainViewModel, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val albums by vm.albums.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Albümlerim", style = MaterialTheme.typography.headlineMedium)
                Text("${albums.size} albüm", color = NovaColors.TextSec)
            }
            Button(onClick = onNew) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Yeni Albüm")
            }
        }
        if (albums.isEmpty()) {
            EmptyState(
                Icons.Rounded.Album, "Henüz albüm yok",
                "Kendi isim ve kapağınla albümler oluştur, istediğin şarkıları ekle.",
                "Yeni Albüm Oluştur", onNew
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(albums, key = { it.album.id }) { a ->
                    Column(Modifier.clip(RoundedCornerShape(18.dp)).clickable { onOpen(a.album.id) }) {
                        Box {
                            Cover(a.coverModel(), Modifier.fillMaxWidth().aspectRatio(1f), 18.dp, 48.dp)
                            Box(
                                Modifier.align(Alignment.BottomEnd).padding(8.dp).size(42.dp)
                                    .clip(CircleShape).background(NovaColors.Accent)
                                    .clickable { vm.playAlbum(a.album, false) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.PlayArrow, "Albümü çal", tint = NovaColors.Bg) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(a.album.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${a.songCount} şarkı", color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Albüm detay
@Composable
fun AlbumDetailScreen(vm: MainViewModel, albumId: Long, onBack: () -> Unit, onEdit: () -> Unit) {
    val album by remember(albumId) { vm.repo.album(albumId) }.collectAsStateWithLifecycle(null)
    val songs by remember(albumId) { vm.repo.albumSongs(albumId) }.collectAsStateWithLifecycle(emptyList())
    val all by vm.allSongs.collectAsStateWithLifecycle()
    val ui by vm.player.state.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<SongEntity?>(null) }

    val a = album
    if (a == null) {
        Box(Modifier.fillMaxSize())
        return
    }
    val coverFile = a.coverUri ?: songs.firstOrNull { it.coverPath != null }?.coverPath

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri") }
                Spacer(Modifier.weight(1f))
                OverflowMenu(
                    listOf(
                        MenuAction("Albümü düzenle") { onEdit() },
                        MenuAction("Müzik ekle") { showAdd = true },
                        MenuAction("Albümü sil", danger = true) { confirmDelete = true }
                    )
                )
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Cover(pathModel(coverFile), Modifier.size(220.dp), 24.dp, 72.dp)
                Spacer(Modifier.height(16.dp))
                Text(a.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("${songs.size} şarkı", color = NovaColors.TextSec)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { vm.playAlbum(a, false) }, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Albümü Çal")
                    }
                    OutlinedButton(onClick = { vm.playAlbum(a, true) }, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.Shuffle, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Karışık Çal")
                    }
                }
                TextButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Albüme müzik ekle")
                }
            }
        }
        if (songs.isEmpty()) {
            item {
                Text(
                    "Bu albüm henüz boş. “Albüme müzik ekle” ile kütüphanenden şarkı seç.",
                    color = NovaColors.TextSec, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp)
                )
            }
        }
        itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
            Box(Modifier.padding(horizontal = 12.dp)) {
                SongRow(
                    s, current = ui.mediaId == s.id, playing = ui.isPlaying,
                    onClick = { vm.player.playQueue(songs, i, fallbackCover = a.coverUri) }
                ) {
                    val actions = mutableListOf(MenuAction("Çal") { vm.player.playQueue(songs, i, fallbackCover = a.coverUri) })
                    if (i > 0) actions += MenuAction("Yukarı taşı") { vm.move(albumId, songs, i, i - 1) }
                    if (i < songs.lastIndex) actions += MenuAction("Aşağı taşı") { vm.move(albumId, songs, i, i + 1) }
                    actions += MenuAction("Albümden çıkar", danger = true) { removeTarget = s }
                    OverflowMenu(actions)
                }
            }
        }
    }

    if (showAdd) {
        SongPickerDialog(
            "Albüme müzik ekle", all.filter { s -> songs.none { it.id == s.id } },
            onDone = { ids -> vm.addToAlbum(albumId, ids); showAdd = false },
            onDismiss = { showAdd = false }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            "Albüm silinsin mi?", "“${a.name}” albümü silinecek. İçindeki müzikler kütüphanede kalır.", "Sil",
            onConfirm = { confirmDelete = false; vm.deleteAlbum(albumId); onBack() },
            onDismiss = { confirmDelete = false }
        )
    }
    removeTarget?.let { s ->
        ConfirmDialog(
            "Albümden çıkarılsın mı?", "“${s.title}” yalnızca bu albümden çıkarılır; kütüphaneden silinmez.", "Çıkar",
            onConfirm = { vm.removeFromAlbum(albumId, s.id); removeTarget = null },
            onDismiss = { removeTarget = null }
        )
    }
}

// ------------------------------------------------------------------ Albüm oluştur / düzenle
@Composable
fun AlbumEditorScreen(vm: MainViewModel, albumId: Long, onClose: () -> Unit) {
    val isNew = albumId < 0
    var name by rememberSaveable { mutableStateOf("") }
    var cover by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var showPicker by remember { mutableStateOf(false) }
    val all by vm.allSongs.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(albumId) {
        if (!isNew) {
            vm.repo.albumOnce(albumId)?.let { name = it.name; cover = it.coverUri }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val p = vm.repo.importAlbumCover(uri)
            if (p != null) cover = p else vm.say("Görsel okunamadı")
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Kapat") }
            Text(if (isNew) "Yeni Albüm" else "Albümü Düzenle", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    scope.launch {
                        if (isNew) {
                            val ids = all.filter { it.id in selected }.map { it.id }
                            vm.repo.createAlbum(name, cover, ids)
                        } else {
                            vm.repo.updateAlbum(albumId, name, cover)
                        }
                        onClose()
                    }
                }
            ) { Text("Kaydet") }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.size(180.dp).clip(RoundedCornerShape(24.dp)).clickable { picker.launch(arrayOf("image/*")) }) {
            Cover(pathModel(cover), Modifier.fillMaxSize(), 24.dp, 64.dp)
            Box(
                Modifier.align(Alignment.BottomEnd).padding(10.dp).size(40.dp).clip(CircleShape).background(NovaColors.Bg.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Image, "Kapak seç", tint = NovaColors.Accent) }
        }
        TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text(if (cover == null) "Kapak görseli seç" else "Kapağı değiştir") }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Albüm adı") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NovaColors.Accent, focusedLabelColor = NovaColors.Accent,
                cursorColor = NovaColors.Accent, unfocusedBorderColor = Color(0xFF3A4057)
            )
        )
        if (isNew) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (selected.isEmpty()) "Kütüphaneden şarkı seç" else "${selected.size} şarkı seçildi — değiştir")
            }
        } else {
            Spacer(Modifier.height(16.dp))
            Text("Şarkıları albüm ekranından ekleyip çıkarabilir, sıralarını değiştirebilirsin.", color = NovaColors.TextSec, textAlign = TextAlign.Center)
        }
    }

    if (showPicker) {
        SongPickerDialog(
            "Şarkıları seç", all, initial = selected,
            onDone = { ids -> selected = ids.toSet(); showPicker = false },
            onDismiss = { showPicker = false }
        )
    }
}
