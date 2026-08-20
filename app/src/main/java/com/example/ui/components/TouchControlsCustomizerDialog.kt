package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TouchControlsConfig
import com.example.ui.theme.GearBorder
import com.example.ui.theme.GearPrimary
import com.example.ui.theme.GearSecondary
import com.example.ui.theme.GearSurfaceVariant
import com.example.ui.theme.GearTertiary
import com.example.ui.theme.GearTextPrimary
import com.example.ui.theme.GearTextSecondary

@Composable
fun TouchControlsCustomizerDialog(
    initialConfig: TouchControlsConfig,
    onApply: (TouchControlsConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var tempConfig by remember { mutableStateOf(initialConfig) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = GearPrimary)
                Text(
                    text = "Ajustar Posición de Controles",
                    color = GearTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Directional Control Style Selection (Joystick vs. D-Pad)
                item {
                    Text(
                        text = "TIPO DE CONTROL DIRECCIONAL:",
                        color = GearPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isJoystick = tempConfig.dpadStyle.equals("JOYSTICK", ignoreCase = true)
                        Button(
                            onClick = { tempConfig = tempConfig.copy(dpadStyle = "JOYSTICK") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isJoystick) Color(0xFF005577) else Color(0xFF141822)
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                if (isJoystick) GearPrimary else GearBorder
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🕹️ Joystick 360°", color = if (isJoystick) GearPrimary else GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Deslizamiento fluido", color = GearTextSecondary, fontSize = 9.sp)
                            }
                        }

                        Button(
                            onClick = { tempConfig = tempConfig.copy(dpadStyle = "CROSS") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isJoystick) Color(0xFF005577) else Color(0xFF141822)
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                if (!isJoystick) GearPrimary else GearBorder
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🎮 Cruceta D-Pad", color = if (!isJoystick) GearPrimary else GearTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Cruceta clásica", color = GearTextSecondary, fontSize = 9.sp)
                            }
                        }
                    }
                }

                // Cruceta / Joystick Position & Scale Section
                item {
                    Divider(color = GearBorder.copy(alpha = 0.5f))
                    Text(
                        text = if (tempConfig.dpadStyle.equals("JOYSTICK", ignoreCase = true)) "CALIBRACIÓN JOYSTICK ANALÓGICO:" else "CALIBRACIÓN CRUCETA DIRECCIONAL:",
                        color = GearPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Posición Horizontal X", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${tempConfig.dpadPortraitOffsetX.toInt()} dp", color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.dpadPortraitOffsetX,
                            onValueChange = { tempConfig = tempConfig.copy(dpadPortraitOffsetX = it) },
                            valueRange = -60f..60f,
                            colors = SliderDefaults.colors(thumbColor = GearPrimary, activeTrackColor = GearPrimary)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Posición Vertical Y", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${tempConfig.dpadPortraitOffsetY.toInt()} dp", color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.dpadPortraitOffsetY,
                            onValueChange = { tempConfig = tempConfig.copy(dpadPortraitOffsetY = it) },
                            valueRange = -50f..50f,
                            colors = SliderDefaults.colors(thumbColor = GearPrimary, activeTrackColor = GearPrimary)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tamaño / Escala D-Pad", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${(tempConfig.dpadScale * 100).toInt()}%", color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.dpadScale,
                            onValueChange = { tempConfig = tempConfig.copy(dpadScale = it) },
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = GearPrimary, activeTrackColor = GearPrimary)
                        )
                    }
                }

                // Action Buttons Section
                item {
                    Divider(color = GearBorder.copy(alpha = 0.5f))
                    Text(
                        text = "BOTONES DE ACCIÓN (1 Y 2):",
                        color = GearSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Posición Horizontal X", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${tempConfig.buttonsPortraitOffsetX.toInt()} dp", color = GearSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.buttonsPortraitOffsetX,
                            onValueChange = { tempConfig = tempConfig.copy(buttonsPortraitOffsetX = it) },
                            valueRange = -60f..60f,
                            colors = SliderDefaults.colors(thumbColor = GearSecondary, activeTrackColor = GearSecondary)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Posición Vertical Y", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${tempConfig.buttonsPortraitOffsetY.toInt()} dp", color = GearSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.buttonsPortraitOffsetY,
                            onValueChange = { tempConfig = tempConfig.copy(buttonsPortraitOffsetY = it) },
                            valueRange = -50f..50f,
                            colors = SliderDefaults.colors(thumbColor = GearSecondary, activeTrackColor = GearSecondary)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Tamaño / Escala Botones", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${(tempConfig.buttonsScale * 100).toInt()}%", color = GearSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.buttonsScale,
                            onValueChange = { tempConfig = tempConfig.copy(buttonsScale = it) },
                            valueRange = 0.7f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = GearSecondary, activeTrackColor = GearSecondary)
                        )
                    }
                }

                // Start Button & Deck Height Section
                item {
                    Divider(color = GearBorder.copy(alpha = 0.5f))
                    Text(
                        text = "START Y ALTURA DE MANDOS:",
                        color = GearTertiary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Posición Vertical START", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${tempConfig.startPortraitOffsetY.toInt()} dp", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.startPortraitOffsetY,
                            onValueChange = { tempConfig = tempConfig.copy(startPortraitOffsetY = it) },
                            valueRange = -40f..40f,
                            colors = SliderDefaults.colors(thumbColor = GearTertiary, activeTrackColor = GearTertiary)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Altura Panel de Mandos", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${tempConfig.deckHeightDp} dp", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.deckHeightDp.toFloat(),
                            onValueChange = { tempConfig = tempConfig.copy(deckHeightDp = it.toInt()) },
                            valueRange = 220f..360f,
                            colors = SliderDefaults.colors(thumbColor = GearTertiary, activeTrackColor = GearTertiary)
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Opacidad de Controles", color = GearTextPrimary, fontSize = 11.sp)
                            Text("${(tempConfig.opacity * 100).toInt()}%", color = GearTertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = tempConfig.opacity,
                            onValueChange = { tempConfig = tempConfig.copy(opacity = it) },
                            valueRange = 0.2f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = GearTertiary, activeTrackColor = GearTertiary)
                        )
                    }
                }

                // Turbo & Reset Buttons
                item {
                    Divider(color = GearBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mostrar Botones Turbo (1 & 2)", color = GearTextPrimary, fontSize = 12.sp)
                            Text("Ráfaga automática continua", color = GearTextSecondary, fontSize = 10.sp)
                        }
                        Switch(
                            checked = tempConfig.showTurboButtons,
                            onCheckedChange = { tempConfig = tempConfig.copy(showTurboButtons = it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = GearPrimary, checkedTrackColor = Color(0xFF0D3B4F))
                        )
                    }

                    OutlinedButton(
                        onClick = { tempConfig = TouchControlsConfig() },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text("Restablecer Posiciones Predeterminadas", color = GearTextSecondary, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(tempConfig) },
                colors = ButtonDefaults.buttonColors(containerColor = GearPrimary, contentColor = Color(0xFF041E28)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Guardar Cambios", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = GearTextSecondary)
            }
        },
        containerColor = GearSurfaceVariant,
        shape = RoundedCornerShape(16.dp)
    )
}
