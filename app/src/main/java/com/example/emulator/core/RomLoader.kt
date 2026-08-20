package com.example.emulator.core

import android.content.Context
import android.net.Uri
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.zip.CRC32
import java.util.zip.ZipInputStream

data class RomMetadata(
    val title: String,
    val fileSize: Long,
    val crc32Hex: String,
    val isGameGear: Boolean,
    val headerPresent: Boolean,
    val regionName: String = "Internacional",
    val productCode: String = "",
    val romVersion: Int = 0,
    val innerFileName: String = "",
    val originalArchiveName: String = "",
    val data: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as RomMetadata
        return crc32Hex == other.crc32Hex && title == other.title
    }

    override fun hashCode(): Int = crc32Hex.hashCode()
}

object RomLoader {

    fun sanitizeRomTitle(rawName: String?): String {
        if (rawName.isNullOrBlank()) return "Desconocido"
        var name = rawName.trim()
        try {
            name = java.net.URLDecoder.decode(name, "UTF-8")
        } catch (e: Exception) {
            // Ignore decoding failure
        }

        // Remove document provider or URI path prefixes like "01DB6CDFC1B93990:Roms/gamegear/..."
        name = name.substringAfterLast('/')
                   .substringAfterLast('\\')
                   .substringAfterLast(':')

        // Remove common ROM file extensions
        if (name.contains('.')) {
            val ext = name.substringAfterLast('.').lowercase()
            if (ext in listOf("gg", "sms", "bin", "rom", "zip", "7z", "smd", "gen", "iso", "cue")) {
                name = name.substringBeforeLast('.')
            }
        }
        val clean = name.replace('_', ' ').trim()
        return if (clean.isNotBlank()) clean else "Juego"
    }

    fun loadFromUri(context: Context, uri: Uri, fileName: String? = null): RomMetadata? {
        return try {
            val resolvedName = fileName ?: uri.lastPathSegment ?: "Unknown.gg"
            context.contentResolver.openInputStream(uri)?.use { stream ->
                loadFromStream(stream, resolvedName)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun loadFromFile(file: File): RomMetadata? {
        return try {
            file.inputStream().use { stream ->
                loadFromStream(stream, file.name)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun loadFromStream(stream: InputStream, originalFileName: String): RomMetadata? {
        var innerFileName = ""
        val rawBytes = when {
            originalFileName.endsWith(".zip", ignoreCase = true) -> {
                val (bytes, extractedName) = extractRomFromZipWithFileName(stream) ?: return null
                innerFileName = extractedName
                bytes
            }
            originalFileName.endsWith(".7z", ignoreCase = true) -> {
                val allStreamBytes = stream.readBytes()
                val (bytes, extractedName) = extractRomFrom7zWithFileName(allStreamBytes) ?: return null
                innerFileName = extractedName
                bytes
            }
            else -> {
                stream.readBytes()
            }
        }

        if (rawBytes.isEmpty()) return null

        // Detect and remove 512-byte copier header (SMS / GG copier header)
        // 1. Check if size has 512 remainder
        // 2. Check if "TMR SEGA" is located at standard offsets + 512
        var cleanBytes = rawBytes
        val has512Remainder = (rawBytes.size % 1024 == 512) || (rawBytes.size % 0x4000 == 512)

        var hasHeaderAtOffsetPlus512 = false
        val headerOffsets = intArrayOf(0x7FF0, 0x3FF0, 0x1FF0, 0xBFF0)
        for (offset in headerOffsets) {
            val shifted = offset + 512
            if (rawBytes.size >= shifted + 16) {
                val magic = String(rawBytes, shifted, 8, Charsets.US_ASCII)
                if (magic == "TMR SEGA") {
                    hasHeaderAtOffsetPlus512 = true
                    break
                }
            }
        }

        if ((has512Remainder || hasHeaderAtOffsetPlus512) && rawBytes.size > 512) {
            val stripped = ByteArray(rawBytes.size - 512)
            System.arraycopy(rawBytes, 512, stripped, 0, stripped.size)
            cleanBytes = stripped
        }

        // Calculate CRC32
        val crc = CRC32()
        crc.update(cleanBytes)
        val crcHex = String.format("%08X", crc.value)

        val title = sanitizeRomTitle(if (innerFileName.isNotEmpty()) innerFileName else originalFileName)

        val isSmsExtension = innerFileName.endsWith(".sms", ignoreCase = true) || originalFileName.endsWith(".sms", ignoreCase = true)
        val isGgExtension = innerFileName.endsWith(".gg", ignoreCase = true) || originalFileName.endsWith(".gg", ignoreCase = true)
        var isGg = isGgExtension || (!isSmsExtension && !innerFileName.contains("Master System", ignoreCase = true))
        var hasSegaHeader = false
        var regionName = if (isGg) "Game Gear (Mundial)" else "Master System"
        var productCode = ""
        var romVersion = 0

        for (offset in headerOffsets) {
            if (cleanBytes.size >= offset + 16) {
                val magic = String(cleanBytes, offset, 8, Charsets.US_ASCII)
                if (magic == "TMR SEGA") {
                    hasSegaHeader = true
                    // In GG / SMS roms, byte 0x0F (offset + 15):
                    // Upper 4 bits: Region (3=SMS Japan, 4=SMS Export, 5=GG Japan, 6=GG Export, 7=GG International)
                    // Lower 4 bits: ROM Version
                    val regionByte = cleanBytes[offset + 15].toInt() and 0xFF
                    val region = (regionByte shr 4) and 0x0F
                    romVersion = regionByte and 0x0F

                    regionName = when (region) {
                        3 -> { isGg = isGgExtension; "Japón (SMS / Mark III)" }
                        4 -> { isGg = isGgExtension; "Europa / USA (SMS Export)" }
                        5 -> { isGg = true; "Japón (Game Gear)" }
                        6 -> { isGg = true; "Europa / USA (Game Gear)" }
                        7 -> { isGg = true; "Internacional (Game Gear)" }
                        else -> if (isGg) "Game Gear" else "Master System"
                    }

                    // Product code bytes (offset + 12 to offset + 14)
                    try {
                        val b1 = cleanBytes[offset + 12].toInt() and 0xFF
                        val b2 = cleanBytes[offset + 13].toInt() and 0xFF
                        val b3 = cleanBytes[offset + 14].toInt() and 0xFF
                        productCode = String.format("%02X%02X%02X", b1, b2, b3)
                    } catch (e: Exception) {
                        // ignore
                    }
                    break
                }
            }
        }

        if (isSmsExtension && !isGgExtension) {
            isGg = false
        }

        return RomMetadata(
            title = title,
            fileSize = cleanBytes.size.toLong(),
            crc32Hex = crcHex,
            isGameGear = isGg,
            headerPresent = hasSegaHeader,
            regionName = regionName,
            productCode = productCode,
            romVersion = romVersion,
            innerFileName = innerFileName,
            originalArchiveName = originalFileName,
            data = cleanBytes
        )
    }

    private fun extractRomFromZipWithFileName(stream: InputStream): Pair<ByteArray, String>? {
        try {
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.lowercase()
                    if (name.endsWith(".gg") || name.endsWith(".sms") || name.endsWith(".bin") || name.endsWith(".rom")) {
                        val baos = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var len: Int
                        while (zis.read(buffer).also { len = it } > 0) {
                            baos.write(buffer, 0, len)
                        }
                        val fileName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                        return Pair(baos.toByteArray(), fileName)
                    }
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun extractRomFrom7zWithFileName(raw7zBytes: ByteArray): Pair<ByteArray, String>? {
        try {
            val channel = SeekableInMemoryByteChannel(raw7zBytes)
            SevenZFile.builder().setSeekableByteChannel(channel).get().use { sevenZFile ->
                var entry: SevenZArchiveEntry? = sevenZFile.nextEntry
                while (entry != null) {
                    val name = (entry.name ?: "").lowercase()
                    if (!entry.isDirectory && (name.endsWith(".gg") || name.endsWith(".sms") || name.endsWith(".bin") || name.endsWith(".rom"))) {
                        val baos = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var len: Int
                        while (sevenZFile.read(buffer).also { len = it } > 0) {
                            baos.write(buffer, 0, len)
                        }
                        val fileName = (entry.name ?: "").substringAfterLast('/').substringAfterLast('\\')
                        return Pair(baos.toByteArray(), fileName)
                    }
                    entry = sevenZFile.nextEntry
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
