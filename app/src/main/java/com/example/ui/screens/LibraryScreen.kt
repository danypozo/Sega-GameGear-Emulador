package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LibraryViewMode
import com.example.data.model.RomEntity
import com.example.data.storage.StoragePathType
import com.example.ui.components.RomCoverThumbnail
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
fun LibraryScreen(
    viewModel: EmulatorViewModel,
    onNavigateToGame: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val roms by viewModel.romList.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val filter by viewModel.selectedFilter.collectAsState()
    val isScanning by viewModel.isScanningRoms.collectAsState()
    val storageConfig by viewModel.storagePathsConfig.collectAsState()
    val syncStatus by viewModel.cloudSyncManager.syncStatus.collectAsState()
    val connectedGamepad by viewModel.gamepadManager.connectedGamepadName.collectAsState()
    val viewMode by viewModel.libraryViewMode.collectAsState()
    val allSaveStates by viewModel.allSaveStates.collectAsState()
    val touchConfig by viewModel.touchControlsConfig.collectAsState()

    var romToDelete by remember { mutableStateOf<RomEntity?>(null) }
    var selectedRomDetails by remember { mutableStateOf<RomEntity?>(null) }
    var pendingLaunchRom by remember { mutableStateOf<RomEntity?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }

    // SAF directory picker launcher for ROMs folder
    val romsTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setStorageTreeUri(StoragePathType.ROMS, uri)
        }
    }

    val handlePlayRequest: (RomEntity) -> Unit = { rom ->
        if (touchConfig.promptLoadSaveOnStart && viewModel.hasSavedGameData(rom)) {
            pendingLaunchRom = rom
        } else {
            viewModel.playRom(rom)
            onNavigateToGame()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(GearBackground)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // === HORIZONTAL / LANDSCAPE MODE: Menus in the LEFT Sidebar ===
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Navigation Sidebar
                Column(
                    modifier = Modifier
                        .width(76.dp)
                        .fillMaxHeight()
                        .background(GearSurface)
                        .border(1.dp, GearBorder)
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. Search Magnifying Glass
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (query.isNotEmpty()) GearPrimary.copy(alpha = 0.25f) else GearSurfaceElevated)
                                .border(1.dp, if (query.isNotEmpty()) GearPrimary else Color.Transparent, RoundedCornerShape(12.dp))
                                .testTag("search_dialog_trigger_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar juego",
                                tint = if (query.isNotEmpty()) GearPrimary else GearTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // 2. View Mode Toggle (Grid / List)
                        IconButton(
                            onClick = {
                                val next = if (viewMode == LibraryViewMode.GRID) LibraryViewMode.LIST else LibraryViewMode.GRID
                                viewModel.updateLibraryViewMode(next)
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GearSurfaceElevated)
                                .testTag("toggle_view_mode_button")
                        ) {
                            Icon(
                                imageVector = if (viewMode == LibraryViewMode.GRID) Icons.Default.ViewList else Icons.Default.GridView,
                                contentDescription = "Cambiar vista",
                                tint = GearPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // 3. Scan ROMs / Reload Folder Button
                        IconButton(
                            onClick = { viewModel.scanRomsFolder() },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GearSurfaceElevated)
                                .testTag("scan_roms_button")
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = GearPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Escanear ROMs",
                                    tint = GearSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Bottom Settings Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GearSurfaceElevated)
                                .testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Ajustes",
                                tint = GearTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Right Content Area: Game Grid / List
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (roms.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = GearPrimary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = if (query.isNotEmpty()) "No se encontraron juegos con '$query'" else "Biblioteca de Juegos Vacía",
                                    color = GearTextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (query.isNotEmpty())
                                        "Intenta buscar con otro término."
                                    else
                                        "Selecciona la carpeta donde guardas tus ROMs (.gg, .sms, .zip, .7z) para cargarlas automáticamente.",
                                    color = GearTextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Button(
                                        onClick = { romsTreeLauncher.launch(null) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GearPrimary,
                                            contentColor = Color(0xFF041E28)
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Elegir Carpeta", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.scanRomsFolder() },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Escanear", color = GearPrimary)
                                    }
                                }
                            }
                        }
                    } else {
                        if (viewMode == LibraryViewMode.GRID) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 145.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(roms, key = { it.id }) { rom ->
                                    val latestState = allSaveStates.find { it.romId == rom.id && it.previewImageBase64 != null }
                                    RomGridItemCard(
                                        rom = rom,
                                        latestSaveStateBase64 = latestState?.previewImageBase64,
                                        onPlay = { handlePlayRequest(rom) },
                                        onToggleFavorite = { viewModel.toggleFavorite(rom) },
                                        onShowDetails = { selectedRomDetails = rom },
                                        onDelete = { romToDelete = rom }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(roms, key = { it.id }) { rom ->
                                    val latestState = allSaveStates.find { it.romId == rom.id && it.previewImageBase64 != null }
                                    RomListItemCard(
                                        rom = rom,
                                        latestSaveStateBase64 = latestState?.previewImageBase64,
                                        onPlay = { handlePlayRequest(rom) },
                                        onToggleFavorite = { viewModel.toggleFavorite(rom) },
                                        onShowDetails = { selectedRomDetails = rom },
                                        onDelete = { romToDelete = rom }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // === VERTICAL / PORTRAIT MODE: Clean Top Bar with Magnifying Glass ===
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GearSurface)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Filter chips row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        val filters = listOf(
                            "ALL" to "Todos",
                            "FAVORITES" to "★ Fav",
                            "GG" to "GG",
                            "SMS" to "SMS"
                        )
                        items(filters) { (key, label) ->
                            FilterChip(
                                selected = filter == key,
                                onClick = { viewModel.selectedFilter.value = key },
                                label = { Text(label, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF0D3B4F),
                                    selectedLabelColor = GearPrimary,
                                    containerColor = GearSurfaceVariant,
                                    labelColor = GearTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = filter == key,
                                    borderColor = if (filter == key) GearPrimary else GearBorder
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Search Magnifying Glass
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier.size(38.dp).testTag("portrait_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar juego",
                                tint = if (query.isNotEmpty()) GearPrimary else GearTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // View Mode Toggle
                        IconButton(
                            onClick = {
                                val next = if (viewMode == LibraryViewMode.GRID) LibraryViewMode.LIST else LibraryViewMode.GRID
                                viewModel.updateLibraryViewMode(next)
                            },
                            modifier = Modifier.size(38.dp).testTag("toggle_view_mode_button")
                        ) {
                            Icon(
                                imageVector = if (viewMode == LibraryViewMode.GRID) Icons.Default.ViewList else Icons.Default.GridView,
                                contentDescription = "Cambiar vista",
                                tint = GearPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Settings
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier.size(38.dp).testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Ajustes",
                                tint = GearTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Main Content Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (roms.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = GearPrimary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = if (query.isNotEmpty()) "No se encontraron juegos con '$query'" else "Biblioteca de Juegos Vacía",
                                    color = GearTextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (query.isNotEmpty())
                                        "Intenta buscar con otro término de búsqueda."
                                    else
                                        "Selecciona la carpeta donde guardas tus ROMs (.gg, .sms, .zip, .7z) para cargarlas automáticamente.",
                                    color = GearTextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Button(
                                        onClick = { romsTreeLauncher.launch(null) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GearPrimary,
                                            contentColor = Color(0xFF041E28)
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Elegir Carpeta", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.scanRomsFolder() },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Escanear", color = GearPrimary)
                                    }
                                }
                            }
                        }
                    } else {
                        if (viewMode == LibraryViewMode.GRID) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 145.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(roms, key = { it.id }) { rom ->
                                    val latestState = allSaveStates.find { it.romId == rom.id && it.previewImageBase64 != null }
                                    RomGridItemCard(
                                        rom = rom,
                                        latestSaveStateBase64 = latestState?.previewImageBase64,
                                        onPlay = { handlePlayRequest(rom) },
                                        onToggleFavorite = { viewModel.toggleFavorite(rom) },
                                        onShowDetails = { selectedRomDetails = rom },
                                        onDelete = { romToDelete = rom }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(roms, key = { it.id }) { rom ->
                                    val latestState = allSaveStates.find { it.romId == rom.id && it.previewImageBase64 != null }
                                    RomListItemCard(
                                        rom = rom,
                                        latestSaveStateBase64 = latestState?.previewImageBase64,
                                        onPlay = { handlePlayRequest(rom) },
                                        onToggleFavorite = { viewModel.toggleFavorite(rom) },
                                        onShowDetails = { selectedRomDetails = rom },
                                        onDelete = { romToDelete = rom }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // === SEARCH MODAL DIALOG (Ventana emergente para buscar juego) ===
    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            containerColor = GearSurface,
            titleContentColor = GearPrimary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = GearPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text("Buscar Juegos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.searchQuery.value = it },
                        placeholder = { Text("Escribe el título del juego...", color = GearTextSecondary) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = GearPrimary)
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                Text(
                                    text = "Borrar",
                                    color = GearSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable { viewModel.searchQuery.value = "" }
                                        .padding(end = 12.dp)
                                )
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GearPrimary,
                            unfocusedBorderColor = GearBorder,
                            focusedContainerColor = GearSurfaceVariant,
                            unfocusedContainerColor = GearSurfaceVariant,
                            focusedTextColor = GearTextPrimary,
                            unfocusedTextColor = GearTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_dialog_input")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filters = listOf(
                            "ALL" to "Todos",
                            "FAVORITES" to "★ Favoritos",
                            "GG" to "Game Gear",
                            "SMS" to "Master System"
                        )
                        items(filters) { (key, label) ->
                            FilterChip(
                                selected = filter == key,
                                onClick = { viewModel.selectedFilter.value = key },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF0D3B4F),
                                    selectedLabelColor = GearPrimary,
                                    containerColor = GearSurfaceVariant,
                                    labelColor = GearTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = filter == key,
                                    borderColor = if (filter == key) GearPrimary else GearBorder
                                )
                            )
                        }
                    }

                    Text(
                        text = "${roms.size} juego(s) encontrado(s)",
                        color = GearTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSearchDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GearPrimary,
                        contentColor = Color(0xFF041E28)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Ver Resultados", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { viewModel.searchQuery.value = "" }) {
                        Text("Limpiar", color = GearSecondary)
                    }
                }
            }
        )
    }

    // Save State Prompt Dialog on Start
    if (pendingLaunchRom != null) {
        val rom = pendingLaunchRom!!
        val romStates = allSaveStates.filter { it.romId == rom.id }.sortedByDescending { it.timestamp }
        val latestState = romStates.firstOrNull()
        val hasSram = viewModel.storageManager.hasBatterySave(rom.id)

        AlertDialog(
            onDismissRequest = { pendingLaunchRom = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = GearPrimary, modifier = Modifier.size(22.dp))
                    Text("Iniciar Partida Guardada", color = GearPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Se han detectado datos de guardado para \"${rom.title}\". ¿Cómo deseas iniciar?", color = GearTextPrimary, fontSize = 13.sp)

                    // Option 1: Load Savestate (if exists)
                    if (latestState != null) {
                        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(latestState.timestamp))
                        Button(
                            onClick = {
                                viewModel.playRomWithOptions(rom, loadStateSlot = latestState.slotIndex, cleanStart = false)
                                pendingLaunchRom = null
                                onNavigateToGame()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C384F)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearPrimary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalAlignment = Alignment.Start) {
                                Text("⚡ Cargar Último Savestate (Slot ${latestState.slotIndex})", color = GearPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Guardado el $dateStr", color = Color(0xFFBAE6FD), fontSize = 10.sp)
                            }
                        }
                    }

                    // Option 2: Load SRAM Battery save (if exists)
                    if (hasSram) {
                        Button(
                            onClick = {
                                viewModel.playRomWithOptions(rom, loadStateSlot = null, cleanStart = false)
                                pendingLaunchRom = null
                                onNavigateToGame()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF143324)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GearAccentGreen),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalAlignment = Alignment.Start) {
                                Text("💾 Cargar Partida de Batería SRAM (.sav)", color = GearAccentGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Guarda interna clásica del cartucho", color = Color(0xFFA7F3D0), fontSize = 10.sp)
                            }
                        }
                    }

                    // Option 3: Clean Start / New Game
                    OutlinedButton(
                        onClick = {
                            viewModel.playRomWithOptions(rom, loadStateSlot = null, cleanStart = true)
                            pendingLaunchRom = null
                            onNavigateToGame()
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GearBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalAlignment = Alignment.Start) {
                            Text("✨ Iniciar Partida Limpia / Desde el Principio", color = GearTextPrimary, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                            Text("Arranca el juego desde la pantalla de título", color = GearTextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingLaunchRom = null }) {
                    Text("Cancelar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant
        )
    }

    // Delete Confirmation Dialog
    if (romToDelete != null) {
        val target = romToDelete!!
        AlertDialog(
            onDismissRequest = { romToDelete = null },
            title = { Text("Eliminar ROM", color = GearTextPrimary) },
            text = { Text("¿Deseas eliminar \"${target.title}\" y sus savestates asociados?", color = GearTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRom(target)
                        romToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GearSecondary)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { romToDelete = null }) {
                    Text("Cancelar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant
        )
    }

    // Enhanced ROM Details Dialog with Cover Art and Detailed Stats
    if (selectedRomDetails != null) {
        val details = selectedRomDetails!!
        val isGg = details.genre.contains("Game Gear", ignoreCase = true) ||
                details.filePath.endsWith(".gg", ignoreCase = true) ||
                (details.uriString?.endsWith(".gg", ignoreCase = true) == true)
        val relatedStates = allSaveStates.filter { it.romId == details.id }
        val latestStateBase64 = relatedStates.firstOrNull { it.previewImageBase64 != null }?.previewImageBase64
        val hasSram = viewModel.hasSavedGameData(details)

        AlertDialog(
            onDismissRequest = { selectedRomDetails = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = details.title,
                        color = GearPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.toggleFavorite(details) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (details.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Favorito",
                            tint = if (details.isFavorite) Color(0xFFFFB800) else GearTextSecondary
                        )
                    }
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 1. BoxArt / Cover Thumbnail
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, GearSurfaceVariant, RoundedCornerShape(10.dp))
                    ) {
                        RomCoverThumbnail(
                            rom = details,
                            latestSaveStateBase64 = latestStateBase64,
                            showTitleOverlayInFallback = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // 2. System & Format Badge Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isGg) Color(0xFF005A9C) else Color(0xFF8B0000),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isGg) "SEGA GAME GEAR" else "SEGA MASTER SYSTEM",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val ext = when {
                            details.filePath.isNotEmpty() -> details.filePath.substringAfterLast('.', "").uppercase()
                            details.uriString != null -> details.uriString!!.substringAfterLast('.', "").substringBefore('?').substringBefore('%').uppercase()
                            else -> if (isGg) "GG" else "SMS"
                        }
                        if (ext.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .background(GearSurfaceVariant, RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = ".$ext",
                                    color = GearPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 3. Technical ROM Info Table
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A1017), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        if (details.fileSize > 0) {
                            val sizeKb = details.fileSize / 1024
                            val sizeText = if (sizeKb > 1024)
                                String.format(Locale.US, "%.2f MB (%d bytes)", sizeKb / 1024f, details.fileSize)
                            else
                                "$sizeKb KB (${details.fileSize} bytes)"
                            RomDetailInfoRow("Tamaño", sizeText)
                        }

                        if (details.crc32.isNotEmpty()) {
                            RomDetailInfoRow("CRC32", details.crc32.uppercase())
                        }

                        val stateInfo = if (relatedStates.isNotEmpty()) {
                            "${relatedStates.size} ranura(s) guardada(s)"
                        } else {
                            "Sin savestates guardados"
                        }
                        RomDetailInfoRow("Savestates", stateInfo)

                        RomDetailInfoRow("Memoria SRAM", if (hasSram) "Batería guardada (.sav)" else "Sin archivo .sav")

                        val lastPlayedText = if (details.lastPlayedTimestamp > 0) {
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(details.lastPlayedTimestamp))
                        } else {
                            "No jugado todavía"
                        }
                        RomDetailInfoRow("Última partida", lastPlayedText)

                        val pathDisplay = if (details.filePath.isNotEmpty()) details.filePath else (details.uriString ?: "")
                        if (pathDisplay.isNotEmpty()) {
                            RomDetailInfoRow("Ubicación", pathDisplay, isSmall = true)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toPlay = details
                        selectedRomDetails = null
                        handlePlayRequest(toPlay)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jugar Ahora", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRomDetails = null }) {
                    Text("Cerrar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurface
        )
    }
}

@Composable
private fun RomDetailInfoRow(label: String, value: String, isSmall: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            color = GearTextSecondary,
            fontSize = if (isSmall) 10.sp else 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.widthIn(min = 75.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            color = GearTextPrimary,
            fontSize = if (isSmall) 10.sp else 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Grid View Card: Displays large cover art / thumbnail at the top with game details below.
 * Supports D-Pad focus highlighting for Anbernic / handheld consoles.
 */
@Composable
private fun RomGridItemCard(
    rom: RomEntity,
    latestSaveStateBase64: String?,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowDetails: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val isGg = rom.genre.contains("Game Gear", ignoreCase = true) ||
            rom.filePath.endsWith(".gg", ignoreCase = true) ||
            (rom.uriString?.endsWith(".gg", ignoreCase = true) == true)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) Color(0xFF0F384F) else GearSurfaceVariant)
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) GearPrimary else GearBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onPlay() }
            .testTag("rom_grid_card_${rom.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Boxart / Cover Thumbnail Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
            ) {
                RomCoverThumbnail(
                    rom = rom,
                    latestSaveStateBase64 = latestSaveStateBase64,
                    showTitleOverlayInFallback = false,
                    modifier = Modifier.fillMaxSize()
                )

                // Top Floating Badges (System & Favorite)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isGg) Color(0xDD00384D) else Color(0xDD4A1028))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isGg) "GG" else "SMS",
                            color = if (isGg) GearPrimary else GearSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA0B0E14))
                    ) {
                        Icon(
                            imageVector = if (rom.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (rom.isFavorite) GearTertiary else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Info & Quick Play Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rom.title,
                        color = if (isFocused) GearPrimary else GearTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGg) "Game Gear" else "Master System",
                        color = GearTextSecondary,
                        fontSize = 10.sp
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = GearTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(GearSurfaceElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Jugar", color = GearPrimary, fontWeight = FontWeight.Bold) },
                            onClick = {
                                menuExpanded = false
                                onPlay()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ver detalles", color = GearTextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onShowDetails()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = GearSecondary) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * List View Card: Displays thumbnail on the left and full game information on the right.
 * Supports D-Pad focus highlighting for Anbernic / handheld consoles.
 */
@Composable
private fun RomListItemCard(
    rom: RomEntity,
    latestSaveStateBase64: String?,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowDetails: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val isGg = rom.genre.contains("Game Gear", ignoreCase = true) ||
            rom.filePath.endsWith(".gg", ignoreCase = true) ||
            (rom.uriString?.endsWith(".gg", ignoreCase = true) == true)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) Color(0xFF0F384F) else GearSurfaceVariant)
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) GearPrimary else GearBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onPlay() }
            .padding(12.dp)
            .testTag("rom_card_${rom.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Cover Art / Thumbnail
                RomCoverThumbnail(
                    rom = rom,
                    latestSaveStateBase64 = latestSaveStateBase64,
                    showTitleOverlayInFallback = false,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                Column {
                    Text(
                        text = rom.title,
                        color = if (isFocused) GearPrimary else GearTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isGg) Color(0xFF00384D) else Color(0xFF4A1028))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (isGg) "GAME GEAR" else "MASTER SYSTEM",
                                color = if (isGg) GearPrimary else GearSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (rom.fileSize > 0) {
                            val sizeKb = rom.fileSize / 1024
                            val sizeText = if (sizeKb > 1024) String.format(Locale.US, "%.1f MB", sizeKb / 1024f) else "$sizeKb KB"
                            Text(
                                text = sizeText,
                                color = GearTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Actions (Star favorite, Play, Options Menu)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (rom.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (rom.isFavorite) GearTertiary else GearTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GearPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color(0xFF041E28),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = GearTextSecondary
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(GearSurfaceElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Ver detalles", color = GearTextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onShowDetails()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar de la lista", color = GearSecondary) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GearPrimaryContainerColor(): Color = Color(0xFF0D3B4F)
