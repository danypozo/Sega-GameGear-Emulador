package com.example.ui.components

import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TouchControlsConfig
import com.example.ui.theme.GearAccentGreen
import com.example.ui.theme.GearPrimary
import com.example.ui.theme.GearSecondary
import com.example.ui.theme.GearTertiary
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun QuickControlsBar(
    config: TouchControlsConfig,
    onSpecialAction: (action: String) -> Unit,
    onOpenMenu: () -> Unit,
    showTranslateButton: Boolean = false,
    isTranslating: Boolean = false,
    onTranslateClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xEE141822))
            .border(1.dp, Color(0xFF2A3242), RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showTranslateButton && onTranslateClick != null) {
            IconButton(
                onClick = onTranslateClick,
                modifier = Modifier.size(36.dp).testTag("quick_translate_button")
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Translate,
                    contentDescription = "Traducir en directo",
                    tint = if (isTranslating) Color(0xFFFFD700) else Color(0xFF00E5FF),
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (config.showFastForwardButton) {
            IconButton(
                onClick = { onSpecialAction("FAST_FORWARD_DOWN") },
                modifier = Modifier.size(36.dp).testTag("fast_forward_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = "Fast Forward",
                    tint = GearPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (config.showQuickSaveLoad) {
            IconButton(
                onClick = { onSpecialAction("QUICK_SAVE") },
                modifier = Modifier.size(36.dp).testTag("quick_save_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = "Quick Save",
                    tint = GearTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = { onSpecialAction("QUICK_LOAD") },
                modifier = Modifier.size(36.dp).testTag("quick_load_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Upload,
                    contentDescription = "Quick Load",
                    tint = GearSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier.size(36.dp).testTag("in_game_menu_button")
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Menu",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Universal Directional Controller (Switches between Joystick and Sliding D-Pad Cross)
 */
@Composable
fun GameGearDirectionalControl(
    style: String = "JOYSTICK",
    scale: Float = 1.0f,
    opacity: Float = 1.0f,
    onDirection: (mask: Int, pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (style.equals("CROSS", ignoreCase = true)) {
        GameGearDPad(
            scale = scale,
            opacity = opacity,
            onDirection = onDirection,
            modifier = modifier
        )
    } else {
        GameGearVirtualJoystick(
            scale = scale,
            opacity = opacity,
            onDirection = onDirection,
            modifier = modifier
        )
    }
}

/**
 * Smooth 360° Virtual Analog Joystick
 * Allows continuous dragging/sliding in any direction without lifting the finger.
 */
@Composable
fun GameGearVirtualJoystick(
    scale: Float = 1.0f,
    opacity: Float = 1.0f,
    onDirection: (mask: Int, pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val containerSize = (144 * scale).dp
    var rawKnobOffset by remember { mutableStateOf(Offset.Zero) }
    var activeMask by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }

    // Smooth spring animation when releasing thumbstick back to center
    val animatedKnobOffset by animateOffsetAsState(
        targetValue = if (isDragging) rawKnobOffset else Offset.Zero,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "joystick_knob_spring"
    )

    Box(
        modifier = modifier
            .size(containerSize)
            .alpha(opacity)
            .testTag("virtual_joystick_container")
            .pointerInput(scale) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val radius = size.width / 2f
                    val deadzone = radius * 0.22f
                    val maxKnobTravel = radius * 0.58f

                    var currentMask = 0

                    // Compute initial touch down position
                    val initialDx = down.position.x - radius
                    val initialDy = down.position.y - radius
                    val dist = sqrt(initialDx * initialDx + initialDy * initialDy)
                    val clampedDist = min(dist, maxKnobTravel)
                    val angle = atan2(initialDy.toDouble(), initialDx.toDouble())

                    rawKnobOffset = Offset(
                        (clampedDist * cos(angle)).toFloat(),
                        (clampedDist * sin(angle)).toFloat()
                    )
                    isDragging = true

                    val initialMask = calculateDirectionMask(initialDx, initialDy, deadzone)
                    currentMask = updateDirectionMask(initialMask, currentMask, onDirection)
                    activeMask = currentMask

                    // Handle continuous sliding without lifting finger
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()

                        val dx = change.position.x - radius
                        val dy = change.position.y - radius
                        val currentDist = sqrt(dx * dx + dy * dy)
                        val travel = min(currentDist, maxKnobTravel)
                        val currentAngle = atan2(dy.toDouble(), dx.toDouble())

                        rawKnobOffset = Offset(
                            (travel * cos(currentAngle)).toFloat(),
                            (travel * sin(currentAngle)).toFloat()
                        )

                        val newMask = calculateDirectionMask(dx, dy, deadzone)
                        currentMask = updateDirectionMask(newMask, currentMask, onDirection)
                        activeMask = currentMask
                    }

                    // Touch released
                    updateDirectionMask(0, currentMask, onDirection)
                    activeMask = 0
                    isDragging = false
                    rawKnobOffset = Offset.Zero
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer Base Ring with Directional Indicators
        Box(
            modifier = Modifier
                .size(containerSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF161C26), Color(0xFF0C0F16))
                    )
                )
                .border(
                    2.dp,
                    if (isDragging) GearPrimary.copy(alpha = 0.8f) else Color(0xFF283244),
                    CircleShape
                )
        ) {
            // Directional indicators (▲ ▼ ◀ ▶)
            Text(
                text = "▲",
                color = if ((activeMask and 1) != 0) GearPrimary else Color(0xFF48566D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
            )
            Text(
                text = "▼",
                color = if ((activeMask and 2) != 0) GearPrimary else Color(0xFF48566D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
            )
            Text(
                text = "◀",
                color = if ((activeMask and 4) != 0) GearPrimary else Color(0xFF48566D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
            )
            Text(
                text = "▶",
                color = if ((activeMask and 8) != 0) GearPrimary else Color(0xFF48566D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)
            )
        }

        // Inner Deadzone Guide Ring
        Box(
            modifier = Modifier
                .size((64 * scale).dp)
                .clip(CircleShape)
                .background(Color(0xFF10141C))
                .border(1.dp, Color(0xFF1E2636), CircleShape)
        )

        // Movable Analog Thumbstick Knob
        val knobSize = (58 * scale).dp
        Box(
            modifier = Modifier
                .offset { IntOffset(animatedKnobOffset.x.roundToInt(), animatedKnobOffset.y.roundToInt()) }
                .size(knobSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            if (isDragging) Color(0xFF007799) else Color(0xFF2E384C),
                            Color(0xFF181F2C),
                            Color(0xFF0F131C)
                        )
                    )
                )
                .border(
                    2.dp,
                    if (isDragging) GearPrimary else Color(0xFF3F4D66),
                    CircleShape
                )
                .shadow(elevation = if (isDragging) 8.dp else 4.dp, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Concentric Grip Rings on Cap
            Box(
                modifier = Modifier
                    .size((34 * scale).dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141924))
                    .border(1.dp, if (isDragging) GearPrimary.copy(alpha = 0.6f) else Color(0xFF283344), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Center Sega Cyan / Game Gear Pip
                Box(
                    modifier = Modifier
                        .size((12 * scale).dp)
                        .clip(CircleShape)
                        .background(if (isDragging) GearPrimary else Color(0xFF48566D))
                )
            }
        }
    }
}

/**
 * Enhanced Continuous Sliding Game Gear D-Pad
 * Supports continuous finger dragging across all directions without lifting.
 */
@Composable
fun GameGearDPad(
    scale: Float = 1.0f,
    opacity: Float = 1.0f,
    onDirection: (mask: Int, pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val dpadSize = (144 * scale).dp
    val armSize = (50 * scale).dp
    var activeMask by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .size(dpadSize)
            .alpha(opacity)
            .testTag("dpad_container")
            .pointerInput(scale) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val radius = size.width / 2f
                    val deadzone = radius * 0.22f

                    var currentMask = 0

                    val initialDx = down.position.x - radius
                    val initialDy = down.position.y - radius
                    val initialMask = calculateDirectionMask(initialDx, initialDy, deadzone)
                    currentMask = updateDirectionMask(initialMask, currentMask, onDirection)
                    activeMask = currentMask

                    // Handle continuous sliding without lifting finger
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()

                        val dx = change.position.x - radius
                        val dy = change.position.y - radius
                        val newMask = calculateDirectionMask(dx, dy, deadzone)
                        currentMask = updateDirectionMask(newMask, currentMask, onDirection)
                        activeMask = currentMask
                    }

                    // Release all directions on pointer up
                    updateDirectionMask(0, currentMask, onDirection)
                    activeMask = 0
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer dark circle base
        Box(
            modifier = Modifier
                .size(dpadSize)
                .clip(CircleShape)
                .background(Color(0xFF10131A))
                .border(2.5.dp, Color(0xFF222836), CircleShape)
        )

        // D-Pad Cross Horizontal Bar
        Box(
            modifier = Modifier
                .size(width = dpadSize - 12.dp, height = armSize)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1E2430))
                .border(1.5.dp, Color(0xFF333E52), RoundedCornerShape(8.dp))
        )

        // D-Pad Cross Vertical Bar
        Box(
            modifier = Modifier
                .size(width = armSize, height = dpadSize - 12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1E2430))
                .border(1.5.dp, Color(0xFF333E52), RoundedCornerShape(8.dp))
        )

        // Directional Visual Highlights
        val isUp = (activeMask and 1) != 0
        val isDown = (activeMask and 2) != 0
        val isLeft = (activeMask and 4) != 0
        val isRight = (activeMask and 8) != 0

        // Up Arrow Highlight
        Box(
            modifier = Modifier
                .size(armSize)
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(if (isUp) Color(0xFF005577) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▲",
                color = if (isUp) GearPrimary else Color(0xFF8A99AD),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Down Arrow Highlight
        Box(
            modifier = Modifier
                .size(armSize)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(if (isDown) Color(0xFF005577) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▼",
                color = if (isDown) GearPrimary else Color(0xFF8A99AD),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Left Arrow Highlight
        Box(
            modifier = Modifier
                .size(armSize)
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                .background(if (isLeft) Color(0xFF005577) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "◀",
                color = if (isLeft) GearPrimary else Color(0xFF8A99AD),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Right Arrow Highlight
        Box(
            modifier = Modifier
                .size(armSize)
                .align(Alignment.CenterEnd)
                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .background(if (isRight) Color(0xFF005577) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▶",
                color = if (isRight) GearPrimary else Color(0xFF8A99AD),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Center indentation
        Box(
            modifier = Modifier
                .size((34 * scale).dp)
                .clip(CircleShape)
                .background(Color(0xFF141822))
                .border(1.dp, Color(0xFF273042), CircleShape)
        )
    }
}

/**
 * Computes 8-way directional bitmask from drag coordinates (dx, dy) relative to center.
 * UP=1, DOWN=2, LEFT=4, RIGHT=8
 */
private fun calculateDirectionMask(dx: Float, dy: Float, deadzone: Float): Int {
    val dist = sqrt(dx * dx + dy * dy)
    if (dist < deadzone) return 0

    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))

    return when {
        angle >= -22.5 && angle < 22.5 -> 8 // Right
        angle >= 22.5 && angle < 67.5 -> 8 or 2 // Down-Right
        angle >= 67.5 && angle < 112.5 -> 2 // Down
        angle >= 112.5 && angle < 157.5 -> 4 or 2 // Down-Left
        angle >= 157.5 || angle < -157.5 -> 4 // Left
        angle >= -157.5 && angle < -112.5 -> 4 or 1 // Up-Left
        angle >= -112.5 && angle < -67.5 -> 1 // Up
        angle >= -67.5 && angle < -22.5 -> 8 or 1 // Up-Right
        else -> 0
    }
}

/**
 * Compares old and new mask and invokes onDirection for each toggled bit.
 */
private fun updateDirectionMask(
    newMask: Int,
    currentMask: Int,
    onDirection: (mask: Int, pressed: Boolean) -> Unit
): Int {
    if (newMask == currentMask) return currentMask
    val dirs = intArrayOf(1, 2, 4, 8)
    for (d in dirs) {
        val wasPressed = (currentMask and d) != 0
        val isPressed = (newMask and d) != 0
        if (wasPressed != isPressed) {
            onDirection(d, isPressed)
        }
    }
    return newMask
}

/**
 * Game Gear Original Blue Action Buttons (1 & 2)
 */
@Composable
fun GameGearActionButtons(
    scale: Float = 1.0f,
    opacity: Float = 1.0f,
    showTurbo: Boolean = false,
    onButton1: (pressed: Boolean) -> Unit,
    onButton2: (pressed: Boolean) -> Unit,
    onTurbo1: () -> Unit = {},
    onTurbo2: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val btnSize = (62 * scale).dp
    val turboSize = (38 * scale).dp

    Column(
        modifier = modifier.alpha(opacity),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Optional Turbo Row
        if (showTurbo) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TouchZone(
                    modifier = Modifier
                        .size(turboSize)
                        .clip(CircleShape)
                        .background(Color(0xFF0F2B38))
                        .border(1.5.dp, GearPrimary.copy(alpha = 0.6f), CircleShape)
                        .testTag("turbo_1_button"),
                    onPressed = { if (it) onTurbo1() }
                ) {
                    Text("T1", color = GearPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                TouchZone(
                    modifier = Modifier
                        .size(turboSize)
                        .clip(CircleShape)
                        .background(Color(0xFF1B2A4A))
                        .border(1.5.dp, Color(0xFF48CAE4), CircleShape)
                        .testTag("turbo_2_button"),
                    onPressed = { if (it) onTurbo2() }
                ) {
                    Text("T2", color = Color(0xFF48CAE4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Action Buttons: 1 (Left-Bottom) and 2 (Right-Top) in classic Sega Blue
        Box(
            modifier = Modifier.size((144 * scale).dp, (96 * scale).dp)
        ) {
            // Button 1 (Blue - Left / Lower)
            TouchZone(
                modifier = Modifier
                    .size(btnSize)
                    .align(Alignment.BottomStart)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF0096C7), Color(0xFF005088), Color(0xFF002952))
                        )
                    )
                    .border(2.5.dp, Color(0xFF48CAE4), CircleShape)
                    .shadow(6.dp, CircleShape)
                    .testTag("button_1"),
                onPressed = onButton1
            ) {
                Text(
                    text = "1",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Button 2 (Blue - Right / Upper)
            TouchZone(
                modifier = Modifier
                    .size(btnSize)
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF0077B6), Color(0xFF023E8A), Color(0xFF001845))
                        )
                    )
                    .border(2.5.dp, Color(0xFF90E0EF), CircleShape)
                    .shadow(6.dp, CircleShape)
                    .testTag("button_2"),
                onPressed = onButton2
            ) {
                Text(
                    text = "2",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun GameGearStartButton(
    opacity: Float = 1.0f,
    onPressed: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    TouchZone(
        modifier = modifier
            .alpha(opacity)
            .size(width = 72.dp, height = 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1E2330))
            .border(2.dp, Color(0xFF48CAE4), RoundedCornerShape(18.dp))
            .testTag("start_button"),
        onPressed = onPressed
    ) {
        Text(
            text = "START",
            color = Color(0xFF90E0EF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun TouchZone(
    modifier: Modifier = Modifier,
    onPressed: (pressed: Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    var isDown by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isDown = true
                        onPressed(true)
                        tryAwaitRelease()
                        isDown = false
                        onPressed(false)
                    }
                )
            }
            .alpha(if (isDown) 0.6f else 1.0f),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
