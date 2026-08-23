package dev.smstotelegram.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class DbConverters {
    @TypeConverter fun eventKind(value: String): EventKind = EventKind.valueOf(value)
    @TypeConverter fun eventKind(value: EventKind): String = value.name
    @TypeConverter fun eventStatus(value: String): EventStatus = EventStatus.valueOf(value)
    @TypeConverter fun eventStatus(value: EventStatus): String = value.name
}

@Database(
    entities = [EventEntity::class, StatisticsEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(DbConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
}
