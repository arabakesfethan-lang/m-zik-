package com.nova.music.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.music.ui.theme.NovaColors
import java.util.Calendar

@Composable
fun HomeScreen(vm: MainViewModel, onNavTab: (String) -> Unit, onOpenAlbum: (Long) -> Unit) {
    val songs by vm.allSongs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val ui by vm.player.state.collectAsStateWithLifecycle()
    val importer = rememberImporter(vm)
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 6 -> "İyi geceler"
        hour < 12 -> "Günaydın"
        hour < 18 -> "İyi günler"
        else -> "İyi akşamlar"
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NovaLogo(52.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("NOVA MUSIC", fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("$greeting, hoş geldin", color = NovaColors.TextSec)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(songs.size, "Müzik", Icons.Rounded.LibraryMusic, Modifier.weight(1f)) { onNavTab("songs") }
                StatCard(albums.size, "Albüm", Icons.Rounded.Album, Modifier.weight(1f)) { onNavTab("albums") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = importer.files, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.FileDownload, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Müzik Aktar")
                }
                OutlinedButton(onClick = importer.folder, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Klasör Seç")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickCard("Müziklerim", Icons.Rounded.LibraryMusic, Modifier.weight(1f)) { onNavTab("songs") }
                QuickCard("Albümlerim", Icons.Rounded.Album, Modifier.weight(1f)) { onNavTab("albums") }
            }
        }
        if (recent.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Son çalınanlar")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        itemsIndexed(recent, key = { _, s -> s.id }) { i, s ->
                            Column(
                                Modifier.width(130.dp).clip(RoundedCornerShape(16.dp))
                                    .clickable { vm.player.playQueue(recent, i) }
                            ) {
                                Cover(s.coverModel(), Modifier.size(130.dp), 16.dp, 40.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    s.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = if (ui.mediaId == s.id) NovaColors.Accent else androidx.compose.ui.graphics.Color.White
                                )
                                Text(s.artist, color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        if (albums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Son albümler")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(albums.take(8), key = { it.album.id }) { a ->
                            Column(
                                Modifier.width(130.dp).clip(RoundedCornerShape(16.dp)).clickable { onOpenAlbum(a.album.id) }
                            ) {
                                Cover(a.coverModel(), Modifier.size(130.dp), 16.dp, 40.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(a.album.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${a.songCount} şarkı", color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: Int, label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), color = NovaColors.Card) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = NovaColors.Accent)
            Spacer(Modifier.height(10.dp))
            Text("$value", style = MaterialTheme.typography.headlineMedium)
            Text(label, color = NovaColors.TextSec, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun QuickCard(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp), color = NovaColors.Bg2) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = NovaColors.Accent2)
            Spacer(Modifier.width(10.dp))
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}
