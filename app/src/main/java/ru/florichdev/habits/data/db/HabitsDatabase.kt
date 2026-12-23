package ru.florichdev.habits.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HabitEntity::class,
        HabitEntryEntity::class,
        PauseEntity::class,
        SkipReasonEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class HabitsDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun entryDao(): HabitEntryDao
    abstract fun pauseDao(): PauseDao
    abstract fun skipReasonDao(): SkipReasonDao

    companion object {
        const val DB_NAME = "habitflow_v1.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            }
        }

        fun create(context: Context): HabitsDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                HabitsDatabase::class.java,
                DB_NAME
            ).addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    val isRuSys = java.util.Locale.getDefault().language in setOf("ru", "uk", "be", "kk")
                    val defaults = if (isRuSys) {
                        listOf("Устал", "Болел", "Забыл", "Не было времени")
                    } else {
                        listOf("Tired", "Sick", "Forgot", "No time")
                    }
                    defaults.forEach { reason ->
                        db.execSQL(
                            "INSERT OR IGNORE INTO skip_reasons(label) VALUES (?)",
                            arrayOf(reason)
                        )
                    }
                }
            }).build()
        }
    }
}

