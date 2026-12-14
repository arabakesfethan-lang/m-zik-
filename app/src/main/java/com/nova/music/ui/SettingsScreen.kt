package com.nova.music.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.nova.music.BuildConfig
import com.nova.music.ui.theme.NovaColors

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val songs by vm.allSongs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val ui by vm.player.state.collectAsStateWithLifecycle()
    val missing by vm.missing.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineMedium)

        Card("Uygulama hakkında") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NovaLogo(48.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("NOVA MUSIC", fontWeight = FontWeight.Bold)
                    Text("Sürüm ${BuildConfig.VERSION_NAME}", color = NovaColors.TextSec)
                }
            }
        }

        Card("Kütüphane") {
            Line("Toplam müzik", "${songs.size}")
            Line("Toplam albüm", "${albums.size}")
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.refreshLibrary() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Kütüphaneyi yenile")
            }
            Text("Dosyaların hâlâ erişilebilir olup olmadığını kontrol eder.", color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
        }

        Card("Oynatma tercihleri") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Karışık çalma", Modifier.weight(1f))
                Switch(
                    checked = ui.shuffle, onCheckedChange = { vm.player.setShuffle(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = NovaColors.Accent, checkedThumbColor = NovaColors.Bg)
                )
            }
            Text("Tekrar modu", color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Player.REPEAT_MODE_OFF to "Kapalı",
                    Player.REPEAT_MODE_ALL to "Liste",
                    Player.REPEAT_MODE_ONE to "Tek şarkı"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = ui.repeat == mode, onClick = { vm.player.setRepeat(mode) }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF2A2347), selectedLabelColor = NovaColors.Accent)
                    )
                }
            }
            if (!ui.hasMedia) Text("Bir şarkı çalındığında bu ayarlar etkinleşir.", color = NovaColors.TextSec, style = MaterialTheme.typography.bodySmall)
        }

        Card("Uygulama bilgileri") {
            Line("Formatlar", "MP3, M4A, AAC, FLAC, WAV, OGG")
            Line("Çalışma", "Tamamen çevrimdışı")
            Line("Hesap", "Gerekmez")
        }
    }

    missing?.let { m ->
        AlertDialog(
            onDismissRequest = { vm.missing.value = null }, containerColor = NovaColors.Card,
            title = { Text("${m.size} müzik bulunamadı") },
            text = {
                Text(
                    "Dosyalar taşınmış, silinmiş veya erişim izni kaybolmuş olabilir:\n\n" +
                        m.take(5).joinToString("\n") { "• ${it.title}" } + if (m.size > 5) "\n…ve ${m.size - 5} tane daha" else "",
                    color = NovaColors.TextSec
                )
            },
            confirmButton = { TextButton(onClick = { vm.removeMissing() }) { Text("Listeden kaldır", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { vm.missing.value = null }) { Text("Şimdilik kalsın") } }
        )
    }
}

@Composable
private fun Card(title: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = NovaColors.Card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = NovaColors.Accent, style = MaterialTheme.typography.labelLarge)
            content()
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = NovaColors.TextSec)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
