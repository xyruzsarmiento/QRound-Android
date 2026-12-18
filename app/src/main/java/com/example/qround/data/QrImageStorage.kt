package com.example.qround.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

interface ImageStorage {
    suspend fun extractQrsFromUri(uri: Uri): List<ExtractedQr>
    suspend fun saveExtractedBitmap(bitmap: Bitmap): String
    suspend fun loadBitmap(fileName: String): Bitmap?
    suspend fun deleteImage(fileName: String)
    fun getShareUri(fileName: String): Uri?
    suspend fun saveBitmapToGallery(fileName: String, title: String): Result<Uri>
}

class LocalQrImageStorage(
    private val context: Context
) : ImageStorage {

    private val imagesDir: File by lazy {
        File(context.filesDir, QR_IMAGES_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    override suspend fun extractQrsFromUri(uri: Uri): List<ExtractedQr> = withContext(Dispatchers.IO) {
        val bitmap = decodeBitmapFromUri(uri)
        try {
            val extracted = QrExtractor.extractAllFromBitmap(bitmap)
            if (extracted.isEmpty()) {
                throw IOException("No valid QR code detected in that image. Please try another screenshot or photo.")
            }
            extracted
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    override suspend fun saveExtractedBitmap(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        if (bitmap.isRecycled) {
            throw IOException("QR image is no longer available.")
        }
        val fileName = "${UUID.randomUUID()}.png"
        val targetFile = File(imagesDir, fileName)
        FileOutputStream(targetFile).use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw IOException("Failed to save extracted QR image.")
            }
        }
        fileName
    }

    override suspend fun loadBitmap(fileName: String): Bitmap? = withContext(Dispatchers.IO) {
        if (fileName.isBlank()) return@withContext null
        val file = File(imagesDir, fileName)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    override suspend fun deleteImage(fileName: String) = withContext(Dispatchers.IO) {
        if (fileName.isBlank()) return@withContext
        val file = File(imagesDir, fileName)
        if (file.exists()) {
            file.delete()
        }
    }

    override fun getShareUri(fileName: String): Uri? {
        val file = File(imagesDir, fileName)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    override suspend fun saveBitmapToGallery(fileName: String, title: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(imagesDir, fileName)
            if (!file.exists()) {
                throw IOException("QR image file not found.")
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                ?: throw IOException("Failed to decode QR image bitmap.")
            try {
                val sanitizedTitle = title.take(30).replace(Regex("[^a-zA-Z0-9]"), "_")
                val outFilename = "QRound_${System.currentTimeMillis()}_$sanitizedTitle.png"
                val resolver = context.contentResolver
                val imageCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, outFilename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/QRound")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val uri = resolver.insert(imageCollection, contentValues)
                    ?: throw IOException("Failed to create MediaStore entry")

                resolver.openOutputStream(uri)?.use { outputStream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)) {
                        throw IOException("Failed to compress image bitmap")
                    }
                } ?: throw IOException("Failed to open output stream")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                uri
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }
    }

    private fun decodeBitmapFromUri(uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val largest = maxOf(width, height)
                if (largest > MAX_UPLOAD_DECODE_DIMENSION) {
                    val scale = MAX_UPLOAD_DECODE_DIMENSION.toFloat() / largest
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: throw IOException("Unable to open selected image.")

        val sampleSize = calculateInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IOException("Unable to decode selected image.")
    }

    private fun calculateInSampleSize(width: Int, height: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(width, height)
        while (largest / inSampleSize > MAX_UPLOAD_DECODE_DIMENSION) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    companion object {
        private const val QR_IMAGES_DIR = "qr_images"
        private const val MAX_UPLOAD_DECODE_DIMENSION = 2400
    }
}
