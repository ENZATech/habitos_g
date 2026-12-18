package com.enzatech.habitos.data.db

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String = status.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter
    fun fromFocusSessionStatus(status: FocusSessionStatus): String = status.name

    @TypeConverter
    fun toFocusSessionStatus(value: String): FocusSessionStatus = FocusSessionStatus.valueOf(value)
}