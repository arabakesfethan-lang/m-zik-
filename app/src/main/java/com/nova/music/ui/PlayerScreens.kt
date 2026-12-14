package com.nova.music.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.nova.music.player.PlayerController
import com.nova.music.ui.theme.NovaColors
import kotlinx.coroutines.delay

@Composable
fun MiniPlayer(player: PlayerController, onOpen: () -> Unit) {
    val ui by player.state.collectAsStateWithLifecycle()
    if (!ui.hasMedia) return
    var pos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(ui.mediaId) {
        while (true) {
            pos = player.position()
            delay(500)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
        color = NovaColors.Card,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(pathModel(ui.artwork), Modifier.size(46.dp), 10.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ui.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui.artist, color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { player.togglePlay() }) {
                    Icon(if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat", tint = NovaColors.Accent, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { player.next() }) { Icon(Icons.Rounded.SkipNext, "Sonraki") }
            }
            LinearProgressIndicator(
                progress = { if (ui.durationMs > 0) (pos.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = NovaColors.Accent,
                trackColor = Color.Transparent
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(player: PlayerController, onClose: () -> Unit) {
    val ui by player.state.collectAsStateWithLifecycle()
    var showQueue by remember { mutableStateOf(false) }
    var pos by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            if (!dragging) pos = player.position()
            delay(250)
        }
    }
    LaunchedEffect(ui.hasMedia) { if (!ui.hasMedia) onClose() }

    val coverScale by animateFloatAsState(if (ui.isPlaying) 1f else 0.88f, spring(dampingRatio = 0.7f), label = "cover")
    val dur = ui.durationMs.coerceAtLeast(1L)

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1536), NovaColors.Bg2, NovaColors.Bg)))
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, "Kapat", modifier = Modifier.size(32.dp)) }
            Text(
                "ŞU AN ÇALIYOR", Modifier.weight(1f), textAlign = TextAlign.Center,
                color = NovaColors.TextSec, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { showQueue = true }) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Çalma kuyruğu") }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val s = minOf(maxWidth, maxHeight)
            Cover(
                pathModel(ui.artwork),
                Modifier.size(s).graphicsLayer { scaleX = coverScale; scaleY = coverScale },
                corner = 28.dp, iconSize = 72.dp
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(ui.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(ui.artist, color = NovaColors.TextSec, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))

        Slider(
            value = pos.coerceIn(0L, dur).toFloat(),
            onValueChange = { dragging = true; pos = it.toLong() },
            onValueChangeFinished = { player.seekTo(pos); dragging = false },
            valueRange = 0f..dur.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = NovaColors.Accent,
                activeTrackColor = NovaColors.Accent,
                inactiveTrackColor = Color(0xFF2A3047)
            )
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(pos), color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
            Text(formatTime(ui.durationMs), color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { player.toggleShuffle() }) {
                Icon(Icons.Rounded.Shuffle, "Karışık çal", tint = if (ui.shuffle) NovaColors.Accent else NovaColors.TextSec)
            }
            IconButton(onClick = { player.previous() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipPrevious, "Önceki", modifier = Modifier.size(40.dp))
            }
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(NovaColors.Accent).clickable { player.togglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (ui.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat",
                    tint = NovaColors.Bg, modifier = Modifier.size(40.dp)
                )
            }
            IconButton(onClick = { player.next() }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.SkipNext, "Sonraki", modifier = Modifier.size(40.dp))
            }
            IconButton(onClick = { player.cycleRepeat() }) {
                Icon(
                    if (ui.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    "Tekrar modu",
                    tint = if (ui.repeat == Player.REPEAT_MODE_OFF) NovaColors.TextSec else NovaColors.Accent
                )
            }
        }
    }

    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = NovaColors.Bg2) {
            Text("Çalma kuyruğu (${ui.queue.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(Modifier.padding(horizontal = 12.dp)) {
                itemsIndexed(ui.queue) { i, q ->
                    val current = i == ui.currentIndex
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { player.skipTo(i) }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Cover(pathModel(q.artwork), Modifier.size(44.dp), 8.dp, 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(q.title, color = if (current) NovaColors.Accent else Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(q.artist, color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        IconButton(onClick = { player.removeAt(i) }) { Icon(Icons.Rounded.Close, "Kuyruktan çıkar", tint = NovaColors.TextSec) }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
