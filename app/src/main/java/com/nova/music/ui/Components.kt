package com.nova.music.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nova.music.data.AlbumWithCount
import com.nova.music.data.SongEntity
import com.nova.music.ui.theme.NovaColors
import java.io.File

fun SongEntity.coverModel(): Any? = coverPath?.let { File(it) }
fun AlbumWithCount.coverModel(): Any? = (album.coverUri ?: firstCover)?.let { File(it) }
fun pathModel(p: String?): Any? = p?.let { File(it) }

fun formatTime(ms: Long): String {
    val total = ms.coerceAtLeast(0) / 1000
    val m = total / 60
    val h = m / 60
    return if (h > 0) "%d:%02d:%02d".format(h, m % 60, total % 60) else "%d:%02d".format(m, total % 60)
}

@Composable
fun Cover(model: Any?, modifier: Modifier = Modifier, corner: Dp = 12.dp, iconSize: Dp = 28.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF2A2347), Color(0xFF1B2140)))),
        contentAlignment = Alignment.Center
    ) {
        if (model == null) {
            Icon(Icons.Rounded.MusicNote, null, tint = NovaColors.Accent.copy(alpha = 0.8f), modifier = Modifier.size(iconSize))
        } else {
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun NovaLogo(logoSize: Dp) {
    val shape = RoundedCornerShape(logoSize * 0.28f)
    Box(
        Modifier
            .size(logoSize)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF1B1633), Color(0xFF0D0F1A))))
            .border(1.dp, NovaColors.Accent.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(logoSize * 0.56f)) {
            val heights = listOf(0.35f, 0.7f, 1f, 0.6f, 0.3f)
            val w = this.size.width / (heights.size * 2 - 1)
            heights.forEachIndexed { i, h ->
                val bh = this.size.height * h
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(NovaColors.Accent, NovaColors.Accent2)),
                    topLeft = Offset(i * 2 * w, (this.size.height - bh) / 2),
                    size = Size(w, bh),
                    cornerRadius = CornerRadius(w / 2, w / 2)
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = modifier)
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(NovaColors.Card),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = NovaColors.Accent, modifier = Modifier.size(44.dp)) }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = NovaColors.TextSec, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

data class MenuAction(val label: String, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
fun OverflowMenu(actions: List<MenuAction>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, "İşlemler", tint = NovaColors.TextSec) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            actions.forEach { a ->
                DropdownMenuItem(
                    text = { Text(a.label, color = if (a.danger) MaterialTheme.colorScheme.error else Color.White) },
                    onClick = { open = false; a.onClick() }
                )
            }
        }
    }
}

@Composable
fun SongRow(song: SongEntity, current: Boolean, playing: Boolean, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Cover(song.coverModel(), Modifier.size(52.dp), 10.dp)
            if (current) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(NovaColors.Bg.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (playing) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow, null, tint = NovaColors.Accent)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = if (current) NovaColors.Accent else Color.White,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                "${song.artist} • ${song.albumName}", color = NovaColors.TextSec,
                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(formatTime(song.durationMs), color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
        trailing()
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaColors.Card,
        title = { Text(title) },
        text = { Text(text, color = NovaColors.TextSec) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
fun SongPickerDialog(
    title: String,
    songs: List<SongEntity>,
    initial: Set<Long> = emptySet(),
    onDone: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NovaColors.Card,
        title = { Text(title) },
        text = {
            if (songs.isEmpty()) {
                Text("Eklenebilecek müzik yok.", color = NovaColors.TextSec)
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(songs, key = { it.id }) { s ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { selected = if (s.id in selected) selected - s.id else selected + s.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = s.id in selected, onCheckedChange = null,
                                colors = CheckboxDefaults.colors(checkedColor = NovaColors.Accent, checkmarkColor = NovaColors.Bg)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.artist, color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(songs.filter { it.id in selected }.map { it.id }) }) { Text("Tamam (${selected.size})") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

class Importer(val files: () -> Unit, val folder: () -> Unit)

/** Storage Access Framework: ACTION_OPEN_DOCUMENT (çoklu) ve ACTION_OPEN_DOCUMENT_TREE. */
@Composable
fun rememberImporter(vm: MainViewModel): Importer {
    val filesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importFiles(uris)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.importFolder(uri)
    }
    return remember {
        Importer(
            files = { filesLauncher.launch(arrayOf("audio/*", "application/ogg")) },
            folder = { folderLauncher.launch(null) }
        )
    }
}
