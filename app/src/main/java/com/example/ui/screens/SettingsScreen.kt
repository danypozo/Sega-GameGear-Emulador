package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LibretroCoreInfo
import com.example.data.model.RefreshRateMode
import com.example.data.model.ScaleMode
import com.example.data.model.ShaderFilter
import com.example.data.model.StoragePathsConfig
import com.example.data.storage.StoragePathType
import com.example.input.GamepadManager
import com.example.ui.components.TouchControlsCustomizerDialog
import com.example.ui.theme.GearAccentGreen
import com.example.ui.theme.GearBackground
import com.example.ui.theme.GearBorder
import com.example.ui.theme.GearPrimary
import com.example.ui.theme.GearSecondary
import com.example.ui.theme.GearSurface
import com.example.ui.theme.GearSurfaceElevated
import com.example.ui.theme.GearSurfaceVariant
import com.example.ui.theme.GearTertiary
import com.example.ui.theme.GearTextPrimary
import com.example.ui.theme.GearTextSecondary
import com.example.ui.viewmodel.EmulatorViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: EmulatorViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val storageConfig by viewModel.storagePathsConfig.collectAsState()
    val syncStatus by viewModel.cloudSyncManager.syncStatus.collectAsState()
    val touchConfig by viewModel.touchControlsConfig.collectAsState()
    val refreshRate by viewModel.refreshRateMode.collectAsState()
    val connectedGamepad by viewModel.gamepadManager.connectedGamepadName.collectAsState()
    val gamepadVibrationEnabled by viewModel.gamepadVibrationEnabled.collectAsState()
    val gamepadVibrationStrength by viewModel.gamepadVibrationStrength.collectAsState()
    val backupList by viewModel.backupArchives.collectAsState()

    val availableCores by viewModel.libretroCoreManager.availableCores.collectAsState()
    val activeCore by viewModel.libretroCoreManager.activeCore.collectAsState()
    val recentLogs by viewModel.recentEmulationLogs.collectAsState()
    val logEntries by viewModel.emulationLogEntries.collectAsState()
    val logCount by viewModel.emulationLogCount.collectAsState()
    val cpuTelemetry by viewModel.cpuTelemetry.collectAsState()
    val vdpTelemetry by viewModel.vdpTelemetry.collectAsState()
    val translationTelemetry by viewModel.translationTelemetry.collectAsState()
    var selectedLogCategory by remember { mutableStateOf("TODOS") }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    val scaleMode by viewModel.scaleMode.collectAsState()
    val scaleMultiplier by viewModel.scaleMultiplier.collectAsState()
    val shaderFilter by viewModel.shaderFilter.collectAsState()
    val isBezelVisible by viewModel.isBezelVisible.collectAsState()
    val speedMultiplier by viewModel.speedMultiplier.collectAsState()
    val gamepadMapping by viewModel.gamepadMapping.collectAsState()
    val interactiveMappingAction by viewModel.interactiveMappingAction.collectAsState()
    val isDebugFpsOverlayVisible by viewModel.isDebugFpsOverlayVisible.collectAsState()
    val colorPaletteMode by viewModel.colorPaletteMode.collectAsState()
    val translationConfig by viewModel.translationConfig.collectAsState()
    val isDownloadingAssets by viewModel.isDownloadingAssets.collectAsState()

    var showEditPathsDialog by remember { mutableStateOf(false) }
    var showCoreInfoDialog by remember { mutableStateOf<LibretroCoreInfo?>(null) }
    var backupToRestore by remember { mutableStateOf<File?>(null) }
    var showLayoutCustomizerDialog by remember { mutableStateOf(false) }
    var showResetAllConfirmDialog by remember { mutableStateOf(false) }
    val configLastSaved by viewModel.configLastSavedText.collectAsState()

    // SAF Custom Log Export Launcher
    val exportLogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportEmulationLogToUri(uri)
        }
    }

    // SAF Custom Config Export Launcher
    val exportConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportConfigFile(uri)
        }
    }

    // SAF Directory Launchers with persistable Read/Write permissions
    val romsTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.setStorageTreeUri(StoragePathType.ROMS, it) }
    }
    val savesTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.setStorageTreeUri(StoragePathType.SAVES, it) }
    }
    val statesTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.setStorageTreeUri(StoragePathType.SAVESTATES, it) }
    }
    val coresTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.setStorageTreeUri(StoragePathType.CORES, it) }
    }
    val backupsTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.setStorageTreeUri(StoragePathType.BACKUPS, it) }
    }

    // Native .so Core File Picker Launcher
    val nativeCorePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            viewModel.importNativeLibretroCore(it, "libretro_core.so")
        }
    }

    var selectedSettingsTab by remember { mutableStateOf(0) }
    val tabTitles = listOf(
        "🎮 Mandos",
        "📁 Rutas y Guardado",
        "📺 Pantalla",
        "⚡ Emulador",
        "🌐 Traducción de Texto"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = GearBackground,
        topBar = {
            Column(modifier = Modifier.background(GearSurface)) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Ajustes de Gear",
                            color = GearPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = GearTextPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = GearSurface)
                )

                // Tab Row for Cleanly Organized Settings
                androidx.compose.material3.ScrollableTabRow(
                    selectedTabIndex = selectedSettingsTab,
                    containerColor = GearSurface,
                    contentColor = GearPrimary,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        androidx.compose.material3.TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSettingsTab]),
                            color = GearPrimary,
                            height = 3.dp
                        )
                    },
                    divider = { Divider(color = GearBorder.copy(alpha = 0.5f)) }
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        androidx.compose.material3.Tab(
                            selected = selectedSettingsTab == index,
                            onClick = { selectedSettingsTab = index },
                            text = {
                                Text(
                                    text = title,
                                    color = if (selectedSettingsTab == index) GearPrimary else GearTextSecondary,
                                    fontWeight = if (selectedSettingsTab == index) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedSettingsTab) {
                // ==========================================
                // TAB 0: 🎮 MANDOS Y CONTROLES TÁCTILES
                // ==========================================
                0 -> {
                    // 1. PHYSICAL & BLUETOOTH GAMEPAD
                    item {
                        SettingsSectionHeader(title = "MANDOS EXTERNOS, BLUETOOTH & CONSOLA", icon = Icons.Default.Gamepad)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Dispositivo Detectado:", color = GearTextPrimary, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = connectedGamepad ?: "Ningún mando Bluetooth o físico conectado",
                                            color = if (connectedGamepad != null) GearAccentGreen else GearTextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    IconButton(onClick = { viewModel.gamepadManager.checkForControllers() }) {
                                        Icon(imageVector = Icons.Default.Bluetooth, contentDescription = "Scan", tint = GearPrimary)
                                    }
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Switch to hide touch controls when physical gamepad is connected
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Ocultar Controles Táctiles con Mando Físico", color = GearTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (touchConfig.hideTouchOnGamepad)
                                                "Al detectar un mando físico o consola, los botones táctiles se ocultan sin mensajes para dejar la pantalla limpia."
                                            else
                                                "Los botones táctiles en pantalla permanecerán siempre visibles aunque haya un mando conectado.",
                                            color = if (touchConfig.hideTouchOnGamepad) GearPrimary else GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = touchConfig.hideTouchOnGamepad,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(hideTouchOnGamepad = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Vibration Toggle & Sensitivity for Gamepad
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Vibración en Mando Físico / Bluetooth", color = GearTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (gamepadVibrationEnabled) "Vibración activa al pulsar botones" else "Vibración desactivada (recomendado si es molesta)",
                                            color = if (gamepadVibrationEnabled) GearPrimary else GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = gamepadVibrationEnabled,
                                        onCheckedChange = { viewModel.updateGamepadVibration(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                if (gamepadVibrationEnabled) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Intensidad de Vibración en Mando:", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            val levelName = when (gamepadVibrationStrength) {
                                                0 -> "Suave (Mínima)"
                                                2 -> "Fuerte (Máxima)"
                                                else -> "Media (Normal)"
                                            }
                                            Text(levelName, color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val levels = listOf(0 to "Suave", 1 to "Media", 2 to "Fuerte")
                                            levels.forEach { (lvl, label) ->
                                                val isSelected = gamepadVibrationStrength == lvl
                                                Button(
                                                    onClick = { viewModel.updateGamepadVibration(true, lvl) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isSelected) Color(0xFF005577) else GearSurfaceElevated
                                                    ),
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (isSelected) GearPrimary else GearBorder
                                                    ),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.weight(1f),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = if (isSelected) GearPrimary else GearTextPrimary,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Controller Presets
                                Text("Perfiles de Mando Rápidos (Presets):", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val presets = listOf(
                                        "ANBERNIC" to "Anbernic",
                                        "XBOX" to "Xbox",
                                        "PLAYSTATION" to "PS / DualShock",
                                        "DEFAULT" to "Defecto"
                                    )
                                    presets.forEach { (type, label) ->
                                        OutlinedButton(
                                            onClick = { viewModel.applyGamepadPreset(type) },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = GearSurfaceElevated,
                                                contentColor = GearPrimary
                                            ),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                                        ) {
                                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Interactive Key Remapping List
                                Text("Reasignación de Botones Físicos (Pulsa para mapear):", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val mappingItems: List<Triple<String, String, Int>> = listOf(
                                        Triple("DPAD_UP", "Cruceta Arriba (UP)", gamepadMapping.dpadUpKeyCode),
                                        Triple("DPAD_DOWN", "Cruceta Abajo (DOWN)", gamepadMapping.dpadDownKeyCode),
                                        Triple("DPAD_LEFT", "Cruceta Izquierda (LEFT)", gamepadMapping.dpadLeftKeyCode),
                                        Triple("DPAD_RIGHT", "Cruceta Derecha (RIGHT)", gamepadMapping.dpadRightKeyCode),
                                        Triple("BUTTON_1", "Botón 1 (Acción 1)", gamepadMapping.button1KeyCode),
                                        Triple("BUTTON_2", "Botón 2 (Acción 2)", gamepadMapping.button2KeyCode),
                                        Triple("START", "Botón START", gamepadMapping.startKeyCode),
                                        Triple("TURBO_1", "Botón Turbo 1", gamepadMapping.turbo1KeyCode),
                                        Triple("TURBO_2", "Botón Turbo 2", gamepadMapping.turbo2KeyCode),
                                        Triple("TRANSLATE", "Traducir Pantalla (por defecto R2)", gamepadMapping.translateKeyCode),
                                        Triple("FAST_FORWARD", "Avance Rápido (FF)", gamepadMapping.fastForwardKeyCode),
                                        Triple("QUICK_SAVE", "Guardado Rápido (L1)", gamepadMapping.quickSaveKeyCode),
                                        Triple("QUICK_LOAD", "Carga Rápida (L2)", gamepadMapping.quickLoadKeyCode),
                                        Triple("MENU", "Menú de Emulador (SELECT)", gamepadMapping.menuKeyCode)
                                    )

                                    mappingItems.forEach { (action, label, keyCode) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(GearSurfaceElevated)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(label, color = GearTextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    text = "Asignado: ${GamepadManager.getKeyName(keyCode)}",
                                                    color = GearPrimary,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            Button(
                                                onClick = { viewModel.startInteractiveMapping(action) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005577)),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary.copy(alpha = 0.6f)),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier.height(30.dp)
                                            ) {
                                                Text("Mapear", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. TOUCH CONTROLS & LAYOUT POSITION CALIBRATOR
                    item {
                        SettingsSectionHeader(title = "CONTROLES TÁCTILES Y POSICIÓN EN PANTALLA", icon = Icons.Default.Vibration)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Directional Control Style (Joystick vs D-Pad)
                                Text("Estilo de Control Direccional:", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isJoystick = touchConfig.dpadStyle.equals("JOYSTICK", ignoreCase = true)
                                    Button(
                                        onClick = { viewModel.updateTouchControls(touchConfig.copy(dpadStyle = "JOYSTICK")) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isJoystick) Color(0xFF005577) else GearSurfaceElevated
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (isJoystick) GearPrimary else GearBorder
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            "🕹️ Joystick 360°",
                                            color = if (isJoystick) GearPrimary else GearTextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isJoystick) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    Button(
                                        onClick = { viewModel.updateTouchControls(touchConfig.copy(dpadStyle = "CROSS")) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (!isJoystick) Color(0xFF005577) else GearSurfaceElevated
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (!isJoystick) GearPrimary else GearBorder
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            "🎮 Cruceta D-Pad",
                                            color = if (!isJoystick) GearPrimary else GearTextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (!isJoystick) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }

                                // Button to open full visual layout calibrator dialog
                                Button(
                                    onClick = { showLayoutCustomizerDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D3B4F)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("open_layout_calibrator_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Tune, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Abrir Calibrador Visual de Controles", color = GearPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Quick Ergonomic Presets Row
                                Text("Preajustes de Altura y Ergonomía:", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.applyTouchPresetErgonomic() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GearSurfaceElevated),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)
                                    ) {
                                        Text("Ergonómico", color = GearTextPrimary, fontSize = 10.sp)
                                    }

                                    Button(
                                        onClick = { viewModel.applyTouchPresetWide() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GearSurfaceElevated),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)
                                    ) {
                                        Text("Deck Amplio", color = GearTextPrimary, fontSize = 10.sp)
                                    }

                                    Button(
                                        onClick = { viewModel.applyTouchPresetCompact() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GearSurfaceElevated),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)
                                    ) {
                                        Text("Compacto", color = GearTextPrimary, fontSize = 10.sp)
                                    }
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Opacity Slider
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Opacidad de Botones en Pantalla:", color = GearTextPrimary, fontSize = 12.sp)
                                        Text("${(touchConfig.opacity * 100).toInt()}%", color = GearPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = touchConfig.opacity,
                                        onValueChange = { viewModel.updateTouchControls(touchConfig.copy(opacity = it)) },
                                        valueRange = 0.1f..1.0f,
                                        colors = SliderDefaults.colors(thumbColor = GearPrimary, activeTrackColor = GearPrimary)
                                    )
                                }

                                // Global Button Scale Slider
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Escala de Tamaño de Botones:", color = GearTextPrimary, fontSize = 12.sp)
                                        Text("${String.format(Locale.US, "%.2f", touchConfig.scale)}x", color = GearPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = touchConfig.scale,
                                        onValueChange = { viewModel.updateTouchControls(touchConfig.copy(scale = it, dpadScale = it, buttonsScale = it)) },
                                        valueRange = 0.6f..1.6f,
                                        colors = SliderDefaults.colors(thumbColor = GearPrimary, activeTrackColor = GearPrimary)
                                    )
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Haptic Feedback Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Respuesta Háptica al Tocar", color = GearTextPrimary, fontSize = 13.sp)
                                        Text("Vibración sutil al pulsar cada botón táctil", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = touchConfig.hapticFeedback,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(hapticFeedback = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                // Show Turbo Buttons Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Mostrar Botones Turbo (T1 / T2)", color = GearTextPrimary, fontSize = 13.sp)
                                        Text("Disparo continuo automático para shooters y acción", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = touchConfig.showTurboButtons,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(showTurboButtons = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                // Show Quick Save/Load Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Mostrar Botones Guardado Rápido", color = GearTextPrimary, fontSize = 13.sp)
                                        Text("Accesos directos Save / Load en la parte superior", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = touchConfig.showQuickSaveLoad,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(showQuickSaveLoad = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                // Reset to default button
                                OutlinedButton(
                                    onClick = { viewModel.resetTouchControlsToDefault() },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = GearTextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Restablecer Posición y Ajustes de Controles", color = GearTextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // TAB 1: 📁 RUTAS INDEPENDIENTES Y GUARDADO
                // ==========================================
                1 -> {
                    // STORAGE PATHS WITH SAF READ/WRITE PERMISSIONS
                    item {
                        SettingsSectionHeader(title = "RUTAS INDEPENDIENTES CON PERMISOS R/W", icon = Icons.Default.FolderOpen)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "Asigna rutas de carpetas independientes dando permisos permanentes de lectura y escritura en tu almacenamiento interno o tarjeta SD:",
                                    color = GearTextSecondary,
                                    fontSize = 11.sp
                                )

                                // ROMs Directory
                                StoragePathPickerCard(
                                    title = "Carpeta de Juegos / ROMs (.gg, .sms, .zip)",
                                    currentPath = storageConfig.romsDirectory,
                                    treeUriString = storageConfig.romsTreeUri,
                                    viewModel = viewModel,
                                    onPickDirectory = { romsTreeLauncher.launch(null) },
                                    onReset = { viewModel.clearStorageTreeUri(StoragePathType.ROMS) },
                                    accentColor = GearPrimary
                                )

                                // Saves Directory (Independent .sav / SRAM)
                                StoragePathPickerCard(
                                    title = "Partidas Guardadas SRAM (.sav) [Separada]",
                                    currentPath = storageConfig.savesDirectory,
                                    treeUriString = storageConfig.savesTreeUri,
                                    viewModel = viewModel,
                                    onPickDirectory = { savesTreeLauncher.launch(null) },
                                    onReset = { viewModel.clearStorageTreeUri(StoragePathType.SAVES) },
                                    accentColor = GearAccentGreen,
                                    helperText = "Compatible con la carpeta /RetroArch/saves"
                                )

                                // Savestates Directory (Independent .state*)
                                StoragePathPickerCard(
                                    title = "Estados de Guardado Rápido (.state) [Separada]",
                                    currentPath = storageConfig.saveStatesDirectory,
                                    treeUriString = storageConfig.saveStatesTreeUri,
                                    viewModel = viewModel,
                                    onPickDirectory = { statesTreeLauncher.launch(null) },
                                    onReset = { viewModel.clearStorageTreeUri(StoragePathType.SAVESTATES) },
                                    accentColor = GearTertiary,
                                    helperText = "Compatible con la carpeta /RetroArch/states"
                                )

                                // Cores Directory (.so)
                                StoragePathPickerCard(
                                    title = "Carpeta de Cores Libretro (.so)",
                                    currentPath = storageConfig.coresDirectory,
                                    treeUriString = storageConfig.coresTreeUri,
                                    viewModel = viewModel,
                                    onPickDirectory = { coresTreeLauncher.launch(null) },
                                    onReset = { viewModel.clearStorageTreeUri(StoragePathType.CORES) },
                                    accentColor = Color(0xFF38BDF8),
                                    helperText = "Escaneo automático de cores nativos de RetroArch"
                                )

                                // Backups Directory
                                StoragePathPickerCard(
                                    title = "Carpeta de Copias de Seguridad (.zip)",
                                    currentPath = storageConfig.backupsDirectory,
                                    treeUriString = storageConfig.backupsTreeUri,
                                    viewModel = viewModel,
                                    onPickDirectory = { backupsTreeLauncher.launch(null) },
                                    onReset = { viewModel.clearStorageTreeUri(StoragePathType.BACKUPS) },
                                    accentColor = GearSecondary
                                )

                                // Manual Edit Option
                                OutlinedButton(
                                    onClick = { showEditPathsDialog = true },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Ajustar Nombres de Carpetas Internas", color = GearTextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // AUTO SAVE & RESUME OPTIONS
                    item {
                        SettingsSectionHeader(title = "GUARDADO AUTOMÁTICO Y REANUDACIÓN", icon = Icons.Default.Save)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Auto-Guardar Estado al Salir", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            "Guarda automáticamente la partida en la ranura rápida al regresar al menú o cerrar el emulador",
                                            color = GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = touchConfig.autoSaveOnExit,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(autoSaveOnExit = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Preguntar al Iniciar si hay Partida", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            "Muestra un diálogo al iniciar el juego para elegir si reanudar el último savestate, cargar la batería SRAM o empezar de cero",
                                            color = GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = touchConfig.promptLoadSaveOnStart,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(promptLoadSaveOnStart = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }
                            }
                        }
                    }

                    // LOCAL BACKUPS (ZIP)
                    item {
                        SettingsSectionHeader(title = "COPIAS DE SEGURIDAD LOCALES (ZIP)", icon = Icons.Default.Backup)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Exporta tus partidas y estados en archivos ZIP comprimidos para almacenamiento externo.",
                                    color = GearTextSecondary,
                                    fontSize = 12.sp
                                )

                                Button(
                                    onClick = { viewModel.createBackup() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("create_backup_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Crear Copia de Seguridad Local Ahora", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                if (backupList.isNotEmpty()) {
                                    Text("Copias Existentes:", color = GearTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    backupList.forEach { file ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(GearSurfaceElevated)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(file.name, color = GearTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                                val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(file.lastModified()))
                                                Text("$dateStr • ${(file.length() / 1024)} KB", color = GearTextSecondary, fontSize = 10.sp)
                                            }

                                            Button(
                                                onClick = { backupToRestore = file },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B3D2B)),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("Restaurar", color = GearAccentGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CLOUD SYNC
                    item {
                        SettingsSectionHeader(title = "SINCRONIZACIÓN EN LA NUBE", icon = Icons.Default.CloudSync)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Sincronización Automática", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("Sube tus partidas guardadas automáticamente a la nube", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = syncStatus.isAutoSyncEnabled,
                                        onCheckedChange = { viewModel.cloudSyncManager.setAutoSyncEnabled(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                Text("Estado: ${syncStatus.syncLog}", color = GearTertiary, fontSize = 11.sp)
                                if (syncStatus.lastSyncTimestamp > 0) {
                                    val syncDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(syncStatus.lastSyncTimestamp))
                                    Text("Última sincronización: $syncDate", color = GearTextSecondary, fontSize = 10.sp)
                                }

                                Button(
                                    onClick = { viewModel.triggerSync() },
                                    enabled = !syncStatus.isSyncing,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF042738)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.CloudSync, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (syncStatus.isSyncing) "Sincronizando..." else "Forzar Sincronización Inmediata", color = GearPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // TAB 2: 📺 PANTALLA, VÍDEO Y SHADERS
                // ==========================================
                2 -> {
                    // COLOR PALETTE & LCD MATRIX PROFILES
                    item {
                        SettingsSectionHeader(title = "PERFIL DE COLOR Y MATRIZ DE PANTALLA", icon = Icons.Default.Tune)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Perfil de Corrección Cromática Game Gear:", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                val palettes = listOf(
                                    Triple("AUTHENTIC_GG_LCD", "LCD Game Gear Original (1990)", "Emula la respuesta cromática y curva de contraste del panel STN original"),
                                    Triple("VIBRANT_RGB", "RGB Saturado / Moderno", "Colores puros directos a 60 FPS con máxima intensidad de saturación"),
                                    Triple("WARM_NOSTALGIA", "Cálido Retro Nostalgia", "Tonos cálidos suaves ideales para sesiones prolongadas y confort visual")
                                )
                                palettes.forEach { (modeKey, title, desc) ->
                                    val isSelected = colorPaletteMode == modeKey
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF0F3B40) else GearSurfaceElevated)
                                            .clickable { viewModel.setColorPaletteMode(modeKey) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(title, color = if (isSelected) Color(0xFF00E5FF) else GearTextPrimary, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                            Text(desc, color = GearTextSecondary, fontSize = 10.sp)
                                        }
                                        if (isSelected) {
                                            Text("ACTIVO", color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SHADERS & RETRO FILTERS
                    item {
                        SettingsSectionHeader(title = "FILTROS DE VÍDEO Y SHADERS RETRO", icon = Icons.Default.Tune)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Selecciona el filtro de imagen:", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                ShaderFilter.values().forEach { filter ->
                                    val isSelected = shaderFilter == filter
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF0D3B4F) else GearSurfaceElevated)
                                            .clickable { viewModel.updateShaderFilter(filter) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(filter.label, color = if (isSelected) GearPrimary else GearTextPrimary, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                            val desc = when (filter) {
                                                ShaderFilter.NONE -> "Píxeles 100% nítidos sin desenfoque (Original)"
                                                ShaderFilter.HQ_SPRITE_SMOOTH -> "Filtro de suavizado inteligente para bordes y sprites HD"
                                                ShaderFilter.CRT_SCANLINES -> "Líneas de exploración simulando televisor clásico CRT"
                                                ShaderFilter.LCD_GRID -> "Rejilla de subpíxeles auténtica de Sega Game Gear"
                                                ShaderFilter.SMOOTH_BILINEAR -> "Suavizado bilineal continuo"
                                            }
                                            Text(desc, color = GearTextSecondary, fontSize = 10.sp)
                                        }
                                        if (isSelected) {
                                            Text("ACTIVO", color = GearPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SCALE MULTIPLIER & INTEGER RESOLUTION (1x, 2x, 3x, 4x, 5x, Auto)
                    item {
                        SettingsSectionHeader(title = "FACTOR DE ESCALADO Y RESOLUCIÓN (x1, x2, x3, x4, x5)", icon = Icons.Default.Speed)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Multiplicador de Calidad y Píxeles:", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                com.example.data.model.ScaleMultiplier.values().forEach { mult ->
                                    val isSelected = scaleMultiplier == mult
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF1E3A2F) else GearSurfaceElevated)
                                            .clickable { viewModel.updateScaleMultiplier(mult) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(mult.label, color = if (isSelected) Color(0xFF4ECCA3) else GearTextPrimary, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                            Text(mult.description, color = GearTextSecondary, fontSize = 10.sp)
                                        }
                                        if (isSelected) {
                                            Text("ACTIVO", color = Color(0xFF4ECCA3), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SCALE MODE & ASPECT RATIO
                    item {
                        SettingsSectionHeader(title = "RELACIÓN DE ASPECTO Y FORMATO", icon = Icons.Default.Speed)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Modo de Escala de la Imagen:", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                ScaleMode.values().forEach { mode ->
                                    val isSelected = scaleMode == mode
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF0D3B4F) else GearSurfaceElevated)
                                            .clickable { viewModel.updateScaleMode(mode) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(mode.label, color = if (isSelected) GearPrimary else GearTextPrimary, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        if (isSelected) {
                                            Text("ACTIVO", color = GearPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // RETRO BEZEL TOGGLE
                    item {
                        SettingsSectionHeader(title = "BISEL RETRO GAME GEAR", icon = Icons.Default.Gamepad)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Mostrar Bisel Oficial Game Gear", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("Marco exterior envolvente con textura y logotipo original", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = isBezelVisible,
                                        onCheckedChange = { viewModel.setBezelVisible(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }
                            }
                        }
                    }

                    // FPS & PERFORMANCE DEBUG OVERLAY
                    item {
                        SettingsSectionHeader(title = "DIAGNÓSTICO Y ELEMENTOS EN PANTALLA (HUD)", icon = Icons.Default.Speed)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Mostrar Contador de FPS", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            "Muestra el contador numérico de fotogramas por segundo en la esquina de la pantalla.",
                                            color = GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = touchConfig.showFpsOverlay,
                                        onCheckedChange = { viewModel.setShowFpsOverlay(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("HUD Flotante de Diagnóstico Detallado", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            "Muestra métricas detalladas: ms de render por fotograma, aceleración por hardware y origen de lanzamiento (ES-DE / Launcher).",
                                            color = GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = isDebugFpsOverlayVisible,
                                        onCheckedChange = { viewModel.toggleDebugFpsOverlay() },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF00E5FF))
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // TAB 3: ⚡ EMULADOR, CORES Y RENDIMIENTO
                // ==========================================
                3 -> {
                    // 1. GAME LAUNCH & SAVE STATE OPTIONS
                    item {
                        SettingsSectionHeader(title = "INICIO DE PARTIDA Y GUARDADO", icon = Icons.Default.Save)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Preguntar al Iniciar si Hay Partida Guardada", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            text = if (touchConfig.promptLoadSaveOnStart)
                                                "Al abrir un juego con partida o savestate, se preguntará si cargar la partida guardada, el savestate o empezar limpio."
                                            else
                                                "El juego iniciará directamente cargando la partida de batería por defecto.",
                                            color = if (touchConfig.promptLoadSaveOnStart) GearPrimary else GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = touchConfig.promptLoadSaveOnStart,
                                        onCheckedChange = { viewModel.updateTouchControls(touchConfig.copy(promptLoadSaveOnStart = it)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GearPrimary)
                                    )
                                }
                            }
                        }
                    }

                    // 2. REFRESH RATE & HIGH SPEED
                    item {
                        SettingsSectionHeader(title = "TASA DE REFRESCO & PANTALLAS DE ALTA VELOCIDAD", icon = Icons.Default.Speed)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Modo de Tasa de Refresco (Hz):", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)

                                RefreshRateMode.values().forEach { mode ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (refreshRate == mode) Color(0xFF0D3B4F) else GearSurfaceElevated)
                                            .clickable { viewModel.updateRefreshRateMode(mode) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(mode.label, color = if (refreshRate == mode) GearPrimary else GearTextPrimary, fontSize = 12.sp, fontWeight = if (refreshRate == mode) FontWeight.Bold else FontWeight.Normal)
                                        if (refreshRate == mode) {
                                            Text("ACTIVO", color = GearPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. FAST FORWARD SPEED MULTIPLIER
                    item {
                        SettingsSectionHeader(title = "VELOCIDAD Y AVANCE RÁPIDO", icon = Icons.Default.Speed)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Multiplicador de Avance Rápido (Turbo):", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val speeds = listOf(1.5f to "1.5x", 2.0f to "2.0x", 3.0f to "3.0x", 4.0f to "4.0x")
                                    speeds.forEach { (spd, label) ->
                                        val isSelected = speedMultiplier == spd
                                        Button(
                                            onClick = { viewModel.updateSpeedMultiplier(spd) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSelected) Color(0xFF005577) else GearSurfaceElevated
                                            ),
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                if (isSelected) GearPrimary else GearBorder
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(label, color = if (isSelected) GearPrimary else GearTextPrimary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. LIBRETRO NATIVE CORES (.SO)
                    item {
                        SettingsSectionHeader(title = "NÚCLEOS LIBRETRO & SOPORTE NATIVO .SO", icon = Icons.Default.Memory)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0C2433))
                                        .border(1.dp, GearPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(imageVector = Icons.Default.Speed, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                            Text("¿Qué se consigue con cores nativos .so?", color = GearPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        Text(
                                            "• Rendimiento C/C++ nativo directo a la CPU sin pausas de recolección de basura.\n" +
                                            "• Latencia de entrada de sub-milisegundos y tasa de 60/120 fps con menor consumo de batería.\n" +
                                            "• Compatibilidad con bibliotecas .so de RetroArch (Gearsystem, Genesis Plus GX, SMS Plus).",
                                            color = Color(0xFFBAE6FD),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Núcleo Seleccionado:", color = GearTextSecondary, fontSize = 11.sp)
                                        Text(activeCore.name, color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(activeCore.version, color = GearAccentGreen, fontSize = 11.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF1B3D2B))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("ACTIVO", color = GearAccentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text("Núcleos Disponibles:", color = GearTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                                availableCores.forEach { coreInfo ->
                                    val isSelected = coreInfo.id == activeCore.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF103044) else GearSurfaceElevated)
                                            .border(
                                                1.dp,
                                                if (isSelected) GearPrimary else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { viewModel.selectLibretroCore(coreInfo.id) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(coreInfo.name, color = if (isSelected) GearPrimary else GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                if (coreInfo.isBuiltIn) {
                                                    Text("(Integrado)", color = GearTertiary, fontSize = 10.sp)
                                                } else {
                                                    Text("(.so)", color = GearAccentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Text(coreInfo.description, color = GearTextSecondary, fontSize = 10.sp, maxLines = 1)
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (isSelected) {
                                                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(
                                                onClick = { showCoreInfoDialog = coreInfo },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Code, contentDescription = "Detalles", tint = GearTextSecondary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { nativeCorePickerLauncher.launch("*/*") },
                                    colors = ButtonDefaults.buttonColors(containerColor = GearSurfaceElevated),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("import_so_core_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Importar Archivo de Núcleo Nativo (.so)", color = GearPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 5. EMULATION LOG & LIVE PROCESS TELEMETRY
                    item {
                        SettingsSectionHeader(title = "REGISTRO Y PROCESOS DE EMULACIÓN (LOG & TELEMETRÍA)", icon = Icons.Default.Code)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Monitor de Procesos en Tiempo Real:", color = GearTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("$logCount entradas registradas | CPU Z80 @ 3.58MHz", color = GearTertiary, fontSize = 11.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF1B3D2B))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("EN VIVO", color = GearAccentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // LIVE HARDWARE & TRANSLATION TELEMETRY PANEL
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF04151F))
                                        .border(1.dp, Color(0xFF0F3042), RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // CPU Z80 Live Registers
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(GearPrimary))
                                            Text("CPU Z80:", color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "PC: 0x%04X | SP: 0x%04X | FPS: %.1f".format(cpuTelemetry.pc, cpuTelemetry.sp, cpuTelemetry.fps),
                                            color = GearAccentGreen,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "AF: %04X | BC: %04X | DE: %04X | HL: %04X | IX: %04X | IY: %04X".format(
                                            (cpuTelemetry.a shl 8) or cpuTelemetry.f, cpuTelemetry.bc, cpuTelemetry.de, cpuTelemetry.hl, cpuTelemetry.ix, cpuTelemetry.iy
                                        ),
                                        color = Color(0xFF80D8FF),
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )

                                    Divider(color = Color(0xFF0F3042), thickness = 0.5.dp)

                                    // VDP Video & PSG Audio Status
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(GearAccentGreen))
                                            Text("VDP & Video:", color = GearAccentGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "${vdpTelemetry.mode} (Línea: ${vdpTelemetry.activeScanline}/192)",
                                            color = GearTextPrimary,
                                            fontSize = 10.sp
                                        )
                                    }

                                    Divider(color = Color(0xFF0F3042), thickness = 0.5.dp)

                                    // Translation & OCR Telemetry
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFFD54F)))
                                            Text("Traducción OCR:", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = translationTelemetry.status,
                                            color = GearTextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (translationTelemetry.lastTranslatedText.isNotBlank()) {
                                        Text(
                                            text = "\"${translationTelemetry.lastTranslatedText}\" (${translationTelemetry.lastLatencyMs}ms)",
                                            color = Color(0xFFFFE082),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }

                                }

                                // CATEGORY FILTER CHIPS
                                Text("Filtrar Registros por Proceso:", color = GearTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val categories = listOf("TODOS", "CPU", "VDP", "TRADUCCIÓN", "ERRORES")
                                    categories.forEach { cat ->
                                        val isSelected = selectedLogCategory == cat
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) GearPrimary else Color(0xFF0A2230))
                                                .border(1.dp, if (isSelected) GearPrimary else Color(0xFF13364C), RoundedCornerShape(6.dp))
                                                .clickable { selectedLogCategory = cat }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = cat,
                                                color = if (isSelected) Color.Black else GearTextSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }

                                // LOG TERMINAL BOX
                                val filteredEntries = remember(logEntries, selectedLogCategory) {
                                    when (selectedLogCategory) {
                                        "TODOS" -> logEntries
                                        "CPU" -> logEntries.filter { it.category == "CPU" || it.category == "CORE" }
                                        "VDP" -> logEntries.filter { it.category == "VDP" }
                                        "TRADUCCIÓN" -> logEntries.filter { it.category == "TRADUCCIÓN" || it.category == "OCR" || it.category == "MLKIT" || it.category == "TRANSLATION" }
                                        "ERRORES" -> logEntries.filter { it.isError }
                                        else -> logEntries
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF030A0F))
                                        .border(1.dp, Color(0xFF0F2636), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    if (filteredEntries.isEmpty()) {
                                        Text("No hay eventos registrados en esta categoría aún...", color = GearTextSecondary, fontSize = 10.sp)
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            items(filteredEntries.size) { idx ->
                                                val entry = filteredEntries[idx]
                                                val catColor = when {
                                                    entry.isError -> Color(0xFFFF5252)
                                                    entry.category == "CPU" -> GearPrimary
                                                    entry.category == "VDP" -> GearAccentGreen
                                                    entry.category == "TRADUCCIÓN" || entry.category == "OCR" -> Color(0xFFFFD54F)
                                                    entry.category == "CORE" || entry.category == "ROM" -> Color(0xFF69F0AE)
                                                    else -> Color(0xFF90A4AE)
                                                }
                                                Row(modifier = Modifier.fillMaxWidth()) {
                                                    Text(
                                                        text = "[${entry.timestamp}] ",
                                                        color = Color(0xFF546E7A),
                                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                        fontSize = 9.sp
                                                    )
                                                    Text(
                                                        text = "[${entry.category}] ",
                                                        color = catColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                        fontSize = 9.sp
                                                    )
                                                    Text(
                                                        text = entry.message,
                                                        color = if (entry.isError) Color(0xFFFF8A80) else Color(0xFFCFD8DC),
                                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                        fontSize = 9.sp,
                                                        lineHeight = 12.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // ACTION BUTTONS
                                Button(
                                    onClick = {
                                        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                        exportLogLauncher.launch("gear_log_$timeStamp.log")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF042738)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("export_custom_log_button")
                                ) {
                                    Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Elegir Carpeta SAF y Guardar Log (.log)", color = GearPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val logText = viewModel.getFullLogText()
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(logText))
                                            viewModel.showOverlayMessage("Log completo copiado al portapapeles")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).testTag("copy_log_button")
                                    ) {
                                        Text("Copiar Log", color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.exportEmulationLogDefault() },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).testTag("save_local_log_button")
                                    ) {
                                        Text("Guardar Local", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.clearEmulationLogs() },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(0.8f).testTag("clear_log_button")
                                    ) {
                                        Text("Limpiar", color = Color(0xFFFF6B6B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 6. PERMANENT CONFIG FILE & RESET ALL
                    item {
                        SettingsSectionHeader(title = "ARCHIVO DE CONFIGURACIÓN PERMANENTE", icon = Icons.Default.Save)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("gear_config.json", color = GearPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Ubicación: almacenamiento persistente interno", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF1B3D2B))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("GUARDADO ACTIVO", color = GearAccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text(
                                    text = "Todos los ajustes (rutas, vídeo, audio, tasa de refresco, layout y escala de controles) se guardan automáticamente en este archivo para que no se pierdan al reiniciar la aplicación.",
                                    color = GearTextSecondary,
                                    fontSize = 11.sp
                                )

                                if (configLastSaved.isNotEmpty()) {
                                    Text("Último guardado: $configLastSaved", color = GearTertiary, fontSize = 10.sp)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.saveCurrentConfigPermanently() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).testTag("save_config_manually_button")
                                    ) {
                                        Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Guardar Ahora", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }

                                    Button(
                                        onClick = { exportConfigLauncher.launch("gear_config.json") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C2B3C)),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).testTag("export_config_button")
                                    ) {
                                        Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Exportar .json", color = GearPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showResetAllConfirmDialog = true },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("reset_all_settings_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Restore, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Restablecer Todos los Ajustes a Valores Predeterminados", color = Color(0xFFFF5252), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // TAB 4: 🌐 TRADUCCIÓN AL VUELO Y VOZ (AI)
                // ==========================================
                4 -> {
                    // 1. INSTANT ON-THE-FLY TRANSLATION
                    item {
                        SettingsSectionHeader(title = "TRADUCCIÓN AL VUELO INSTANTÁNEA (AI)", icon = Icons.Default.Translate)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                // Enable / Disable Translation Switch
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Traducción Instantánea de Pantalla", color = GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = "Captura y traduce al vuelo los textos en japonés e inglés del juego en pantalla.",
                                            color = GearTextSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Switch(
                                        checked = translationConfig.isEnabled,
                                        onCheckedChange = { viewModel.toggleTranslationEnabled() },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E5FF), checkedTrackColor = Color(0xFF0C384A)),
                                        modifier = Modifier.testTag("translation_enabled_switch")
                                    )
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Target Language Selector
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Idioma de Destino:", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    val languages = listOf(
                                        "es" to "Español",
                                        "en" to "English",
                                        "fr" to "Français",
                                        "de" to "Deutsch",
                                        "it" to "Italiano",
                                        "pt" to "Português",
                                        "ja" to "日本語"
                                    )
                                    androidx.compose.foundation.lazy.LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(languages.size) { idx ->
                                            val (code, name) = languages[idx]
                                            val isSelected = translationConfig.targetLanguage.equals(code, ignoreCase = true)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { viewModel.setTranslationTargetLanguage(code) },
                                                label = { Text(name, fontSize = 12.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color(0xFF0E3A4D),
                                                    selectedLabelColor = Color(0xFF00E5FF),
                                                    containerColor = GearSurfaceElevated,
                                                    labelColor = GearTextSecondary
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = if (isSelected) Color(0xFF00E5FF) else GearBorder
                                                )
                                            )
                                        }
                                    }
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Auto Translation Mode Toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Modo Automático Continuo", color = GearTextPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text(
                                            text = "Traduce automáticamente a intervalos regulares sin necesidad de pulsar el botón.",
                                            color = GearTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Switch(
                                        checked = translationConfig.autoTranslateOnTextChange,
                                        onCheckedChange = { viewModel.toggleAutoTranslate() },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E5FF), checkedTrackColor = Color(0xFF0C384A))
                                    )
                                }

                                if (translationConfig.autoTranslateOnTextChange) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Intervalo entre traducciones:", color = GearTextSecondary, fontSize = 11.5.sp)
                                            Text("${translationConfig.autoTranslateIntervalSeconds}s", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        Slider(
                                            value = translationConfig.autoTranslateIntervalSeconds.toFloat(),
                                            onValueChange = { viewModel.setAutoTranslateInterval(it.toInt()) },
                                            valueRange = 3f..15f,
                                            steps = 11,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFF00E5FF),
                                                activeTrackColor = Color(0xFF00E5FF),
                                                inactiveTrackColor = GearBorder
                                            )
                                        )
                                    }
                                }

                                Divider(color = GearBorder.copy(alpha = 0.5f))

                                // Show Original Text Switch
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Mostrar Texto Original Detectado", color = GearTextPrimary, fontSize = 13.sp)
                                        Text("Muestra los caracteres originales (japonés/kanji/inglés) extraídos de la pantalla.", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = translationConfig.showOriginalText,
                                        onCheckedChange = { viewModel.toggleShowOriginalText() },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E5FF), checkedTrackColor = Color(0xFF0C384A))
                                    )
                                }

                                // Pause Emulation During Translation
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text("Pausar Emulación al Traducir", color = GearTextPrimary, fontSize = 13.sp)
                                        Text("Congela la partida mientras se genera la traducción para no perderte el diálogo.", color = GearTextSecondary, fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = translationConfig.pauseEmulationDuringTranslation,
                                        onCheckedChange = { viewModel.togglePauseDuringTranslation() },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF00E5FF), checkedTrackColor = Color(0xFF0C384A))
                                    )
                                }
                            }
                        }
                    }

                    // 2. DOWNLOAD TRANSLATION MODELS (OFFLINE)
                    item {
                        SettingsSectionHeader(title = "MODELOS DE TRADUCCIÓN OFFLINE", icon = Icons.Default.CloudSync)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = GearSurfaceVariant),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Descarga de paquetes de traducción local para jugar y traducir sin conexión a internet.",
                                    color = GearTextSecondary,
                                    fontSize = 11.5.sp
                                )

                                Button(
                                    onClick = {
                                        viewModel.downloadTranslationAssets()
                                    },
                                    enabled = !isDownloadingAssets,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF00E5FF),
                                        contentColor = Color(0xFF002233),
                                        disabledContainerColor = Color(0xFF0D3B4F),
                                        disabledContentColor = Color(0xFF00E5FF).copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("download_translation_assets_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isDownloadingAssets) "Descargando Modelos de Traducción..." else "Descargar Modelos de Idioma Offline",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                        }
                    }

                    // 3. INFORMATION & TIPS CARD
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF091624)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "💡 Consejos de Uso y Compatibilidad:",
                                    color = Color(0xFF00E5FF),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "• En cualquier momento dentro del juego, pulsa el icono de traducir en la barra superior o en la barra rápida para traducir el fotograma actual.",
                                    color = GearTextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "• Ideal para RPGs y aventuras exclusivas japonesas de Sega Game Gear y Master System (Magic Knight Rayearth, Phantasy Star Gaiden, Shining Force CD/Gaiden, etc.).",
                                    color = GearTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Core Info Dialog
    if (showCoreInfoDialog != null) {
        val core = showCoreInfoDialog!!
        AlertDialog(
            onDismissRequest = { showCoreInfoDialog = null },
            title = { Text(core.name, color = GearPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(core.description, color = GearTextPrimary, fontSize = 12.sp)
                    Divider(color = GearBorder)
                    Text("Versión: ${core.version}", color = GearTextSecondary, fontSize = 11.sp)
                    Text("Arquitectura ABI: ${core.abiArchitecture}", color = GearAccentGreen, fontSize = 11.sp)
                    Text("Autor / Port: ${core.author}", color = GearTextSecondary, fontSize = 11.sp)
                    Text("Extensiones: ${core.supportedExtensions.joinToString(", ") { ".$it" }}", color = GearTertiary, fontSize = 11.sp)
                    if (core.filePath != null) {
                        Text("Ruta binario: ${core.filePath}", color = GearTextSecondary, fontSize = 10.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.selectLibretroCore(core.id)
                        showCoreInfoDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28))
                ) {
                    Text("Usar este Núcleo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCoreInfoDialog = null }) {
                    Text("Cerrar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant
        )
    }

    // Manual Storage Paths Edit Dialog
    if (showEditPathsDialog) {
        var romsPath by remember { mutableStateOf(storageConfig.romsDirectory) }
        var savesPath by remember { mutableStateOf(storageConfig.savesDirectory) }
        var statesPath by remember { mutableStateOf(storageConfig.saveStatesDirectory) }
        var backupsPath by remember { mutableStateOf(storageConfig.backupsDirectory) }
        var coresPath by remember { mutableStateOf(storageConfig.coresDirectory) }

        AlertDialog(
            onDismissRequest = { showEditPathsDialog = false },
            title = { Text("Configurar Carpetas Internas", color = GearPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nombres de carpetas base en el almacenamiento de la app:", color = GearTextSecondary, fontSize = 11.sp)

                    OutlinedTextField(
                        value = romsPath,
                        onValueChange = { romsPath = it },
                        label = { Text("Carpeta de ROMs") },
                        colors = outlinedFieldColors(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = savesPath,
                        onValueChange = { savesPath = it },
                        label = { Text("Carpeta de Partidas (.sav) [Separada]") },
                        colors = outlinedFieldColors(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = statesPath,
                        onValueChange = { statesPath = it },
                        label = { Text("Carpeta de Savestates (.state) [Separada]") },
                        colors = outlinedFieldColors(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = coresPath,
                        onValueChange = { coresPath = it },
                        label = { Text("Carpeta de Cores Libretro (.so)") },
                        colors = outlinedFieldColors(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = backupsPath,
                        onValueChange = { backupsPath = it },
                        label = { Text("Carpeta de Copias de Seguridad") },
                        colors = outlinedFieldColors(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateStoragePaths(
                            storageConfig.copy(
                                romsDirectory = romsPath.trim(),
                                savesDirectory = savesPath.trim(),
                                saveStatesDirectory = statesPath.trim(),
                                coresDirectory = coresPath.trim(),
                                backupsDirectory = backupsPath.trim()
                            )
                        )
                        showEditPathsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28))
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditPathsDialog = false }) {
                    Text("Cancelar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant
        )
    }

    // Restore Confirmation Dialog
    if (backupToRestore != null) {
        val target = backupToRestore!!
        AlertDialog(
            onDismissRequest = { backupToRestore = null },
            title = { Text("Restaurar Copia de Seguridad", color = GearAccentGreen, fontWeight = FontWeight.Bold) },
            text = { Text("¿Deseas restaurar todas las partidas y savestates desde \"${target.name}\"?", color = GearTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(target)
                        backupToRestore = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GearAccentGreen, contentColor = Color(0xFF052414))
                ) {
                    Text("Restaurar Ahora")
                }
            },
            dismissButton = {
                TextButton(onClick = { backupToRestore = null }) {
                    Text("Cancelar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant
        )
    }

    // Interactive Touch Layout Calibrator Dialog
    if (showLayoutCustomizerDialog) {
        TouchControlsCustomizerDialog(
            initialConfig = touchConfig,
            onApply = { newConfig ->
                viewModel.updateTouchControls(newConfig)
                showLayoutCustomizerDialog = false
            },
            onDismiss = { showLayoutCustomizerDialog = false }
        )
    }

    // Reset All Settings Confirmation Dialog
    if (showResetAllConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirmDialog = false },
            title = { Text("¿Restablecer Todos los Ajustes?", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Esta acción restablecerá todas las opciones de vídeo, shaders, audio, tasa de refresco, layout y posiciones de controles a sus valores de fábrica. Se sobrescribirá el archivo de configuración.",
                    color = GearTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllSettingsToDefault()
                        showResetAllConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252))
                ) {
                    Text("Restablecer Todo", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirmDialog = false }) {
                    Text("Cancelar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant
        )
    }

    // Interactive Gamepad Mapping Direct Overlay (Captures all hardware buttons without Window stealing focus)
    interactiveMappingAction?.let { action ->
        val friendlyName = when (action) {
            "DPAD_UP" -> "Cruceta Arriba (D-Pad UP)"
            "DPAD_DOWN" -> "Cruceta Abajo (D-Pad DOWN)"
            "DPAD_LEFT" -> "Cruceta Izquierda (D-Pad LEFT)"
            "DPAD_RIGHT" -> "Cruceta Derecha (D-Pad RIGHT)"
            "BUTTON_1" -> "Botón 1 (Acción 1)"
            "BUTTON_2" -> "Botón 2 (Acción 2)"
            "START" -> "Botón START"
            "TURBO_1" -> "Botón Turbo 1"
            "TURBO_2" -> "Botón Turbo 2"
            "TRANSLATE" -> "Traducir Pantalla (R2)"
            "FAST_FORWARD" -> "Avance Rápido (Fast-Forward)"
            "QUICK_SAVE" -> "Guardado Rápido (Quick Save)"
            "QUICK_LOAD" -> "Carga Rápida (Quick Load)"
            "MENU" -> "Menú de Emulador"
            else -> action
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) {},
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 480.dp)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GearSurfaceElevated),
                border = androidx.compose.foundation.BorderStroke(2.dp, GearPrimary)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Gamepad, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(24.dp))
                        Text("Mapear Botón Físico", color = GearTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "Pulsa en tu mando físico o consola el botón o palanca para:",
                        color = GearTextSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        color = Color(0xFF0C2433),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = friendlyName,
                            color = GearPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = GearAccentGreen,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Esperando pulsación física...",
                            color = GearAccentGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { viewModel.cancelInteractiveMapping() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF331111)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5555)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancelar Mapeo", color = Color(0xFFFF8888), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// Top-level Composable for Storage Path Picker
@Composable
fun StoragePathPickerCard(
    title: String,
    currentPath: String,
    treeUriString: String?,
    viewModel: EmulatorViewModel,
    onPickDirectory: () -> Unit,
    onReset: () -> Unit,
    accentColor: Color,
    helperText: String? = null
) {
    val hasCustomUri = !treeUriString.isNullOrBlank()
    val displayPath = if (hasCustomUri) {
        viewModel.storageManager.formatTreeUriDisplay(treeUriString)
    } else {
        "Almacenamiento de la App: $currentPath"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(GearSurfaceElevated)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            if (hasCustomUri) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1B3D2B))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("PERMISO R/W ACTIVO", color = GearAccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(
            text = displayPath,
            color = if (hasCustomUri) Color.White else GearTextSecondary,
            fontSize = 11.sp,
            maxLines = 2
        )

        if (helperText != null) {
            Text(helperText, color = GearTertiary, fontSize = 10.sp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPickDirectory,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C2B3C)),
                border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Elegir Ruta (Dar Permiso R/W)", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            if (hasCustomUri) {
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(imageVector = Icons.Default.Restore, contentDescription = "Restablecer", tint = GearTextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = GearTertiary, modifier = Modifier.size(16.dp))
        Text(
            text = title,
            color = GearTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GearPrimary,
    unfocusedBorderColor = GearBorder,
    focusedContainerColor = GearSurfaceElevated,
    unfocusedContainerColor = GearSurfaceElevated,
    focusedTextColor = GearTextPrimary,
    unfocusedTextColor = GearTextPrimary
)
