@file:OptIn(UnstableApi::class)

package com.nova.music.player

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.ListenableFuture
import com.nova.music.MainActivity
import com.nova.music.NovaApp
import com.nova.music.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Oynatma Activity'den bağımsız çalışır. Media3 MediaSessionService; bildirim,
 * kilit ekranı, Bluetooth/kulaklık tuşları ve ses odağını yönetir.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val nova get() = application as NovaApp
    private var saveJob: Job? = null

    private val callback = object : MediaSession.Callback {
        // Uygulama kapalıyken kulaklık tuşuna basılırsa son kuyruktan devam et.
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = scope.future {
            val r = nova.store.restore() ?: throw UnsupportedOperationException("Kayıtlı kuyruk yok")
            MediaSession.MediaItemsWithStartPosition(r.items, r.index, r.positionMs)
        }
    }

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val p = session?.player ?: return
            if (p.playWhenReady) markPlayed(mediaItem)
            saveState(p)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val p = session?.player ?: return
            if (isPlaying) markPlayed(p.currentMediaItem) else saveState(p)
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            session?.player?.let { saveQueue(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            session?.player?.let { saveState(it) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            session?.player?.let { saveState(it) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true // ses odağını otomatik yönet (arama gelince duraklat / geri gelince devam)
            )
            .setHandleAudioBecomingNoisy(true) // kulaklık çıkarılınca duraklat
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).setChannelName(R.string.channel_name).build()
        )

        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(callback)
            .build()
        player.addListener(listener)

        saveJob = scope.launch {
            while (isActive) {
                delay(5000)
                if (player.isPlaying) saveState(player)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        session?.player?.let { saveQueue(it); saveState(it) }
        // Çalıyorsa servis çalışmaya devam eder; duraklatılmışsa Media3 servisi durdurur.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        saveJob?.cancel()
        session?.run {
            saveQueue(player)
            saveState(player)
            player.release()
            release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }

    private fun markPlayed(item: MediaItem?) {
        val id = item?.mediaId?.toLongOrNull() ?: return
        scope.launch(Dispatchers.IO) { nova.db.dao().markPlayed(id, System.currentTimeMillis()) }
    }

    private fun saveQueue(p: Player) {
        if (p.mediaItemCount == 0) return
        nova.store.saveQueue((0 until p.mediaItemCount).map { p.getMediaItemAt(it).mediaId })
    }

    private fun saveState(p: Player) {
        if (p.mediaItemCount == 0) return
        nova.store.saveState(p.currentMediaItem?.mediaId, p.currentPosition, p.shuffleModeEnabled, p.repeatMode)
    }
}
