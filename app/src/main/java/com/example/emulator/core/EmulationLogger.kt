package com.example.emulator.core

import android.content.Context
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.LinkedList
import java.util.Locale
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

data class LogEntry(
    val id: Long,
    val timestamp: String,
    val category: String,
    val message: String,
    val isError: Boolean = false
) {
    val formatted: String get() = "[$timestamp] [${if (isError) "ERROR/" else ""}$category] $message"
}

data class CpuTelemetry(
    val pc: Int = 0,
    val sp: Int = 0xDFF0,
    val a: Int = 0,
    val f: Int = 0,
    val bc: Int = 0,
    val de: Int = 0,
    val hl: Int = 0,
    val ix: Int = 0,
    val iy: Int = 0,
    val fps: Float = 60.0f,
    val interruptsEnabled: Boolean = true,
    val status: String = "IDLE"
)

data class VdpTelemetry(
    val mode: String = "Game Gear 160x144",
    val activeScanline: Int = 0,
    val frameCount: Long = 0,
    val displayEnabled: Boolean = true,
    val lineInterruptsEnabled: Boolean = false,
    val paletteMode: String = "AUTHENTIC_GG_LCD"
)

data class TranslationTelemetry(
    val engine: String = "ML Kit (On-Device Local)",
    val status: String = "Listo",
    val lastOriginalText: String = "",
    val lastTranslatedText: String = "",
    val textBlocksCount: Int = 0,
    val lastLatencyMs: Long = 0
)

/**
 * High-performance Emulation Logger for Gear Emulator.
 * Captures core lifecycle, CPU instructions, VDP frames, PSG events, and OCR in real-time.
 */
object EmulationLogger {
    private const val MAX_LOG_ENTRIES = 2000
    private val logBuffer = LinkedList<LogEntry>()
    private val lock = ReentrantLock()
    private val dateFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private var nextEntryId = 1L

    private val _entriesFlow = MutableStateFlow<List<LogEntry>>(emptyList())
    val entriesFlow: StateFlow<List<LogEntry>> = _entriesFlow.asStateFlow()

    private val _recentLogsFlow = MutableStateFlow<List<String>>(emptyList())
    val recentLogsFlow: StateFlow<List<String>> = _recentLogsFlow.asStateFlow()

    private val _logCount = MutableStateFlow(0)
    val logCount: StateFlow<Int> = _logCount.asStateFlow()

    // Real-time Telemetry
    val cpuTelemetry = MutableStateFlow(CpuTelemetry())
    val vdpTelemetry = MutableStateFlow(VdpTelemetry())
    val translationTelemetry = MutableStateFlow(TranslationTelemetry())

    init {
        log("SYS", "Gear Emulation Logging System Initialized. Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
    }

    fun log(category: String, message: String) {
        val timestamp = dateFormat.format(Date())
        lock.withLock {
            val entry = LogEntry(nextEntryId++, timestamp, category, message, isError = false)
            if (logBuffer.size >= MAX_LOG_ENTRIES) {
                logBuffer.removeFirst()
            }
            logBuffer.addLast(entry)
            _entriesFlow.value = logBuffer.takeLast(100)
            _recentLogsFlow.value = logBuffer.takeLast(50).map { it.formatted }
            _logCount.value = logBuffer.size
        }
    }

    fun logCpuState(pc: Int, sp: Int, af: Int, bc: Int, de: Int, hl: Int, ix: Int, iy: Int, opcode: Int) {
        val msg = String.format(
            Locale.US,
            "PC=%04X OP=%02X | AF=%04X BC=%04X DE=%04X HL=%04X | IX=%04X IY=%04X SP=%04X",
            pc, opcode, af, bc, de, hl, ix, iy, sp
        )
        log("CPU", msg)
    }

    fun logError(category: String, message: String, throwable: Throwable? = null) {
        val timestamp = dateFormat.format(Date())
        val stack = throwable?.stackTraceToString()?.take(500) ?: ""
        val fullMsg = if (stack.isNotEmpty()) "$message\n$stack" else message
        lock.withLock {
            val entry = LogEntry(nextEntryId++, timestamp, category, fullMsg, isError = true)
            if (logBuffer.size >= MAX_LOG_ENTRIES) {
                logBuffer.removeFirst()
            }
            logBuffer.addLast(entry)
            _entriesFlow.value = logBuffer.takeLast(100)
            _recentLogsFlow.value = logBuffer.takeLast(50).map { it.formatted }
            _logCount.value = logBuffer.size
        }
    }

    fun clear() {
        lock.withLock {
            logBuffer.clear()
            _entriesFlow.value = emptyList()
            _recentLogsFlow.value = emptyList()
            _logCount.value = 0
            log("SYS", "Log del emulador vaciado por el usuario.")
        }
    }

    fun getFullLogText(): String {
        return lock.withLock {
            val sb = StringBuilder()
            sb.appendLine("==================================================")
            sb.appendLine(" GEAR EMULATOR - REGISTRO DE EVENTOS Y TELEMETRÍA ")
            sb.appendLine(" Fecha: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            sb.appendLine(" Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
            sb.appendLine(" Total Entradas: ${logBuffer.size}")
            sb.appendLine("==================================================")
            sb.appendLine()
            for (entry in logBuffer) {
                sb.appendLine(entry.formatted)
            }
            sb.toString()
        }
    }

    fun exportToUri(context: Context, uri: Uri): Pair<Boolean, String> {
        return try {
            val content = getFullLogText()
            context.contentResolver.openOutputStream(uri, "wt")?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            log("SYS", "Log exportado correctamente a: $uri")
            Pair(true, "Log exportado correctamente")
        } catch (e: Exception) {
            logError("SYS", "Error al exportar log a URI: $uri", e)
            Pair(false, "Error al guardar el log: ${e.localizedMessage}")
        }
    }

    fun exportToDefaultFile(context: Context): Pair<Boolean, String> {
        return try {
            val logDir = File(context.getExternalFilesDir(null), "logs").apply { mkdirs() }
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(logDir, "gear_emulation_$timeStamp.log")
            file.writeText(getFullLogText(), Charsets.UTF_8)
            log("SYS", "Log guardado en almacenamiento local: ${file.absolutePath}")
            Pair(true, "Guardado en: ${file.name}")
        } catch (e: Exception) {
            logError("SYS", "Error al exportar log a archivo local", e)
            Pair(false, "Error al guardar archivo: ${e.localizedMessage}")
        }
    }
}
