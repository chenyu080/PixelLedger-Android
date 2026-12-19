package com.pocketledger.app.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Offline ML Kit Chinese OCR runner with EXIF orientation correction,
 * capture-date extraction (for Today/Yesterday relative timestamps),
 * and automatic overlap tiling for long scrolling screenshots.
 */
object BillOcrEngine {

    private const val TARGET_MAX_WIDTH = 1440
    private const val LONG_IMAGE_RATIO = 2.2f
    private const val TILE_OVERLAP_PX = 240

    data class ImageMeta(
        val width: Int,
        val height: Int,
        val fallbackDate: LocalDate
    )

    suspend fun recognizeBatch(
        context: Context,
        uris: List<Uri>,
        onProgress: suspend (current: Int, total: Int) -> Unit
    ): List<Result<Pair<List<OcrLine>, ImageMeta>>> {
        val recognizer = TextRecognition.getClient(
            ChineseTextRecognizerOptions.Builder().build()
        )
        return try {
            val results = mutableListOf<Result<Pair<List<OcrLine>, ImageMeta>>>()
            uris.forEachIndexed { idx, uri ->
                onProgress(idx + 1, uris.size)
                val res = runCatching {
                    recognizeSingleUri(context, recognizer, uri)
                }
                results.add(res)
            }
            results
        } finally {
            recognizer.close()
        }
    }

    private suspend fun recognizeSingleUri(
        context: Context,
        recognizer: TextRecognizer,
        uri: Uri
    ): Pair<List<OcrLine>, ImageMeta> {
        val exifMeta = readExifAndDate(context, uri)
        val decoded = decodeOrientedBitmap(context, uri, exifMeta.rotationDegrees)
            ?: throw IllegalStateException("Failed to decode image")

        return try {
            val width = decoded.width
            val height = decoded.height
            val lines = if (height > (width * LONG_IMAGE_RATIO).toInt()) {
                recognizeLongScreenshot(recognizer, decoded)
            } else {
                recognizeSingleBitmap(recognizer, decoded, offsetY = 0)
            }
            lines to ImageMeta(
                width = width,
                height = height,
                fallbackDate = exifMeta.fallbackDate
            )
        } finally {
            if (!decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

    private suspend fun recognizeLongScreenshot(
        recognizer: TextRecognizer,
        bitmap: Bitmap
    ): List<OcrLine> {
        val width = bitmap.width
        val height = bitmap.height
        val tileHeight = (width * 1.8f).toInt().coerceIn(1200, 2600)
        val step = (tileHeight - TILE_OVERLAP_PX).coerceAtLeast(400)

        val collected = mutableListOf<OcrLine>()
        var y = 0
        while (y < height) {
            val h = min(tileHeight, height - y)
            val tile = Bitmap.createBitmap(bitmap, 0, y, width, h)
            val tileLines = try {
                recognizeSingleBitmap(recognizer, tile, offsetY = y)
            } finally {
                if (!tile.isRecycled) {
                    tile.recycle()
                }
            }
            mergeLinesInto(collected, tileLines)
            if (y + h >= height) break
            y += step
        }
        return collected
    }

    private fun mergeLinesInto(dest: MutableList<OcrLine>, incoming: List<OcrLine>) {
        for (line in incoming) {
            val normIncoming = line.text.replace(Regex("""\s+"""), "")
            val isDuplicate = dest.any { existing ->
                val normExisting = existing.text.replace(Regex("""\s+"""), "")
                val verticalClose = abs(existing.centerY - line.centerY) <=
                    max(existing.height, line.height) * 0.7f
                val horizOverlap = min(existing.right, line.right) > max(existing.left, line.left)
                verticalClose && horizOverlap &&
                    (normExisting == normIncoming ||
                        normExisting.contains(normIncoming) ||
                        normIncoming.contains(normExisting))
            }
            if (!isDuplicate) {
                dest.add(line)
            }
        }
    }

    private suspend fun recognizeSingleBitmap(
        recognizer: TextRecognizer,
        bitmap: Bitmap,
        offsetY: Int
    ): List<OcrLine> {
        val visionText = awaitTextRecognition(recognizer, InputImage.fromBitmap(bitmap, 0))
        val out = mutableListOf<OcrLine>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox ?: continue
                val text = line.text.trim()
                if (text.isNotEmpty()) {
                    out.add(
                        OcrLine(
                            text = text,
                            left = box.left,
                            top = box.top + offsetY,
                            right = box.right,
                            bottom = box.bottom + offsetY
                        )
                    )
                }
            }
        }
        return out
    }

    private suspend fun awaitTextRecognition(
        recognizer: TextRecognizer,
        image: InputImage
    ): Text = suspendCancellableCoroutine { cont ->
        recognizer.process(image)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            .addOnFailureListener { err ->
                if (cont.isActive) cont.resumeWithException(err)
            }
    }

    private data class ExifMetadata(
        val rotationDegrees: Int,
        val fallbackDate: LocalDate
    )

    private fun readExifAndDate(context: Context, uri: Uri): ExifMetadata {
        var rotation = 0
        var date: LocalDate? = null

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                rotation = when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
                val dtStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                if (!dtStr.isNullOrBlank()) {
                    val fmt = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                    fmt.parse(dtStr)?.let { parsed ->
                        date = Instant.ofEpochMilli(parsed.time)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                }
            }
        }

        if (date == null) {
            runCatching {
                val projection = arrayOf(
                    MediaStore.Images.Media.DATE_TAKEN,
                    MediaStore.Images.Media.DATE_MODIFIED
                )
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val takenIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                        val modIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                        val takenMs = if (takenIdx >= 0) cursor.getLong(takenIdx) else 0L
                        val modSec = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                        val ts = when {
                            takenMs > 0L -> takenMs
                            modSec > 0L -> modSec * 1000L
                            else -> 0L
                        }
                        if (ts > 0L) {
                            date = Instant.ofEpochMilli(ts)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                        }
                    }
                }
            }
        }

        return ExifMetadata(
            rotationDegrees = rotation,
            fallbackDate = date ?: LocalDate.now()
        )
    }

    private fun decodeOrientedBitmap(
        context: Context,
        uri: Uri,
        rotationDegrees: Int
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val openedBounds = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
            true
        } ?: false
        if (!openedBounds) return null

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val effectiveWidth = if (rotationDegrees == 90 || rotationDegrees == 270) {
            bounds.outHeight
        } else {
            bounds.outWidth
        }

        var sampleSize = 1
        while (effectiveWidth / (sampleSize * 2) >= TARGET_MAX_WIDTH) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        if (rotationDegrees == 0) return rawBitmap

        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(
            rawBitmap,
            0,
            0,
            rawBitmap.width,
            rawBitmap.height,
            matrix,
            true
        )
        if (rotated !== rawBitmap && !rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }
        return rotated
    }
}
