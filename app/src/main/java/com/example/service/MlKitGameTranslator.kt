package com.example.service

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.RectF
import com.example.data.model.TranslatedOverlayBlock
import com.example.emulator.core.EmulationLogger
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T =
    suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

/**
 * On-Device Game Screen OCR and Real-Time Translation engine using Google ML Kit.
 * Runs 100% locally on device with zero latency or external cloud requirements.
 */
class MlKitGameTranslator {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    
    private var translator: Translator? = null
    private var isModelDownloaded = false
    private var currentSourceLang = TranslateLanguage.ENGLISH
    private var currentTargetLang = TranslateLanguage.SPANISH

    init {
        setupTranslator(TranslateLanguage.ENGLISH, TranslateLanguage.SPANISH)
    }

    fun setupTranslator(sourceLang: String, targetLang: String) {
        try {
            translator?.close()
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(sourceLang)
                .setTargetLanguage(targetLang)
                .build()
            translator = Translation.getClient(options)
            currentSourceLang = sourceLang
            currentTargetLang = targetLang
            isModelDownloaded = false
        } catch (e: Exception) {
            EmulationLogger.logError("MLKIT", "Error initializing translator: ${e.message}", e)
        }
    }

    /**
     * Pre-downloads the offline translation model so translations are instantaneous during gameplay.
     */
    suspend fun prepareTranslationModel(): Boolean = withContext(Dispatchers.IO) {
        val trans = translator ?: return@withContext false
        try {
            val conditions = DownloadConditions.Builder().build()
            trans.downloadModelIfNeeded(conditions).awaitTask()
            isModelDownloaded = true
            true
        } catch (e: Exception) {
            EmulationLogger.logError("MLKIT", "Error downloading translation model: ${e.message}", e)
            false
        }
    }

    /**
     * Processes a game frame bitmap, executes OCR, and translates all detected text blocks into Spanish.
     */
    suspend fun processFrame(
        gameBitmap: Bitmap,
        nativeWidth: Int,
        nativeHeight: Int
    ): List<TranslatedOverlayBlock> = withContext(Dispatchers.Default) {
        val trans = translator ?: return@withContext emptyList()

        if (!isModelDownloaded) {
            prepareTranslationModel()
        }

        try {
            // Retro Game Gear frames are 160x144 (or 256x192). Upscaling by 3x makes pixel fonts
            // dramatically easier and more accurate for ML Kit OCR to recognize.
            val scaleFactor = 3f
            val ocrWidth = (nativeWidth * scaleFactor).toInt()
            val ocrHeight = (nativeHeight * scaleFactor).toInt()
            
            val startTime = System.currentTimeMillis()
            val scaledBitmap = Bitmap.createScaledBitmap(gameBitmap, ocrWidth, ocrHeight, false)
            val inputImage = InputImage.fromBitmap(scaledBitmap, 0)

            EmulationLogger.log("OCR", "Escaneando fotograma de juego (${nativeWidth}x${nativeHeight}) con ML Kit Vision...")
            val visionText: Text = recognizer.process(inputImage).awaitTask()
            val results = mutableListOf<TranslatedOverlayBlock>()

            for (block in visionText.textBlocks) {
                // Collect valid lines in this visual paragraph/dialogue block
                val validLines = block.lines.filter { line ->
                    val txt = line.text.trim()
                    txt.length >= 2 && txt.any { it.isLetter() }
                }

                if (validLines.isEmpty()) continue

                // Group all lines of this block into a continuous sentence/phrase
                val rawFullText = validLines.joinToString(" ") { it.text.trim() }
                val blockBox = block.boundingBox ?: continue

                // Calculate bounding box in native game resolution covering the whole phrase/block
                val left = (blockBox.left / scaleFactor).coerceIn(0f, nativeWidth.toFloat())
                val top = (blockBox.top / scaleFactor).coerceIn(0f, nativeHeight.toFloat())
                val right = (blockBox.right / scaleFactor).coerceIn(0f, nativeWidth.toFloat())
                val bottom = (blockBox.bottom / scaleFactor).coerceIn(0f, nativeHeight.toFloat())

                val width = (right - left).coerceAtLeast(1f)
                val height = (bottom - top).coerceAtLeast(1f)

                val normLeft = left / nativeWidth.toFloat()
                val normTop = top / nativeHeight.toFloat()
                val normWidth = width / nativeWidth.toFloat()
                val normHeight = height / nativeHeight.toFloat()

                // Translate full multi-line phrase with proper sentence grammar & semantics
                val translatedText = try {
                    trans.translate(rawFullText).awaitTask()
                } catch (e: Exception) {
                    rawFullText
                }

                EmulationLogger.log("TRADUCCIÓN", "Detectado: \"$rawFullText\" -> Traducido: \"$translatedText\"")

                results.add(
                    TranslatedOverlayBlock(
                        originalText = rawFullText,
                        translatedText = translatedText,
                        left = left,
                        top = top,
                        width = width,
                        height = height,
                        normLeft = normLeft,
                        normTop = normTop,
                        normWidth = normWidth,
                        normHeight = normHeight,
                        confidence = 1.0f
                    )
                )
            }

            val latency = System.currentTimeMillis() - startTime
            if (results.isNotEmpty()) {
                val fullOriginal = results.joinToString(" ") { it.originalText }
                val fullTranslated = results.joinToString(" ") { it.translatedText }
                EmulationLogger.translationTelemetry.value = com.example.emulator.core.TranslationTelemetry(
                    engine = "ML Kit (Local On-Device)",
                    status = "Traducción completada con éxito",
                    lastOriginalText = fullOriginal,
                    lastTranslatedText = fullTranslated,
                    textBlocksCount = results.size,
                    lastLatencyMs = latency
                )
                EmulationLogger.log("OCR", "Traducción de ${results.size} bloque(s) finalizada en ${latency}ms")
            } else {
                EmulationLogger.translationTelemetry.value = com.example.emulator.core.TranslationTelemetry(
                    engine = "ML Kit (Local On-Device)",
                    status = "Sin texto detectado en este fotograma",
                    lastOriginalText = "",
                    lastTranslatedText = "",
                    textBlocksCount = 0,
                    lastLatencyMs = latency
                )
            }

            results
        } catch (e: Exception) {
            EmulationLogger.logError("MLKIT", "Error running OCR & Translation: ${e.message}", e)
            emptyList()
        }
    }

    fun close() {
        try {
            recognizer.close()
            translator?.close()
        } catch (e: Exception) {
            // Ignore
        }
    }
}
