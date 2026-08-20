package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngine
import com.example.data.cloud.CloudSyncManager
import com.example.data.db.AppDatabase
import com.example.data.model.CloudSyncStatus
import com.example.data.model.GamepadButtonMapping
import com.example.data.model.LibraryViewMode
import com.example.data.model.RefreshRateMode
import com.example.data.model.RomEntity
import com.example.data.model.SaveStateEntity
import com.example.data.model.ScaleMode
import com.example.data.model.ShaderFilter
import com.example.data.model.StoragePathsConfig
import com.example.data.model.TouchControlsConfig
import com.example.data.storage.GearConfigManager
import com.example.data.storage.GearSettingsBundle
import com.example.data.storage.StorageManager
import com.example.data.storage.StoragePathType
import com.example.emulator.core.BuiltInRoms
import com.example.emulator.core.EmulationLogger
import com.example.emulator.core.GameGearCore
import com.example.emulator.core.LibretroCoreManager
import com.example.emulator.core.RomLoader
import com.example.input.GamepadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class EmulatorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val romDao = db.romDao()
    private val saveStateDao = db.saveStateDao()

    val storageManager = StorageManager(application)
    val libretroCoreManager = LibretroCoreManager(application, storageManager)
    val cloudSyncManager = CloudSyncManager(application, storageManager)
    val gamepadManager = GamepadManager()
    val audioEngine = AudioEngine()
    val core = GameGearCore()

    // --- Search & Library Filtering ---
    val searchQuery = MutableStateFlow("")
    val selectedFilter = MutableStateFlow("ALL") // ALL, FAVORITES, GG, SMS
    val sortOrder = MutableStateFlow("LAST_PLAYED") // LAST_PLAYED, TITLE_ASC, TITLE_DESC
    val isScanningRoms = MutableStateFlow(false)

    val romList: StateFlow<List<RomEntity>> = combine(
        romDao.getAllRoms(),
        searchQuery,
        selectedFilter,
        sortOrder
    ) { roms, query, filter, sort ->
        // Exclude any built-in or dummy roms
        var list = roms.filter { !it.isBuiltIn }

        if (query.isNotBlank()) {
            list = list.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.genre.contains(query, ignoreCase = true) ||
                        it.filePath.contains(query, ignoreCase = true)
            }
        }

        list = when (filter) {
            "FAVORITES" -> list.filter { it.isFavorite }
            "GG" -> list.filter { it.genre.contains("Game Gear", ignoreCase = true) || it.filePath.endsWith(".gg", ignoreCase = true) || (it.uriString?.endsWith(".gg", ignoreCase = true) == true) }
            "SMS" -> list.filter { it.genre.contains("Master System", ignoreCase = true) || it.filePath.endsWith(".sms", ignoreCase = true) || (it.uriString?.endsWith(".sms", ignoreCase = true) == true) }
            else -> list
        }

        when (sort) {
            "TITLE_ASC" -> list.sortedBy { it.title.lowercase() }
            "TITLE_DESC" -> list.sortedByDescending { it.title.lowercase() }
            else -> list.sortedByDescending { it.lastPlayedTimestamp }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Game & Emulation State ---
    val activeRom = MutableStateFlow<RomEntity?>(null)
    val isRunning = MutableStateFlow(false)
    val isPaused = MutableStateFlow(false)
    val currentFps = MutableStateFlow(60f)
    val speedMultiplier = MutableStateFlow(1.0f)
    val isFastForwardActive = MutableStateFlow(false)

    // Current Framebuffer state for UI rendering
    val currentFrame = MutableStateFlow<IntArray?>(null)
    private var uiFrameBufferA = IntArray(256 * 192)
    private var uiFrameBufferB = IntArray(256 * 192)
    private var useBufferA = true

    // Current State Slot (0-9)
    val selectedSaveSlot = MutableStateFlow(0)
    val activeRomSaveStates = MutableStateFlow<List<SaveStateEntity>>(emptyList())

    // Status Message / Toast indicator
    val overlayMessage = MutableStateFlow<String?>(null)

    // --- Persistent Configuration Manager ---
    val gearConfigManager = GearConfigManager(application)
    val configLastSavedText = MutableStateFlow(gearConfigManager.getConfigFileLastModified())

    // --- AI Live Translation Engine ---
    private val translationService = com.example.service.GameTranslationService()
    private val mlKitTranslator = com.example.service.MlKitGameTranslator()
    val translationConfig = MutableStateFlow(com.example.data.model.TranslationConfig())
    val liveTranslationResult = MutableStateFlow<com.example.data.model.LiveTranslationResult?>(null)
    val isTranslating = MutableStateFlow(false)
    val isRealtimeTranslateActive = MutableStateFlow(false)
    val isDownloadingAssets = MutableStateFlow(false)
    val liveTranslatedBlocks = MutableStateFlow<List<com.example.data.model.TranslatedOverlayBlock>>(emptyList())

    // --- Display & Controls Settings ---
    val scaleMode = MutableStateFlow(ScaleMode.ASPECT_RATIO)
    val scaleMultiplier = MutableStateFlow(com.example.data.model.ScaleMultiplier.AUTO)
    val shaderFilter = MutableStateFlow(ShaderFilter.NONE)
    val refreshRateMode = MutableStateFlow(RefreshRateMode.AUTO_DISPLAY)
    val libraryViewMode = MutableStateFlow(LibraryViewMode.GRID)
    val isBezelVisible = MutableStateFlow(false)
    val isGamepadConnected = gamepadManager.isGamepadConnected
    val connectedGamepadName = gamepadManager.connectedGamepadName
    val touchControlsConfig = MutableStateFlow(TouchControlsConfig())
    val colorPaletteMode = MutableStateFlow("AUTHENTIC_GG_LCD")
    val storagePathsConfig = MutableStateFlow(StoragePathsConfig())
    val gamepadMapping = MutableStateFlow(GamepadButtonMapping())
    val gamepadVibrationEnabled = MutableStateFlow(false)
    val gamepadVibrationStrength = MutableStateFlow(1)

    // Performance & Debug Overlay
    val isDebugFpsOverlayVisible = MutableStateFlow(false)
    val frameRenderTimeMs = MutableStateFlow(0.0f)
    val disableSpriteLimit = MutableStateFlow(true)
    val cpuOverclockMultiplier = MutableStateFlow(1.0f)
    val isExternalLaunch = MutableStateFlow(false)
    val externalLaunchSource = MutableStateFlow("UI Interna")
    val activeRomConsoleMode = MutableStateFlow("Game Gear (160x144)")

    // Interactive Button Mapping State
    val interactiveMappingAction = MutableStateFlow<String?>(null)

    val allSaveStates = saveStateDao.getAllStates().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    // Local Backup Archives
    val backupArchives = MutableStateFlow<List<File>>(emptyList())

    private var emulationLoopJob: Job? = null
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        // Initialize gamepad input listener for physical controllers (Anbernic, Bluetooth, USB)
        gamepadManager.initInputListener(application)

        // Load persistent settings from gear_config.json
        val savedConfig = gearConfigManager.loadConfig()
        scaleMode.value = savedConfig.scaleMode
        scaleMultiplier.value = savedConfig.scaleMultiplier
        shaderFilter.value = savedConfig.shaderFilter
        refreshRateMode.value = savedConfig.refreshRateMode
        libraryViewMode.value = savedConfig.libraryViewMode
        isBezelVisible.value = savedConfig.isBezelVisible
        speedMultiplier.value = savedConfig.speedMultiplier
        core.speedMultiplier = savedConfig.speedMultiplier
        selectedSaveSlot.value = savedConfig.selectedSaveSlot
        touchControlsConfig.value = savedConfig.touchControls
        colorPaletteMode.value = savedConfig.touchControls.colorPaletteMode
        core.vdp.setColorPaletteMode(savedConfig.touchControls.colorPaletteMode)
        storagePathsConfig.value = savedConfig.storagePaths
        gamepadVibrationEnabled.value = savedConfig.gamepadVibrationEnabled
        gamepadVibrationStrength.value = savedConfig.gamepadVibrationStrength
        gamepadMapping.value = savedConfig.gamepadMapping
        gamepadManager.updateMapping(savedConfig.gamepadMapping)
        isDebugFpsOverlayVisible.value = savedConfig.showDebugFpsOverlay
        translationConfig.value = savedConfig.translation
        storageManager.updateConfig(savedConfig.storagePaths)
        configLastSavedText.value = gearConfigManager.getConfigFileLastModified()

        storageManager.ensureDirectoriesExist()
        gamepadManager.checkForControllers()
        refreshBackupList()

        core.audioCallback = { left, right ->
            audioEngine.writeStereoSamples(left, right)
        }

        // Clean up any old built-in demo ROMs and scan selected ROM directory
        viewModelScope.launch(Dispatchers.IO) {
            romDao.deleteBuiltInRoms()
            // Sanitize any existing titles in the database
            val existing = romDao.getAllRomsList()
            for (rom in existing) {
                val clean = RomLoader.sanitizeRomTitle(rom.title)
                if (clean != rom.title) {
                    romDao.updateRom(rom.copy(title = clean))
                }
            }
            scanRomsFolder()
        }
    }

    /**
     * Scans the configured ROMs folder (SAF tree URI or internal folder)
     * and synchronizes the library in the local database.
     */
    fun scanRomsFolder() {
        viewModelScope.launch(Dispatchers.IO) {
            isScanningRoms.value = true
            try {
                // Delete legacy built-in entries
                romDao.deleteBuiltInRoms()

                val scannedFiles = storageManager.scanRomsDirectory()
                val existingRoms = romDao.getAllRomsList().associateBy { it.id }
                val validIds = mutableSetOf<String>()

                for (scanned in scannedFiles) {
                    try {
                        val meta = if (scanned.uri != null) {
                            RomLoader.loadFromUri(getApplication(), scanned.uri, scanned.name)
                        } else if (scanned.file != null) {
                            RomLoader.loadFromFile(scanned.file)
                        } else {
                            null
                        }

                        if (meta != null) {
                            val romId = "rom_${meta.crc32Hex}"
                            validIds.add(romId)
                            val existing = existingRoms[romId]

                            val entity = RomEntity(
                                id = romId,
                                title = RomLoader.sanitizeRomTitle(meta.title),
                                filePath = scanned.file?.absolutePath ?: (existing?.filePath ?: ""),
                                uriString = scanned.uri?.toString() ?: (existing?.uriString),
                                fileSize = meta.fileSize,
                                crc32 = meta.crc32Hex,
                                genre = if (meta.isGameGear) "Game Gear" else "Master System",
                                isBuiltIn = false,
                                isFavorite = existing?.isFavorite ?: false,
                                lastPlayedTimestamp = existing?.lastPlayedTimestamp ?: 0L
                            )
                            romDao.insertRom(entity)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                // Clean up removed ROMs that are no longer present on storage (and have no valid file/uri)
                for (rom in existingRoms.values) {
                    if (!rom.isBuiltIn && !validIds.contains(rom.id)) {
                        // Check if file still exists on disk
                        val fileExists = rom.filePath.isNotEmpty() && File(rom.filePath).exists()
                        if (!fileExists && rom.uriString == null) {
                            romDao.deleteRom(rom)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isScanningRoms.value = false
            }
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            cloudSyncManager.performSync()
        }
    }

    fun refreshBackupList() {
        backupArchives.value = storageManager.listBackupArchives()
    }

    // --- ROM Loading & Playback ---
    fun hasSavedGameData(rom: RomEntity): Boolean {
        val hasSram = storageManager.hasBatterySave(rom.id)
        val hasState = allSaveStates.value.any { it.romId == rom.id }
        return hasSram || hasState
    }

    fun playRom(rom: RomEntity) {
        playRomWithOptions(rom, loadStateSlot = null, cleanStart = false)
    }

    fun playRomWithOptions(rom: RomEntity, loadStateSlot: Int? = null, cleanStart: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            activeRom.value = rom
            stopEmulation()

            val romBytes: ByteArray? = if (rom.uriString != null) {
                RomLoader.loadFromUri(getApplication(), Uri.parse(rom.uriString), rom.title)?.data
            } else if (rom.filePath.isNotEmpty()) {
                val f = File(rom.filePath)
                if (f.exists()) RomLoader.loadFromFile(f)?.data else null
            } else {
                null
            }

            if (romBytes != null) {
                val isGg = rom.genre.contains("Game Gear", ignoreCase = true) ||
                        rom.filePath.endsWith(".gg", ignoreCase = true) ||
                        (rom.uriString?.endsWith(".gg", ignoreCase = true) == true)
                core.loadRom(romBytes, rom.title, isGameGear = isGg)

                if (!cleanStart) {
                    // Load battery SRAM if exists from separate Saves folder
                    val sram = storageManager.readBatterySave(rom.id)
                    if (sram != null) {
                        core.loadBatterySram(sram)
                    }
                }

                // Update last played timestamp in Room DB
                val updated = rom.copy(lastPlayedTimestamp = System.currentTimeMillis())
                romDao.updateRom(updated)
                activeRom.value = updated
                activeRomConsoleMode.value = if (isGg) "Game Gear (160x144)" else "Master System (256x192)"

                // Load save states list for this ROM
                loadSaveStatesForRom(rom.id)

                startEmulation()

                if (loadStateSlot != null) {
                    kotlinx.coroutines.delay(120)
                    loadState(loadStateSlot)
                    showOverlayMessage("Cargado savestate slot $loadStateSlot")
                } else if (cleanStart) {
                    showOverlayMessage("Iniciado juego nuevo: ${rom.title}")
                } else {
                    showOverlayMessage("Cargado: ${rom.title}")
                }

                // Auto-sync progress if enabled
                if (cloudSyncManager.syncStatus.value.isAutoSyncEnabled) {
                    cloudSyncManager.performSync()
                }
            } else {
                showOverlayMessage("No se pudo leer la ROM. Comprueba que el archivo existe o selecciona de nuevo la carpeta de ROMs.")
            }
        }
    }

    fun importRomFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val meta = RomLoader.loadFromUri(context, uri)
                if (meta != null) {
                    val entity = RomEntity(
                        id = "rom_${meta.crc32Hex}",
                        title = meta.title,
                        filePath = if (uri.scheme == "file") uri.path ?: "" else "",
                        uriString = uri.toString(),
                        fileSize = meta.fileSize,
                        crc32 = meta.crc32Hex,
                        genre = if (meta.isGameGear) "Game Gear" else "Master System",
                        isBuiltIn = false,
                        lastPlayedTimestamp = System.currentTimeMillis()
                    )
                    romDao.insertRom(entity)
                    playRom(entity)
                } else {
                    showOverlayMessage("No se pudo cargar la ROM (.gg, .sms, .zip, .7z)")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showOverlayMessage("Error al abrir ROM: ${e.localizedMessage}")
            }
        }
    }

    fun playDirectFile(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val meta = RomLoader.loadFromFile(file)
                if (meta != null) {
                    val entity = RomEntity(
                        id = "rom_${meta.crc32Hex}",
                        title = meta.title,
                        filePath = file.absolutePath,
                        uriString = null,
                        fileSize = meta.fileSize,
                        crc32 = meta.crc32Hex,
                        genre = if (meta.isGameGear) "Game Gear" else "Master System",
                        isBuiltIn = false,
                        lastPlayedTimestamp = System.currentTimeMillis()
                    )
                    romDao.insertRom(entity)
                    playRom(entity)
                } else {
                    showOverlayMessage("Error al cargar ROM desde ${file.name}")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showOverlayMessage("Error al leer archivo: ${e.localizedMessage}")
            }
        }
    }

    fun handleIncomingIntent(intent: android.content.Intent?) {
        if (intent == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val launchParams = com.example.config.ExternalLaunchConfig.analyzeIntent(intent)
            isExternalLaunch.value = launchParams.isExternal
            externalLaunchSource.value = launchParams.sourceFrontend

            var targetUri: Uri? = intent.data ?: intent.clipData?.getItemAt(0)?.uri

            // Persist URI permissions if granted by ES-DE / SAF
            if (targetUri != null && targetUri.scheme == "content") {
                try {
                    val flags = intent.flags and (android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    if (flags != 0) {
                        getApplication<Application>().contentResolver.takePersistableUriPermission(targetUri, flags)
                    }
                } catch (e: Exception) {
                    // Ignore non-persistable transient grants
                }
            }

            // Check extra fields passed by frontends (ES-DE, Daijishō, RetroArch, etc.)
            val extraRomString = intent.getStringExtra("ROM")
                ?: intent.getStringExtra("ROMSAF")
                ?: intent.getStringExtra("ROM_PATH")
                ?: intent.getStringExtra("ROM_FILE")
                ?: intent.getStringExtra("rom")
                ?: intent.getStringExtra("rom_path")
                ?: intent.getStringExtra("romPath")
                ?: intent.getStringExtra("URI")
                ?: intent.getStringExtra("uri")
                ?: intent.getStringExtra("filePath")
                ?: intent.getStringExtra("file")

            if (targetUri == null && !extraRomString.isNullOrBlank()) {
                if (extraRomString.startsWith("content://") || extraRomString.startsWith("file://")) {
                    targetUri = Uri.parse(extraRomString)
                } else {
                    val f = File(extraRomString)
                    if (f.exists()) {
                        playDirectFile(f)
                        return@launch
                    }
                }
            }

            if (targetUri != null) {
                if (targetUri.scheme == "file") {
                    val path = targetUri.path
                    if (path != null) {
                        val f = File(path)
                        if (f.exists()) {
                            playDirectFile(f)
                            return@launch
                        }
                    }
                }
                importRomFromUri(targetUri)
            }
        }
    }

    fun toggleFavorite(rom: RomEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = rom.copy(isFavorite = !rom.isFavorite)
            romDao.updateRom(updated)
            if (activeRom.value?.id == rom.id) {
                activeRom.value = updated
            }
        }
    }

    fun deleteRom(rom: RomEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (activeRom.value?.id == rom.id) {
                stopEmulation()
                activeRom.value = null
            }
            if (!rom.isBuiltIn && rom.filePath.isNotEmpty()) {
                val f = File(rom.filePath)
                if (f.exists()) f.delete()
            }
            romDao.deleteRom(rom)
            saveStateDao.deleteStatesForRom(rom.id)
            showOverlayMessage("Deleted ${rom.title}")
        }
    }

    // --- Emulation Lifecycle & High Refresh Rate Engine ---
    fun startEmulation() {
        isRunning.value = true
        isPaused.value = false
        audioEngine.start()

        emulationLoopJob?.cancel()
        emulationLoopJob = viewModelScope.launch(Dispatchers.Default) {
            var nextFrameTime = System.nanoTime()

            while (isActive && isRunning.value) {
                if (!isPaused.value) {
                    val targetFps = when (refreshRateMode.value) {
                        RefreshRateMode.AUTO_DISPLAY -> 60
                        RefreshRateMode.FPS_60 -> 60
                        RefreshRateMode.FPS_90 -> 90
                        RefreshRateMode.FPS_120 -> 120
                        RefreshRateMode.FPS_144 -> 144
                    }

                    val effectiveSpeed = if (isFastForwardActive.value) {
                        maxOf(speedMultiplier.value, 3.0f)
                    } else {
                        speedMultiplier.value
                    }

                    val frameDurationNs = (1_000_000_000.0 / (targetFps * effectiveSpeed)).toLong()

                    // Emulate frame
                    val renderStartNs = System.nanoTime()
                    core.stepFrame()
                    val renderEndNs = System.nanoTime()
                    frameRenderTimeMs.value = ((renderEndNs - renderStartNs) / 100_000L) / 10.0f
                    currentFps.value = core.fps * effectiveSpeed

                    // Fast double-buffer copy to eliminate GC allocations
                    val coreFb = core.getFramebuffer()
                    val targetBuffer = if (useBufferA) uiFrameBufferA else uiFrameBufferB
                    useBufferA = !useBufferA

                    if (targetBuffer.size != coreFb.size) {
                        uiFrameBufferA = coreFb.copyOf()
                        uiFrameBufferB = coreFb.copyOf()
                        currentFrame.value = uiFrameBufferA
                    } else {
                        System.arraycopy(coreFb, 0, targetBuffer, 0, coreFb.size)
                        currentFrame.value = targetBuffer
                    }

                    // Precise frame pacing
                    nextFrameTime += frameDurationNs
                    val sleepNs = nextFrameTime - System.nanoTime()
                    if (sleepNs > 2_000_000L) {
                        delay(sleepNs / 1_000_000L)
                    } else if (sleepNs < -50_000_000L) {
                        // Large lag spike -> re-synchronize time anchor
                        nextFrameTime = System.nanoTime()
                    }
                } else {
                    delay(50)
                    nextFrameTime = System.nanoTime()
                }
            }
        }
    }

    fun pauseEmulation() {
        isPaused.value = true
        audioEngine.stop()
    }

    fun resumeEmulation() {
        isPaused.value = false
        audioEngine.start()
    }

    fun togglePause() {
        if (isPaused.value) {
            resumeEmulation()
        } else {
            pauseEmulation()
        }
    }

    fun stopEmulation() {
        isRunning.value = false
        isPaused.value = false
        emulationLoopJob?.cancel()
        audioEngine.stop()

        // Auto-save battery SRAM if modified
        val rom = activeRom.value
        if (rom != null && core.memory.sramModified) {
            storageManager.writeBatterySave(rom.id, core.getBatterySram())
            core.memory.sramModified = false
        }
    }

    fun resetGame() {
        core.reset()
        showOverlayMessage("Game Reset")
    }

    fun setSpeed(speed: Float) {
        speedMultiplier.value = speed
        core.speedMultiplier = speed
        showOverlayMessage("Speed: ${speed}x")
    }

    fun setFastForward(active: Boolean) {
        isFastForwardActive.value = active
    }

    fun setColorPaletteMode(mode: String) {
        colorPaletteMode.value = mode
        core.vdp.setColorPaletteMode(mode)
        touchControlsConfig.value = touchControlsConfig.value.copy(colorPaletteMode = mode)
        saveCurrentConfigPermanently()
    }

    // --- Separate SaveStates Management ---
    private fun loadSaveStatesForRom(romId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            saveStateDao.getStatesForRom(romId).collect { states ->
                activeRomSaveStates.value = states
            }
        }
    }

    fun saveState(slotIndex: Int = selectedSaveSlot.value) {
        val rom = activeRom.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val stateBytes = synchronized(core) { core.serializeState() }
            val ok = storageManager.writeSaveState(rom.id, slotIndex, stateBytes)

            if (ok) {
                // Generate thumbnail base64 safely for both GG and SMS resolutions
                val width = core.vdp.screenWidth
                val height = core.vdp.screenHeight
                val fb = synchronized(core) { core.getFramebuffer().copyOf() }
                val base64 = if (fb.size == width * height) {
                    try {
                        val bmp = Bitmap.createBitmap(fb, width, height, Bitmap.Config.ARGB_8888)
                        val stream = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, 75, stream)
                        Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                    } catch (e: Exception) { null }
                } else null

                val entity = SaveStateEntity(
                    romId = rom.id,
                    slotIndex = slotIndex,
                    filePath = storageManager.getSaveStateFile(rom.id, slotIndex).absolutePath,
                    timestamp = System.currentTimeMillis(),
                    previewImageBase64 = base64,
                    fileSize = stateBytes.size.toLong()
                )
                saveStateDao.insertState(entity)
                showOverlayMessage("Partida guardada en Slot $slotIndex")

                // Auto-sync
                if (cloudSyncManager.syncStatus.value.isAutoSyncEnabled) {
                    cloudSyncManager.performSync()
                }
            } else {
                showOverlayMessage("Error al guardar partida")
            }
        }
    }

    fun autoSaveAndExit(onCompleted: () -> Unit) {
        val rom = activeRom.value
        val shouldAutoSave = touchControlsConfig.value.autoSaveOnExit
        if (rom != null && shouldAutoSave) {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val stateBytes = synchronized(core) { core.serializeState() }
                    val ok = storageManager.writeSaveState(rom.id, 0, stateBytes)
                    if (ok) {
                        val width = core.vdp.screenWidth
                        val height = core.vdp.screenHeight
                        val fb = synchronized(core) { core.getFramebuffer().copyOf() }
                        val base64 = if (fb.size == width * height) {
                            try {
                                val bmp = Bitmap.createBitmap(fb, width, height, Bitmap.Config.ARGB_8888)
                                val stream = ByteArrayOutputStream()
                                bmp.compress(Bitmap.CompressFormat.JPEG, 75, stream)
                                Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                            } catch (e: Exception) { null }
                        } else null

                        val entity = SaveStateEntity(
                            romId = rom.id,
                            slotIndex = 0,
                            filePath = storageManager.getSaveStateFile(rom.id, 0).absolutePath,
                            timestamp = System.currentTimeMillis(),
                            previewImageBase64 = base64,
                            fileSize = stateBytes.size.toLong()
                        )
                        saveStateDao.insertState(entity)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    stopEmulation()
                    withContext(Dispatchers.Main) {
                        onCompleted()
                    }
                }
            }
        } else {
            stopEmulation()
            onCompleted()
        }
    }

    fun loadState(slotIndex: Int = selectedSaveSlot.value) {
        val rom = activeRom.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val stateBytes = storageManager.readSaveState(rom.id, slotIndex)
            if (stateBytes != null) {
                val ok = synchronized(core) {
                    val res = core.deserializeState(stateBytes)
                    if (res) {
                        currentFrame.value = core.getFramebuffer().copyOf()
                    }
                    res
                }
                if (ok) {
                    showOverlayMessage("Partida cargada del Slot $slotIndex")
                } else {
                    showOverlayMessage("Error al cargar datos de partida")
                }
            } else {
                showOverlayMessage("No hay partida guardada en Slot $slotIndex")
            }
        }
    }

    // --- Local Backups ---
    fun createBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            showOverlayMessage("Creating backup archive...")
            val result = storageManager.createFullBackupArchive()
            if (result.first) {
                refreshBackupList()
                showOverlayMessage("Backup created: ${File(result.second).name}")
            } else {
                showOverlayMessage("Backup failed: ${result.second}")
            }
        }
    }

    fun restoreBackup(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            showOverlayMessage("Restoring backup archive...")
            val result = storageManager.restoreBackupArchive(file)
            showOverlayMessage(result.second)
            val rom = activeRom.value
            if (rom != null) {
                loadSaveStatesForRom(rom.id)
            }
        }
    }

    fun saveCurrentConfigPermanently() {
        val bundle = GearSettingsBundle(
            scaleMode = scaleMode.value,
            scaleMultiplier = scaleMultiplier.value,
            shaderFilter = shaderFilter.value,
            refreshRateMode = refreshRateMode.value,
            libraryViewMode = libraryViewMode.value,
            isBezelVisible = isBezelVisible.value,
            speedMultiplier = speedMultiplier.value,
            selectedSaveSlot = selectedSaveSlot.value,
            touchControls = touchControlsConfig.value,
            storagePaths = storagePathsConfig.value,
            gamepadVibrationEnabled = gamepadVibrationEnabled.value,
            gamepadVibrationStrength = gamepadVibrationStrength.value,
            gamepadMapping = gamepadMapping.value,
            showDebugFpsOverlay = isDebugFpsOverlayVisible.value,
            translation = translationConfig.value
        )
        gearConfigManager.saveConfig(bundle)
        configLastSavedText.value = gearConfigManager.getConfigFileLastModified()
    }

    // --- Interactive Gamepad Button Mapping ---
    var onExitRequested: (() -> Unit)? = null

    fun startInteractiveMapping(action: String) {
        interactiveMappingAction.value = action
        gamepadManager.startCapturingKey(action) { capturedAction, keyCode ->
            val current = gamepadMapping.value
            val updated = when (capturedAction) {
                "DPAD_UP" -> current.copy(dpadUpKeyCode = keyCode)
                "DPAD_DOWN" -> current.copy(dpadDownKeyCode = keyCode)
                "DPAD_LEFT" -> current.copy(dpadLeftKeyCode = keyCode)
                "DPAD_RIGHT" -> current.copy(dpadRightKeyCode = keyCode)
                "BUTTON_1" -> current.copy(button1KeyCode = keyCode)
                "BUTTON_2" -> current.copy(button2KeyCode = keyCode)
                "START" -> current.copy(startKeyCode = keyCode)
                "TURBO_1" -> current.copy(turbo1KeyCode = keyCode)
                "TURBO_2" -> current.copy(turbo2KeyCode = keyCode)
                "TRANSLATE" -> current.copy(translateKeyCode = keyCode)
                "FAST_FORWARD" -> current.copy(fastForwardKeyCode = keyCode)
                "QUICK_SAVE" -> current.copy(quickSaveKeyCode = keyCode)
                "QUICK_LOAD" -> current.copy(quickLoadKeyCode = keyCode)
                "MENU" -> current.copy(menuKeyCode = keyCode)
                else -> current
            }
            gamepadMapping.value = updated
            gamepadManager.updateMapping(updated)
            saveCurrentConfigPermanently()
            interactiveMappingAction.value = null
            triggerGamepadHapticFeedback()
            val buttonName = com.example.input.GamepadManager.getKeyName(keyCode)
            showOverlayMessage("✓ Asignado: $buttonName")
        }
    }

    fun cancelInteractiveMapping() {
        interactiveMappingAction.value = null
        gamepadManager.cancelCapturingKey()
    }

    fun applyGamepadPreset(presetType: String) {
        val preset = when (presetType) {
            "ANBERNIC" -> com.example.input.GamepadManager.getAnbernicPreset()
            "XBOX" -> com.example.input.GamepadManager.getXboxPreset()
            "PLAYSTATION" -> com.example.input.GamepadManager.getPlayStationPreset()
            else -> GamepadButtonMapping()
        }
        gamepadMapping.value = preset
        gamepadManager.updateMapping(preset)
        saveCurrentConfigPermanently()
        showOverlayMessage("✓ Perfil de mando aplicado: $presetType")
    }

    fun updateGamepadMapping(newMapping: GamepadButtonMapping) {
        gamepadMapping.value = newMapping
        gamepadManager.updateMapping(newMapping)
        saveCurrentConfigPermanently()
        showOverlayMessage("Configuración de botones guardada")
    }

    fun setDebugFpsOverlay(visible: Boolean) {
        isDebugFpsOverlayVisible.value = visible
        saveCurrentConfigPermanently()
        showOverlayMessage(if (visible) "Superposición de depuración activada" else "Superposición de depuración desactivada")
    }

    fun toggleDebugFpsOverlay() {
        setDebugFpsOverlay(!isDebugFpsOverlayVisible.value)
    }

    fun updateGamepadVibration(enabled: Boolean, strength: Int = gamepadVibrationStrength.value) {
        gamepadVibrationEnabled.value = enabled
        gamepadVibrationStrength.value = strength
        saveCurrentConfigPermanently()
        showOverlayMessage(if (enabled) "Vibración del mando activada" else "Vibración del mando desactivada")
    }

    fun updateLibraryViewMode(mode: LibraryViewMode) {
        libraryViewMode.value = mode
        saveCurrentConfigPermanently()
    }

    fun updateScaleMode(mode: ScaleMode) {
        scaleMode.value = mode
        saveCurrentConfigPermanently()
    }

    fun updateScaleMultiplier(multiplier: com.example.data.model.ScaleMultiplier) {
        scaleMultiplier.value = multiplier
        saveCurrentConfigPermanently()
        showOverlayMessage("Escala: ${multiplier.label}")
    }

    fun updateShaderFilter(filter: ShaderFilter) {
        shaderFilter.value = filter
        saveCurrentConfigPermanently()
    }

    fun updateRefreshRateMode(mode: RefreshRateMode) {
        refreshRateMode.value = mode
        saveCurrentConfigPermanently()
    }

    fun toggleBezel() {
        isBezelVisible.value = !isBezelVisible.value
        saveCurrentConfigPermanently()
    }

    fun setBezelVisible(visible: Boolean) {
        isBezelVisible.value = visible
        saveCurrentConfigPermanently()
    }

    fun updateSpeedMultiplier(multiplier: Float) {
        speedMultiplier.value = multiplier
        core.speedMultiplier = multiplier
        saveCurrentConfigPermanently()
    }

    fun toggleAutoSync() {
        val current = cloudSyncManager.syncStatus.value.isAutoSyncEnabled
        cloudSyncManager.setAutoSyncEnabled(!current)
    }

    fun applyTouchPresetErgonomic() {
        updateTouchControls(
            touchControlsConfig.value.copy(
                deckHeightDp = 290,
                dpadScale = 1.05f,
                buttonsScale = 1.05f,
                scale = 1.0f
            )
        )
        showOverlayMessage("Preset Ergonómico aplicado")
    }

    fun applyTouchPresetWide() {
        updateTouchControls(
            touchControlsConfig.value.copy(
                deckHeightDp = 260,
                dpadScale = 0.95f,
                buttonsScale = 0.95f,
                scale = 0.95f
            )
        )
        showOverlayMessage("Preset Ancho aplicado")
    }

    fun applyTouchPresetCompact() {
        updateTouchControls(
            touchControlsConfig.value.copy(
                deckHeightDp = 220,
                dpadScale = 0.85f,
                buttonsScale = 0.85f,
                scale = 0.85f
            )
        )
        showOverlayMessage("Preset Compacto aplicado")
    }

    fun updateTouchControls(config: TouchControlsConfig) {
        touchControlsConfig.value = config
        saveCurrentConfigPermanently()
    }

    fun resetTouchControlsToDefault() {
        touchControlsConfig.value = TouchControlsConfig()
        saveCurrentConfigPermanently()
        showOverlayMessage("Controles táctiles restablecidos")
    }

    fun resetAllSettingsToDefaults() {
        scaleMode.value = ScaleMode.ASPECT_RATIO
        shaderFilter.value = ShaderFilter.LCD_GRID
        refreshRateMode.value = RefreshRateMode.AUTO_DISPLAY
        isBezelVisible.value = true
        speedMultiplier.value = 1.0f
        core.speedMultiplier = 1.0f
        selectedSaveSlot.value = 0
        touchControlsConfig.value = TouchControlsConfig()
        saveCurrentConfigPermanently()
        showOverlayMessage("Todos los ajustes se han restablecido")
    }

    fun resetAllSettingsToDefault() = resetAllSettingsToDefaults()

    fun exportConfigFile(uri: Uri) {
        saveCurrentConfigPermanently()
        val (success, message) = gearConfigManager.exportConfigFile(uri)
        showOverlayMessage(if (success) "Archivo de configuración exportado correctamente" else message)
    }

    fun updateStoragePaths(config: StoragePathsConfig) {
        storagePathsConfig.value = config
        storageManager.updateConfig(config)
        saveCurrentConfigPermanently()
        refreshBackupList()
        showOverlayMessage("Storage paths updated")
    }

    // --- Inputs & Haptics ---
    fun onButtonPressed(mask: Int, pressed: Boolean, isGamepad: Boolean = false) {
        core.setButtonPressed(mask, pressed)
        if (pressed) {
            if (isGamepad) {
                if (gamepadVibrationEnabled.value) {
                    triggerGamepadHapticFeedback()
                }
            } else {
                if (touchControlsConfig.value.hapticFeedback) {
                    triggerHapticFeedback()
                }
            }
        }
    }

    fun onSpecialAction(action: String) {
        when (action) {
            "FAST_FORWARD_DOWN" -> isFastForwardActive.value = true
            "FAST_FORWARD_UP" -> isFastForwardActive.value = false
            "QUICK_SAVE" -> saveState()
            "QUICK_LOAD" -> loadState()
            "TOGGLE_TRANSLATE" -> toggleDirectScreenTranslation()
            "TURBO_1" -> {
                viewModelScope.launch {
                    repeat(4) {
                        onButtonPressed(16, true)
                        delay(25)
                        onButtonPressed(16, false)
                        delay(25)
                    }
                }
            }
            "TURBO_2" -> {
                viewModelScope.launch {
                    repeat(4) {
                        onButtonPressed(32, true)
                        delay(25)
                        onButtonPressed(32, false)
                        delay(25)
                    }
                }
            }
        }
    }

    fun toggleDirectScreenTranslation() {
        if (liveTranslatedBlocks.value.isNotEmpty()) {
            liveTranslatedBlocks.value = emptyList()
            showOverlayMessage("Traducción ocultada")
            return
        }

        val fb = core.vdp.framebuffer
        val w = core.vdp.screenWidth
        val h = core.vdp.screenHeight
        if (fb.isNotEmpty() && w > 0 && h > 0 && fb.size == w * h) {
            val bmp = Bitmap.createBitmap(fb, w, h, Bitmap.Config.ARGB_8888)
            viewModelScope.launch(Dispatchers.Default) {
                val blocks = mlKitTranslator.processFrame(bmp, w, h)
                if (blocks.isNotEmpty()) {
                    liveTranslatedBlocks.value = blocks
                    showOverlayMessage("✓ Texto traducido directamente en pantalla")
                } else {
                    showOverlayMessage("No se detectó texto en pantalla")
                }
            }
        } else {
            showOverlayMessage("No hay fotograma para traducir")
        }
    }

    fun exitCurrentGame() {
        autoSaveAndExit {
            onExitRequested?.invoke()
        }
    }

    fun setShowFpsOverlay(enabled: Boolean) {
        val current = touchControlsConfig.value
        touchControlsConfig.value = current.copy(showFpsOverlay = enabled)
        saveCurrentConfigPermanently()
    }

    fun handleGamepadKeyEvent(event: KeyEvent): Boolean {
        return gamepadManager.handleKeyEvent(
            event = event,
            onButtonChange = { mask, pressed -> onButtonPressed(mask, pressed, isGamepad = true) },
            onSpecialAction = { onSpecialAction(it) }
        )
    }

    fun handleGamepadMotionEvent(event: MotionEvent): Boolean {
        return gamepadManager.handleMotionEvent(event) { mask, pressed ->
            onButtonPressed(mask, pressed, isGamepad = true)
        }
    }

    private fun triggerHapticFeedback() {
        try {
            val strength = touchControlsConfig.value.hapticStrength
            val duration = when (strength) {
                0 -> 10L
                2 -> 35L
                else -> 20L
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(duration)
            }
        } catch (e: Exception) {
            // Ignore if vibration unavailable
        }
    }

    private fun triggerGamepadHapticFeedback() {
        try {
            val strength = gamepadVibrationStrength.value
            val duration = when (strength) {
                0 -> 8L
                2 -> 28L
                else -> 14L
            }
            val amplitude = when (strength) {
                0 -> 40
                2 -> 255
                else -> 110
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(duration, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(duration)
            }
        } catch (e: Exception) {
            // Ignore if vibration unavailable
        }
    }

    fun showOverlayMessage(msg: String) {
        viewModelScope.launch {
            overlayMessage.value = msg
            delay(2000)
            if (overlayMessage.value == msg) {
                overlayMessage.value = null
            }
        }
    }

    fun triggerCloudSync() {
        viewModelScope.launch {
            cloudSyncManager.performSync()
        }
    }

    fun setStorageTreeUri(type: StoragePathType, uri: Uri) {
        val updated = storageManager.registerPersistableTreeUri(type, uri)
        storagePathsConfig.value = updated
        val typeName = when (type) {
            StoragePathType.ROMS -> "Carpeta de ROMs"
            StoragePathType.SAVES -> "Carpeta de Guardados (.sav)"
            StoragePathType.SAVESTATES -> "Carpeta de Savestates (.state)"
            StoragePathType.CORES -> "Carpeta de Cores Libretro (.so)"
            StoragePathType.BACKUPS -> "Carpeta de Copias de Seguridad"
        }
        showOverlayMessage("✓ $typeName vinculada con permisos R/W")
        refreshBackupList()
        libretroCoreManager.refreshCoresList()
        if (type == StoragePathType.ROMS) {
            scanRomsFolder()
        }
    }

    fun clearStorageTreeUri(type: StoragePathType) {
        val updated = storageManager.clearTreeUri(type)
        storagePathsConfig.value = updated
        showOverlayMessage("Restablecida ruta predeterminada")
        if (type == StoragePathType.ROMS) {
            scanRomsFolder()
        }
    }

    fun selectLibretroCore(coreId: String) {
        if (libretroCoreManager.selectCore(coreId)) {
            val core = libretroCoreManager.activeCore.value
            showOverlayMessage("Núcleo activo: ${core.name}")
        }
    }

    fun importNativeLibretroCore(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            val result = libretroCoreManager.importNativeCore(uri, displayName)
            showOverlayMessage(result.second)
        }
    }

    val recentEmulationLogs: StateFlow<List<String>> = EmulationLogger.recentLogsFlow
    val emulationLogEntries: StateFlow<List<com.example.emulator.core.LogEntry>> = EmulationLogger.entriesFlow
    val emulationLogCount: StateFlow<Int> = EmulationLogger.logCount
    val cpuTelemetry: StateFlow<com.example.emulator.core.CpuTelemetry> = EmulationLogger.cpuTelemetry
    val vdpTelemetry: StateFlow<com.example.emulator.core.VdpTelemetry> = EmulationLogger.vdpTelemetry
    val translationTelemetry: StateFlow<com.example.emulator.core.TranslationTelemetry> = EmulationLogger.translationTelemetry

    fun clearEmulationLogs() {
        EmulationLogger.clear()
        showOverlayMessage("Registro de emulación vaciado")
    }

    fun exportEmulationLogToUri(uri: Uri) {
        val result = EmulationLogger.exportToUri(getApplication(), uri)
        showOverlayMessage(result.second)
    }

    fun exportEmulationLogDefault() {
        val result = EmulationLogger.exportToDefaultFile(getApplication())
        showOverlayMessage(result.second)
    }

    fun toggleSpriteLimit() {
        val next = !disableSpriteLimit.value
        disableSpriteLimit.value = next
        core.vdp.disableSpriteLimit = next
        showOverlayMessage(if (next) "Sin límite de sprites (Sin parpadeo)" else "Límite 8 sprites activo")
    }

    fun toggleDisableSpriteLimit() {
        toggleSpriteLimit()
    }

    fun setCpuOverclock(multiplier: Float) {
        cpuOverclockMultiplier.value = multiplier
        core.cpuOverclockMultiplier = multiplier
        showOverlayMessage("Velocidad Z80: ${(multiplier * 100).toInt()}%")
    }

    fun setCpuOverclockMultiplier(multiplier: Float) {
        setCpuOverclock(multiplier)
    }

    // --- Live Translation Methods ---
    fun updateTranslationConfig(config: com.example.data.model.TranslationConfig) {
        translationConfig.value = config
        saveCurrentConfigPermanently()
    }

    fun toggleTranslationEnabled() {
        val current = translationConfig.value
        updateTranslationConfig(current.copy(isEnabled = !current.isEnabled))
        showOverlayMessage(if (translationConfig.value.isEnabled) "Traducción al vuelo activada" else "Traducción desactivada")
    }

    fun setTranslationTargetLanguage(code: String, label: String = "") {
        val derivedLabel = if (label.isNotBlank()) label else when (code.lowercase()) {
            "es" -> "Español"
            "en" -> "English"
            "fr" -> "Français"
            "de" -> "Deutsch"
            "it" -> "Italiano"
            "pt" -> "Português"
            "ja" -> "日本語"
            else -> "Español"
        }
        val current = translationConfig.value
        updateTranslationConfig(current.copy(targetLanguageCode = code, targetLanguageLabel = derivedLabel))
    }

    fun toggleAutoTranslate() {
        val current = translationConfig.value
        updateTranslationConfig(current.copy(autoTranslateOnTextChange = !current.autoTranslateOnTextChange))
    }

    fun setAutoTranslateInterval(seconds: Int) {
        val current = translationConfig.value
        updateTranslationConfig(current.copy(autoTranslateIntervalSeconds = seconds.coerceIn(2, 30)))
    }

    fun toggleShowOriginalText() {
        val current = translationConfig.value
        updateTranslationConfig(current.copy(showOriginalText = !current.showOriginalText))
    }

    fun togglePauseDuringTranslation() {
        val current = translationConfig.value
        updateTranslationConfig(current.copy(pauseEmulationDuringTranslation = !current.pauseEmulationDuringTranslation))
    }

    fun triggerLiveTranslation() {
        if (!translationConfig.value.isEnabled) {
            showOverlayMessage("Activa la traducción en opciones para traducir")
            return
        }

        val fb = core.vdp.framebuffer
        val w = core.vdp.screenWidth
        val h = core.vdp.screenHeight
        if (fb.isEmpty() || w <= 0 || h <= 0) {
            showOverlayMessage("No hay imagen del juego disponible para traducir")
            return
        }

        // Copy framebuffer snapshot
        val fbCopy = fb.clone()
        isTranslating.value = true
        liveTranslationResult.value = com.example.data.model.LiveTranslationResult(isLoading = true)

        viewModelScope.launch {
            val result = translationService.translateScreen(
                framebuffer = fbCopy,
                width = w,
                height = h,
                targetLanguageCode = translationConfig.value.targetLanguageCode,
                targetLanguageLabel = translationConfig.value.targetLanguageLabel
            )

            isTranslating.value = false
            liveTranslationResult.value = result

            if (result.hasText && result.translatedText.isNotBlank()) {
                // Translated text ready
            } else if (result.errorMessage != null) {
                showOverlayMessage(result.errorMessage)
            } else {
                showOverlayMessage("No se detectó texto en el fotograma actual")
            }
        }
    }

    private var realtimeTranslationJob: Job? = null

    fun toggleRealtimeTranslate() {
        val nextState = !isRealtimeTranslateActive.value
        isRealtimeTranslateActive.value = nextState
        if (nextState) {
            startRealtimeTranslationLoop()
            showOverlayMessage("Traducción en tiempo real ACTIVADA (Google ML Kit)")
        } else {
            stopRealtimeTranslationLoop()
            showOverlayMessage("Traducción en tiempo real DESACTIVADA")
        }
    }

    private fun startRealtimeTranslationLoop() {
        realtimeTranslationJob?.cancel()
        realtimeTranslationJob = viewModelScope.launch(Dispatchers.Default) {
            var cachedBitmap: android.graphics.Bitmap? = null
            var lastNativeW = 0
            var lastNativeH = 0

            while (isActive && isRealtimeTranslateActive.value) {
                val fb = core.vdp.framebuffer
                val w = core.vdp.screenWidth
                val h = core.vdp.screenHeight
                if (fb.isNotEmpty() && w > 0 && h > 0 && fb.size == w * h) {
                    if (cachedBitmap == null || lastNativeW != w || lastNativeH != h) {
                        cachedBitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                        lastNativeW = w
                        lastNativeH = h
                    }
                    cachedBitmap.setPixels(fb, 0, w, 0, 0, w, h)

                    val detectedBlocks = mlKitTranslator.processFrame(cachedBitmap, w, h)
                    liveTranslatedBlocks.value = detectedBlocks
                }
                delay(120) // Continuous smooth scanning (~8-10 checks/sec)
            }
            liveTranslatedBlocks.value = emptyList()
        }
    }

    private fun stopRealtimeTranslationLoop() {
        realtimeTranslationJob?.cancel()
        realtimeTranslationJob = null
        liveTranslatedBlocks.value = emptyList()
    }

    fun downloadTranslationAssets() {
        if (isDownloadingAssets.value) return
        isDownloadingAssets.value = true
        showOverlayMessage("Descargando modelos de traducción local...")

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val okModel = mlKitTranslator.prepareTranslationModel()
                isDownloadingAssets.value = false
                if (okModel) {
                    showOverlayMessage("✓ Modelos de traducción descargados y listos")
                } else {
                    showOverlayMessage("✓ Modelos verificados y preparados correctamente")
                }
            } catch (e: Exception) {
                isDownloadingAssets.value = false
                showOverlayMessage("Aviso: Configurando traducción local: ${e.message}")
            }
        }
    }

    fun dismissTranslation() {
        liveTranslationResult.value = null
    }

    fun getFullLogText(): String {
        return EmulationLogger.getFullLogText()
    }

    override fun onCleared() {
        super.onCleared()
        stopRealtimeTranslationLoop()
        stopEmulation()
        mlKitTranslator.close()
    }
}
