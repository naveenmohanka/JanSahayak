package com.kiit.jansahayak.features.documents

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.ExecutionException

private const val BYTE_LIMIT = 12 * 1024 * 1024
private const val LONG_EDGE = 2048
private val oneScan = Mutex()

private fun readBounded(resolver: ContentResolver, uri: Uri): ByteArray {
    require(uri.scheme == ContentResolver.SCHEME_CONTENT)
    return requireNotNull(resolver.openInputStream(uri)).use { input ->
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n == -1) break
            require(n > 0 && bytes.size() + n <= BYTE_LIMIT)
            bytes.write(buffer, 0, n)
        }
        bytes.toByteArray()
    }
}

private fun decode(bytes: ByteArray): Bitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    require(options.outWidth in 1..20000 && options.outHeight in 1..20000)
    options.inJustDecodeBounds = false
    options.inSampleSize = 1
    val longest = maxOf(options.outWidth, options.outHeight)
    while (longest / options.inSampleSize > LONG_EDGE) options.inSampleSize *= 2
    return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
}

private fun rotation(bytes: ByteArray): Int {
    val flag = runCatching {
        ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
    }.getOrDefault(1)
    return when (flag) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }
}

private fun readText(image: InputImage, reader: TextRecognizer): String? {
    return try {
        Tasks.await(reader.process(image)).text.take(2500)
    } catch (_: ExecutionException) {
        null
    } finally {
        reader.close()
    }
}

// Only call from the worker thread. Never log, cache or send an image, URI or OCR output.
internal fun classifyImage(image: InputImage, needs: List<DocumentNeed>): ScanResult {
    val latin = readText(image, TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS))
    val hindi = readText(image, TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()))
    val readings = listOfNotNull(latin, hindi)
    return if (readings.isEmpty()) ScanResult(ScanState.ERROR) else matchDocument(readings, needs)
}

internal suspend fun scanPhoto(resolver: ContentResolver, uri: Uri, needs: List<DocumentNeed>): ScanResult =
    oneScan.withLock {
        withContext(Dispatchers.IO) {
            val bytes = readBounded(resolver, uri)
            val bitmap = try {
                decode(bytes)
            } catch (error: Exception) {
                bytes.fill(0)
                throw error
            }
            try {
                ensureActive()
                val degrees = rotation(bytes)
                bytes.fill(0)
                classifyImage(InputImage.fromBitmap(bitmap, degrees), needs)
            } finally {
                bitmap.recycle()
            }
        }
    }
