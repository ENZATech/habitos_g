package com.enzatech.habitos.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LifeAreaEntity::class,
        TaskEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        RoutineLogEntity::class,
        FocusSessionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lifeAreaDao(): LifeAreaDao
    abstract fun taskDao(): TaskDao
    abstract fun routineDao(): RoutineDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        private const val DB_NAME = "habitos.db"

        fun create(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME,
            )
                .addCallback(SeedCallback())
                .build()
        }

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val seedAreas = listOf(
                    Triple("Study", "#7C9BE8", "book"),
                    Triple("Health", "#4FAE87", "heart"),
                    Triple("Social", "#E58AA8", "people"),
                    Triple("Chores", "#9A93D6", "home"),
                    Triple("Rest", "#5DB5B0", "moon"),
                    Triple("Fun", "#E9A93B", "sparkle"),
                )
                seedAreas.forEachIndexed { index, (name, colorHex, iconKey) ->
                    db.execSQL(
                        "INSERT INTO life_areas (name, colorHex, iconKey, sortOrder) VALUES (?, ?, ?, ?)",
                        arrayOf<Any>(name, colorHex, iconKey, index),
                    )
                }
            }
        }
    }
}