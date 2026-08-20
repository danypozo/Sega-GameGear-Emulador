package com.example.emulator.core

import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Sega Game Gear and Master System Video Display Processor (VDP - Mode 4)
 * - GG Native display: 160 x 144 pixels (centered inside SMS 256x192 frame, 12-bit RGB CRAM)
 * - SMS Native display: 256 x 192 pixels (6-bit RGB CRAM)
 * - 16KB VRAM, 64 Hardware Sprites (8x8 or 8x16), Zoom & Priorities
 * - Line counter reload & VBlank interrupts
 */
class GameGearVdp {
    val vram = ByteArray(0x4000)
    val cram = ByteArray(0x40) // 64 bytes (32 words in GG mode, 32 bytes in SMS mode)
    val registers = IntArray(16)

    var isGameGearMode: Boolean = true
        private set

    var screenWidth: Int = GG_SCREEN_WIDTH
        private set

    var screenHeight: Int = GG_SCREEN_HEIGHT
        private set

    // Output Framebuffer (ARGB8888 pixels)
    var framebuffer = IntArray(GG_SCREEN_WIDTH * GG_SCREEN_HEIGHT)
        private set

    // Palette cache in ARGB8888 (32 colors)
    val paletteCache = IntArray(32) { 0xFF000000.toInt() }

    // Internal VDP State
    private var addressRegister = 0
    private var codeRegister = 0
    private var readBuffer = 0
    private var firstByte = true
    private var controlWord = 0

    // Status flags
    var vBlankFlag = false
    var spriteOverflow = false
    var spriteCollision = false
    var lineCounter = 0xFF
    var disableSpriteLimit: Boolean = true

    // Current beam positions
    var currentScanline = 0
    var currentCycle = 0

    // Frame interrupt pending flag
    var frameInterruptPending = false
    var lineInterruptPending = false

    // Zero-allocation reusable line buffers (eliminates Garbage Collection stutter)
    private val scanlinePixelBuffer = IntArray(SMS_WIDTH)
    private val scanlinePriorityBuffer = BooleanArray(SMS_WIDTH)
    private val scanlineSpriteDrawn = BooleanArray(SMS_WIDTH)

    // GG Display viewport offsets (centered within 256x192)
    companion object {
        const val GG_SCREEN_WIDTH = 160
        const val GG_SCREEN_HEIGHT = 144
        const val SMS_WIDTH = 256
        const val SMS_HEIGHT = 192
        const val OFFSET_X = 48
        const val OFFSET_Y = 24
    }

    fun setGameGearMode(enabled: Boolean) {
        isGameGearMode = enabled
        screenWidth = if (enabled) GG_SCREEN_WIDTH else SMS_WIDTH
        screenHeight = if (enabled) GG_SCREEN_HEIGHT else SMS_HEIGHT
        val targetSize = screenWidth * screenHeight
        if (framebuffer.size != targetSize) {
            framebuffer = IntArray(targetSize) { 0xFF000000.toInt() }
        }
        refreshAllPaletteCache()
    }

    fun reset() {
        vram.fill(0)
        cram.fill(0)
        registers.fill(0)
        framebuffer.fill(0xFF000000.toInt())
        paletteCache.fill(0xFF000000.toInt())
        addressRegister = 0
        codeRegister = 0
        readBuffer = 0
        firstByte = true
        controlWord = 0
        vBlankFlag = false
        spriteOverflow = false
        spriteCollision = false
        lineCounter = 0xFF
        currentScanline = 0
        currentCycle = 0
        frameInterruptPending = false
        lineInterruptPending = false

        // Default register initialization (Mode 4 standard)
        registers[0] = 0x36 // Mode 4, Enable line interrupts
        registers[1] = 0x80 // Display blanked initially
        registers[2] = 0xFF // Name table base $3800
        registers[3] = 0xFF // Color table base
        registers[4] = 0xFF // Pattern base
        registers[5] = 0xFF // Sprite table base $3F00
        registers[6] = 0xFF // Sprite pattern base $2000
        registers[10] = 0xFF // Line counter reload
    }

    fun readVCounter(): Int {
        val line = currentScanline
        return if (line <= 218) {
            line and 0xFF
        } else {
            (line - 6) and 0xFF
        }
    }

    fun readHCounter(): Int {
        // Range 0..227 -> scaled to 0..255
        return ((currentCycle * 256) / 228) and 0xFF
    }

    fun readStatus(): Int {
        var status = 0
        if (vBlankFlag) status = status or 0x80
        if (spriteOverflow) status = status or 0x20
        if (spriteCollision) status = status or 0x10

        vBlankFlag = false
        lineInterruptPending = false
        frameInterruptPending = false
        firstByte = true
        return status
    }

    fun writeControl(data: Int) {
        val value = data and 0xFF
        if (firstByte) {
            controlWord = value
            addressRegister = (addressRegister and 0x3F00) or value
            firstByte = false
        } else {
            controlWord = (controlWord and 0x00FF) or (value shl 8)
            codeRegister = (value shr 6) and 0x03
            addressRegister = ((value and 0x3F) shl 8) or (controlWord and 0x00FF)
            firstByte = true

            when (codeRegister) {
                0 -> {
                    // Read VRAM
                    readBuffer = vram[addressRegister and 0x3FFF].toInt() and 0xFF
                    addressRegister = (addressRegister + 1) and 0x3FFF
                }
                1 -> {
                    // Write VRAM (ready for data port writes)
                }
                2 -> {
                    // VDP Register Write
                    val reg = value and 0x0F
                    val regData = controlWord and 0xFF
                    if (reg < 16) {
                        registers[reg] = regData
                        if (reg == 10) lineCounter = regData
                    }
                }
                3 -> {
                    // Write CRAM
                }
            }
        }
    }

    fun writeData(data: Int) {
        val value = data and 0xFF
        firstByte = true
        when (codeRegister) {
            3 -> {
                // CRAM write
                if (isGameGearMode) {
                    val cramAddr = addressRegister and 0x3F
                    cram[cramAddr] = value.toByte()
                    updateGgPaletteCache(cramAddr shr 1)
                } else {
                    val cramAddr = addressRegister and 0x1F
                    cram[cramAddr] = value.toByte()
                    updateSmsPaletteCache(cramAddr)
                }
            }
            else -> {
                // VRAM write
                vram[addressRegister and 0x3FFF] = value.toByte()
            }
        }
        readBuffer = value
        addressRegister = (addressRegister + 1) and 0x3FFF
    }

    fun readData(): Int {
        firstByte = true
        val result = readBuffer
        readBuffer = vram[addressRegister and 0x3FFF].toInt() and 0xFF
        addressRegister = (addressRegister + 1) and 0x3FFF
        return result
    }

    var colorPaletteMode: String = "AUTHENTIC_GG_LCD"
        private set

    fun setColorPaletteMode(mode: String) {
        colorPaletteMode = mode
        refreshAllPaletteCache()
    }

    private fun updateGgPaletteCache(colorIndex: Int) {
        if (colorIndex in 0..31) {
            val addr = colorIndex * 2
            val low = cram[addr].toInt() and 0xFF
            val high = cram[addr + 1].toInt() and 0xFF
            val word = (high shl 8) or low

            // Game Gear 12-bit RGB format: ----BBBBGGGGRRRR
            val r4 = word and 0x0F
            val g4 = (word shr 4) and 0x0F
            val b4 = (word shr 8) and 0x0F

            // Scale 4-bit (0-15) to 8-bit (0-255)
            val r8 = (r4 shl 4) or r4
            val g8 = (g4 shl 4) or g4
            val b8 = (b4 shl 4) or b4

            val (rFinal, gFinal, bFinal) = when (colorPaletteMode) {
                "AUTHENTIC_GG_LCD" -> {
                    // Authentic Game Gear STN LCD color matrix (warm backlit tone, slight desaturation, true to hardware)
                    val rLcd = (r8 * 0.88f + g8 * 0.08f + b8 * 0.04f).toInt().coerceIn(0, 255)
                    val gLcd = (r8 * 0.04f + g8 * 0.90f + b8 * 0.06f).toInt().coerceIn(0, 255)
                    val bLcd = (r8 * 0.05f + g8 * 0.12f + b8 * 0.83f).toInt().coerceIn(0, 255)
                    Triple(rLcd, gLcd, bLcd)
                }
                "WARM_NOSTALGIA" -> {
                    val rLcd = (r8 * 0.95f + g8 * 0.05f).toInt().coerceIn(0, 255)
                    val gLcd = (g8 * 0.94f + r8 * 0.06f).toInt().coerceIn(0, 255)
                    val bLcd = (b8 * 0.80f).toInt().coerceIn(0, 255)
                    Triple(rLcd, gLcd, bLcd)
                }
                else -> {
                    // VIBRANT_RGB (Pure saturated direct color)
                    Triple(r8, g8, b8)
                }
            }

            paletteCache[colorIndex] = (0xFF shl 24) or (rFinal shl 16) or (gFinal shl 8) or bFinal
        }
    }

    private fun updateSmsPaletteCache(colorIndex: Int) {
        if (colorIndex in 0..31) {
            val byteVal = cram[colorIndex].toInt() and 0xFF
            // Master System 6-bit RGB: --BBGGRR
            val r2 = byteVal and 0x03
            val g2 = (byteVal shr 2) and 0x03
            val b2 = (byteVal shr 4) and 0x03

            // Scale 2-bit (0-3) to 8-bit (0-255: 0, 85, 170, 255)
            val r8 = r2 * 85
            val g8 = g2 * 85
            val b8 = b2 * 85

            paletteCache[colorIndex] = (0xFF shl 24) or (r8 shl 16) or (g8 shl 8) or b8
        }
    }

    fun refreshAllPaletteCache() {
        if (isGameGearMode) {
            for (i in 0..31) updateGgPaletteCache(i)
        } else {
            for (i in 0..31) updateSmsPaletteCache(i)
        }
    }

    fun isInterruptPending(): Boolean {
        val frameIntEnabled = (registers[1] and 0x20) != 0
        val lineIntEnabled = (registers[0] and 0x10) != 0

        return (frameIntEnabled && frameInterruptPending) || (lineIntEnabled && lineInterruptPending)
    }

    fun startScanline(line: Int) {
        currentScanline = line
        if (line <= 192) {
            // Line interrupt countdown during active display
            if (lineCounter == 0) {
                lineCounter = registers[10] and 0xFF
                lineInterruptPending = true
            } else {
                lineCounter--
            }
            if (line == 192) {
                // VBlank begins at line 192 (0xC0 in NTSC)
                vBlankFlag = true
                frameInterruptPending = true
            }
        } else {
            // Outside active display, line counter is continuously reloaded
            lineCounter = registers[10] and 0xFF
        }
    }

    fun renderScanline(line: Int) {
        if (line < 192) {
            if (isGameGearMode) {
                // If line is within Game Gear visible area (scanlines 24 to 167)
                if (line in OFFSET_Y until (OFFSET_Y + GG_SCREEN_HEIGHT)) {
                    val ggY = line - OFFSET_Y
                    renderGgScanline(line, ggY)
                }
            } else {
                // Full Master System 256x192 scanline (lines 0 to 191)
                renderSmsScanline(line)
            }
        }
    }

    private fun renderGgScanline(smsLine: Int, ggY: Int) {
        val backdropColor = paletteCache[16 + (registers[7] and 0x0F)]
        scanlinePixelBuffer.fill(backdropColor)
        scanlinePriorityBuffer.fill(false)

        val displayEnabled = (registers[1] and 0x40) != 0
        if (displayEnabled) {
            renderBackgroundScanline(smsLine, scanlinePixelBuffer, scanlinePriorityBuffer)
            renderSpritesScanline(smsLine, scanlinePixelBuffer, scanlinePriorityBuffer)
        }

        // Copy Game Gear 160-pixel window (columns 48 to 207) into framebuffer
        val fbOffset = ggY * GG_SCREEN_WIDTH
        System.arraycopy(scanlinePixelBuffer, OFFSET_X, framebuffer, fbOffset, GG_SCREEN_WIDTH)
    }

    private fun renderSmsScanline(smsLine: Int) {
        val backdropColor = paletteCache[16 + (registers[7] and 0x0F)]
        scanlinePixelBuffer.fill(backdropColor)
        scanlinePriorityBuffer.fill(false)

        val displayEnabled = (registers[1] and 0x40) != 0
        if (displayEnabled) {
            renderBackgroundScanline(smsLine, scanlinePixelBuffer, scanlinePriorityBuffer)
            renderSpritesScanline(smsLine, scanlinePixelBuffer, scanlinePriorityBuffer)
        }

        val fbOffset = smsLine * SMS_WIDTH
        System.arraycopy(scanlinePixelBuffer, 0, framebuffer, fbOffset, SMS_WIDTH)
    }

    private fun renderBackgroundScanline(line: Int, buffer: IntArray, priority: BooleanArray) {
        val nameTableBase = (registers[2] and 0x0E) shl 10 // Typically $3800

        // Bit 6 of Reg 0: Disable horizontal scrolling for lines 0-15 (rows 0-1)
        val hScroll = if (line < 16 && (registers[0] and 0x40) != 0) 0 else (registers[8] and 0xFF)
        val vScroll = registers[9] and 0xFF

        var screenX = 0
        while (screenX < SMS_WIDTH) {
            // Bit 7 of Reg 0: Disable vertical scrolling for columns 24-31 (pixels 192-255)
            val effectiveVScroll = if (screenX >= 192 && (registers[0] and 0x80) != 0) 0 else vScroll
            val bgY = (line + effectiveVScroll) % 224
            val tileRow = bgY / 8
            val tileFineY = bgY and 7

            val bgX = (screenX - hScroll + 256) and 0xFF
            val tileCol = bgX shr 3
            val tileFineX = bgX and 7

            // Read tile descriptor (2 bytes) from Name Table
            val nameTableAddr = nameTableBase + (tileRow * 64) + (tileCol * 2)
            val descLow = vram[nameTableAddr and 0x3FFF].toInt() and 0xFF
            val descHigh = vram[(nameTableAddr + 1) and 0x3FFF].toInt() and 0xFF
            val tileDescriptor = (descHigh shl 8) or descLow

            val patternIndex = tileDescriptor and 0x01FF
            val hFlip = (tileDescriptor and 0x0200) != 0
            val vFlip = (tileDescriptor and 0x0400) != 0
            val paletteIndex = if ((tileDescriptor and 0x0800) != 0) 16 else 0
            val priorityFlag = (tileDescriptor and 0x1000) != 0

            val rowInTile = if (vFlip) 7 - tileFineY else tileFineY
            val patternAddr = (patternIndex * 32) + (rowInTile * 4)

            val bp0 = vram[(patternAddr) and 0x3FFF].toInt() and 0xFF
            val bp1 = vram[(patternAddr + 1) and 0x3FFF].toInt() and 0xFF
            val bp2 = vram[(patternAddr + 2) and 0x3FFF].toInt() and 0xFF
            val bp3 = vram[(patternAddr + 3) and 0x3FFF].toInt() and 0xFF

            // Draw remaining pixels of this tile span before advancing to the next tile
            val pixelsInTile = minOf(8 - tileFineX, SMS_WIDTH - screenX)
            for (p in 0 until pixelsInTile) {
                val fineX = if (hFlip) 7 - (tileFineX + p) else (tileFineX + p)
                val shift = 7 - fineX

                val bit0 = (bp0 shr shift) and 1
                val bit1 = (bp1 shr shift) and 1
                val bit2 = (bp2 shr shift) and 1
                val bit3 = (bp3 shr shift) and 1
                val color = (bit3 shl 3) or (bit2 shl 2) or (bit1 shl 1) or bit0

                val targetX = screenX + p
                buffer[targetX] = paletteCache[paletteIndex + color]
                priority[targetX] = priorityFlag && (color != 0)
            }

            screenX += pixelsInTile
        }

        // Bit 5 of Reg 0: Mask column 0 (first 8 pixels) with backdrop color
        if ((registers[0] and 0x20) != 0) {
            val backdropColor = paletteCache[16 + (registers[7] and 0x0F)]
            for (x in 0..7) {
                buffer[x] = backdropColor
                priority[x] = false
            }
        }
    }

    private fun renderSpritesScanline(line: Int, buffer: IntArray, priority: BooleanArray) {
        val spriteTableBase = (registers[5] and 0x7E) shl 7 // Typically $3F00
        val spritePatternBase = if ((registers[6] and 0x04) != 0) 0x2000 else 0x0000
        val is8x16 = (registers[1] and 0x02) != 0
        val isZoomed = (registers[1] and 0x01) != 0
        val shiftSprites = (registers[0] and 0x08) != 0

        val spriteHeight = when {
            is8x16 && isZoomed -> 32
            is8x16 -> 16
            isZoomed -> 16
            else -> 8
        }

        var spritesOnLine = 0
        scanlineSpriteDrawn.fill(false)

        // Parse up to 64 sprites
        for (i in 0 until 64) {
            val yPos = vram[(spriteTableBase + i) and 0x3FFF].toInt() and 0xFF
            if (yPos == 208) break // End of sprite table marker (0xD0) in 192-line mode

            val actualY = if (yPos >= 240) (yPos - 256) + 1 else yPos + 1
            val diffY = line - actualY

            if (diffY in 0 until spriteHeight) {
                spritesOnLine++
                if (spritesOnLine > 8) {
                    spriteOverflow = true
                    if (!disableSpriteLimit) break
                }

                val rawX = vram[(spriteTableBase + 0x80 + (i * 2)) and 0x3FFF].toInt() and 0xFF
                val patternIndex = vram[(spriteTableBase + 0x80 + (i * 2) + 1) and 0x3FFF].toInt() and 0xFF
                val xPos = if (shiftSprites) rawX - 8 else rawX

                val patternY = if (isZoomed) diffY / 2 else diffY
                val finalPattern = if (is8x16) (patternIndex and 0xFE) else patternIndex
                val patternAddr = spritePatternBase + (finalPattern * 32) + (patternY * 4)

                val bp0 = vram[(patternAddr) and 0x3FFF].toInt() and 0xFF
                val bp1 = vram[(patternAddr + 1) and 0x3FFF].toInt() and 0xFF
                val bp2 = vram[(patternAddr + 2) and 0x3FFF].toInt() and 0xFF
                val bp3 = vram[(patternAddr + 3) and 0x3FFF].toInt() and 0xFF

                val spriteWidth = if (isZoomed) 16 else 8
                for (px in 0 until spriteWidth) {
                    val tileX = if (isZoomed) px / 2 else px
                    val shift = 7 - tileX
                    val bit0 = (bp0 shr shift) and 1
                    val bit1 = (bp1 shr shift) and 1
                    val bit2 = (bp2 shr shift) and 1
                    val bit3 = (bp3 shr shift) and 1
                    val colorIndex = (bit3 shl 3) or (bit2 shl 2) or (bit1 shl 1) or bit0

                    if (colorIndex != 0) {
                        val screenX = xPos + px
                        if (screenX in 0 until SMS_WIDTH) {
                            if (scanlineSpriteDrawn[screenX]) {
                                spriteCollision = true
                            } else {
                                scanlineSpriteDrawn[screenX] = true
                                if (!priority[screenX]) {
                                    buffer[screenX] = paletteCache[16 + colorIndex] // Sprites use palette 2
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun serializeState(dos: DataOutputStream) {
        dos.writeInt(0x56445032) // 'VDP2'
        dos.writeBoolean(isGameGearMode)
        dos.write(vram)
        dos.write(cram)
        registers.forEach { dos.writeInt(it) }
        dos.writeInt(addressRegister)
        dos.writeInt(codeRegister)
        dos.writeInt(readBuffer)
        dos.writeBoolean(firstByte)
        dos.writeInt(controlWord)
        dos.writeBoolean(vBlankFlag)
        dos.writeBoolean(spriteOverflow)
        dos.writeBoolean(spriteCollision)
        dos.writeInt(lineCounter)
        dos.writeInt(currentScanline)
        dos.writeInt(currentCycle)
        dos.writeBoolean(frameInterruptPending)
        dos.writeBoolean(lineInterruptPending)
    }

    fun deserializeState(dis: DataInputStream) {
        val magic = dis.readInt()
        if (magic == 0x56445032) {
            val ggMode = dis.readBoolean()
            setGameGearMode(ggMode)
            dis.readFully(vram)
            dis.readFully(cram)
            for (i in registers.indices) registers[i] = dis.readInt()
            addressRegister = dis.readInt()
            codeRegister = dis.readInt()
            readBuffer = dis.readInt()
            firstByte = dis.readBoolean()
            controlWord = dis.readInt()
            vBlankFlag = dis.readBoolean()
            spriteOverflow = dis.readBoolean()
            spriteCollision = dis.readBoolean()
            lineCounter = dis.readInt()
            currentScanline = dis.readInt()
            currentCycle = dis.readInt()
            frameInterruptPending = dis.readBoolean()
            lineInterruptPending = dis.readBoolean()
        } else if (magic == 0x56445031) {
            setGameGearMode(true)
            dis.readFully(vram)
            dis.readFully(cram)
            for (i in registers.indices) registers[i] = dis.readInt()
            addressRegister = dis.readInt()
            codeRegister = dis.readInt()
            readBuffer = dis.readInt()
            firstByte = dis.readBoolean()
            controlWord = dis.readInt()
            vBlankFlag = dis.readBoolean()
            spriteOverflow = dis.readBoolean()
            spriteCollision = dis.readBoolean()
            lineCounter = dis.readInt()
            currentScanline = dis.readInt()
            currentCycle = dis.readInt()
            frameInterruptPending = dis.readBoolean()
            lineInterruptPending = dis.readBoolean()
        } else {
            // Backward compatibility
            setGameGearMode(true)
            val firstByteOfVram = (magic shr 24) and 0xFF
            vram[0] = firstByteOfVram.toByte()
            vram[1] = ((magic shr 16) and 0xFF).toByte()
            vram[2] = ((magic shr 8) and 0xFF).toByte()
            vram[3] = (magic and 0xFF).toByte()
            dis.readFully(vram, 4, vram.size - 4)
            dis.readFully(cram)
            for (i in registers.indices) registers[i] = dis.readInt()
            addressRegister = dis.readInt()
            codeRegister = dis.readInt()
            readBuffer = dis.readInt()
            firstByte = dis.readBoolean()
            controlWord = dis.readInt()
            vBlankFlag = dis.readBoolean()
            lineCounter = dis.readInt()
        }

        refreshAllPaletteCache()
    }
}
