package com.example.qround.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [QrCodeEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(QrConverters::class)
abstract class QRoundDatabase : RoomDatabase() {
    abstract fun qrCodeDao(): QrCodeDao

    companion object {
        private const val DB_NAME = "qround.db"

        @Volatile
        private var instance: QRoundDatabase? = null

        fun getInstance(context: Context): QRoundDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QRoundDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
        }
    }
}
