package com.example.emulator.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Libretro-style Sega Game Gear Emulation Core
 * Unifies the Z80 CPU, VDP 160x144, Stereo PSG, Memory Mapper, SRAM and Savestates.
 */
class GameGearCore {
    val psg = GameGearPsg()
    val vdp = GameGearVdp()
    val memory = GameGearMemory(vdp, psg)
    val cpu = Z80Cpu(memory)

    var isRomLoaded = false
        private set

    var romTitle = "No Cartridge"
        private set

    // Emulation speed multiplier (0.25x to 4.0x)
    var speedMultiplier: Float = 1.0f

    // Audio output buffer (44.1kHz stereo)
    private val audioSamplesPerFrame = 735 // 44100 / 60
    val audioLeft = FloatArray(audioSamplesPerFrame)
    val audioRight = FloatArray(audioSamplesPerFrame)

    var audioCallback: ((FloatArray, FloatArray) -> Unit)? = null

    // Performance metrics
    var fps: Float = 60.0f
        private set
    var cpuOverclockMultiplier: Float = 1.0f
    private var lastFpsTimestamp = System.currentTimeMillis()
    private var frameCount = 0
    private var totalFramesRendered: Long = 0L

    // Master Clock & Timing Constants
    companion object {
        const val CYCLES_PER_SCANLINE = 228
        const val TOTAL_SCANLINES = 262
        const val CYCLES_PER_FRAME = CYCLES_PER_SCANLINE * TOTAL_SCANLINES // 59736 cycles
    }

    fun init() {
        reset()
    }

    fun reset() {
        psg.reset()
        vdp.reset()
        memory.reset()
        cpu.reset()
        EmulationLogger.log("CORE", "Core reset completed. Ready for execution.")
    }

    fun loadRom(data: ByteArray, title: String, isGameGear: Boolean = true) {
        memory.loadRom(data)
        romTitle = title
        isRomLoaded = true
        vdp.setGameGearMode(isGameGear)
        reset()
        EmulationLogger.log("ROM", "Loaded ROM: '$title' (${data.size} bytes / ${data.size / 1024} KB, Mode: ${if (isGameGear) "Game Gear" else "Master System"})")
    }

    /**
     * Executes one complete video frame (262 scanlines, 160x144 Game Gear display)
     */
    @Synchronized
    fun stepFrame() {
        if (!isRomLoaded) return

        try {
            var currentAudioOffset = 0
            val targetLineCycles = (CYCLES_PER_SCANLINE * cpuOverclockMultiplier).toInt().coerceAtLeast(CYCLES_PER_SCANLINE)

            for (line in 0 until TOTAL_SCANLINES) {
                vdp.startScanline(line)

                var lineCycles = 0
                while (lineCycles < targetLineCycles) {
                    vdp.currentCycle = ((lineCycles * CYCLES_PER_SCANLINE) / targetLineCycles)
                    val cycles = cpu.step()
                    lineCycles += cycles

                    // Check for VDP interrupts
                    if (vdp.isInterruptPending()) {
                        if (cpu.triggerInterrupt()) {
                            lineCycles += 13
                            if (vdp.lineInterruptPending && !vdp.frameInterruptPending) {
                                vdp.lineInterruptPending = false
                            }
                        }
                    }
                }

                // Render active scanlines
                vdp.renderScanline(line)

                // Incrementally generate audio samples for this scanline
                val targetAudioOffset = ((line + 1) * audioSamplesPerFrame) / TOTAL_SCANLINES
                val samplesThisLine = targetAudioOffset - currentAudioOffset
                if (samplesThisLine > 0 && currentAudioOffset < audioSamplesPerFrame) {
                    psg.generateSamples(samplesThisLine, audioLeft, audioRight, currentAudioOffset)
                    currentAudioOffset = targetAudioOffset
                }
            }

            // Deliver completed audio frame
            audioCallback?.invoke(audioLeft, audioRight)

            // Calculate FPS and Telemetry
            frameCount++
            totalFramesRendered++
            val now = System.currentTimeMillis()
            val elapsed = now - lastFpsTimestamp
            if (elapsed >= 1000) {
                fps = (frameCount * 1000f) / elapsed
                frameCount = 0
                lastFpsTimestamp = now

                EmulationLogger.cpuTelemetry.value = CpuTelemetry(
                    pc = cpu.pc,
                    sp = cpu.sp,
                    a = cpu.a,
                    f = cpu.f,
                    bc = cpu.bc,
                    de = cpu.de,
                    hl = cpu.hl,
                    ix = cpu.ix,
                    iy = cpu.iy,
                    fps = fps,
                    interruptsEnabled = cpu.iff1,
                    status = "RUNNING (60 FPS)"
                )

                EmulationLogger.vdpTelemetry.value = VdpTelemetry(
                    mode = if (vdp.isGameGearMode) "Game Gear (160x144)" else "Master System (256x192)",
                    activeScanline = vdp.currentScanline,
                    frameCount = totalFramesRendered,
                    displayEnabled = (vdp.registers[1] and 0x40) != 0,
                    lineInterruptsEnabled = (vdp.registers[0] and 0x10) != 0,
                    paletteMode = if (vdp.isGameGearMode) "AUTHENTIC_GG_LCD" else "MASTER_SYSTEM_RGB"
                )

                if (totalFramesRendered % 300L == 0L) {
                    EmulationLogger.log("CPU", "PC=0x%04X SP=0x%04X | AF=0x%04X BC=0x%04X DE=0x%04X HL=0x%04X | FPS=%.1f".format(
                        cpu.pc, cpu.sp, (cpu.a shl 8) or cpu.f, cpu.bc, cpu.de, cpu.hl, fps
                    ))
                    EmulationLogger.log("VDP", "Modo: %s | Línea: %d | Display: %s | Interrupciones: Frame=%b Line=%b".format(
                        if (vdp.isGameGearMode) "Game Gear 160x144" else "Master System 256x192",
                        vdp.currentScanline,
                        if ((vdp.registers[1] and 0x40) != 0) "ACTIVO" else "EN ESPERA",
                        (vdp.registers[1] and 0x20) != 0,
                        (vdp.registers[0] and 0x10) != 0
                    ))
                }
            }
        } catch (e: Throwable) {
            EmulationLogger.logError("CORE", "Error during stepFrame at line ${vdp.currentScanline}, PC=0x${Integer.toHexString(cpu.pc)}: ${e.message}", e)
        }
    }

    fun setButtonPressed(buttonMask: Int, pressed: Boolean) {
        memory.setButtonPressed(buttonMask, pressed)
    }

    fun getFramebuffer(): IntArray = vdp.framebuffer

    /**
     * Complete Thread-safe Save State serialization
     */
    @Synchronized
    fun serializeState(): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeInt(0x47475354) // 'GGST'
        dos.writeInt(2) // Version 2
        cpu.serializeState(dos)
        memory.serializeState(dos)
        vdp.serializeState(dos)
        psg.serializeState(dos)
        dos.flush()
        return baos.toByteArray()
    }

    /**
     * Complete Thread-safe Save State deserialization
     */
    @Synchronized
    fun deserializeState(data: ByteArray): Boolean {
        return try {
            val bais = ByteArrayInputStream(data)
            val dis = DataInputStream(bais)
            val magic = dis.readInt()
            if (magic == 0x47475354) {
                val version = dis.readInt()
                cpu.deserializeState(dis)
                memory.deserializeState(dis)
                vdp.deserializeState(dis)
                if (dis.available() > 0) {
                    psg.deserializeState(dis)
                }
            } else if (magic == 0x4C494252) { // Old format fallback
                cpu.deserializeState(dis)
                memory.deserializeState(dis)
            } else {
                return false
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun getBatterySram(): ByteArray = memory.sram.copyOf()

    fun loadBatterySram(data: ByteArray) {
        System.arraycopy(data, 0, memory.sram, 0, minOf(data.size, memory.sram.size))
    }
}
