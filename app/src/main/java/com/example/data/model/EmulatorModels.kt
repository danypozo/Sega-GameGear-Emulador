package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roms")
data class RomEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val uriString: String? = null,
    val fileSize: Long = 0,
    val crc32: String = "",
    val genre: String = "Game Gear",
    val isFavorite: Boolean = false,
    val lastPlayedTimestamp: Long = 0,
    val totalPlayTimeSeconds: Long = 0,
    val isBuiltIn: Boolean = false,
    val customBoxArtUri: String? = null
)

@Entity(tableName = "save_states")
data class SaveStateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val romId: String,
    val slotIndex: Int, // 0-9
    val filePath: String,
    val timestamp: Long,
    val previewImageBase64: String? = null,
    val isAutoSave: Boolean = false,
    val fileSize: Long = 0
)

enum class ScaleMultiplier(val multiplier: Int, val label: String, val description: String) {
    AUTO(0, "Auto (Entero Óptimo)", "Calcula automáticamente el mayor múltiplo entero nítido"),
    SCALE_1X(1, "1x (Nativo 1:1)", "Resolución 160x144 / 256x192 exacta"),
    SCALE_2X(2, "2x (Doble Nítido)", "Escalado entero x2 píxeles perfectos"),
    SCALE_3X(3, "3x (Triple HD)", "Escalado entero x3 ideal para móviles y consolas"),
    SCALE_4X(4, "4x (Ultra Nítido)", "Escalado entero x4 para paneles Full HD / QHD"),
    SCALE_5X(5, "5x (Máxima Escala)", "Escalado entero x5 para pantallas grandes o tablets"),
    FIT_CONTAINER(-1, "Ajuste Libre (Fit)", "Escala continua adaptada al área disponible")
}

enum class ScaleMode(val label: String) {
    PIXEL_PERFECT("Pixel Perfect (Entero)"),
    ASPECT_RATIO("Aspect Ratio Nativo (10:9 / 4:3)"),
    STRETCH_4_3("TV Clásica 4:3"),
    FULLSCREEN_FIT("Pantalla Completa")
}

enum class ShaderFilter(val label: String) {
    NONE("Píxeles Nítidos (Nearest Neighbor)"),
    HQ_SPRITE_SMOOTH("Filtro HD Sprite (HQ Smooth)"),
    SMOOTH_BILINEAR("Suavizado Bilineal (Anti-aliased)"),
    CRT_SCANLINES("Líneas de Escaneo CRT Retro"),
    LCD_GRID("Matriz LCD Game Gear Original")
}

enum class RefreshRateMode(val targetFps: Int, val label: String) {
    AUTO_DISPLAY(60, "Auto (Display Refresh Rate)"),
    FPS_60(60, "Locked 60 Hz"),
    FPS_90(90, "Smooth 90 Hz"),
    FPS_120(120, "Ultra 120 Hz"),
    FPS_144(144, "Extreme 144 Hz")
}

enum class LibraryViewMode(val label: String) {
    GRID("Cuadrícula"),
    LIST("Lista")
}

data class StoragePathsConfig(
    val romsDirectory: String = "Gear/Roms",
    val romsTreeUri: String? = null,
    val savesDirectory: String = "Gear/Saves", // Independent path for battery .sav
    val savesTreeUri: String? = null,
    val saveStatesDirectory: String = "Gear/Savestates", // Independent path for .state*
    val saveStatesTreeUri: String? = null,
    val backupsDirectory: String = "Gear/Backups",
    val backupsTreeUri: String? = null,
    val coresDirectory: String = "Gear/Cores",
    val coresTreeUri: String? = null,
    val isCustomPathsEnabled: Boolean = true
)

data class LibretroCoreInfo(
    val id: String,
    val name: String,
    val version: String,
    val filePath: String? = null,
    val uriString: String? = null,
    val isBuiltIn: Boolean = true,
    val supportedExtensions: List<String> = listOf("gg", "sms", "bin", "zip"),
    val abiArchitecture: String = "arm64-v8a, armeabi-v7a, x86_64",
    val author: String = "Libretro / Gearsystem Team",
    val description: String = "Core de emulación nativo de Sega Game Gear / Master System",
    val isLoaded: Boolean = true
)

data class TouchControlsConfig(
    val opacity: Float = 0.90f,
    val scale: Float = 1.0f,
    val dpadScale: Float = 1.0f,
    val buttonsScale: Float = 1.0f,
    val deckHeightDp: Int = 280, // Height of the controls deck in vertical mode (200..380 dp)
    val dpadPortraitOffsetX: Float = 0f, // Horizontal offset in dp from default
    val dpadPortraitOffsetY: Float = 0f, // Vertical offset in dp from default
    val buttonsPortraitOffsetX: Float = 0f,
    val buttonsPortraitOffsetY: Float = 0f,
    val startPortraitOffsetY: Float = 0f,
    val hapticFeedback: Boolean = true,
    val hapticStrength: Int = 1, // 0 = Light, 1 = Medium, 2 = Strong
    val dpadStyle: String = "JOYSTICK", // JOYSTICK, CROSS
    val showTurboButtons: Boolean = false,
    val showQuickSaveLoad: Boolean = true,
    val showFastForwardButton: Boolean = true,
    val showFpsOverlay: Boolean = false, // FPS counter overlay on/off (default: off)
    val hideTouchOnGamepad: Boolean = true, // Switch to auto-hide touch controls when real physical gamepad is connected
    val promptLoadSaveOnStart: Boolean = true, // Prompt on game launch if previous save exists
    val autoSaveOnExit: Boolean = true, // Auto-save state when closing game
    val colorPaletteMode: String = "AUTHENTIC_GG_LCD", // AUTHENTIC_GG_LCD, VIBRANT_RGB, WARM_NOSTALGIA
    // Normalized 0f..1f offsets for landscape or absolute positioning
    val dpadOffsetX: Float = 0.05f,
    val dpadOffsetY: Float = 0.72f,
    val buttonsOffsetX: Float = 0.75f,
    val buttonsOffsetY: Float = 0.72f,
    val startOffsetX: Float = 0.48f,
    val startOffsetY: Float = 0.88f
)

data class GamepadButtonMapping(
    val dpadUpKeyCode: Int = android.view.KeyEvent.KEYCODE_DPAD_UP,
    val dpadDownKeyCode: Int = android.view.KeyEvent.KEYCODE_DPAD_DOWN,
    val dpadLeftKeyCode: Int = android.view.KeyEvent.KEYCODE_DPAD_LEFT,
    val dpadRightKeyCode: Int = android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
    val button1KeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_A, // Button 1
    val button2KeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_B, // Button 2
    val startKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_START, // Start / Option
    val turbo1KeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_X,
    val turbo2KeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_Y,
    val translateKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_R2, // Traducir pantalla en directo (por defecto R2)
    val fastForwardKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_THUMBR, // Avance Rápido (R3)
    val quickSaveKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_L1,
    val quickLoadKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_L2,
    val menuKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_SELECT,
    val vibrationEnabled: Boolean = false,
    val vibrationStrength: Int = 1 // 0 = Suave / Mínima, 1 = Media, 2 = Fuerte
)

data class CloudSyncStatus(
    val isAutoSyncEnabled: Boolean = true,
    val lastSyncTimestamp: Long = 0,
    val isSyncing: Boolean = false,
    val cloudSavesCount: Int = 0,
    val syncLog: String = "Ready to sync progress"
)

data class TranslationConfig(
    val isEnabled: Boolean = true,
    val targetLanguageCode: String = "es",
    val targetLanguageLabel: String = "Español",
    val autoTranslateOnPause: Boolean = false,
    val autoTranslateOnTextChange: Boolean = false,
    val autoTranslateIntervalSeconds: Int = 5,
    val pauseEmulationDuringTranslation: Boolean = true,
    val showOriginalText: Boolean = true
) {
    val targetLanguage: String get() = targetLanguageCode
}

data class LiveTranslationResult(
    val hasText: Boolean = true,
    val originalText: String = "",
    val translatedText: String = "",
    val detectedSourceLanguage: String = "Automático",
    val timestamp: Long = System.currentTimeMillis(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class TranslatedOverlayBlock(
    val id: String = java.util.UUID.randomUUID().toString(),
    val originalText: String,
    val translatedText: String,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val normLeft: Float,
    val normTop: Float,
    val normWidth: Float,
    val normHeight: Float,
    val confidence: Float = 1.0f
)

