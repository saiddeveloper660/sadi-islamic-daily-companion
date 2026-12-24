package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PrayerRecord::class,
        QadaRecord::class,
        DhikrSessionRecord::class,
        DiaryEntry::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun prayerDao(): PrayerDao
    abstract fun qadaDao(): QadaDao
    abstract fun dhikrDao(): DhikrDao
    abstract fun diaryDao(): DiaryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE prayer_records ADD COLUMN completionDate TEXT")
                db.execSQL("ALTER TABLE prayer_records ADD COLUMN completionTimestamp INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_prayer_records_date_status ON prayer_records(date, status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_qada_records_completionDate ON qada_records(completionDate)")
                db.execSQL(
                    """
                    UPDATE prayer_records
                    SET completionDate = (
                        SELECT q.completionDate FROM qada_records q
                        WHERE q.prayerRecordId = prayer_records.id AND q.isCompleted = 1
                        LIMIT 1
                    ),
                    completionTimestamp = (
                        SELECT q.completionTimestamp FROM qada_records q
                        WHERE q.prayerRecordId = prayer_records.id AND q.isCompleted = 1
                        LIMIT 1
                    )
                    WHERE status = 'QADA_COMPLETED'
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sadi_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
