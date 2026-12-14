package com.nova.music.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SongEntity::class, AlbumEntity::class, AlbumSongCrossRef::class],
    version = 1,
    exportSchema = false
)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun dao(): NovaDao

    companion object {
        fun build(ctx: Context): NovaDatabase =
            Room.databaseBuilder(ctx.applicationContext, NovaDatabase::class.java, "nova.db").build()
    }
}
