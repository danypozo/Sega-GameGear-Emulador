package com.example.service

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.LiveTranslationResult
import com.example.emulator.core.EmulationLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * High-performance on-the-fly Game Screen OCR and Translation Service
 * using Gemini 3.5 Flash Multimodal vision.
 */
class GameTranslationService {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Translates on-screen text in the current game frame into the target language.
     */
    suspend fun translateScreen(
        framebuffer: IntArray,
        width: Int,
        height: Int,
        targetLanguageCode: String = "es",
        targetLanguageLabel: String = "Español"
    ): LiveTranslationResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext LiveTranslationResult(
                hasText = false,
                errorMessage = "Clave de Gemini API no configurada en los secretos de la aplicación."
            )
        }

        val base64Image = try {
            encodeFramebufferToBase64(framebuffer, width, height)
        } catch (e: Exception) {
            EmulationLogger.logError("TRANSLATION", "Error encoding framebuffer: ${e.message}", e)
            return@withContext LiveTranslationResult(
                hasText = false,
                errorMessage = "Error al capturar la pantalla del juego: ${e.message}"
            )
        }

        val prompt = buildTranslationPrompt(targetLanguageLabel, targetLanguageCode)

        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

            // Construct Gemini Multimodal Request JSON
            val requestJson = JSONObject()
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()

            // Text instruction part
            val textPart = JSONObject().apply {
                put("text", prompt)
            }
            partsArray.put(textPart)

            // Image part
            val imagePart = JSONObject().apply {
                val inlineData = JSONObject().apply {
                    put("mimeType", "image/jpeg")
                    put("data", base64Image)
                }
                put("inlineData", inlineData)
            }
            partsArray.put(imagePart)

            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestJson.put("contents", contentsArray)

            // Generation config with JSON response format
            val genConfig = JSONObject().apply {
                put("temperature", 0.2)
                put("topP", 0.95)
                val responseFormat = JSONObject().apply {
                    put("mimeType", "application/json")
                }
                put("responseFormat", responseFormat)
            }
            requestJson.put("generationConfig", genConfig)

            val body = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(endpoint)
                .post(body)
                .build()

            val response = httpClient.newCall(request).execute()
            val responseString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                EmulationLogger.logError("TRANSLATION", "Gemini API HTTP ${response.code}: $responseString")
                return@withContext LiveTranslationResult(
                    hasText = false,
                    errorMessage = "Error en el servicio de traducción (HTTP ${response.code})."
                )
            }

            parseGeminiTranslationResponse(responseString)
        } catch (e: Exception) {
            EmulationLogger.logError("TRANSLATION", "Exception translating screen: ${e.message}", e)
            LiveTranslationResult(
                hasText = false,
                errorMessage = "No se pudo conectar con el servicio de traducción: ${e.localizedMessage}"
            )
        }
    }

    private fun buildTranslationPrompt(targetLanguageLabel: String, targetLanguageCode: String): String {
        return """
            You are an expert retro video game OCR and localization translator (specialized in Sega Game Gear and Master System 8-bit games).
            Analyze the attached game screenshot.
            1. Detect if there is any readable game text, dialogue box, cutscene speech, menu, HUD narrative, or subtitle.
            2. If there IS text on screen, extract the complete original text and translate it accurately and idiomatically into $targetLanguageLabel ($targetLanguageCode).
            3. If there is NO dialogue or narrative text on screen (only gameplay graphics/status counters), indicate hasText as false.
            
            Return strictly a JSON object with this exact structure:
            {
              "hasText": true,
              "detectedSourceLanguage": "Japonés" | "Inglés" | "Otro",
              "originalText": "texto original detectado en la pantalla",
              "translatedText": "traducción fluida y natural al $targetLanguageLabel"
            }
        """.trimIndent()
    }

    private fun parseGeminiTranslationResponse(rawResponse: String): LiveTranslationResult {
        return try {
            val root = JSONObject(rawResponse)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val textOutput = parts?.optJSONObject(0)?.optString("text") ?: ""

            if (textOutput.isBlank()) {
                return LiveTranslationResult(hasText = false)
            }

            val cleanedJson = textOutput.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsed = JSONObject(cleanedJson)
            val hasText = parsed.optBoolean("hasText", true)
            val originalText = parsed.optString("originalText", "")
            val translatedText = parsed.optString("translatedText", "")
            val sourceLang = parsed.optString("detectedSourceLanguage", "Auto")

            if (translatedText.isNotBlank()) {
                LiveTranslationResult(
                    hasText = true,
                    originalText = originalText,
                    translatedText = translatedText,
                    detectedSourceLanguage = sourceLang,
                    timestamp = System.currentTimeMillis()
                )
            } else {
                LiveTranslationResult(
                    hasText = false,
                    originalText = originalText,
                    translatedText = "",
                    detectedSourceLanguage = sourceLang
                )
            }
        } catch (e: Exception) {
            EmulationLogger.logError("TRANSLATION", "Failed to parse Gemini JSON: ${e.message}", e)
            LiveTranslationResult(
                hasText = false,
                errorMessage = "Respuesta de traducción no válida."
            )
        }
    }

    private fun encodeFramebufferToBase64(framebuffer: IntArray, width: Int, height: Int): String {
        // Create clean Bitmap from native framebuffer
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setPixels(framebuffer, 0, width, 0, 0, width, height)

        // Scale up 2x so OCR easily detects 8-bit retro pixel fonts
        val scaledBmp = Bitmap.createScaledBitmap(bmp, width * 2, height * 2, false)
        val stream = ByteArrayOutputStream()
        scaledBmp.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        val byteArray = stream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
}
