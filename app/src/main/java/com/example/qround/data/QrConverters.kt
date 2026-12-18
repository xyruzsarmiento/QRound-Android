package com.example.qround.data

import androidx.room.TypeConverter

class QrConverters {
    @TypeConverter
    fun fromOwnerType(value: OwnerType): String = value.name

    @TypeConverter
    fun toOwnerType(value: String): OwnerType =
        runCatching { OwnerType.valueOf(value) }.getOrDefault(OwnerType.MINE)
}
