package com.example

import android.app.Activity
import android.graphics.PixelFormat
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.config.ExternalLaunchConfig
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GearBackground
import com.example.ui.theme.GearPrimary
import com.example.ui.theme.GearSecondary
import com.example.ui.theme.GearSurfaceElevated
import com.example.ui.theme.GearSurfaceVariant
import com.example.ui.theme.GearTextPrimary
import com.example.ui.theme.GearTextSecondary
import com.example.ui.theme.GearTheme
import com.example.ui.viewmodel.EmulatorViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: EmulatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Window rendering optimizations for smooth 60FPS emulation
        try {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            )
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.setFormat(PixelFormat.RGBA_8888)
        } catch (e: Exception) {
            // Fallback gracefully
        }

        enableEdgeToEdge()
        viewModel.handleIncomingIntent(intent)
        setContent {
            GearTheme {
                MainApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingIntent(intent)
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseEmulation()
    }

    override fun onStop() {
        super.onStop()
        viewModel.pauseEmulation()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (viewModel.interactiveMappingAction.value != null) {
            viewModel.handleGamepadKeyEvent(event)
            return true
        }
        if (viewModel.handleGamepadKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (viewModel.interactiveMappingAction.value != null) {
            viewModel.handleGamepadMotionEvent(event)
            return true
        }
        if (viewModel.handleGamepadMotionEvent(event)) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }
}

enum class Screen {
    LIBRARY,
    GAME,
    SETTINGS
}

@Composable
fun MainApp(viewModel: EmulatorViewModel) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(Screen.LIBRARY) }
    var showExitDialog by remember { mutableStateOf(false) }
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()

    androidx.compose.runtime.LaunchedEffect(isRunning) {
        if (isRunning) {
            currentScreen = Screen.GAME
        }
    }

    // Back button routing across screens
    when (currentScreen) {
        Screen.GAME -> {
            BackHandler {
                viewModel.pauseEmulation()
                currentScreen = Screen.LIBRARY
            }
            GameScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.pauseEmulation()
                    currentScreen = Screen.LIBRARY
                },
                onNavigateToSettings = { currentScreen = Screen.SETTINGS },
                modifier = Modifier.fillMaxSize()
            )
        }
        Screen.SETTINGS -> {
            BackHandler {
                currentScreen = Screen.LIBRARY
            }
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { currentScreen = Screen.LIBRARY },
                modifier = Modifier.fillMaxSize()
            )
        }
        Screen.LIBRARY -> {
            BackHandler {
                if (searchQuery.isNotEmpty()) {
                    viewModel.searchQuery.value = ""
                } else {
                    showExitDialog = true
                }
            }
            LibraryScreen(
                viewModel = viewModel,
                onNavigateToGame = { currentScreen = Screen.GAME },
                onNavigateToSettings = { currentScreen = Screen.SETTINGS },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    // App Exit Confirmation Dialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = "Exit",
                    tint = GearSecondary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Salir del Emulador",
                    color = GearTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "¿Estás seguro de que deseas salir de la aplicación?",
                    color = GearTextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        viewModel.stopEmulation()
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GearSecondary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Salir", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitDialog = false }
                ) {
                    Text("Cancelar", color = GearTextSecondary)
                }
            },
            containerColor = GearSurfaceVariant,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

