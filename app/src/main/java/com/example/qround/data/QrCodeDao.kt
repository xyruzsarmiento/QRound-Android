package com.example.qround.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QrCodeDao {
    @Query("SELECT * FROM qr_codes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<QrCodeEntity>>

    @Query("SELECT * FROM qr_codes WHERE id = :id")
    fun observeById(id: Long): Flow<QrCodeEntity?>

    @Query("SELECT * FROM qr_codes WHERE id = :id")
    suspend fun getById(id: Long): QrCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QrCodeEntity): Long

    @Update
    suspend fun update(item: QrCodeEntity)

    @Query("DELETE FROM qr_codes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE qr_codes SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePinned(id: Long, isPinned: Boolean, updatedAt: Long)
}
