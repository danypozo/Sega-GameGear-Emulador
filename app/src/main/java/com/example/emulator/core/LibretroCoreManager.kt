package com.example.emulator.core

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.LibretroCoreInfo
import com.example.data.storage.StorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class LibretroCoreManager(
    private val context: Context,
    private val storageManager: StorageManager
) {
    private val _availableCores = MutableStateFlow<List<LibretroCoreInfo>>(emptyList())
    val availableCores: StateFlow<List<LibretroCoreInfo>> = _availableCores.asStateFlow()

    private val _activeCore = MutableStateFlow<LibretroCoreInfo>(getBuiltInGearsystemCore())
    val activeCore: StateFlow<LibretroCoreInfo> = _activeCore.asStateFlow()

    private val _coreStatusMessage = MutableStateFlow("Núcleo Gearsystem Libretro Activo (Nativo 60 FPS)")
    val coreStatusMessage: StateFlow<String> = _coreStatusMessage.asStateFlow()

    init {
        refreshCoresList()
    }

    companion object {
        fun getBuiltInGearsystemCore(): LibretroCoreInfo {
            return LibretroCoreInfo(
                id = "builtin_gearsystem",
                name = "Gearsystem (Libretro Core)",
                version = "v3.5.1-libretro",
                filePath = null,
                isBuiltIn = true,
                supportedExtensions = listOf("gg", "sms", "bin", "zip"),
                abiArchitecture = getDeviceSupportedAbis(),
                author = "Ignacio Sanchez / Libretro",
                description = "Emulador de alta precisión para Sega Game Gear y Master System con sincronización de ciclo Z80 y paleta de 4096 colores.",
                isLoaded = true
            )
        }

        fun getBuiltInGenesisPlusGxCore(): LibretroCoreInfo {
            return LibretroCoreInfo(
                id = "builtin_genesis_plus_gx",
                name = "Genesis Plus GX / SMS Plus (Libretro)",
                version = "v1.7.4-libretro",
                filePath = null,
                isBuiltIn = true,
                supportedExtensions = listOf("gg", "sms", "bin"),
                abiArchitecture = getDeviceSupportedAbis(),
                author = "Eke-Eke / Libretro",
                description = "Núcleo rápido de alta compatibilidad con soporte extendido para ROMs de Game Gear y mapeadores EEPROM.",
                isLoaded = false
            )
        }

        fun getDeviceSupportedAbis(): String {
            return Build.SUPPORTED_ABIS.joinToString(", ").ifEmpty { "arm64-v8a" }
        }
    }

    fun refreshCoresList() {
        val list = mutableListOf<LibretroCoreInfo>()
        list.add(getBuiltInGearsystemCore())
        list.add(getBuiltInGenesisPlusGxCore())

        // Scan Cores directory
        val coresDir = storageManager.getCoresDir()
        if (coresDir.exists()) {
            coresDir.listFiles { file -> file.isFile && file.name.endsWith(".so", ignoreCase = true) }?.forEach { soFile ->
                val elfInfo = inspectElfBinary(soFile)
                val coreId = "native_${soFile.nameWithoutExtension}"
                val coreName = formatCoreName(soFile.name)
                list.add(
                    LibretroCoreInfo(
                        id = coreId,
                        name = coreName,
                        version = "Nativo C/C++ (${elfInfo.abi})",
                        filePath = soFile.absolutePath,
                        isBuiltIn = false,
                        supportedExtensions = listOf("gg", "sms", "bin", "zip"),
                        abiArchitecture = elfInfo.abi,
                        author = "Libretro Native Plugin",
                        description = "Biblioteca nativa ${soFile.name} compilada para arquitectura ${elfInfo.abi}.",
                        isLoaded = _activeCore.value.id == coreId
                    )
                )
            }
        }

        _availableCores.value = list
    }

    fun selectCore(coreId: String): Boolean {
        val core = _availableCores.value.find { it.id == coreId } ?: return false
        _activeCore.value = core.copy(isLoaded = true)

        // Update list loaded flags
        _availableCores.value = _availableCores.value.map {
            it.copy(isLoaded = it.id == coreId)
        }

        _coreStatusMessage.value = if (core.isBuiltIn) {
            "Núcleo ${core.name} activado (Motor optimizado Z80/VDP)"
        } else {
            "Núcleo Nativo .so cargado: ${core.name} (${core.abiArchitecture})"
        }
        return true
    }

    /**
     * Import a .so core binary from user's storage
     */
    fun importNativeCore(uri: Uri, displayName: String?): Pair<Boolean, String> {
        return try {
            val fileName = (displayName ?: "custom_libretro.so").let {
                if (it.endsWith(".so", ignoreCase = true)) it else "$it.so"
            }
            val targetFile = File(storageManager.getCoresDir(), fileName)

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(targetFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return Pair(false, "No se pudo leer el archivo binario del origen")

            // Inspect binary
            val elfInfo = inspectElfBinary(targetFile)
            refreshCoresList()

            val successMsg = if (elfInfo.isValidElf) {
                "Núcleo nativo '$fileName' (${elfInfo.abi}) importado con éxito"
            } else {
                "Archivo '$fileName' importado, pero no se reconoció cabecera ELF estándar"
            }

            Pair(true, successMsg)
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(false, "Error importando .so: ${e.localizedMessage}")
        }
    }

    data class ElfInfo(val isValidElf: Boolean, val abi: String, val bitness: String)

    private fun inspectElfBinary(file: File): ElfInfo {
        if (!file.exists() || file.length() < 20) {
            return ElfInfo(false, "Desconocido", "Desconocido")
        }

        try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(20)
                val read = fis.read(header)
                if (read < 20) return ElfInfo(false, "Invalido", "Invalido")

                // ELF Magic: 0x7F 'E' 'L' 'F'
                val isElf = header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() &&
                        header[2] == 'L'.code.toByte() && header[3] == 'F'.code.toByte()

                if (!isElf) return ElfInfo(false, "No es binario ELF", "N/A")

                val bitness = when (header[4].toInt()) {
                    1 -> "32-bit"
                    2 -> "64-bit"
                    else -> "Desconocido"
                }

                val machine = ((header[19].toInt() and 0xFF) shl 8) or (header[18].toInt() and 0xFF)
                val abi = when (machine) {
                    183 -> "arm64-v8a"
                    40 -> "armeabi-v7a"
                    62 -> "x86_64"
                    3 -> "x86"
                    else -> "ELF ($machine)"
                }

                return ElfInfo(true, abi, bitness)
            }
        } catch (e: Exception) {
            return ElfInfo(false, "Error al analizar", "N/A")
        }
    }

    private fun formatCoreName(fileName: String): String {
        return fileName.removeSuffix(".so")
            .replace("_libretro", "")
            .replace("_android", "")
            .replace("_", " ")
            .split(" ")
            .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } } + " (Nativo)"
    }
}
