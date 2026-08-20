package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScaleMode
import com.example.data.model.ShaderFilter
import com.example.ui.components.GameGearActionButtons
import com.example.ui.components.GameGearDPad
import com.example.ui.components.GameGearDirectionalControl
import com.example.ui.components.GameGearStartButton
import com.example.ui.components.QuickControlsBar
import com.example.ui.components.RetroGameCanvas
import com.example.ui.components.TouchControlsCustomizerDialog
import com.example.ui.components.TranslationOverlayCard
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: EmulatorViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRom by viewModel.activeRom.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    val currentFps by viewModel.currentFps.collectAsState()
    val speedMultiplier by viewModel.speedMultiplier.collectAsState()
    val isFastForward by viewModel.isFastForwardActive.collectAsState()
    val currentFrame by viewModel.currentFrame.collectAsState()
    val scaleMode by viewModel.scaleMode.collectAsState()
    val scaleMultiplier by viewModel.scaleMultiplier.collectAsState()
    val shaderFilter by viewModel.shaderFilter.collectAsState()
    val showBezel by viewModel.isBezelVisible.collectAsState()
    val touchConfig by viewModel.touchControlsConfig.collectAsState()
    val isGamepadConnected by viewModel.isGamepadConnected.collectAsState()
    val selectedSlot by viewModel.selectedSaveSlot.collectAsState()
    val saveStates by viewModel.activeRomSaveStates.collectAsState()
    val overlayMessage by viewModel.overlayMessage.collectAsState()
    val syncStatus by viewModel.cloudSyncManager.syncStatus.collectAsState()
    val isDebugFpsOverlayVisible by viewModel.isDebugFpsOverlayVisible.collectAsState()
    val frameRenderTimeMs by viewModel.frameRenderTimeMs.collectAsState()
    val isExternalLaunch by viewModel.isExternalLaunch.collectAsState()
    val externalLaunchSource by viewModel.externalLaunchSource.collectAsState()
    val activeRomConsoleMode by viewModel.activeRomConsoleMode.collectAsState()
    val interactiveMappingAction by viewModel.interactiveMappingAction.collectAsState()
    val colorPaletteMode by viewModel.colorPaletteMode.collectAsState()
    val translationConfig by viewModel.translationConfig.collectAsState()
    val liveTranslationResult by viewModel.liveTranslationResult.collectAsState()
    val isTranslating by viewModel.isTranslating.collectAsState()
    val isRealtimeTranslateActive by viewModel.isRealtimeTranslateActive.collectAsState()
    val liveTranslatedBlocks by viewModel.liveTranslatedBlocks.collectAsState()
    val cpuOverclockMultiplier by viewModel.cpuOverclockMultiplier.collectAsState()
    val disableSpriteLimit by viewModel.disableSpriteLimit.collectAsState()

    var showInGameMenu by remember { mutableStateOf(false) }
    var showLayoutCustomizerDialog by remember { mutableStateOf(false) }

    // Observe Android Lifecycle to auto-pause emulation on background
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        viewModel.onExitRequested = {
            onNavigateBack()
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE ||
                event == androidx.lifecycle.Lifecycle.Event.ON_STOP
            ) {
                viewModel.pauseEmulation()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.onExitRequested = null
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Intercept back button to open menu or return cleanly
    BackHandler {
        if (showInGameMenu) {
            showInGameMenu = false
        } else {
            showInGameMenu = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(GearBackground)
    ) {
        val isPortrait = maxHeight > maxWidth

        if (isPortrait) {
            // === VERTICAL / PORTRAIT LAYOUT ===
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Top Mini Bar (Title, FPS, Gamepad indicator, Menu)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.autoSaveAndExit { onNavigateBack() }
                            },
                            modifier = Modifier.size(32.dp).testTag("top_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = GearTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = activeRom?.title ?: "Sega Game Gear",
                            color = GearTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 160.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isGamepadConnected) {
                            Surface(
                                color = GearPrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "🎮 MANDO",
                                    color = GearPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (touchConfig.showFpsOverlay || isDebugFpsOverlayVisible) {
                            Text(
                                text = "${currentFps.toInt()} FPS",
                                color = if (currentFps >= 55f) GearAccentGreen else GearSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (translationConfig.isEnabled) {
                            IconButton(
                                onClick = { viewModel.triggerLiveTranslation() },
                                modifier = Modifier.size(32.dp).testTag("hud_translate_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = "Traducir en directo",
                                    tint = if (isTranslating) Color(0xFFFFD700) else Color(0xFF00E5FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { showInGameMenu = true },
                            modifier = Modifier.size(32.dp).testTag("top_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Menu",
                                tint = GearPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Top Game Canvas Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RetroGameCanvas(
                        framebuffer = currentFrame,
                        scaleMode = scaleMode,
                        scaleMultiplier = scaleMultiplier,
                        shaderFilter = shaderFilter,
                        showBezel = showBezel,
                        translatedBlocks = liveTranslatedBlocks,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom Controls Deck: Cleanly separated quick actions from D-Pad & Buttons
                val shouldHideTouchControls = isGamepadConnected && touchConfig.hideTouchOnGamepad
                if (!shouldHideTouchControls) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(touchConfig.deckHeightDp.dp)
                            .background(Color(0xFF0B0E14))
                            .border(1.dp, Color(0xFF1E2533), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        // Top Quick Toolbar: Centered at top of deck with safe clearance
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickControlsBar(
                                config = touchConfig,
                                onSpecialAction = { viewModel.onSpecialAction(it) },
                                onOpenMenu = { showInGameMenu = true },
                                showTranslateButton = translationConfig.isEnabled,
                                isTranslating = isTranslating || isRealtimeTranslateActive,
                                onTranslateClick = { viewModel.toggleRealtimeTranslate() }
                            )
                        }

                        // Main Gamepad Touch Area (D-Pad, Start, 1 & 2 Buttons)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            // D-Pad Left with customized position offset & scale
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(
                                        x = touchConfig.dpadPortraitOffsetX.dp,
                                        y = touchConfig.dpadPortraitOffsetY.dp
                                    )
                            ) {
                                GameGearDirectionalControl(
                                    style = touchConfig.dpadStyle,
                                    scale = touchConfig.scale * touchConfig.dpadScale,
                                    opacity = touchConfig.opacity,
                                    onDirection = { mask, pressed -> viewModel.onButtonPressed(mask, pressed) }
                                )
                            }

                            // Center START Button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = touchConfig.startPortraitOffsetY.dp)
                            ) {
                                GameGearStartButton(
                                    opacity = touchConfig.opacity,
                                    onPressed = { pressed -> viewModel.onButtonPressed(64, pressed) }
                                )
                            }

                            // Action Buttons Right with customized position offset & scale
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .offset(
                                        x = touchConfig.buttonsPortraitOffsetX.dp,
                                        y = touchConfig.buttonsPortraitOffsetY.dp
                                    )
                            ) {
                                GameGearActionButtons(
                                    scale = touchConfig.scale * touchConfig.buttonsScale,
                                    opacity = touchConfig.opacity,
                                    showTurbo = touchConfig.showTurboButtons,
                                    onButton1 = { pressed -> viewModel.onButtonPressed(16, pressed) },
                                    onButton2 = { pressed -> viewModel.onButtonPressed(32, pressed) },
                                    onTurbo1 = { viewModel.onSpecialAction("TURBO_1") },
                                    onTurbo2 = { viewModel.onSpecialAction("TURBO_2") }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // === HORIZONTAL / LANDSCAPE LAYOUT ===
            // 100% Physically centered display horizontally and vertically across any screen aspect ratio (Anbernic, handhelds, foldables, tablets)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Central Game Display (Centered on physical screen without asymmetric inset shifts)
                RetroGameCanvas(
                    framebuffer = currentFrame,
                    scaleMode = scaleMode,
                    scaleMultiplier = scaleMultiplier,
                    shaderFilter = shaderFilter,
                    showBezel = showBezel,
                    translatedBlocks = liveTranslatedBlocks,
                    modifier = Modifier.fillMaxSize()
                )

                // Overlaid Touch & HUD UI Layer with safe window insets
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    val showTouchInLandscape = !isGamepadConnected || !touchConfig.hideTouchOnGamepad

                    // Left Panel: Back button + D-Pad + Quick Controls (Floating over left margin)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(170.dp)
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.autoSaveAndExit { onNavigateBack() }
                            },
                            modifier = Modifier.align(Alignment.Start).size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = GearTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (showTouchInLandscape) {
                            GameGearDirectionalControl(
                                style = touchConfig.dpadStyle,
                                scale = touchConfig.scale * touchConfig.dpadScale * 0.95f,
                                opacity = touchConfig.opacity,
                                onDirection = { mask, pressed -> viewModel.onButtonPressed(mask, pressed) }
                            )

                            QuickControlsBar(
                                config = touchConfig,
                                onSpecialAction = { viewModel.onSpecialAction(it) },
                                onOpenMenu = { showInGameMenu = true },
                                showTranslateButton = translationConfig.isEnabled,
                                isTranslating = isTranslating || isRealtimeTranslateActive,
                                onTranslateClick = { viewModel.toggleRealtimeTranslate() }
                            )
                        } else {
                            Spacer(modifier = Modifier.size(1.dp))
                        }
                    }

                    // Right Panel: Top Menu/FPS + Blue Action Buttons 1 & 2 (Floating over right margin)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(170.dp)
                            .padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isGamepadConnected) {
                                Surface(
                                    color = GearPrimary.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "🎮",
                                        color = GearPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            if (touchConfig.showFpsOverlay || isDebugFpsOverlayVisible) {
                                Text(
                                    text = "${currentFps.toInt()} FPS",
                                    color = GearAccentGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (translationConfig.isEnabled) {
                                IconButton(
                                    onClick = { viewModel.toggleRealtimeTranslate() },
                                    modifier = Modifier.size(36.dp).testTag("landscape_hud_translate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = "Traducir en directo",
                                        tint = if (isRealtimeTranslateActive) Color(0xFF00E5FF) else if (isTranslating) Color(0xFFFFD700) else GearTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { showInGameMenu = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = "Menu",
                                    tint = GearPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (showTouchInLandscape) {
                            GameGearActionButtons(
                                scale = touchConfig.scale * touchConfig.buttonsScale * 0.95f,
                                opacity = touchConfig.opacity,
                                showTurbo = touchConfig.showTurboButtons,
                                onButton1 = { pressed -> viewModel.onButtonPressed(16, pressed) },
                                onButton2 = { pressed -> viewModel.onButtonPressed(32, pressed) },
                                onTurbo1 = { viewModel.onSpecialAction("TURBO_1") },
                                onTurbo2 = { viewModel.onSpecialAction("TURBO_2") }
                            )

                            GameGearStartButton(
                                opacity = touchConfig.opacity,
                                onPressed = { pressed -> viewModel.onButtonPressed(64, pressed) }
                            )
                        } else {
                            Spacer(modifier = Modifier.size(1.dp))
                        }
                    }
                }
            }
        }

        // Floating Lightweight Debug FPS & Performance HUD Overlay
        if (isDebugFpsOverlayVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xEE0B1320))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(if (currentFps >= 55f) GearAccentGreen else Color(0xFFFF5252))
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", currentFps)} FPS",
                            color = Color(0xFF00E5FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "(${String.format(Locale.US, "%.1f", 1000f / maxOf(currentFps, 1f))}ms)",
                            color = GearTextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = "Render: ${frameRenderTimeMs}ms • HW DMA",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp
                    )
                    Text(
                        text = "$activeRomConsoleMode",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp
                    )
                    Text(
                        text = "Origen: $externalLaunchSource",
                        color = if (isExternalLaunch) GearAccentGreen else Color(0xFF94A3B8),
                        fontSize = 9.5.sp
                    )
                }
            }
        }

        // Translation Overlay Card (Live translation result)
        TranslationOverlayCard(
            result = liveTranslationResult,
            config = translationConfig,
            onDismiss = { viewModel.dismissTranslation() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 44.dp, start = 16.dp, end = 16.dp)
        )

        // Temporary Overlay Toast Message
        AnimatedVisibility(
            visible = overlayMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        ) {
            overlayMessage?.let { msg ->
                Surface(
                    color = Color(0xEE141C2B),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    // Modal In-Game Settings & Management Menu
    if (showInGameMenu) {
        ModalBottomSheet(
            onDismissRequest = {
                viewModel.resumeEmulation()
                showInGameMenu = false
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = GearSurface,
            contentColor = GearTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Prominent Resume Button (Volver al juego)
                Button(
                    onClick = {
                        viewModel.resumeEmulation()
                        showInGameMenu = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GearPrimary,
                        contentColor = Color(0xFF041E28)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resume_game_top_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VOLVER AL JUEGO",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 0.5.sp
                    )
                }

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = activeRom?.title ?: "Sega Game Gear",
                            color = GearTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Menú de Partidas y Emulador",
                            color = GearTextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { viewModel.togglePause() },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(GearSurfaceElevated)
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Play/Pause",
                                tint = GearPrimary
                            )
                        }

                        IconButton(
                            onClick = { viewModel.resetGame() },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(GearSurfaceElevated)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset Game",
                                tint = GearSecondary
                            )
                        }
                    }
                }

                // Savestates Section
                Text(
                    text = "GUARDAR / CARGAR PARTIDAS (SLOTS 0-9)",
                    color = GearTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                // Save Slots Selector (0 to 9)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items((0..9).toList()) { slot ->
                        val savedState = saveStates.find { it.slotIndex == slot }
                        val isSelected = selectedSlot == slot

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFF143042) else GearSurfaceVariant
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                if (isSelected) GearPrimary else GearBorder
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .width(90.dp)
                                .clickable { viewModel.selectedSaveSlot.value = slot }
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Slot $slot",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) GearPrimary else GearTextPrimary
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                if (savedState?.previewImageBase64 != null) {
                                    val bmp = remember(savedState.previewImageBase64) {
                                        try {
                                            val bytes = Base64.decode(savedState.previewImageBase64, Base64.DEFAULT)
                                            val opts = BitmapFactory.Options().apply {
                                                inPreferredConfig = Bitmap.Config.RGB_565
                                            }
                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                                        } catch (e: Exception) { null }
                                    }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Slot $slot Preview",
                                            modifier = Modifier
                                                .size(76.dp, 60.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp, 60.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF090D16)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Vacío", color = Color(0xFF4A5568), fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Save & Load Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.saveState(selectedSlot)
                            showInGameMenu = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("dialog_save_state_button")
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar Slot $selectedSlot", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            viewModel.loadState(selectedSlot)
                            showInGameMenu = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GearSecondary, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("dialog_load_state_button")
                    ) {
                        Icon(imageVector = Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cargar Slot $selectedSlot", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Speed Multipliers
                Text(
                    text = "VELOCIDAD DE EMULACIÓN",
                    color = GearTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val speeds = listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)
                    items(speeds) { spd ->
                        FilterChip(
                            selected = speedMultiplier == spd,
                            onClick = { viewModel.setSpeed(spd) },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0D3B4F),
                                selectedLabelColor = GearPrimary,
                                containerColor = GearSurfaceVariant,
                                labelColor = GearTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = speedMultiplier == spd,
                                borderColor = if (speedMultiplier == spd) GearPrimary else GearBorder
                            )
                        )
                    }
                }

                // Performance & Overclocking (Eliminar ralentización con muchos sprites)
                Text(
                    text = "RENDIMIENTO Y OVERCLOCK (ANTI-RALENTIZACIÓN)",
                    color = GearTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                // CPU Overclock Chips
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Overclock CPU Z80 (Mejora FPS en caídas y muchos sprites)", color = GearTextSecondary, fontSize = 11.sp)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val overclockOptions = listOf(1.0f to "1.0x (Stock)", 1.5f to "1.5x (Rápido)", 2.0f to "2.0x (Sin Lag)", 3.0f to "3.0x (Ultra)")
                        items(overclockOptions) { (multiplier, label) ->
                            FilterChip(
                                selected = cpuOverclockMultiplier == multiplier,
                                onClick = { viewModel.setCpuOverclockMultiplier(multiplier) },
                                label = { Text(label, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF1B3D2B),
                                    selectedLabelColor = GearAccentGreen,
                                    containerColor = GearSurfaceVariant,
                                    labelColor = GearTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = cpuOverclockMultiplier == multiplier,
                                    borderColor = if (cpuOverclockMultiplier == multiplier) GearAccentGreen else GearBorder
                                )
                            )
                        }
                    }
                }

                // Remove Sprite Limit toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(GearSurfaceVariant)
                        .clickable { viewModel.toggleDisableSpriteLimit() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Eliminar Límite de 8 Sprites por Línea", color = GearTextPrimary, fontSize = 13.sp)
                        Text("Elimina parpadeos y ralentizaciones en escenas con muchos enemigos", color = GearTextSecondary, fontSize = 10.5.sp)
                    }
                    Text(
                        text = if (disableSpriteLimit) "ACTIVADO" else "ORIGINAL (8)",
                        color = if (disableSpriteLimit) GearAccentGreen else GearTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                // Video Filter & Shaders
                Text(
                    text = "FILTRO DE PANTALLA Y ESCALADO",
                    color = GearTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                // Color Palette Mode
                Text("Perfil de Color y Matriz", color = GearTextSecondary, fontSize = 11.5.sp)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val paletteModes = listOf(
                        "AUTHENTIC_GG_LCD" to "LCD Original GG",
                        "VIBRANT_RGB" to "RGB Vibrante",
                        "WARM_NOSTALGIA" to "Cálido Retro"
                    )
                    items(paletteModes) { (modeKey, label) ->
                        FilterChip(
                            selected = colorPaletteMode == modeKey,
                            onClick = { viewModel.setColorPaletteMode(modeKey) },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0F3B40),
                                selectedLabelColor = Color(0xFF00E5FF),
                                containerColor = GearSurfaceVariant,
                                labelColor = GearTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = colorPaletteMode == modeKey,
                                borderColor = if (colorPaletteMode == modeKey) Color(0xFF00E5FF) else GearBorder
                            )
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ShaderFilter.values()) { filter ->
                        FilterChip(
                            selected = shaderFilter == filter,
                            onClick = { viewModel.updateShaderFilter(filter) },
                            label = { Text(filter.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF0D3B4F),
                                selectedLabelColor = GearPrimary,
                                containerColor = GearSurfaceVariant,
                                labelColor = GearTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = shaderFilter == filter,
                                borderColor = if (shaderFilter == filter) GearPrimary else GearBorder
                            )
                        )
                    }
                }

                // Scaling Multiplier (x1, x2, x3, x4, x5, Auto)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(com.example.data.model.ScaleMultiplier.values()) { mult ->
                        FilterChip(
                            selected = scaleMultiplier == mult,
                            onClick = { viewModel.updateScaleMultiplier(mult) },
                            label = { Text(mult.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF1E3A2F),
                                selectedLabelColor = Color(0xFF4ECCA3),
                                containerColor = GearSurfaceVariant,
                                labelColor = GearTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = scaleMultiplier == mult,
                                borderColor = if (scaleMultiplier == mult) Color(0xFF4ECCA3) else GearBorder
                            )
                        )
                    }
                }

                // Scaling Mode
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ScaleMode.values()) { mode ->
                        FilterChip(
                            selected = scaleMode == mode,
                            onClick = { viewModel.updateScaleMode(mode) },
                            label = { Text(mode.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF381624),
                                selectedLabelColor = GearSecondary,
                                containerColor = GearSurfaceVariant,
                                labelColor = GearTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = scaleMode == mode,
                                borderColor = if (scaleMode == mode) GearSecondary else GearBorder
                            )
                        )
                    }
                }

                // Bezel Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(GearSurfaceVariant)
                        .clickable { viewModel.isBezelVisible.value = !showBezel }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Marco Game Gear Auténtico", color = GearTextPrimary, fontSize = 13.sp)
                    Text(if (showBezel) "ACTIVADO" else "DESACTIVADO", color = if (showBezel) GearPrimary else GearTextSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // Debug FPS & Performance HUD Overlay Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(GearSurfaceVariant)
                        .clickable { viewModel.toggleDebugFpsOverlay() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Superposición de FPS / Diagnóstico", color = GearTextPrimary, fontSize = 13.sp)
                        Text("Muestra FPS, tiempo de renderizado y origen del lanzador", color = GearTextSecondary, fontSize = 10.5.sp)
                    }
                    Text(
                        text = if (isDebugFpsOverlayVisible) "ACTIVADO" else "DESACTIVADO",
                        color = if (isDebugFpsOverlayVisible) Color(0xFF00E5FF) else GearTextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                // AI Live Translation & Screen Reader Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0D1B2A))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "TRADUCCIÓN AL VUELO Y VOZ (PREMIUM)",
                                color = Color(0xFF00E5FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        Button(
                            onClick = {
                                showInGameMenu = false
                                viewModel.resumeEmulation()
                                viewModel.triggerLiveTranslation()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF), contentColor = Color(0xFF002233)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = if (isTranslating) "Traduciendo..." else "Traducir Ahora",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Toggle Live Translation
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleTranslationEnabled() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Traducción instantánea de pantalla", color = GearTextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            Text("Detecta textos en japonés/inglés y traduce al español al instante", color = GearTextSecondary, fontSize = 10.sp)
                        }
                        Text(
                            text = if (translationConfig.isEnabled) "ACTIVADO" else "DESACTIVADO",
                            color = if (translationConfig.isEnabled) Color(0xFF00E5FF) else GearTextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }

                // Touch Controls Position & Scale Adjuster
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(GearSurfaceVariant)
                        .clickable {
                            showInGameMenu = false
                            showLayoutCustomizerDialog = true
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(18.dp))
                        Text("Ajustar Posición y Tamaño de Controles", color = GearTextPrimary, fontSize = 13.sp)
                    }
                    Text("MOVER", color = GearPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                // Exit & Return Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showInGameMenu = false
                            onNavigateToSettings()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ajustes", color = GearTextPrimary, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            viewModel.autoSaveAndExit {
                                showInGameMenu = false
                                onNavigateBack()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D121B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Salir al Menú", color = GearSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Bottom Volver al Juego Button
                Button(
                    onClick = {
                        viewModel.resumeEmulation()
                        showInGameMenu = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GearPrimary,
                        contentColor = Color(0xFF041E28)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("resume_game_bottom_button")
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("VOLVER AL JUEGO", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }

    // Touch Controls Customizer Dialog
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

    // Interactive Gamepad Mapping Overlay (Captures all hardware buttons without Window stealing focus)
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
