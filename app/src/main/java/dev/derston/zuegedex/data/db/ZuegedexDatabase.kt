package dev.derston.zuegedex.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import dev.derston.zuegedex.data.sighting.SightingDao
import dev.derston.zuegedex.data.sighting.SightingEntity
import dev.derston.zuegedex.data.sighting.SightingStatus
import java.time.LocalDate

internal class RoomConverters {
    @TypeConverter
    fun fromSightingStatus(value: SightingStatus): String = value.name

    @TypeConverter
    fun toSightingStatus(value: String): SightingStatus = SightingStatus.valueOf(value)

    @TypeConverter
    fun fromLocalDate(value: LocalDate): Long = value.toEpochDay()

    @TypeConverter
    fun toLocalDate(value: Long): LocalDate = LocalDate.ofEpochDay(value)
}

@Database(
    entities = [SightingEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class ZuegedexDatabase : RoomDatabase() {
    internal abstract fun sightingDao(): SightingDao

    companion object {
        fun create(context: Context): ZuegedexDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ZuegedexDatabase::class.java,
                "zuegedex.db"
            ).build()
    }
}
