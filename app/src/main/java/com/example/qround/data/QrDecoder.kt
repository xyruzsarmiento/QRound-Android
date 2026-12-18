package com.example.qround.data

import android.graphics.Bitmap
import android.graphics.PointF
import androidx.core.graphics.scale
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

data class ZxingDecodedQr(
    val text: String,
    val corners: List<PointF>?
)

object QrDecoder {
    private val decodeHints: Map<DecodeHintType, Any> = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
    )

    fun decode(bitmap: Bitmap): String? {
        return decodeWithCorners(bitmap)?.text
    }

    fun decodeWithCorners(bitmap: Bitmap): ZxingDecodedQr? {
        val scaled = scaleForDecoding(bitmap)
        val scaleBackX = bitmap.width.toFloat() / scaled.width.toFloat()
        val scaleBackY = bitmap.height.toFloat() / scaled.height.toFloat()

        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        val source = RGBLuminanceSource(width, height, pixels)
        val result = tryDecodeResult(source) ?: tryDecodeResult(source.invert())

        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }

        if (result == null || result.text.isNullOrBlank()) return null

        val pts = result.resultPoints
        val corners = if (pts != null && pts.size >= 3) {
            // ZXing orders QR resultPoints as [bottomLeft, topLeft, topRight, (optional alignment)]
            val xs = pts.map { it.x * scaleBackX }
            val ys = pts.map { it.y * scaleBackY }
            val minX = xs.min()
            val maxX = xs.max()
            val minY = ys.min()
            val maxY = ys.max()
            val padX = (maxX - minX) * 0.14f
            val padY = (maxY - minY) * 0.14f
            listOf(
                PointF((minX - padX).coerceAtLeast(0f), (minY - padY).coerceAtLeast(0f)),
                PointF((maxX + padX).coerceAtMost(bitmap.width.toFloat()), (minY - padY).coerceAtLeast(0f)),
                PointF((maxX + padX).coerceAtMost(bitmap.width.toFloat()), (maxY + padY).coerceAtMost(bitmap.height.toFloat())),
                PointF((minX - padX).coerceAtLeast(0f), (maxY + padY).coerceAtMost(bitmap.height.toFloat()))
            )
        } else {
            null
        }

        return ZxingDecodedQr(text = result.text, corners = corners)
    }

    private fun tryDecodeResult(source: LuminanceSource): Result? {
        val reader = MultiFormatReader().apply { setHints(decodeHints) }
        val candidates = listOf(
            BinaryBitmap(HybridBinarizer(source)),
            BinaryBitmap(GlobalHistogramBinarizer(source))
        )
        for (binary in candidates) {
            try {
                val decoded = reader.decodeWithState(binary)
                if (!decoded.text.isNullOrBlank()) {
                    return decoded
                }
            } catch (_: Exception) {
                // Continue trying other binarizers
            } finally {
                reader.reset()
            }
        }
        return null
    }

    private fun scaleForDecoding(bitmap: Bitmap): Bitmap {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        if (maxDim <= 1400) return bitmap
        val ratio = 1400f / maxDim
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return bitmap.scale(targetW, targetH)
    }
}
