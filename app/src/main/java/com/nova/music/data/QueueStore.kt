package com.nova.music.data

import android.content.Context
import androidx.media3.common.MediaItem
import com.nova.music.player.toMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Son çalma kuyruğunu, konumu ve çalma modunu saklar. */
class QueueStore(ctx: Context, private val dao: NovaDao) {
    private val sp = ctx.getSharedPreferences("nova_playback", Context.MODE_PRIVATE)

    data class Restored(
        val items: List<MediaItem>,
        val index: Int,
        val positionMs: Long,
        val shuffle: Boolean,
        val repeat: Int
    )

    fun saveQueue(ids: List<String>) {
        sp.edit().putString("queue", ids.joinToString(",")).apply()
    }

    fun saveState(currentId: String?, positionMs: Long, shuffle: Boolean, repeat: Int) {
        sp.edit()
            .putString("current", currentId)
            .putLong("pos", positionMs)
            .putBoolean("shuffle", shuffle)
            .putInt("repeat", repeat)
            .apply()
    }

    suspend fun restore(): Restored? = withContext(Dispatchers.IO) {
        val ids = sp.getString("queue", null)?.split(",")?.mapNotNull { it.toLongOrNull() }.orEmpty()
        if (ids.isEmpty()) return@withContext null
        val map = ids.chunked(500).flatMap { dao.songsByIds(it) }.associateBy { it.id }
        val ordered = ids.mapNotNull { map[it] }
        if (ordered.isEmpty()) return@withContext null
        val cur = sp.getString("current", null)?.toLongOrNull()
        val idx = ordered.indexOfFirst { it.id == cur }.coerceAtLeast(0)
        Restored(
            items = ordered.map { it.toMediaItem() },
            index = idx,
            positionMs = sp.getLong("pos", 0L),
            shuffle = sp.getBoolean("shuffle", false),
            repeat = sp.getInt("repeat", 0)
        )
    }
}
