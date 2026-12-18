package com.example.qround.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.tasks.await
import kotlin.math.atan2
import kotlin.math.hypot

data class ExtractedQr(
    val bitmap: Bitmap,
    val decodedContent: String
)

object QrExtractor {

    private const val OUTPUT_SIZE = 800
    private const val QUIET_ZONE_PX = 84f

    private val scanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    suspend fun extractAllFromBitmap(sourceBitmap: Bitmap): List<ExtractedQr> {
        val primaryResults = detectAndExtractWithMlKit(sourceBitmap)
        if (primaryResults.isNotEmpty()) {
            return primaryResults
        }

        // Fallback for light-on-dark / inverted QR screenshots
        val invertedBitmap = createInvertedBitmap(sourceBitmap)
        try {
            val invertedResults = detectAndExtractWithMlKit(invertedBitmap, extractFrom = sourceBitmap)
            if (invertedResults.isNotEmpty()) {
                return invertedResults
            }
        } finally {
            if (!invertedBitmap.isRecycled) {
                invertedBitmap.recycle()
            }
        }

        // Secondary fallback using ZXing when ML Kit misses edge-case screenshots
        val zxingDecoded = QrDecoder.decodeWithCorners(sourceBitmap) ?: return emptyList()
        val extracted = extractSingleQr(
            sourceBitmap = sourceBitmap,
            rawValue = zxingDecoded.text,
            corners = zxingDecoded.corners,
            allowCleanFallback = true
        )
        return listOfNotNull(extracted)
    }

    suspend fun extractFirstForCamera(uprightBitmap: Bitmap): ExtractedQr? {
        val barcodes = detectBarcodes(uprightBitmap)
        for (barcode in barcodes) {
            val rawValue = barcode.rawValue?.takeIf { it.isNotBlank() } ?: continue
            val corners = resolveCorners(barcode, uprightBitmap.width, uprightBitmap.height)
            val extracted = extractSingleQr(
                sourceBitmap = uprightBitmap,
                rawValue = rawValue,
                corners = corners,
                allowCleanFallback = true
            )
            if (extracted != null) {
                return extracted
            }
        }
        return null
    }

    private suspend fun detectAndExtractWithMlKit(
        detectionBitmap: Bitmap,
        extractFrom: Bitmap = detectionBitmap
    ): List<ExtractedQr> {
        val barcodes = detectBarcodes(detectionBitmap)
        if (barcodes.isEmpty()) return emptyList()

        val extractedList = mutableListOf<ExtractedQr>()
        val seenKeys = mutableSetOf<String>()

        for (barcode in barcodes) {
            val rawValue = barcode.rawValue?.takeIf { it.isNotBlank() } ?: continue
            val box = barcode.boundingBox
            val dedupKey = "$rawValue|${box?.centerX()?.div(40) ?: 0}|${box?.centerY()?.div(40) ?: 0}"
            if (!seenKeys.add(dedupKey)) continue

            val corners = resolveCorners(barcode, extractFrom.width, extractFrom.height)
            val extracted = extractSingleQr(
                sourceBitmap = extractFrom,
                rawValue = rawValue,
                corners = corners,
                allowCleanFallback = true
            )
            if (extracted != null) {
                extractedList += extracted
            }
        }
        return extractedList
    }

    private suspend fun detectBarcodes(bitmap: Bitmap): List<Barcode> {
        return runCatching {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            scanner.process(inputImage).await()
        }.getOrDefault(emptyList())
    }

    private suspend fun extractSingleQr(
        sourceBitmap: Bitmap,
        rawValue: String,
        corners: List<PointF>?,
        allowCleanFallback: Boolean
    ): ExtractedQr? {
        if (corners != null && corners.size == 4) {
            val ordered = orderCornersClockwise(corners)
            val expansions = listOf(0.025f, 0.055f, 0.0f)
            for (expansion in expansions) {
                val candidate = warpSquareWithQuietZone(
                    sourceBitmap = sourceBitmap,
                    orderedCorners = ordered,
                    expansionFactor = expansion
                )
                if (verifyScannable(candidate, rawValue)) {
                    return ExtractedQr(bitmap = candidate, decodedContent = rawValue)
                }
                if (!candidate.isRecycled) {
                    candidate.recycle()
                }
            }
        }

        if (allowCleanFallback) {
            val generated = renderCleanQrBitmap(rawValue)
            if (generated != null && verifyScannable(generated, rawValue)) {
                return ExtractedQr(bitmap = generated, decodedContent = rawValue)
            }
            if (generated != null && !generated.isRecycled) {
                generated.recycle()
            }
        }
        return null
    }

    private suspend fun verifyScannable(bitmap: Bitmap, expectedContent: String): Boolean {
        val zxingMatch = QrDecoder.decode(bitmap)
        if (zxingMatch == expectedContent) return true

        val mlKitMatch = detectBarcodes(bitmap).any { it.rawValue == expectedContent }
        if (mlKitMatch) return true

        // Check inverted in case source QR was light-on-dark
        val inverted = createInvertedBitmap(bitmap)
        return try {
            detectBarcodes(inverted).any { it.rawValue == expectedContent }
        } finally {
            if (!inverted.isRecycled) {
                inverted.recycle()
            }
        }
    }

    private fun resolveCorners(barcode: Barcode, maxW: Int, maxH: Int): List<PointF>? {
        val pts: Array<Point>? = barcode.cornerPoints
        if (pts != null && pts.size == 4) {
            return pts.map { point ->
                PointF(
                    point.x.toFloat().coerceIn(0f, maxW.toFloat()),
                    point.y.toFloat().coerceIn(0f, maxH.toFloat())
                )
            }
        }
        val rect: Rect = barcode.boundingBox ?: return null
        val left = rect.left.toFloat().coerceIn(0f, maxW.toFloat())
        val top = rect.top.toFloat().coerceIn(0f, maxH.toFloat())
        val right = rect.right.toFloat().coerceIn(0f, maxW.toFloat())
        val bottom = rect.bottom.toFloat().coerceIn(0f, maxH.toFloat())
        return listOf(
            PointF(left, top),
            PointF(right, top),
            PointF(right, bottom),
            PointF(left, bottom)
        )
    }

    internal fun orderCornersClockwise(points: List<PointF>): List<PointF> {
        val cx = points.sumOf { it.x.toDouble() }.toFloat() / points.size
        val cy = points.sumOf { it.y.toDouble() }.toFloat() / points.size

        // Sort clockwise around centroid in screen coordinates (y points down)
        val sorted = points.sortedBy { p ->
            atan2((p.y - cy).toDouble(), (p.x - cx).toDouble())
        }

        // Rotate list so index 0 is top-left (smallest x + y)
        var topLeftIndex = 0
        var minSum = Float.MAX_VALUE
        sorted.forEachIndexed { index, p ->
            val sum = p.x + p.y
            if (sum < minSum) {
                minSum = sum
                topLeftIndex = index
            }
        }
        return List(4) { i -> sorted[(topLeftIndex + i) % 4] }
    }

    private fun warpSquareWithQuietZone(
        sourceBitmap: Bitmap,
        orderedCorners: List<PointF>,
        expansionFactor: Float
    ): Bitmap {
        val cx = orderedCorners.sumOf { it.x.toDouble() }.toFloat() / 4f
        val cy = orderedCorners.sumOf { it.y.toDouble() }.toFloat() / 4f

        val expanded = orderedCorners.map { p ->
            val dx = p.x - cx
            val dy = p.y - cy
            PointF(
                (p.x + dx * expansionFactor).coerceIn(0f, sourceBitmap.width.toFloat()),
                (p.y + dy * expansionFactor).coerceIn(0f, sourceBitmap.height.toFloat())
            )
        }

        // Guard against degenerate zero-area polygons
        val edgeLen = hypot(
            (expanded[1].x - expanded[0].x).toDouble(),
            (expanded[1].y - expanded[0].y).toDouble()
        )
        if (edgeLen < 12.0) {
            return Bitmap.createBitmap(OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.WHITE)
            }
        }

        val output = Bitmap.createBitmap(OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)

        val left = QUIET_ZONE_PX
        val top = QUIET_ZONE_PX
        val right = OUTPUT_SIZE - QUIET_ZONE_PX
        val bottom = OUTPUT_SIZE - QUIET_ZONE_PX

        val src = floatArrayOf(
            expanded[0].x, expanded[0].y,
            expanded[1].x, expanded[1].y,
            expanded[2].x, expanded[2].y,
            expanded[3].x, expanded[3].y
        )
        val dst = floatArrayOf(
            left, top,
            right, top,
            right, bottom,
            left, bottom
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(src, 0, dst, 0, 4)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.save()
        canvas.clipRect(RectF(left, top, right, bottom))
        canvas.drawBitmap(sourceBitmap, matrix, paint)
        canvas.restore()

        return output
    }

    fun renderCleanQrBitmap(content: String): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 0,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val innerSize = (OUTPUT_SIZE - (QUIET_ZONE_PX * 2)).toInt()
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, innerSize, innerSize, hints)
            val output = Bitmap.createBitmap(OUTPUT_SIZE, OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
            output.eraseColor(Color.WHITE)

            val offset = QUIET_ZONE_PX.toInt()
            val rowPixels = IntArray(innerSize)
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    rowPixels[x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
                output.setPixels(rowPixels, 0, innerSize, offset, offset + y, innerSize, 1)
            }
            output
        }.getOrNull()
    }

    private fun createInvertedBitmap(source: Bitmap): Bitmap {
        val inverted = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(inverted)
        val colorMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return inverted
    }
}
