package com.nova.music

import android.app.Application
import com.nova.music.data.NovaDatabase
import com.nova.music.data.QueueStore
import com.nova.music.data.Repository
import com.nova.music.player.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class NovaApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var db: NovaDatabase
    lateinit var repo: Repository
    lateinit var store: QueueStore
    lateinit var player: PlayerController

    override fun onCreate() {
        super.onCreate()
        db = NovaDatabase.build(this)
        repo = Repository(this, db.dao())
        store = QueueStore(this, db.dao())
        player = PlayerController(this, appScope)
    }
}
