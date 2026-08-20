package com.example.input

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.data.model.GamepadButtonMapping
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GamepadManager {

    private val _connectedGamepadName = MutableStateFlow<String?>(null)
    val connectedGamepadName: StateFlow<String?> = _connectedGamepadName.asStateFlow()

    private val _isGamepadConnected = MutableStateFlow(false)
    val isGamepadConnected: StateFlow<Boolean> = _isGamepadConnected.asStateFlow()

    private var mapping = GamepadButtonMapping()
    private var inputManager: InputManager? = null

    // Interactive button mapping state
    private var activeCaptureAction: String? = null
    private var onKeyCapturedCallback: ((action: String, keyCode: Int) -> Unit)? = null

    val isCapturingKey: Boolean
        get() = activeCaptureAction != null

    fun startCapturingKey(action: String, callback: (action: String, keyCode: Int) -> Unit) {
        activeCaptureAction = action
        onKeyCapturedCallback = callback
    }

    fun cancelCapturingKey() {
        activeCaptureAction = null
        onKeyCapturedCallback = null
    }

    companion object {
        fun getKeyName(keyCode: Int): String {
            return when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> "Botón A / Sur"
                KeyEvent.KEYCODE_BUTTON_B -> "Botón B / Este"
                KeyEvent.KEYCODE_BUTTON_X -> "Botón X / Oeste"
                KeyEvent.KEYCODE_BUTTON_Y -> "Botón Y / Norte"
                KeyEvent.KEYCODE_BUTTON_L1 -> "Gatillo L1 / LB"
                KeyEvent.KEYCODE_BUTTON_R1 -> "Gatillo R1 / RB"
                KeyEvent.KEYCODE_BUTTON_L2 -> "Gatillo L2 / LT"
                KeyEvent.KEYCODE_BUTTON_R2 -> "Gatillo R2 / RT"
                KeyEvent.KEYCODE_BUTTON_START -> "Botón START"
                KeyEvent.KEYCODE_BUTTON_SELECT -> "Botón SELECT"
                KeyEvent.KEYCODE_BUTTON_MODE -> "Botón MODE / Menú"
                KeyEvent.KEYCODE_BUTTON_THUMBL -> "Stick L3 (Pulsar)"
                KeyEvent.KEYCODE_BUTTON_THUMBR -> "Stick R3 (Pulsar)"
                KeyEvent.KEYCODE_DPAD_UP -> "Cruceta Arriba"
                KeyEvent.KEYCODE_DPAD_DOWN -> "Cruceta Abajo"
                KeyEvent.KEYCODE_DPAD_LEFT -> "Cruceta Izquierda"
                KeyEvent.KEYCODE_DPAD_RIGHT -> "Cruceta Derecha"
                KeyEvent.KEYCODE_BUTTON_1 -> "Botón 1"
                KeyEvent.KEYCODE_BUTTON_2 -> "Botón 2"
                KeyEvent.KEYCODE_BUTTON_3 -> "Botón 3"
                KeyEvent.KEYCODE_BUTTON_4 -> "Botón 4"
                KeyEvent.KEYCODE_MENU -> "Menú"
                KeyEvent.KEYCODE_BACK -> "Atrás"
                KeyEvent.KEYCODE_VOLUME_UP -> "Volumen +"
                KeyEvent.KEYCODE_VOLUME_DOWN -> "Volumen -"
                KeyEvent.KEYCODE_ENTER -> "Enter"
                KeyEvent.KEYCODE_SPACE -> "Espacio"
                0 -> "Sin asignar"
                else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
            }
        }

        fun getAnbernicPreset(): GamepadButtonMapping {
            return GamepadButtonMapping(
                dpadUpKeyCode = KeyEvent.KEYCODE_DPAD_UP,
                dpadDownKeyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                dpadLeftKeyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                dpadRightKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                button1KeyCode = KeyEvent.KEYCODE_BUTTON_B, // Anbernic layout B = Btn 1
                button2KeyCode = KeyEvent.KEYCODE_BUTTON_A, // Anbernic layout A = Btn 2
                startKeyCode = KeyEvent.KEYCODE_BUTTON_START,
                turbo1KeyCode = KeyEvent.KEYCODE_BUTTON_Y,
                turbo2KeyCode = KeyEvent.KEYCODE_BUTTON_X,
                translateKeyCode = KeyEvent.KEYCODE_BUTTON_R2,
                fastForwardKeyCode = KeyEvent.KEYCODE_BUTTON_THUMBR,
                quickSaveKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
                quickLoadKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
                menuKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT
            )
        }

        fun getXboxPreset(): GamepadButtonMapping {
            return GamepadButtonMapping(
                dpadUpKeyCode = KeyEvent.KEYCODE_DPAD_UP,
                dpadDownKeyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                dpadLeftKeyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                dpadRightKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                button1KeyCode = KeyEvent.KEYCODE_BUTTON_A,
                button2KeyCode = KeyEvent.KEYCODE_BUTTON_B,
                startKeyCode = KeyEvent.KEYCODE_BUTTON_START,
                turbo1KeyCode = KeyEvent.KEYCODE_BUTTON_X,
                turbo2KeyCode = KeyEvent.KEYCODE_BUTTON_Y,
                translateKeyCode = KeyEvent.KEYCODE_BUTTON_R2,
                fastForwardKeyCode = KeyEvent.KEYCODE_BUTTON_THUMBR,
                quickSaveKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
                quickLoadKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
                menuKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT
            )
        }

        fun getPlayStationPreset(): GamepadButtonMapping {
            return GamepadButtonMapping(
                dpadUpKeyCode = KeyEvent.KEYCODE_DPAD_UP,
                dpadDownKeyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                dpadLeftKeyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                dpadRightKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                button1KeyCode = KeyEvent.KEYCODE_BUTTON_A, // Cross
                button2KeyCode = KeyEvent.KEYCODE_BUTTON_B, // Circle
                startKeyCode = KeyEvent.KEYCODE_BUTTON_START, // Options
                turbo1KeyCode = KeyEvent.KEYCODE_BUTTON_X, // Square
                turbo2KeyCode = KeyEvent.KEYCODE_BUTTON_Y, // Triangle
                translateKeyCode = KeyEvent.KEYCODE_BUTTON_R2,
                fastForwardKeyCode = KeyEvent.KEYCODE_BUTTON_THUMBR,
                quickSaveKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
                quickLoadKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
                menuKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT
            )
        }
    }

    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) {
            checkForControllers()
        }

        override fun onInputDeviceRemoved(deviceId: Int) {
            checkForControllers()
        }

        override fun onInputDeviceChanged(deviceId: Int) {
            checkForControllers()
        }
    }

    fun initInputListener(context: Context) {
        try {
            inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
            inputManager?.registerInputDeviceListener(inputDeviceListener, Handler(Looper.getMainLooper()))
            checkForControllers()
        } catch (e: Exception) {
            // Ignore fallback
        }
    }

    fun updateMapping(newMapping: GamepadButtonMapping) {
        mapping = newMapping
    }

    fun getMapping(): GamepadButtonMapping = mapping

    fun checkForControllers() {
        val deviceIds = InputDevice.getDeviceIds()
        for (deviceId in deviceIds) {
            val dev = InputDevice.getDevice(deviceId) ?: continue
            if (dev.isVirtual) continue

            val name = dev.name?.lowercase() ?: ""

            // Exclude smartwatches, fitness bands, headphones, audio devices, styluses, mice, media remotes
            val isIgnoredAccessory = name.contains("watch") || name.contains("wear") ||
                    name.contains("band") || name.contains("fitbit") || name.contains("amazfit") ||
                    name.contains("garmin") || name.contains("buds") || name.contains("headset") ||
                    name.contains("headphone") || name.contains("earphone") || name.contains("audio") ||
                    name.contains("speaker") || name.contains("ring") || name.contains("shutter") ||
                    name.contains("selfie") || name.contains("mouse") || name.contains("touchpad") ||
                    name.contains("trackball") || name.contains("stylus") || name.contains("pen") ||
                    name.contains("remote") || name.contains("huawei") && (name.contains("band") || name.contains("gt")) ||
                    name.contains("galaxy") && (name.contains("fit") || name.contains("gear")) ||
                    name.contains("pixel") && name.contains("watch") || name.contains("coros") ||
                    name.contains("polar") || name.contains("suunto") || name.contains("ticwatch") ||
                    name.contains("fossil") || name.contains("honor band") || name.contains("mi band") ||
                    name.contains("xiaomi") && (name.contains("watch") || name.contains("band"))

            if (isIgnoredAccessory) continue

            val sources = dev.sources
            val isGamepad = ((sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
            val isJoystick = ((sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)

            // Check for known physical gaming handhelds and controllers
            val isKnownController = name.contains("anbernic") || name.contains("retroid") ||
                    name.contains("odin") || name.contains("rg35") || name.contains("rg40") ||
                    name.contains("rg50") || name.contains("rg55") || name.contains("rg28") ||
                    name.contains("gpd") || name.contains("gamepad") || name.contains("controller") ||
                    name.contains("8bitdo") || name.contains("xbox") || name.contains("playstation") ||
                    name.contains("dualsense") || name.contains("joy-con") || name.contains("pro controller") ||
                    name.contains("gamesir") || name.contains("razer") || name.contains("moga") ||
                    name.contains("ipega") || name.contains("flydigi") || name.contains("shanwan")

            // Real controller check: MUST have authentic gamepad buttons or dual analog joystick
            if (hasAuthenticGamepadCapabilities(dev) || (isKnownController && (isGamepad || isJoystick))) {
                _connectedGamepadName.value = dev.name ?: "Mando Físico"
                _isGamepadConnected.value = true
                return
            }
        }
        _connectedGamepadName.value = null
        _isGamepadConnected.value = false
    }

    private fun hasAuthenticGamepadCapabilities(dev: InputDevice): Boolean {
        return try {
            val hasKeys = dev.hasKeys(
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BUTTON_X,
                KeyEvent.KEYCODE_BUTTON_Y,
                KeyEvent.KEYCODE_BUTTON_1,
                KeyEvent.KEYCODE_BUTTON_2,
                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_BUTTON_SELECT
            )
            val hasDpadKeys = dev.hasKeys(
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT
            )
            val hasButtons = hasKeys.count { it } >= 2
            val hasDpad = hasDpadKeys.count { it } >= 2
            val hasAnalogStick = dev.getMotionRange(MotionEvent.AXIS_X) != null && dev.getMotionRange(MotionEvent.AXIS_Y) != null
            val hasHat = dev.getMotionRange(MotionEvent.AXIS_HAT_X) != null && dev.getMotionRange(MotionEvent.AXIS_HAT_Y) != null

            (hasButtons && (hasDpad || hasAnalogStick || hasHat)) ||
                    ((dev.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD && hasButtons) ||
                    ((dev.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK && (hasButtons || hasAnalogStick))
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Translates key events to Game Gear button masks.
     * Game Gear Joypad Masks:
     * 1 = UP, 2 = DOWN, 4 = LEFT, 8 = RIGHT, 16 = BTN 1, 32 = BTN 2, 64 = START
     * Special Actions: Turbo, Fast Forward, Quick Save, Quick Load, Menu
     */
    fun handleKeyEvent(
        event: KeyEvent,
        onButtonChange: (mask: Int, pressed: Boolean) -> Unit,
        onSpecialAction: (action: String) -> Unit
    ): Boolean {
        val isDown = event.action == KeyEvent.ACTION_DOWN
        val keyCode = event.keyCode

        // Interactive Key Capture Mode
        activeCaptureAction?.let { action ->
            if (isDown) {
                val callback = onKeyCapturedCallback
                activeCaptureAction = null
                onKeyCapturedCallback = null
                callback?.invoke(action, keyCode)
                return true
            }
            return true
        }

        // If key event comes from a controller/gamepad or DPAD/BUTTON keyCode, verify it's a real gamepad
        val dev = event.device
        if (dev != null && !dev.isVirtual) {
            val name = dev.name?.lowercase() ?: ""
            val isIgnored = name.contains("watch") || name.contains("wear") || name.contains("band") ||
                    name.contains("buds") || name.contains("headset") || name.contains("audio") ||
                    name.contains("ring") || name.contains("remote")
            if (!isIgnored && (event.isGamepadButton() || isGamepadSource(event.source))) {
                if (!_isGamepadConnected.value) {
                    _isGamepadConnected.value = true
                    _connectedGamepadName.value = dev.name ?: "Mando Físico"
                }
            }
        }

        // Check if event is from gamepad/joystick/keyboard
        when (keyCode) {
            mapping.dpadUpKeyCode, KeyEvent.KEYCODE_DPAD_UP -> { onButtonChange(1, isDown); markControllerActive(); return true }
            mapping.dpadDownKeyCode, KeyEvent.KEYCODE_DPAD_DOWN -> { onButtonChange(2, isDown); markControllerActive(); return true }
            mapping.dpadLeftKeyCode, KeyEvent.KEYCODE_DPAD_LEFT -> { onButtonChange(4, isDown); markControllerActive(); return true }
            mapping.dpadRightKeyCode, KeyEvent.KEYCODE_DPAD_RIGHT -> { onButtonChange(8, isDown); markControllerActive(); return true }
            mapping.button1KeyCode, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_1 -> { onButtonChange(16, isDown); markControllerActive(); return true }
            mapping.button2KeyCode, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_2 -> { onButtonChange(32, isDown); markControllerActive(); return true }
            mapping.startKeyCode, KeyEvent.KEYCODE_BUTTON_START -> { onButtonChange(64, isDown); markControllerActive(); return true }

            mapping.turbo1KeyCode, KeyEvent.KEYCODE_BUTTON_X -> {
                markControllerActive()
                if (isDown) onSpecialAction("TURBO_1")
                return true
            }
            mapping.turbo2KeyCode, KeyEvent.KEYCODE_BUTTON_Y -> {
                markControllerActive()
                if (isDown) onSpecialAction("TURBO_2")
                return true
            }
            mapping.translateKeyCode -> {
                markControllerActive()
                if (isDown) onSpecialAction("TOGGLE_TRANSLATE")
                return true
            }
            mapping.fastForwardKeyCode -> {
                markControllerActive()
                onSpecialAction(if (isDown) "FAST_FORWARD_DOWN" else "FAST_FORWARD_UP")
                return true
            }
            mapping.quickSaveKeyCode, KeyEvent.KEYCODE_BUTTON_L1 -> {
                markControllerActive()
                if (isDown) onSpecialAction("QUICK_SAVE")
                return true
            }
            mapping.quickLoadKeyCode, KeyEvent.KEYCODE_BUTTON_L2 -> {
                markControllerActive()
                if (isDown) onSpecialAction("QUICK_LOAD")
                return true
            }
            mapping.menuKeyCode, KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_MODE, KeyEvent.KEYCODE_MENU -> {
                markControllerActive()
                if (isDown) onSpecialAction("MENU")
                return true
            }
        }
        return false
    }

    private var lastDpadMask = 0

    private fun markControllerActive(dev: InputDevice? = null) {
        if (!_isGamepadConnected.value) {
            _isGamepadConnected.value = true
            _connectedGamepadName.value = dev?.name ?: "Mando Físico"
        }
    }

    /**
     * Handles analog stick and D-pad HAT axes motions for physical controllers.
     */
    fun handleMotionEvent(
        event: MotionEvent,
        onButtonChange: (mask: Int, pressed: Boolean) -> Unit
    ): Boolean {
        val dev = event.device
        if (dev != null && !dev.isVirtual) {
            val name = dev.name?.lowercase() ?: ""
            val isIgnored = name.contains("watch") || name.contains("wear") || name.contains("band") ||
                    name.contains("buds") || name.contains("headset") || name.contains("audio") ||
                    name.contains("ring") || name.contains("remote")
            if (isIgnored) return false
        }

        if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        ) {
            val axisX = event.getAxisValue(MotionEvent.AXIS_X)
            val axisY = event.getAxisValue(MotionEvent.AXIS_Y)
            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

            val effectiveX = if (kotlin.math.abs(hatX) > 0.2f) hatX else axisX
            val effectiveY = if (kotlin.math.abs(hatY) > 0.2f) hatY else axisY

            // If in active key capture mode and directional axis moved, map to DPAD keyCode!
            activeCaptureAction?.let { action ->
                val detectedKey = when {
                    effectiveY < -0.5f -> KeyEvent.KEYCODE_DPAD_UP
                    effectiveY > 0.5f -> KeyEvent.KEYCODE_DPAD_DOWN
                    effectiveX < -0.5f -> KeyEvent.KEYCODE_DPAD_LEFT
                    effectiveX > 0.5f -> KeyEvent.KEYCODE_DPAD_RIGHT
                    else -> 0
                }
                if (detectedKey != 0) {
                    val callback = onKeyCapturedCallback
                    activeCaptureAction = null
                    onKeyCapturedCallback = null
                    callback?.invoke(action, detectedKey)
                    return true
                }
                return true
            }

            var newMask = 0
            if (effectiveY < -0.5f) newMask = newMask or 1 // UP
            if (effectiveY > 0.5f) newMask = newMask or 2 // DOWN
            if (effectiveX < -0.5f) newMask = newMask or 4 // LEFT
            if (effectiveX > 0.5f) newMask = newMask or 8 // RIGHT

            if (newMask != lastDpadMask) {
                markControllerActive(event.device)
                // Release previous directions
                for (bit in listOf(1, 2, 4, 8)) {
                    val wasPressed = (lastDpadMask and bit) != 0
                    val isPressed = (newMask and bit) != 0
                    if (wasPressed != isPressed) {
                        onButtonChange(bit, isPressed)
                    }
                }
                lastDpadMask = newMask
                return true
            }
        }
        return false
    }

    private fun isGamepadSource(source: Int): Boolean {
        return (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
    }

    private fun KeyEvent.isGamepadButton(): Boolean {
        return KeyEvent.isGamepadButton(this.keyCode) ||
                this.keyCode in listOf(
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B,
                    KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y,
                    KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1,
                    KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2,
                    KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT,
                    KeyEvent.KEYCODE_BUTTON_MODE
                )
    }
}
