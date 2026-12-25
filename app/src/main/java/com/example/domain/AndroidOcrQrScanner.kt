package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.roundToInt

data class OnDeviceImageScanResult(
    val meta: ImageEvidenceMeta,
    val ocrText: String,
    val ocrMeta: OcrMeta,
    val qrRawPayload: String?
)

/**
 * AndroidOcrQrScanner — Escaneo local de texto (ML Kit Text Recognition Latin) y códigos QR/2D
 * (ML Kit Barcode Scanning) 100% en dispositivo, sin permiso CAMERA ni acceso de red.
 * Re-renderiza a un Bitmap limpio ARGB_8888 en memoria para depurar metadatos EXIF/GPS.
 */
object AndroidOcrQrScanner {

    private const val MAX_IMAGE_SIDE = 1800
    private const val TEMP_CAPTURES_DIR = "ocr_captures"

    private val MULTI_HORIZ_SPACE_RE = Regex("[ \\t]{2,}")
    private val MULTI_NEWLINE_RE = Regex("\\n{3,}")

    private val barcodeOptions: BarcodeScannerOptions by lazy {
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_AZTEC,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_PDF417
            )
            .build()
    }

    private val clientLock = Any()
    private var cachedBarcodeScanner: BarcodeScanner? = null
    private var cachedTextRecognizer: TextRecognizer? = null
    private var activeScans = 0
    private var closeRequested = false

    private fun acquireClients(): Pair<BarcodeScanner, TextRecognizer> = synchronized(clientLock) {
        closeRequested = false
        activeScans++
        val barcode = cachedBarcodeScanner ?: BarcodeScanning.getClient(barcodeOptions).also {
            cachedBarcodeScanner = it
        }
        val text = cachedTextRecognizer ?: TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also {
            cachedTextRecognizer = it
        }
        barcode to text
    }

    private fun releaseScan() {
        var toCloseBarcode: BarcodeScanner? = null
        var toCloseText: TextRecognizer? = null
        synchronized(clientLock) {
            if (activeScans > 0) activeScans--
            if (activeScans == 0 && closeRequested) {
                toCloseBarcode = cachedBarcodeScanner
                toCloseText = cachedTextRecognizer
                cachedBarcodeScanner = null
                cachedTextRecognizer = null
                closeRequested = false
            }
        }
        toCloseBarcode?.let { runCatching { it.close() } }
        toCloseText?.let { runCatching { it.close() } }
    }

    /**
     * Cierra de forma controlada los clientes ML Kit en caché cuando no hay escaneos en curso.
     * Si hay un escaneo activo, difiere el cierre hasta que finalice.
     */
    fun closeClients() {
        var toCloseBarcode: BarcodeScanner? = null
        var toCloseText: TextRecognizer? = null
        synchronized(clientLock) {
            if (activeScans > 0) {
                closeRequested = true
            } else {
                toCloseBarcode = cachedBarcodeScanner
                toCloseText = cachedTextRecognizer
                cachedBarcodeScanner = null
                cachedTextRecognizer = null
                closeRequested = false
            }
        }
        toCloseBarcode?.let { runCatching { it.close() } }
        toCloseText?.let { runCatching { it.close() } }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    private fun queryDisplayMeta(context: Context, uri: Uri): Triple<String, Long, String> {
        var name = "captura.png"
        var size = 0L
        val mime = context.contentResolver.getType(uri) ?: "image/png"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
        }
        if (name.isBlank()) name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "captura.png" } ?: "captura.png"
        return Triple(name, size, mime)
    }

    private fun decodeCleanBitmap(context: Context, uri: Uri): Bitmap {
        val rawBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > MAX_IMAGE_SIDE) {
                    val scale = MAX_IMAGE_SIDE.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        max(1, (w * scale).roundToInt()),
                        max(1, (h * scale).roundToInt())
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > MAX_IMAGE_SIDE) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("No se pudo decodificar la imagen seleccionada.")
        }

        // Render onto a fresh ARGB_8888 Bitmap with white background to strip EXIF/GPS & flatten alpha
        val clean = Bitmap.createBitmap(rawBitmap.width, rawBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(clean)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(rawBitmap, 0f, 0f, null)
        if (rawBitmap !== clean && !rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }
        return clean
    }

    suspend fun scanImageUri(
        context: Context,
        uri: Uri,
        deleteSourceFile: File? = null
    ): OnDeviceImageScanResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val (fileName, fileSize, mimeType) = queryDisplayMeta(context, uri)
        val cleanBitmap = try {
            decodeCleanBitmap(context, uri)
        } finally {
            runCatching { deleteSourceFile?.delete() }
        }

        val (barcodeScanner, textRecognizer) = acquireClients()

        try {
            val inputImage = InputImage.fromBitmap(cleanBitmap, 0)
            val (qrPayload, ocrPair) = coroutineScope {
                val qrDeferred = async {
                    runCatching {
                        val barcodes = barcodeScanner.process(inputImage).awaitTask()
                        barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.trim()
                    }.getOrNull()
                }
                val ocrDeferred = async {
                    runCatching {
                        val visionText = textRecognizer.process(inputImage).awaitTask()
                        val cleanedText = visionText.text
                            .replace("\r\n", "\n")
                            .replace(MULTI_HORIZ_SPACE_RE, " ")
                            .replace(MULTI_NEWLINE_RE, "\n\n")
                            .trim()
                        val confidences = mutableListOf<Float>()
                        for (block in visionText.textBlocks) {
                            for (line in block.lines) {
                                val conf = line.confidence
                                if (conf > 0f) confidences.add(conf)
                            }
                        }
                        val avgConf = when {
                            confidences.isNotEmpty() -> (confidences.average() * 100.0).roundToInt().coerceIn(0, 100)
                            cleanedText.isNotEmpty() -> 88
                            else -> 0
                        }
                        cleanedText to avgConf
                    }.getOrDefault("" to 0)
                }
                qrDeferred.await() to ocrDeferred.await()
            }

            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            val meta = ImageEvidenceMeta(
                name = fileName,
                size = fileSize,
                type = mimeType,
                width = cleanBitmap.width,
                height = cleanBitmap.height,
                exifSanitized = true
            )
            OnDeviceImageScanResult(
                meta = meta,
                ocrText = ocrPair.first,
                ocrMeta = OcrMeta(
                    autoExtracted = true,
                    confidence = ocrPair.second,
                    elapsedMs = elapsedMs,
                    engine = "ML Kit On-Device (100% offline)"
                ),
                qrRawPayload = qrPayload
            )
        } finally {
            releaseScan()
            if (!cleanBitmap.isRecycled) cleanBitmap.recycle()
        }
    }

    fun createTempCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, TEMP_CAPTURES_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    fun clearTempCaptures(context: Context) {
        val dir = File(context.cacheDir, TEMP_CAPTURES_DIR)
        if (dir.exists()) {
            runCatching { dir.deleteRecursively() }
        }
    }
}
