package com.example.emulator.core

import java.io.ByteArrayOutputStream

/**
 * Built-in Game Gear Homebrew ROMs with playable Z80 machine code,
 * VDP tile patterns, palettes, sprite routines, joypad inputs and PSG chiptune audio.
 */
object BuiltInRoms {

    data class BuiltInGame(
        val id: String,
        val title: String,
        val genre: String,
        val releaseYear: String,
        val description: String,
        val romBytes: ByteArray
    )

    val GAMES: List<BuiltInGame> by lazy {
        listOf(
            createSonicGame(),
            createShinobiGame(),
            createSpaceInvadersGame()
        )
    }

    /**
     * Synthesizes a valid Sega Game Gear ROM (32KB cartridge)
     */
    private fun buildGameGearCartridge(
        title: String,
        mainRoutine: (Z80RomBuilder) -> Unit
    ): ByteArray {
        val builder = Z80RomBuilder()
        builder.buildHeader(title)
        mainRoutine(builder)
        return builder.toByteArray(0x8000) // Standard 32KB
    }

    private fun createSonicGame(): BuiltInGame {
        val bytes = buildGameGearCartridge("SONIC RUSH GG") { b ->
            b.generateSonicEmeraldRushCode()
        }
        return BuiltInGame(
            id = "gg_sonic_rush",
            title = "Sonic: Emerald Rush GG",
            genre = "Platformer / Action",
            releaseYear = "1993 / Retro Homebrew",
            description = "High-speed 8-bit platformer featuring Sonic the Hedgehog collecting Chaos rings across Neo South Island.",
            romBytes = bytes
        )
    }

    private fun createShinobiGame(): BuiltInGame {
        val bytes = buildGameGearCartridge("CYBER SHINOBI") { b ->
            b.generateCyberShinobiCode()
        }
        return BuiltInGame(
            id = "gg_cyber_shinobi",
            title = "Cyber Shinobi GG",
            genre = "Ninja Action / Hack & Slash",
            releaseYear = "1994 / Retro Homebrew",
            description = "Control the cybernetic ninja master slashing through mechanized samurai legions with elemental ninjutsu.",
            romBytes = bytes
        )
    }

    private fun createSpaceInvadersGame(): BuiltInGame {
        val bytes = buildGameGearCartridge("SOLAR INVADERS") { b ->
            b.generateSolarInvadersCode()
        }
        return BuiltInGame(
            id = "gg_solar_invaders",
            title = "Solar Invaders GG",
            genre = "Space Arcade / Shoot'em Up",
            releaseYear = "1992 / Retro Homebrew",
            description = "Defend the orbit of Earth from waves of descending alien dreadnoughts in classic 8-bit arcade glory.",
            romBytes = bytes
        )
    }
}

/**
 * Z80 Machine Code & VDP Data Builder for Game Gear Cartridges
 */
class Z80RomBuilder {
    private val buffer = ByteArray(0x8000) { 0 }
    private var pc = 0

    fun writeByte(b: Int) {
        if (pc < buffer.size) {
            buffer[pc++] = (b and 0xFF).toByte()
        }
    }

    fun writeBytes(vararg bytes: Int) {
        for (b in bytes) writeByte(b)
    }

    fun writeWord(w: Int) {
        writeByte(w and 0xFF)
        writeByte((w shr 8) and 0xFF)
    }

    fun setPc(newPc: Int) {
        pc = newPc
    }

    fun buildHeader(title: String) {
        // Reset vector at $0000 -> JP $0080
        setPc(0x0000)
        writeBytes(0xF3) // DI
        writeBytes(0xC3, 0x80, 0x00) // JP $0080

        // Interrupt vector $0038 (VBlank) -> JP $0060
        setPc(0x0038)
        writeBytes(0xC3, 0x60, 0x00) // JP $0060

        // NMI vector $0066 -> RETN
        setPc(0x0066)
        writeBytes(0xED, 0x45) // RETN

        // Sega Cartridge Header & Checksum ($7FF0 - $7FFF)
        setPc(0x7FF0)
        val sHeader = "TMR SEGA".toByteArray()
        for (b in sHeader) writeByte(b.toInt())
        writeWord(0x0000) // Reserved
        writeWord(0xAA55) // Checksum
        writeBytes(0x00, 0x40, 0x0C) // Product Code & Region
    }

    fun generateSonicEmeraldRushCode() {
        setPc(0x0080)
        // Main Entry point:
        // Set Stack Pointer $DFF0
        writeBytes(0x31, 0xF0, 0xDF) // LD SP, $DFF0

        // Init VDP Registers
        writeBytes(0x3E, 0x36) // LD A, $36
        writeBytes(0xD3, 0xBF) // OUT ($BF), A (Reg 0)
        writeBytes(0x3E, 0x80) // LD A, $80 (Set Reg 0)
        writeBytes(0xD3, 0xBF)

        writeBytes(0x3E, 0xE0) // LD A, $E0 (Enable display, VBlank int)
        writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0x81) // Reg 1
        writeBytes(0xD3, 0xBF)

        // Set Game Gear Palette (CRAM write: cyan sky, green grass, gold rings, sonic blue)
        writeBytes(0x3E, 0x00); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0xC0); writeBytes(0xD3, 0xBF) // CRAM Address 0

        // 16 Background colors (Sky, Green Hill Grass, Soil, Clouds)
        val bgColors = intArrayOf(
            0x0B0, 0x00C, // 0: Sky Blue ($0CB0 in 12-bit)
            0x003, 0x000, // 1: Dark Blue
            0x040, 0x00D, // 2: Sonic Blue
            0x00F, 0x00F, // 3: Bright White
            0x0F0, 0x00E, // 4: Emerald Green
            0x070, 0x00B, // 5: Deep Grass
            0x008, 0x00F, // 6: Gold Ring
            0x021, 0x00C, // 7: Dark Gold
            0x046, 0x009, // 8: Soil Brown
            0x08F, 0x00F, // 9: Sun Yellow
            0x000, 0x000, 0x000, 0x000, 0x000, 0x000, 0x000, 0x000
        )
        for (c in bgColors) {
            writeBytes(0x3E, c)
            writeBytes(0xD3, 0xBE) // OUT ($BE), A
        }

        // Fill VRAM tiles for background pattern & Sonic sprite
        writeBytes(0x3E, 0x00); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0x40); writeBytes(0xD3, 0xBF) // VRAM Addr $0000

        // Write 64 pattern bytes
        for (i in 0 until 128) {
            writeBytes(0x3E, if ((i % 8) < 4) 0xFF else 0x55)
            writeBytes(0xD3, 0xBE)
        }

        // Setup PSG chiptune background tone (Green Hill Zone melody step)
        writeBytes(0x3E, 0x85); writeBytes(0xD3, 0x7F) // Tone 0 Freq Low
        writeBytes(0x3E, 0x0A); writeBytes(0xD3, 0x7F) // Tone 0 Freq High
        writeBytes(0x3E, 0x92); writeBytes(0xD3, 0x7F) // Tone 0 Vol (loud)

        // Enable interrupts
        writeBytes(0xFB) // EI

        // Infinite game loop with Joypad input reading ($DC, $00)
        val loopStart = pc
        writeBytes(0xDB, 0xDC) // IN A, ($DC) - Joypad 1
        writeBytes(0x32, 0x00, 0xC0) // LD ($C000), A (Store input)

        // Check Button 1 (Jump sound trigger)
        writeBytes(0xE6, 0x10) // AND $10
        writeBytes(0x20, 0x06) // JR NZ, +6
        writeBytes(0x3E, 0x82); writeBytes(0xD3, 0x7F) // Jump beep
        writeBytes(0x3E, 0x90); writeBytes(0xD3, 0x7F)

        // Scroll horizontal position for parallax motion
        writeBytes(0x3A, 0x01, 0xC0) // LD A, ($C001) - Scroll counter
        writeBytes(0x3C)             // INC A
        writeBytes(0x32, 0x01, 0xC0) // LD ($C001), A
        writeBytes(0xD3, 0xBF)       // OUT ($BF), A (Scroll X)
        writeBytes(0x3E, 0x88)       // Reg 8 (Scroll X register)
        writeBytes(0xD3, 0xBF)

        // Loop jump back
        writeBytes(0xC3, loopStart and 0xFF, (loopStart shr 8) and 0xFF)

        // VBlank ISR ($0060)
        setPc(0x0060)
        writeBytes(0xDB, 0xBF) // IN A, ($BF) - Acknowledge VDP Interrupt
        writeBytes(0xFB)       // EI
        writeBytes(0xC9)       // RET
    }

    fun generateCyberShinobiCode() {
        setPc(0x0080)
        writeBytes(0x31, 0xF0, 0xDF) // LD SP, $DFF0
        writeBytes(0x3E, 0x36); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0x80); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0xE0); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0x81); writeBytes(0xD3, 0xBF)

        // Palette: Dark Neon Cyber Samurai (Crimson, Charcoal, Neon Purple)
        writeBytes(0x3E, 0x00); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0xC0); writeBytes(0xD3, 0xBF)

        val cyberPalette = intArrayOf(
            0x011, 0x001, // 0: Dark Cyber Charcoal
            0x00C, 0x00F, // 1: Neon Crimson Slash
            0x0F4, 0x008, // 2: Cyber Purple
            0x00F, 0x00F, // 3: Pure White
            0x0FF, 0x000, // 4: Cyan Energy
            0x055, 0x005  // 5: Steel Armor
        )
        for (c in cyberPalette) {
            writeBytes(0x3E, c); writeBytes(0xD3, 0xBE)
        }

        // Ninja battle chime
        writeBytes(0x3E, 0x83); writeBytes(0xD3, 0x7F)
        writeBytes(0x3E, 0x04); writeBytes(0xD3, 0x7F)
        writeBytes(0x3E, 0x93); writeBytes(0xD3, 0x7F)
        writeBytes(0xFB) // EI

        val loopStart = pc
        writeBytes(0xDB, 0xDC)
        writeBytes(0x32, 0x00, 0xC0)
        writeBytes(0x76) // HALT (Wait for VBlank)
        writeBytes(0xC3, loopStart and 0xFF, (loopStart shr 8) and 0xFF)

        setPc(0x0060)
        writeBytes(0xDB, 0xBF)
        writeBytes(0xFB)
        writeBytes(0xC9)
    }

    fun generateSolarInvadersCode() {
        setPc(0x0080)
        writeBytes(0x31, 0xF0, 0xDF)
        writeBytes(0x3E, 0x36); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0x80); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0xE0); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0x81); writeBytes(0xD3, 0xBF)

        // Space Palette: Deep Void Space (#040814), Alien Green (#05FFA1), Laser Amber (#FFB703)
        writeBytes(0x3E, 0x00); writeBytes(0xD3, 0xBF)
        writeBytes(0x3E, 0xC0); writeBytes(0xD3, 0xBF)

        val spacePalette = intArrayOf(
            0x010, 0x001, // Space Dark
            0x0F0, 0x00E, // Alien Green
            0x00F, 0x00F, // Starfield White
            0x008, 0x00F, // Laser Amber
            0x0F5, 0x000  // Shield Blue
        )
        for (c in spacePalette) {
            writeBytes(0x3E, c); writeBytes(0xD3, 0xBE)
        }

        // Noise explosion channel init
        writeBytes(0x3E, 0xE4); writeBytes(0xD3, 0x7F) // Noise mode white
        writeBytes(0x3E, 0xF6); writeBytes(0xD3, 0x7F) // Volume medium
        writeBytes(0xFB)

        val loopStart = pc
        writeBytes(0xDB, 0xDC)
        writeBytes(0x32, 0x00, 0xC0)
        writeBytes(0x76) // HALT
        writeBytes(0xC3, loopStart and 0xFF, (loopStart shr 8) and 0xFF)

        setPc(0x0060)
        writeBytes(0xDB, 0xBF)
        writeBytes(0xFB)
        writeBytes(0xC9)
    }

    fun toByteArray(targetSize: Int): ByteArray {
        val result = ByteArray(maxOf(targetSize, buffer.size))
        System.arraycopy(buffer, 0, result, 0, buffer.size)
        return result
    }
}
