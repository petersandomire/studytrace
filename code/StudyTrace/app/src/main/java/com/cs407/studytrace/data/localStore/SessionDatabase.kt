package com.cs407.studytrace.data.localStore

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [SessionEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SessionDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    companion object{
        @Volatile
        private var INSTANCE: SessionDatabase? = null

        fun getDatabase(context: Context): SessionDatabase = INSTANCE ?: synchronized(this){
            INSTANCE?: Room.databaseBuilder(
                context.applicationContext,
                SessionDatabase::class.java,
                "session.db"
            ).fallbackToDestructiveMigration(dropAllTables=true).build().
            also { INSTANCE = it }
        }
    }
}