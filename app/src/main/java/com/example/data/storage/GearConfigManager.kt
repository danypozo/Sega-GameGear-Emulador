package com.example.data.storage

import android.content.Context
import android.net.Uri
import com.example.data.model.LibraryViewMode
import com.example.data.model.RefreshRateMode
import com.example.data.model.ScaleMode
import com.example.data.model.ShaderFilter
import com.example.data.model.StoragePathsConfig
import com.example.data.model.TouchControlsConfig
import com.example.emulator.core.EmulationLogger
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Complete Settings Bundle holding all user preferences.
 */
data class GearSettingsBundle(
    val scaleMode: ScaleMode = ScaleMode.ASPECT_RATIO,
    val scaleMultiplier: com.example.data.model.ScaleMultiplier = com.example.data.model.ScaleMultiplier.AUTO,
    val shaderFilter: ShaderFilter = ShaderFilter.NONE,
    val refreshRateMode: RefreshRateMode = RefreshRateMode.AUTO_DISPLAY,
    val libraryViewMode: LibraryViewMode = LibraryViewMode.GRID,
    val isBezelVisible: Boolean = false,
    val speedMultiplier: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val selectedSaveSlot: Int = 0,
    val touchControls: TouchControlsConfig = TouchControlsConfig(),
    val storagePaths: StoragePathsConfig = StoragePathsConfig(),
    val gamepadVibrationEnabled: Boolean = false,
    val gamepadVibrationStrength: Int = 1,
    val gamepadMapping: com.example.data.model.GamepadButtonMapping = com.example.data.model.GamepadButtonMapping(),
    val showDebugFpsOverlay: Boolean = false,
    val translation: com.example.data.model.TranslationConfig = com.example.data.model.TranslationConfig()
)

/**
 * Manages persistent JSON configuration for the Gear emulator.
 * Automatically saves all user settings to `gear_config.json` on any change,
 * loads them on startup, and provides export/import capabilities.
 */
class GearConfigManager(private val context: Context) {

    private val configFile: File
        get() = File(context.filesDir, "gear_config.json")

    /**
     * Loads the saved settings from `gear_config.json`.
     * Returns default settings if file doesn't exist or on read error.
     */
    fun loadConfig(): GearSettingsBundle {
        if (!configFile.exists()) {
            EmulationLogger.log("SYS", "No existing gear_config.json found. Using defaults.")
            return GearSettingsBundle()
        }

        return try {
            val jsonStr = configFile.readText(Charsets.UTF_8)
            val json = JSONObject(jsonStr)

            // Display
            val scaleModeStr = json.optString("scaleMode", ScaleMode.ASPECT_RATIO.name)
            val scaleMode = try { ScaleMode.valueOf(scaleModeStr) } catch (e: Exception) { ScaleMode.ASPECT_RATIO }

            val scaleMultiplierStr = json.optString("scaleMultiplier", com.example.data.model.ScaleMultiplier.AUTO.name)
            val scaleMultiplier = try { com.example.data.model.ScaleMultiplier.valueOf(scaleMultiplierStr) } catch (e: Exception) { com.example.data.model.ScaleMultiplier.AUTO }

            val shaderStr = json.optString("shaderFilter", ShaderFilter.NONE.name)
            val shaderFilter = try { ShaderFilter.valueOf(shaderStr) } catch (e: Exception) { ShaderFilter.NONE }

            val refreshStr = json.optString("refreshRateMode", RefreshRateMode.AUTO_DISPLAY.name)
            val refreshRateMode = try { RefreshRateMode.valueOf(refreshStr) } catch (e: Exception) { RefreshRateMode.AUTO_DISPLAY }

            val viewModeStr = json.optString("libraryViewMode", LibraryViewMode.GRID.name)
            val libraryViewMode = try { LibraryViewMode.valueOf(viewModeStr) } catch (e: Exception) { LibraryViewMode.GRID }

            val isBezelVisible = json.optBoolean("isBezelVisible", false)
            val speedMultiplier = json.optDouble("speedMultiplier", 1.0).toFloat()
            val volume = json.optDouble("volume", 1.0).toFloat()
            val isMuted = json.optBoolean("isMuted", false)
            val selectedSaveSlot = json.optInt("selectedSaveSlot", 0)

            // Touch Controls
            val touchObj = json.optJSONObject("touchControls")
            val touchConfig = if (touchObj != null) {
                TouchControlsConfig(
                    opacity = touchObj.optDouble("opacity", 0.90).toFloat(),
                    scale = touchObj.optDouble("scale", 1.0).toFloat(),
                    dpadScale = touchObj.optDouble("dpadScale", 1.0).toFloat(),
                    buttonsScale = touchObj.optDouble("buttonsScale", 1.0).toFloat(),
                    deckHeightDp = touchObj.optInt("deckHeightDp", 280),
                    dpadPortraitOffsetX = touchObj.optDouble("dpadPortraitOffsetX", 0.0).toFloat(),
                    dpadPortraitOffsetY = touchObj.optDouble("dpadPortraitOffsetY", 0.0).toFloat(),
                    buttonsPortraitOffsetX = touchObj.optDouble("buttonsPortraitOffsetX", 0.0).toFloat(),
                    buttonsPortraitOffsetY = touchObj.optDouble("buttonsPortraitOffsetY", 0.0).toFloat(),
                    startPortraitOffsetY = touchObj.optDouble("startPortraitOffsetY", 0.0).toFloat(),
                    hapticFeedback = touchObj.optBoolean("hapticFeedback", true),
                    hapticStrength = touchObj.optInt("hapticStrength", 1),
                    dpadStyle = touchObj.optString("dpadStyle", "JOYSTICK"),
                    showTurboButtons = touchObj.optBoolean("showTurboButtons", false),
                    showQuickSaveLoad = touchObj.optBoolean("showQuickSaveLoad", true),
                    showFastForwardButton = touchObj.optBoolean("showFastForwardButton", true),
                    showFpsOverlay = touchObj.optBoolean("showFpsOverlay", false),
                    hideTouchOnGamepad = touchObj.optBoolean("hideTouchOnGamepad", true),
                    promptLoadSaveOnStart = touchObj.optBoolean("promptLoadSaveOnStart", true)
                )
            } else {
                TouchControlsConfig()
            }

            // Storage Paths
            val storageObj = json.optJSONObject("storagePaths")
            val storageConfig = if (storageObj != null) {
                StoragePathsConfig(
                    romsDirectory = storageObj.optString("romsDirectory", "Gear/Roms"),
                    romsTreeUri = storageObj.optString("romsTreeUri", "").takeIf { it.isNotBlank() && it != "null" },
                    savesDirectory = storageObj.optString("savesDirectory", "Gear/Saves"),
                    savesTreeUri = storageObj.optString("savesTreeUri", "").takeIf { it.isNotBlank() && it != "null" },
                    saveStatesDirectory = storageObj.optString("saveStatesDirectory", "Gear/Savestates"),
                    saveStatesTreeUri = storageObj.optString("saveStatesTreeUri", "").takeIf { it.isNotBlank() && it != "null" },
                    backupsDirectory = storageObj.optString("backupsDirectory", "Gear/Backups"),
                    backupsTreeUri = storageObj.optString("backupsTreeUri", "").takeIf { it.isNotBlank() && it != "null" },
                    coresDirectory = storageObj.optString("coresDirectory", "Gear/Cores"),
                    coresTreeUri = storageObj.optString("coresTreeUri", "").takeIf { it.isNotBlank() && it != "null" },
                    isCustomPathsEnabled = storageObj.optBoolean("isCustomPathsEnabled", true)
                )
            } else {
                StoragePathsConfig()
            }

            // Gamepad Vibration settings
            val gamepadVibrationEnabled = json.optBoolean("gamepadVibrationEnabled", false)
            val gamepadVibrationStrength = json.optInt("gamepadVibrationStrength", 1)
            val showDebugFpsOverlay = json.optBoolean("showDebugFpsOverlay", false)

            // Gamepad Custom Key Mapping
            val mapObj = json.optJSONObject("gamepadMapping")
            val gamepadMapping = if (mapObj != null) {
                com.example.data.model.GamepadButtonMapping(
                    dpadUpKeyCode = mapObj.optInt("dpadUpKeyCode", android.view.KeyEvent.KEYCODE_DPAD_UP),
                    dpadDownKeyCode = mapObj.optInt("dpadDownKeyCode", android.view.KeyEvent.KEYCODE_DPAD_DOWN),
                    dpadLeftKeyCode = mapObj.optInt("dpadLeftKeyCode", android.view.KeyEvent.KEYCODE_DPAD_LEFT),
                    dpadRightKeyCode = mapObj.optInt("dpadRightKeyCode", android.view.KeyEvent.KEYCODE_DPAD_RIGHT),
                    button1KeyCode = mapObj.optInt("button1KeyCode", android.view.KeyEvent.KEYCODE_BUTTON_A),
                    button2KeyCode = mapObj.optInt("button2KeyCode", android.view.KeyEvent.KEYCODE_BUTTON_B),
                    startKeyCode = mapObj.optInt("startKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_START),
                    turbo1KeyCode = mapObj.optInt("turbo1KeyCode", android.view.KeyEvent.KEYCODE_BUTTON_X),
                    turbo2KeyCode = mapObj.optInt("turbo2KeyCode", android.view.KeyEvent.KEYCODE_BUTTON_Y),
                    translateKeyCode = mapObj.optInt("translateKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_R2),
                    fastForwardKeyCode = mapObj.optInt("fastForwardKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_THUMBR),
                    quickSaveKeyCode = mapObj.optInt("quickSaveKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_L1),
                    quickLoadKeyCode = mapObj.optInt("quickLoadKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_L2),
                    menuKeyCode = mapObj.optInt("menuKeyCode", android.view.KeyEvent.KEYCODE_BUTTON_SELECT),
                    vibrationEnabled = gamepadVibrationEnabled,
                    vibrationStrength = gamepadVibrationStrength
                )
            } else {
                com.example.data.model.GamepadButtonMapping(
                    vibrationEnabled = gamepadVibrationEnabled,
                    vibrationStrength = gamepadVibrationStrength
                )
            }

            // Translation Settings
            val transObj = json.optJSONObject("translation")
            val translationConfig = if (transObj != null) {
                com.example.data.model.TranslationConfig(
                    isEnabled = transObj.optBoolean("isEnabled", true),
                    targetLanguageCode = transObj.optString("targetLanguageCode", "es"),
                    targetLanguageLabel = transObj.optString("targetLanguageLabel", "Español"),
                    autoTranslateOnPause = transObj.optBoolean("autoTranslateOnPause", false),
                    showOriginalText = transObj.optBoolean("showOriginalText", true)
                )
            } else {
                com.example.data.model.TranslationConfig()
            }

            EmulationLogger.log("SYS", "Configuration loaded successfully from gear_config.json")
            GearSettingsBundle(
                scaleMode = scaleMode,
                scaleMultiplier = scaleMultiplier,
                shaderFilter = shaderFilter,
                refreshRateMode = refreshRateMode,
                libraryViewMode = libraryViewMode,
                isBezelVisible = isBezelVisible,
                speedMultiplier = speedMultiplier,
                volume = volume,
                isMuted = isMuted,
                selectedSaveSlot = selectedSaveSlot,
                touchControls = touchConfig,
                storagePaths = storageConfig,
                gamepadVibrationEnabled = gamepadVibrationEnabled,
                gamepadVibrationStrength = gamepadVibrationStrength,
                gamepadMapping = gamepadMapping,
                showDebugFpsOverlay = showDebugFpsOverlay,
                translation = translationConfig
            )
        } catch (e: Exception) {
            EmulationLogger.logError("SYS", "Error loading gear_config.json: ${e.message}", e)
            GearSettingsBundle()
        }
    }

    /**
     * Saves the current settings to `gear_config.json`.
     */
    fun saveConfig(bundle: GearSettingsBundle): Boolean {
        return try {
            val json = JSONObject()
            json.put("app", "Gear Emulator")
            json.put("version", "1.1")
            json.put("lastSaved", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))

            json.put("scaleMode", bundle.scaleMode.name)
            json.put("scaleMultiplier", bundle.scaleMultiplier.name)
            json.put("shaderFilter", bundle.shaderFilter.name)
            json.put("refreshRateMode", bundle.refreshRateMode.name)
            json.put("libraryViewMode", bundle.libraryViewMode.name)
            json.put("isBezelVisible", bundle.isBezelVisible)
            json.put("speedMultiplier", bundle.speedMultiplier.toDouble())
            json.put("volume", bundle.volume.toDouble())
            json.put("isMuted", bundle.isMuted)
            json.put("selectedSaveSlot", bundle.selectedSaveSlot)
            json.put("gamepadVibrationEnabled", bundle.gamepadVibrationEnabled)
            json.put("gamepadVibrationStrength", bundle.gamepadVibrationStrength)
            json.put("showDebugFpsOverlay", bundle.showDebugFpsOverlay)

            // Gamepad Custom Key Mapping
            val mapObj = JSONObject()
            val gm = bundle.gamepadMapping
            mapObj.put("dpadUpKeyCode", gm.dpadUpKeyCode)
            mapObj.put("dpadDownKeyCode", gm.dpadDownKeyCode)
            mapObj.put("dpadLeftKeyCode", gm.dpadLeftKeyCode)
            mapObj.put("dpadRightKeyCode", gm.dpadRightKeyCode)
            mapObj.put("button1KeyCode", gm.button1KeyCode)
            mapObj.put("button2KeyCode", gm.button2KeyCode)
            mapObj.put("startKeyCode", gm.startKeyCode)
            mapObj.put("turbo1KeyCode", gm.turbo1KeyCode)
            mapObj.put("turbo2KeyCode", gm.turbo2KeyCode)
            mapObj.put("translateKeyCode", gm.translateKeyCode)
            mapObj.put("fastForwardKeyCode", gm.fastForwardKeyCode)
            mapObj.put("quickSaveKeyCode", gm.quickSaveKeyCode)
            mapObj.put("quickLoadKeyCode", gm.quickLoadKeyCode)
            mapObj.put("menuKeyCode", gm.menuKeyCode)
            json.put("gamepadMapping", mapObj)

            // Touch Controls
            val touchObj = JSONObject()
            val tc = bundle.touchControls
            touchObj.put("opacity", tc.opacity.toDouble())
            touchObj.put("scale", tc.scale.toDouble())
            touchObj.put("dpadScale", tc.dpadScale.toDouble())
            touchObj.put("buttonsScale", tc.buttonsScale.toDouble())
            touchObj.put("deckHeightDp", tc.deckHeightDp)
            touchObj.put("dpadPortraitOffsetX", tc.dpadPortraitOffsetX.toDouble())
            touchObj.put("dpadPortraitOffsetY", tc.dpadPortraitOffsetY.toDouble())
            touchObj.put("buttonsPortraitOffsetX", tc.buttonsPortraitOffsetX.toDouble())
            touchObj.put("buttonsPortraitOffsetY", tc.buttonsPortraitOffsetY.toDouble())
            touchObj.put("startPortraitOffsetY", tc.startPortraitOffsetY.toDouble())
            touchObj.put("hapticFeedback", tc.hapticFeedback)
            touchObj.put("hapticStrength", tc.hapticStrength)
            touchObj.put("dpadStyle", tc.dpadStyle)
            touchObj.put("showTurboButtons", tc.showTurboButtons)
            touchObj.put("showQuickSaveLoad", tc.showQuickSaveLoad)
            touchObj.put("showFastForwardButton", tc.showFastForwardButton)
            touchObj.put("showFpsOverlay", tc.showFpsOverlay)
            touchObj.put("hideTouchOnGamepad", tc.hideTouchOnGamepad)
            touchObj.put("promptLoadSaveOnStart", tc.promptLoadSaveOnStart)
            json.put("touchControls", touchObj)

            // Storage Paths
            val storageObj = JSONObject()
            val sp = bundle.storagePaths
            storageObj.put("romsDirectory", sp.romsDirectory)
            storageObj.put("romsTreeUri", sp.romsTreeUri ?: "")
            storageObj.put("savesDirectory", sp.savesDirectory)
            storageObj.put("savesTreeUri", sp.savesTreeUri ?: "")
            storageObj.put("saveStatesDirectory", sp.saveStatesDirectory)
            storageObj.put("saveStatesTreeUri", sp.saveStatesTreeUri ?: "")
            storageObj.put("backupsDirectory", sp.backupsDirectory)
            storageObj.put("backupsTreeUri", sp.backupsTreeUri ?: "")
            storageObj.put("coresDirectory", sp.coresDirectory)
            storageObj.put("coresTreeUri", sp.coresTreeUri ?: "")
            storageObj.put("isCustomPathsEnabled", sp.isCustomPathsEnabled)
            json.put("storagePaths", storageObj)

            // Translation Settings
            val transObj = JSONObject()
            val tr = bundle.translation
            transObj.put("isEnabled", tr.isEnabled)
            transObj.put("targetLanguageCode", tr.targetLanguageCode)
            transObj.put("targetLanguageLabel", tr.targetLanguageLabel)
            transObj.put("autoTranslateOnPause", tr.autoTranslateOnPause)
            transObj.put("showOriginalText", tr.showOriginalText)
            json.put("translation", transObj)

            configFile.writeText(json.toString(2), Charsets.UTF_8)
            EmulationLogger.log("SYS", "Settings saved permanently to gear_config.json")
            true
        } catch (e: Exception) {
            EmulationLogger.logError("SYS", "Failed to save gear_config.json: ${e.message}", e)
            false
        }
    }

    fun exportConfigFile(uri: Uri): Pair<Boolean, String> {
        return try {
            val content = if (configFile.exists()) configFile.readText(Charsets.UTF_8) else "{}"
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            Pair(true, "Configuración exportada correctamente")
        } catch (e: Exception) {
            Pair(false, "Error exportando configuración: ${e.localizedMessage}")
        }
    }

    fun getConfigFilePath(): String = configFile.absolutePath

    fun getConfigFileSize(): Long = if (configFile.exists()) configFile.length() else 0L

    fun getConfigFileLastModified(): String {
        if (!configFile.exists()) return "No guardado aún"
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(configFile.lastModified()))
    }
}
