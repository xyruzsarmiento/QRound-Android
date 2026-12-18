package com.example.qround.data

import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.flow.Flow

interface QrRepository {
    fun observeAll(): Flow<List<QrCodeEntity>>
    fun observeById(id: Long): Flow<QrCodeEntity?>
    suspend fun getById(id: Long): QrCodeEntity?
    suspend fun extractQrsFromUri(uri: Uri): Result<List<ExtractedQr>>
    suspend fun loadSavedBitmap(fileName: String): Bitmap?
    suspend fun addExtractedQrCode(
        title: String,
        ownerType: OwnerType,
        ownerName: String?,
        notes: String?,
        isPinned: Boolean,
        extractedQr: ExtractedQr
    ): Result<Long>

    suspend fun updateQrCode(
        id: Long,
        title: String,
        ownerType: OwnerType,
        ownerName: String?,
        notes: String?,
        isPinned: Boolean,
        newExtractedQr: ExtractedQr?
    ): Result<Unit>

    suspend fun togglePin(id: Long, currentPinned: Boolean)
    suspend fun deleteQrCode(item: QrCodeEntity)
    fun getShareUri(fileName: String): Uri?
    suspend fun saveBitmapToGallery(fileName: String, title: String): Result<Uri>
}

class LocalQrRepository(
    private val dao: QrCodeDao,
    private val imageStorage: ImageStorage,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : QrRepository {

    override fun observeAll(): Flow<List<QrCodeEntity>> = dao.observeAll()

    override fun observeById(id: Long): Flow<QrCodeEntity?> = dao.observeById(id)

    override suspend fun getById(id: Long): QrCodeEntity? = dao.getById(id)

    override suspend fun extractQrsFromUri(uri: Uri): Result<List<ExtractedQr>> =
        runCatching { imageStorage.extractQrsFromUri(uri) }

    override suspend fun loadSavedBitmap(fileName: String): Bitmap? =
        runCatching { imageStorage.loadBitmap(fileName) }.getOrNull()

    override suspend fun addExtractedQrCode(
        title: String,
        ownerType: OwnerType,
        ownerName: String?,
        notes: String?,
        isPinned: Boolean,
        extractedQr: ExtractedQr
    ): Result<Long> = runCatching {
        val fileName = imageStorage.saveExtractedBitmap(extractedQr.bitmap)
        val now = clock()
        val cleanOwnerName = if (ownerType == OwnerType.OTHERS) {
            ownerName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
        try {
            dao.insert(
                QrCodeEntity(
                    title = title.trim(),
                    ownerType = ownerType,
                    ownerName = cleanOwnerName,
                    imageFileName = fileName,
                    decodedContent = extractedQr.decodedContent,
                    notes = cleanNotes,
                    isPinned = isPinned,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (t: Throwable) {
            imageStorage.deleteImage(fileName)
            throw t
        }
    }

    override suspend fun updateQrCode(
        id: Long,
        title: String,
        ownerType: OwnerType,
        ownerName: String?,
        notes: String?,
        isPinned: Boolean,
        newExtractedQr: ExtractedQr?
    ): Result<Unit> = runCatching {
        val existing = dao.getById(id) ?: error("QR code not found.")
        val previousFileName = existing.imageFileName
        val newFileName = if (newExtractedQr != null) {
            imageStorage.saveExtractedBitmap(newExtractedQr.bitmap)
        } else {
            null
        }
        val cleanOwnerName = if (ownerType == OwnerType.OTHERS) {
            ownerName?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
        val updated = existing.copy(
            title = title.trim(),
            ownerType = ownerType,
            ownerName = cleanOwnerName,
            notes = cleanNotes,
            isPinned = isPinned,
            imageFileName = newFileName ?: existing.imageFileName,
            decodedContent = newExtractedQr?.decodedContent ?: existing.decodedContent,
            updatedAt = clock()
        )
        try {
            dao.update(updated)
        } catch (t: Throwable) {
            if (newFileName != null) {
                imageStorage.deleteImage(newFileName)
            }
            throw t
        }
        if (newFileName != null && previousFileName != newFileName) {
            imageStorage.deleteImage(previousFileName)
        }
    }

    override suspend fun togglePin(id: Long, currentPinned: Boolean) {
        dao.updatePinned(id = id, isPinned = !currentPinned, updatedAt = clock())
    }

    override suspend fun deleteQrCode(item: QrCodeEntity) {
        dao.deleteById(item.id)
        imageStorage.deleteImage(item.imageFileName)
    }

    override fun getShareUri(fileName: String): Uri? = imageStorage.getShareUri(fileName)

    override suspend fun saveBitmapToGallery(fileName: String, title: String): Result<Uri> =
        imageStorage.saveBitmapToGallery(fileName, title)
}
