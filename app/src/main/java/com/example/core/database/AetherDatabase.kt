package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WeatherCacheEntity::class,
        SavedLocationEntity::class,
        AlertRuleEntity::class,
        AlertHistoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AetherDatabase : RoomDatabase() {
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun savedLocationDao(): SavedLocationDao
    abstract fun alertDao(): AlertDao

    companion object {
        @Volatile
        private var INSTANCE: AetherDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_weather_cache_fetchedAtEpochMs ON weather_cache (fetchedAtEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saved_locations_sortOrder ON saved_locations (sortOrder)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_alert_history_triggeredAtEpochMs ON alert_history (triggeredAtEpochMs)")
            }
        }

        fun getInstance(context: Context): AetherDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AetherDatabase::class.java,
                    "aether_weather.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
