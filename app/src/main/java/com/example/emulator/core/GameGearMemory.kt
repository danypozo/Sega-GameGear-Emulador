package com.example.emulator.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Sega Game Gear Memory and I/O Bus
 * Manages ROM/RAM banking, SRAM battery saving, VDP/PSG ports, and Game Gear hardware registers.
 */
class GameGearMemory(
    val vdp: GameGearVdp,
    val psg: GameGearPsg
) {
    // 8KB System RAM ($C000 - $DFFF)
    val ram = ByteArray(0x2000)

    // 32KB Battery-backed Save RAM (SRAM)
    val sram = ByteArray(0x8000)
    var sramModified = false

    // ROM Cartridge Data (16KB to 4MB)
    var romData: ByteArray = ByteArray(0x8000)
    var romSize = 0

    // Sega Mapper Bank Registers
    var bank0 = 0
    var bank1 = 1
    var bank2 = 2
    var sramControl = 0

    // Joypad / Buttons State
    // GG Port $DC (Joypad 1):
    // Bit 0: Up (0=pressed)
    // Bit 1: Down
    // Bit 2: Left
    // Bit 3: Right
    // Bit 4: Button 1
    // Bit 5: Button 2
    // Bit 6: Reset (SMS) / unused
    // Bit 7: Joypad 2 Up
    var portDC = 0xFF

    // GG Port $DD (Joypad 2 / Misc):
    var portDD = 0xFF

    // GG Port $00 (Start Button on GG):
    // Bit 7: Start button (0=pressed, 1=released)
    // Bit 6: Region (1=Export/USA/EUR, 0=Japan)
    // Bit 5: NTSC (1=NTSC/60Hz, 0=PAL/50Hz)
    // Bits 4-0: Unused (1)
    var port00 = 0xFF // Start released, Export, NTSC

    fun loadRom(data: ByteArray) {
        romData = data
        romSize = data.size
        reset()
    }

    fun reset() {
        ram.fill(0)
        bank0 = 0
        bank1 = 1
        bank2 = 2
        sramControl = 0
        portDC = 0xFF
        portDD = 0xFF
        port00 = 0xFF
    }

    fun setButtonPressed(buttonMask: Int, pressed: Boolean) {
        // buttonMask definitions:
        // 1 = UP, 2 = DOWN, 4 = LEFT, 8 = RIGHT, 16 = BTN1, 32 = BTN2, 64 = START
        if (buttonMask == 64) {
            // Start button in port00 bit 7 (0=pressed, 1=released)
            port00 = if (pressed) port00 and 0x7F else port00 or 0x80
        } else {
            portDC = if (pressed) portDC and buttonMask.inv() else portDC or buttonMask
        }
    }

    fun read8(address: Int): Int {
        val addr = address and 0xFFFF
        val numBanks = maxOf(1, romSize / 0x4000)
        return when (addr) {
            // $0000 - $03FF: Non-paged ROM (First 1KB)
            in 0x0000..0x03FF -> {
                if (addr < romSize) romData[addr].toInt() and 0xFF else 0xFF
            }
            // $0400 - $3FFF: ROM Bank 0
            in 0x0400..0x3FFF -> {
                val offset = ((bank0 % numBanks) * 0x4000) + addr
                if (offset in 0 until romSize) romData[offset].toInt() and 0xFF else 0xFF
            }
            // $4000 - $7FFF: ROM Bank 1
            in 0x4000..0x7FFF -> {
                val offset = ((bank1 % numBanks) * 0x4000) + (addr - 0x4000)
                if (offset in 0 until romSize) romData[offset].toInt() and 0xFF else 0xFF
            }
            // $8000 - $BFFF: ROM Bank 2 or SRAM
            in 0x8000..0xBFFF -> {
                if ((sramControl and 0x08) != 0) {
                    // SRAM enabled
                    val sramBank = if ((sramControl and 0x04) != 0) 1 else 0
                    val offset = (sramBank * 0x4000) + (addr - 0x8000)
                    sram[offset and 0x7FFF].toInt() and 0xFF
                } else {
                    val offset = ((bank2 % numBanks) * 0x4000) + (addr - 0x8000)
                    if (offset in 0 until romSize) romData[offset].toInt() and 0xFF else 0xFF
                }
            }
            // $C000 - $DFFF: System RAM (8KB)
            in 0xC000..0xDFFF -> {
                ram[addr - 0xC000].toInt() and 0xFF
            }
            // $E000 - $FFFF: System RAM Mirror
            in 0xE000..0xFFFF -> {
                ram[(addr - 0xE000) and 0x1FFF].toInt() and 0xFF
            }
            else -> 0xFF
        }
    }

    fun write8(address: Int, value: Int) {
        val addr = address and 0xFFFF
        val data = value and 0xFF
        val numBanks = maxOf(1, romSize / 0x4000)

        // Sega Mapper Control Registers at $FFFC-$FFFF (and mirrored in RAM $DFFC-$DFFF)
        when (addr) {
            0xFFFC, 0xDFFC -> sramControl = data
            0xFFFD, 0xDFFD -> bank0 = data % numBanks
            0xFFFE, 0xDFFE -> bank1 = data % numBanks
            0xFFFF, 0xDFFF -> bank2 = data % numBanks
        }

        when (addr) {
            in 0x8000..0xBFFF -> {
                if ((sramControl and 0x08) != 0) {
                    val sramBank = if ((sramControl and 0x04) != 0) 1 else 0
                    val offset = (sramBank * 0x4000) + (addr - 0x8000)
                    sram[offset and 0x7FFF] = data.toByte()
                    sramModified = true
                }
            }
            in 0xC000..0xDFFF -> {
                ram[addr - 0xC000] = data.toByte()
            }
            in 0xE000..0xFFFF -> {
                ram[(addr - 0xE000) and 0x1FFF] = data.toByte()
            }
        }
    }

    fun read16(address: Int): Int {
        val low = read8(address)
        val high = read8(address + 1)
        return (high shl 8) or low
    }

    fun write16(address: Int, value: Int) {
        write8(address, value and 0xFF)
        write8(address + 1, (value shr 8) and 0xFF)
    }

    fun readPort(port: Int): Int {
        val p = port and 0xFF
        return when {
            p == 0x00 -> port00
            p in 0x01..0x05 -> 0xFF // GG Link/Serial Ports
            p == 0x06 -> psg.readStereo()
            (p and 0xC0) == 0x40 -> {
                // $40 - $7F: VDP Counters
                if ((p and 1) == 0) vdp.readVCounter() else vdp.readHCounter()
            }
            (p and 0xC0) == 0x80 -> {
                // $80 - $BF: VDP Ports
                if ((p and 1) == 0) vdp.readData() else vdp.readStatus()
            }
            (p and 0xC0) == 0xC0 -> {
                // $C0 - $FF: I/O Ports
                if ((p and 1) == 0) portDC else portDD
            }
            else -> 0xFF
        }
    }

    fun writePort(port: Int, value: Int) {
        val p = port and 0xFF
        val data = value and 0xFF
        when {
            p == 0x06 -> psg.writeStereo(data)
            (p and 0xC0) == 0x40 -> {
                // $40 - $7F: PSG Sound Port
                psg.writeData(data)
            }
            (p and 0xC0) == 0x80 -> {
                // $80 - $BF: VDP Ports
                if ((p and 1) == 0) vdp.writeData(data) else vdp.writeControl(data)
            }
        }
    }

    fun serializeState(dos: DataOutputStream) {
        dos.writeInt(0x4D454D31) // Magic 'MEM1'
        dos.writeInt(1) // Version
        dos.writeInt(bank0)
        dos.writeInt(bank1)
        dos.writeInt(bank2)
        dos.writeInt(sramControl)
        dos.writeInt(portDC)
        dos.writeInt(portDD)
        dos.writeInt(port00)
        dos.writeBoolean(sramModified)
        dos.writeInt(ram.size)
        dos.write(ram)
        dos.writeInt(sram.size)
        dos.write(sram)
    }

    fun deserializeState(dis: DataInputStream) {
        val magic = dis.readInt()
        if (magic == 0x4D454D31 || magic == 0x47475354) {
            val version = dis.readInt()
            bank0 = dis.readInt()
            bank1 = dis.readInt()
            bank2 = dis.readInt()
            sramControl = dis.readInt()
            portDC = dis.readInt()
            portDD = dis.readInt()
            port00 = dis.readInt()
            if (magic == 0x4D454D31) {
                sramModified = dis.readBoolean()
            }

            val ramLen = dis.readInt()
            dis.readFully(ram, 0, minOf(ramLen, ram.size))

            val sramLen = dis.readInt()
            dis.readFully(sram, 0, minOf(sramLen, sram.size))
        }
    }
}
