package com.example.data.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.StoragePathsConfig
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class StoragePathType {
    ROMS,
    SAVES,
    SAVESTATES,
    CORES,
    BACKUPS
}

class StorageManager(private val context: Context) {

    private var currentConfig = StoragePathsConfig()

    fun updateConfig(config: StoragePathsConfig) {
        currentConfig = config
        ensureDirectoriesExist()
    }

    fun getConfig(): StoragePathsConfig = currentConfig

    fun getBaseStorageDir(): File {
        return context.getExternalFilesDir(null) ?: context.filesDir
    }

    fun getRomsDir(): File {
        val file = File(getBaseStorageDir(), currentConfig.romsDirectory)
        if (!file.exists()) file.mkdirs()
        return file
    }

    /**
     * Separate directory strictly for battery SRAM saves (.sav / .srm)
     */
    fun getSavesDir(): File {
        val file = File(getBaseStorageDir(), currentConfig.savesDirectory)
        if (!file.exists()) file.mkdirs()
        return file
    }

    /**
     * Separate directory strictly for savestates (.state0, .state1, etc.)
     */
    fun getSaveStatesDir(): File {
        val file = File(getBaseStorageDir(), currentConfig.saveStatesDirectory)
        if (!file.exists()) file.mkdirs()
        return file
    }

    /**
     * Directory for local backup archives (.zip)
     */
    fun getBackupsDir(): File {
        val file = File(getBaseStorageDir(), currentConfig.backupsDirectory)
        if (!file.exists()) file.mkdirs()
        return file
    }

    fun getCoresDir(): File {
        val file = File(getBaseStorageDir(), currentConfig.coresDirectory)
        if (!file.exists()) file.mkdirs()
        return file
    }

    fun ensureDirectoriesExist() {
        getRomsDir()
        getSavesDir()
        getSaveStatesDir()
        getBackupsDir()
        getCoresDir()
    }

    /**
     * Grant and take persistable Read & Write URI permission for SAF selected folders
     */
    fun registerPersistableTreeUri(type: StoragePathType, uri: Uri): StoragePathsConfig {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val uriString = uri.toString()
        val updated = when (type) {
            StoragePathType.ROMS -> currentConfig.copy(romsTreeUri = uriString)
            StoragePathType.SAVES -> currentConfig.copy(savesTreeUri = uriString)
            StoragePathType.SAVESTATES -> currentConfig.copy(saveStatesTreeUri = uriString)
            StoragePathType.CORES -> currentConfig.copy(coresTreeUri = uriString)
            StoragePathType.BACKUPS -> currentConfig.copy(backupsTreeUri = uriString)
        }
        updateConfig(updated)
        return updated
    }

    fun clearTreeUri(type: StoragePathType): StoragePathsConfig {
        val updated = when (type) {
            StoragePathType.ROMS -> currentConfig.copy(romsTreeUri = null)
            StoragePathType.SAVES -> currentConfig.copy(savesTreeUri = null)
            StoragePathType.SAVESTATES -> currentConfig.copy(saveStatesTreeUri = null)
            StoragePathType.CORES -> currentConfig.copy(coresTreeUri = null)
            StoragePathType.BACKUPS -> currentConfig.copy(backupsTreeUri = null)
        }
        updateConfig(updated)
        return updated
    }

    fun formatTreeUriDisplay(uriString: String?): String {
        if (uriString.isNullOrBlank()) return "Ruta interna predeterminada"
        return try {
            val uri = Uri.parse(uriString)
            val path = uri.path ?: uriString
            // Parse human friendly path from SAF tree URI
            val decoded = Uri.decode(path)
            if (decoded.contains("primary:")) {
                "Almacenamiento Interno/" + decoded.substringAfter("primary:")
            } else if (decoded.contains("tree/")) {
                decoded.substringAfter("tree/").replace(":", "/")
            } else {
                decoded
            }
        } catch (e: Exception) {
            uriString
        }
    }

    // --- Separate Saves Operations ---
    fun getBatterySaveFile(romId: String): File {
        val safeName = romId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(getSavesDir(), "$safeName.sav")
    }

    fun writeBatterySave(romId: String, data: ByteArray): Boolean {
        return try {
            val file = getBatterySaveFile(romId)
            file.writeBytes(data)

            // Also mirror to SAF Tree URI if configured with write permissions
            currentConfig.savesTreeUri?.let { uriStr ->
                try {
                    val treeUri = Uri.parse(uriStr)
                    val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                    if (documentTree != null && documentTree.canWrite()) {
                        val fileName = "${file.name}"
                        val existingFile = documentTree.findFile(fileName)
                        val targetDoc = existingFile ?: documentTree.createFile("application/octet-stream", fileName)
                        targetDoc?.uri?.let { docUri ->
                            context.contentResolver.openOutputStream(docUri)?.use { out ->
                                out.write(data)
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun hasBatterySave(romId: String): Boolean {
        val file = getBatterySaveFile(romId)
        if (file.exists()) return true
        currentConfig.savesTreeUri?.let { uriStr ->
            try {
                val treeUri = Uri.parse(uriStr)
                val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                val fileName = "${file.name}"
                return documentTree?.findFile(fileName) != null
            } catch (e: Exception) {
                return false
            }
        }
        return false
    }

    fun readBatterySave(romId: String): ByteArray? {
        return try {
            val file = getBatterySaveFile(romId)
            if (file.exists()) {
                file.readBytes()
            } else {
                // Try reading from SAF Tree URI if present
                currentConfig.savesTreeUri?.let { uriStr ->
                    try {
                        val treeUri = Uri.parse(uriStr)
                        val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                        val fileName = "${file.name}"
                        val targetDoc = documentTree?.findFile(fileName)
                        targetDoc?.uri?.let { docUri ->
                            context.contentResolver.openInputStream(docUri)?.use { input ->
                                input.readBytes()
                            }
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    // --- Separate SaveStates Operations ---
    fun getSaveStateFile(romId: String, slotIndex: Int): File {
        val safeName = romId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(getSaveStatesDir(), "${safeName}_slot$slotIndex.state")
    }

    fun writeSaveState(romId: String, slotIndex: Int, data: ByteArray): Boolean {
        return try {
            val file = getSaveStateFile(romId, slotIndex)
            file.writeBytes(data)

            // Mirror to SAF Savestates directory if configured
            currentConfig.saveStatesTreeUri?.let { uriStr ->
                try {
                    val treeUri = Uri.parse(uriStr)
                    val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                    if (documentTree != null && documentTree.canWrite()) {
                        val fileName = "${file.name}"
                        val existingFile = documentTree.findFile(fileName)
                        val targetDoc = existingFile ?: documentTree.createFile("application/octet-stream", fileName)
                        targetDoc?.uri?.let { docUri ->
                            context.contentResolver.openOutputStream(docUri)?.use { out ->
                                out.write(data)
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun readSaveState(romId: String, slotIndex: Int): ByteArray? {
        return try {
            val file = getSaveStateFile(romId, slotIndex)
            if (file.exists()) {
                file.readBytes()
            } else {
                currentConfig.saveStatesTreeUri?.let { uriStr ->
                    try {
                        val treeUri = Uri.parse(uriStr)
                        val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                        val fileName = "${file.name}"
                        val targetDoc = documentTree?.findFile(fileName)
                        targetDoc?.uri?.let { docUri ->
                            context.contentResolver.openInputStream(docUri)?.use { input ->
                                input.readBytes()
                            }
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    // --- Local Backup to External / Custom Storage ---
    fun createFullBackupArchive(): Pair<Boolean, String> {
        return try {
            ensureDirectoriesExist()
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val backupFile = File(getBackupsDir(), "Gear_Backup_$timeStamp.zip")

            ZipOutputStream(BufferedOutputStream(FileOutputStream(backupFile))).use { zos ->
                // Add all saves
                getSavesDir().listFiles()?.forEach { saveFile ->
                    if (saveFile.isFile) {
                        addFileToZip(zos, saveFile, "Saves/${saveFile.name}")
                    }
                }

                // Add all save states
                getSaveStatesDir().listFiles()?.forEach { stateFile ->
                    if (stateFile.isFile) {
                        addFileToZip(zos, stateFile, "Savestates/${stateFile.name}")
                    }
                }
            }

            // Mirror backup to SAF Backups tree if configured
            currentConfig.backupsTreeUri?.let { uriStr ->
                try {
                    val treeUri = Uri.parse(uriStr)
                    val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                    if (documentTree != null && documentTree.canWrite()) {
                        val targetDoc = documentTree.createFile("application/zip", backupFile.name)
                        targetDoc?.uri?.let { docUri ->
                            context.contentResolver.openOutputStream(docUri)?.use { out ->
                                FileInputStream(backupFile).use { input ->
                                    input.copyTo(out)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            Pair(true, backupFile.absolutePath)
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(false, e.localizedMessage ?: "Error during backup")
        }
    }

    fun restoreBackupArchive(zipFile: File): Pair<Boolean, String> {
        return try {
            ensureDirectoriesExist()
            var restoredCount = 0

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    val targetFile = when {
                        name.startsWith("Saves/") -> {
                            File(getSavesDir(), name.removePrefix("Saves/"))
                        }
                        name.startsWith("Savestates/") -> {
                            File(getSaveStatesDir(), name.removePrefix("Savestates/"))
                        }
                        else -> null
                    }

                    if (targetFile != null && !entry.isDirectory) {
                        targetFile.parentFile?.mkdirs()
                        FileOutputStream(targetFile).use { fos ->
                            zis.copyTo(fos)
                        }
                        restoredCount++
                    }
                    entry = zis.nextEntry
                }
            }

            Pair(true, "Restaurados $restoredCount archivos con éxito desde ${zipFile.name}")
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(false, e.localizedMessage ?: "Error restaurando backup")
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryPath: String) {
        val entry = ZipEntry(entryPath)
        zos.putNextEntry(entry)
        FileInputStream(file).use { fis ->
            fis.copyTo(zos)
        }
        zos.closeEntry()
    }

    fun listBackupArchives(): List<File> {
        return getBackupsDir().listFiles { file ->
            file.isFile && file.name.endsWith(".zip", ignoreCase = true)
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    /**
     * Data class representing a scanned ROM file candidate
     */
    data class ScannedRomFile(
        val name: String,
        val uri: Uri?,
        val file: File?,
        val size: Long
    )

    /**
     * Scans for ROM files (.gg, .sms, .bin, .rom, .zip) from both local ROMs folder
     * and external SAF Tree URI if configured with persistable permissions.
     */
    fun scanRomsDirectory(): List<ScannedRomFile> {
        val results = mutableListOf<ScannedRomFile>()
        val seenNames = mutableSetOf<String>()

        val romExtensions = setOf("gg", "sms", "bin", "rom", "zip", "7z")

        // 1. Scan external SAF Tree URI if set
        currentConfig.romsTreeUri?.let { uriStr ->
            try {
                val treeUri = Uri.parse(uriStr)
                val documentTree = DocumentFile.fromTreeUri(context, treeUri)
                if (documentTree != null && documentTree.exists() && documentTree.isDirectory) {
                    val files = documentTree.listFiles()
                    for (doc in files) {
                        if (doc.isFile && doc.name != null) {
                            val ext = doc.name!!.substringAfterLast('.', "").lowercase()
                            if (ext in romExtensions) {
                                seenNames.add(doc.name!!)
                                results.add(
                                    ScannedRomFile(
                                        name = doc.name!!,
                                        uri = doc.uri,
                                        file = null,
                                        size = doc.length()
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. Scan internal/local getRomsDir()
        try {
            val romsDir = getRomsDir()
            val files = romsDir.listFiles()
            if (files != null) {
                for (f in files) {
                    if (f.isFile) {
                        val ext = f.extension.lowercase()
                        if (ext in romExtensions && !seenNames.contains(f.name)) {
                            results.add(
                                ScannedRomFile(
                                    name = f.name,
                                    uri = null,
                                    file = f,
                                    size = f.length()
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return results
    }
}

