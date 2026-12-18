package com.example.qround.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "qr_codes")
data class QrCodeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val ownerType: OwnerType,
    val ownerName: String? = null,
    val imageFileName: String,
    val decodedContent: String? = null,
    val notes: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)
