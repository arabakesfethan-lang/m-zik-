package com.nova.music.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.nova.music.NovaApp
import com.nova.music.data.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlin.random.Random

data class QueueItem(val mediaId: Long, val title: String, val artist: String, val artwork: String?)

data class PlayerUi(
    val hasMedia: Boolean = false,
    val mediaId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val artwork: String? = null,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Int = Player.REPEAT_MODE_OFF,
    val durationMs: Long = 0L,
    val queue: List<QueueItem> = emptyList(),
    val currentIndex: Int = 0
)

/** Arayüz tarafı: MediaSessionService'e MediaController ile bağlanır. */
class PlayerController(private val ctx: Context, private val scope: CoroutineScope) {

    private var controller: MediaController? = null
    private var connecting = false

    private val _state = MutableStateFlow(PlayerUi())
    val state: StateFlow<PlayerUi> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refresh(events.contains(Player.EVENT_TIMELINE_CHANGED))
        }

        override fun onPlayerError(error: PlaybackException) {
            val c = controller ?: return
            val title = c.currentMediaItem?.mediaMetadata?.title ?: "Müzik"
            _messages.tryEmit("“$title” çalınamadı. Dosya taşınmış, silinmiş veya erişim izni kaybolmuş olabilir.")
            if (c.playWhenReady && c.hasNextMediaItem()) {
                c.seekToNextMediaItem()
                c.prepare()
            }
        }
    }

    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        scope.launch {
            try {
                val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
                val c = MediaController.Builder(ctx, token).buildAsync().await()
                c.addListener(listener)
                controller = c
                if (c.mediaItemCount == 0) {
                    val store = (ctx.applicationContext as NovaApp).store
                    store.restore()?.let { r ->
                        c.shuffleModeEnabled = r.shuffle
                        c.repeatMode = r.repeat
                        c.setMediaItems(r.items, r.index, r.positionMs)
                        c.prepare()
                    }
                }
                refresh(true)
            } catch (e: Exception) {
                _messages.tryEmit("Oynatıcı servisine bağlanılamadı.")
            } finally {
                connecting = false
            }
        }
    }

    private fun refresh(rebuildQueue: Boolean) {
        val c = controller ?: return
        val item = c.currentMediaItem
        val old = _state.value
        val queue = if (rebuildQueue || old.queue.size != c.mediaItemCount) {
            (0 until c.mediaItemCount).map { i ->
                val m = c.getMediaItemAt(i)
                QueueItem(
                    m.mediaId.toLongOrNull() ?: 0L,
                    m.mediaMetadata.title?.toString().orEmpty(),
                    m.mediaMetadata.artist?.toString().orEmpty(),
                    m.mediaMetadata.artworkUri?.path
                )
            }
        } else old.queue
        _state.value = PlayerUi(
            hasMedia = item != null,
            mediaId = item?.mediaId?.toLongOrNull(),
            title = item?.mediaMetadata?.title?.toString().orEmpty(),
            artist = item?.mediaMetadata?.artist?.toString().orEmpty(),
            artwork = item?.mediaMetadata?.artworkUri?.path,
            isPlaying = c.isPlaying || (c.playWhenReady && c.playbackState == Player.STATE_BUFFERING),
            shuffle = c.shuffleModeEnabled,
            repeat = c.repeatMode,
            durationMs = c.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L,
            queue = queue,
            currentIndex = c.currentMediaItemIndex
        )
    }

    fun position(): Long = controller?.currentPosition ?: 0L

    /**
     * Yeni bir çalma kuyruğu oluşturur. Kuyruk yalnızca verilen şarkılardan oluşur;
     * son şarkı bitince (tekrar kapalıysa) başka listeye geçilmez.
     */
    fun playQueue(songs: List<SongEntity>, startIndex: Int, shuffle: Boolean? = null, fallbackCover: String? = null) {
        val c = controller
        if (c == null) {
            _messages.tryEmit("Oynatıcı hazırlanıyor, lütfen tekrar deneyin.")
            connect()
            return
        }
        if (songs.isEmpty()) return
        shuffle?.let { c.shuffleModeEnabled = it }
        c.setMediaItems(songs.map { it.toMediaItem(fallbackCover) }, startIndex.coerceIn(0, songs.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    fun playShuffled(songs: List<SongEntity>, fallbackCover: String? = null) {
        if (songs.isEmpty()) return
        playQueue(songs, Random.nextInt(songs.size), true, fallbackCover)
    }

    fun enqueue(song: SongEntity) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            playQueue(listOf(song), 0)
        } else {
            c.addMediaItem(song.toMediaItem())
            _messages.tryEmit("“${song.title}” sıraya eklendi")
        }
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
            return
        }
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition(0)
        c.play()
    }

    fun next() { controller?.seekToNext() }
    fun previous() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }
    fun skipTo(index: Int) {
        controller?.let { it.seekToDefaultPosition(index); it.play() }
    }
    fun removeAt(index: Int) { controller?.removeMediaItem(index) }
    fun setShuffle(on: Boolean) { controller?.shuffleModeEnabled = on }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun setRepeat(mode: Int) { controller?.repeatMode = mode }
    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
}
