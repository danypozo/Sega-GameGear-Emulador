package com.example.emulator.core

import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Zilog Z80 Microprocessor Core Emulator for Sega Master System & Game Gear
 */
class Z80Cpu(private val memory: GameGearMemory) {
    // 8-bit Main Registers
    var a = 0
    var f = 0
    var b = 0
    var c = 0
    var d = 0
    var e = 0
    var h = 0
    var l = 0

    // Shadow Registers
    var aPrime = 0
    var fPrime = 0
    var bPrime = 0
    var cPrime = 0
    var dPrime = 0
    var ePrime = 0
    var hPrime = 0
    var lPrime = 0

    // 16-bit Index & Pointer Registers
    var ix = 0
    var iy = 0
    var sp = 0xDFF0
    var pc = 0x0000

    // Interrupt & Refresh Registers
    var i = 0
    var r = 0
    var iff1 = false
    var iff2 = false
    var im = 1
    var halted = false
    var eiDelay = 0

    // Flags definitions
    companion object {
        const val FLAG_C = 0x01
        const val FLAG_N = 0x02
        const val FLAG_PV = 0x04
        const val FLAG_X = 0x08
        const val FLAG_H = 0x10
        const val FLAG_Y = 0x20
        const val FLAG_Z = 0x40
        const val FLAG_S = 0x80
    }

    // 16-bit register pair accessors
    var bc: Int
        get() = (b shl 8) or c
        set(value) {
            b = (value shr 8) and 0xFF
            c = value and 0xFF
        }

    var de: Int
        get() = (d shl 8) or e
        set(value) {
            d = (value shr 8) and 0xFF
            e = value and 0xFF
        }

    var hl: Int
        get() = (h shl 8) or l
        set(value) {
            h = (value shr 8) and 0xFF
            l = value and 0xFF
        }

    var af: Int
        get() = (a shl 8) or f
        set(value) {
            a = (value shr 8) and 0xFF
            f = value and 0xFF
        }

    fun reset() {
        a = 0xFF
        f = 0xFF
        b = 0xFF
        c = 0xFF
        d = 0xFF
        e = 0xFF
        h = 0xFF
        l = 0xFF
        aPrime = 0
        fPrime = 0
        bPrime = 0
        cPrime = 0
        dPrime = 0
        ePrime = 0
        hPrime = 0
        lPrime = 0
        ix = 0xFFFF
        iy = 0xFFFF
        sp = 0xDFF0
        pc = 0x0000
        i = 0
        r = 0
        iff1 = false
        iff2 = false
        im = 1
        halted = false
        eiDelay = 0
    }

    private fun fetch8(): Int {
        val byte = memory.read8(pc)
        pc = (pc + 1) and 0xFFFF
        return byte
    }

    private fun fetch16(): Int {
        val low = fetch8()
        val high = fetch8()
        return (high shl 8) or low
    }

    private fun push16(value: Int) {
        sp = (sp - 1) and 0xFFFF
        memory.write8(sp, (value shr 8) and 0xFF)
        sp = (sp - 1) and 0xFFFF
        memory.write8(sp, value and 0xFF)
    }

    private fun pop16(): Int {
        val low = memory.read8(sp)
        sp = (sp + 1) and 0xFFFF
        val high = memory.read8(sp)
        sp = (sp + 1) and 0xFFFF
        return (high shl 8) or low
    }

    fun triggerInterrupt(): Boolean {
        if (iff1 && eiDelay == 0) {
            iff1 = false
            iff2 = false
            halted = false
            push16(pc)
            pc = when (im) {
                1 -> 0x0038
                2 -> {
                    val vectorAddr = ((i and 0xFF) shl 8) or 0xFF
                    memory.read16(vectorAddr)
                }
                else -> 0x0038
            }
            return true
        }
        return false
    }

    fun triggerNmi() {
        iff1 = false
        halted = false
        eiDelay = 0
        push16(pc)
        pc = 0x0066
    }

    /**
     * Execute one Z80 instruction and return cycles taken.
     */
    fun step(): Int {
        if (eiDelay > 0) {
            eiDelay--
            if (eiDelay == 0) {
                iff1 = true
                iff2 = true
            }
        }

        if (halted) return 4

        val opcode = fetch8()
        r = (r + 1) and 0x7F

        return when (opcode) {
            0x00 -> 4 // NOP
            0x01 -> { bc = fetch16(); 10 } // LD BC, nn
            0x02 -> { memory.write8(bc, a); 7 } // LD (BC), A
            0x03 -> { bc = (bc + 1) and 0xFFFF; 6 } // INC BC
            0x04 -> { b = inc8(b); 4 } // INC B
            0x05 -> { b = dec8(b); 4 } // DEC B
            0x06 -> { b = fetch8(); 7 } // LD B, n
            0x07 -> { rlca(); 4 } // RLCA
            0x08 -> { // EX AF, AF'
                val tmpA = a; val tmpF = f
                a = aPrime; f = fPrime
                aPrime = tmpA; fPrime = tmpF
                4
            }
            0x09 -> { hl = add16(hl, bc); 11 } // ADD HL, BC
            0x0A -> { a = memory.read8(bc); 7 } // LD A, (BC)
            0x0B -> { bc = (bc - 1) and 0xFFFF; 6 } // DEC BC
            0x0C -> { c = inc8(c); 4 } // INC C
            0x0D -> { c = dec8(c); 4 } // DEC C
            0x0E -> { c = fetch8(); 7 } // LD C, n
            0x0F -> { rrca(); 4 } // RRCA

            0x10 -> { // DJNZ e
                val offset = fetch8().toByte()
                b = (b - 1) and 0xFF
                if (b != 0) { pc = (pc + offset) and 0xFFFF; 13 } else 8
            }
            0x11 -> { de = fetch16(); 10 } // LD DE, nn
            0x12 -> { memory.write8(de, a); 7 } // LD (DE), A
            0x13 -> { de = (de + 1) and 0xFFFF; 6 } // INC DE
            0x14 -> { d = inc8(d); 4 } // INC D
            0x15 -> { d = dec8(d); 4 } // DEC D
            0x16 -> { d = fetch8(); 7 } // LD D, n
            0x17 -> { rla(); 4 } // RLA
            0x18 -> { val off = fetch8().toByte(); pc = (pc + off) and 0xFFFF; 12 } // JR e
            0x19 -> { hl = add16(hl, de); 11 } // ADD HL, DE
            0x1A -> { a = memory.read8(de); 7 } // LD A, (DE)
            0x1B -> { de = (de - 1) and 0xFFFF; 6 } // DEC DE
            0x1C -> { e = inc8(e); 4 } // INC E
            0x1D -> { e = dec8(e); 4 } // DEC E
            0x1E -> { e = fetch8(); 7 } // LD E, n
            0x1F -> { rra(); 4 } // RRA

            0x20 -> { // JR NZ, e
                val off = fetch8().toByte()
                if ((f and FLAG_Z) == 0) { pc = (pc + off) and 0xFFFF; 12 } else 7
            }
            0x21 -> { hl = fetch16(); 10 } // LD HL, nn
            0x22 -> { val nn = fetch16(); memory.write16(nn, hl); 16 } // LD (nn), HL
            0x23 -> { hl = (hl + 1) and 0xFFFF; 6 } // INC HL
            0x24 -> { h = inc8(h); 4 } // INC H
            0x25 -> { h = dec8(h); 4 } // DEC H
            0x26 -> { h = fetch8(); 7 } // LD H, n
            0x27 -> { daa(); 4 } // DAA
            0x28 -> { // JR Z, e
                val off = fetch8().toByte()
                if ((f and FLAG_Z) != 0) { pc = (pc + off) and 0xFFFF; 12 } else 7
            }
            0x29 -> { hl = add16(hl, hl); 11 } // ADD HL, HL
            0x2A -> { val nn = fetch16(); hl = memory.read16(nn); 16 } // LD HL, (nn)
            0x2B -> { hl = (hl - 1) and 0xFFFF; 6 } // DEC HL
            0x2C -> { l = inc8(l); 4 } // INC L
            0x2D -> { l = dec8(l); 4 } // DEC L
            0x2E -> { l = fetch8(); 7 } // LD L, n
            0x2F -> { cpl(); 4 } // CPL

            0x30 -> { // JR NC, e
                val off = fetch8().toByte()
                if ((f and FLAG_C) == 0) { pc = (pc + off) and 0xFFFF; 12 } else 7
            }
            0x31 -> { sp = fetch16(); 10 } // LD SP, nn
            0x32 -> { val nn = fetch16(); memory.write8(nn, a); 13 } // LD (nn), A
            0x33 -> { sp = (sp + 1) and 0xFFFF; 6 } // INC SP
            0x34 -> { val v = memory.read8(hl); memory.write8(hl, inc8(v)); 11 } // INC (HL)
            0x35 -> { val v = memory.read8(hl); memory.write8(hl, dec8(v)); 11 } // DEC (HL)
            0x36 -> { val n = fetch8(); memory.write8(hl, n); 10 } // LD (HL), n
            0x37 -> { scf(); 4 } // SCF
            0x38 -> { // JR C, e
                val off = fetch8().toByte()
                if ((f and FLAG_C) != 0) { pc = (pc + off) and 0xFFFF; 12 } else 7
            }
            0x39 -> { hl = add16(hl, sp); 11 } // ADD HL, SP
            0x3A -> { val nn = fetch16(); a = memory.read8(nn); 13 } // LD A, (nn)
            0x3B -> { sp = (sp - 1) and 0xFFFF; 6 } // DEC SP
            0x3C -> { a = inc8(a); 4 } // INC A
            0x3D -> { a = dec8(a); 4 } // DEC A
            0x3E -> { a = fetch8(); 7 } // LD A, n
            0x3F -> { ccf(); 4 } // CCF

            // 8-bit Load LD r, r'
            in 0x40..0x7F -> {
                if (opcode == 0x76) {
                    halted = true
                    4
                } else {
                    executeLd8(opcode)
                }
            }

            // ALU Operations (ADD, ADC, SUB, SBC, AND, XOR, OR, CP)
            in 0x80..0xBF -> executeAlu(opcode)

            0xC0 -> { if ((f and FLAG_Z) == 0) { pc = pop16(); 11 } else 5 } // RET NZ
            0xC1 -> { bc = pop16(); 10 } // POP BC
            0xC2 -> { val nn = fetch16(); if ((f and FLAG_Z) == 0) { pc = nn; 10 } else 10 } // JP NZ, nn
            0xC3 -> { pc = fetch16(); 10 } // JP nn
            0xC4 -> { val nn = fetch16(); if ((f and FLAG_Z) == 0) { push16(pc); pc = nn; 17 } else 10 } // CALL NZ, nn
            0xC5 -> { push16(bc); 11 } // PUSH BC
            0xC6 -> { val n = fetch8(); add8(n); 7 } // ADD A, n
            0xC7 -> { push16(pc); pc = 0x0000; 11 } // RST 00H
            0xC8 -> { if ((f and FLAG_Z) != 0) { pc = pop16(); 11 } else 5 } // RET Z
            0xC9 -> { pc = pop16(); 10 } // RET
            0xCA -> { val nn = fetch16(); if ((f and FLAG_Z) != 0) { pc = nn; 10 } else 10 } // JP Z, nn
            0xCB -> executeCb() // Bit instructions prefix
            0xCC -> { val nn = fetch16(); if ((f and FLAG_Z) != 0) { push16(pc); pc = nn; 17 } else 10 } // CALL Z, nn
            0xCD -> { val nn = fetch16(); push16(pc); pc = nn; 17 } // CALL nn
            0xCE -> { val n = fetch8(); adc8(n); 7 } // ADC A, n
            0xCF -> { push16(pc); pc = 0x0008; 11 } // RST 08H

            0xD0 -> { if ((f and FLAG_C) == 0) { pc = pop16(); 11 } else 5 } // RET NC
            0xD1 -> { de = pop16(); 10 } // POP DE
            0xD2 -> { val nn = fetch16(); if ((f and FLAG_C) == 0) { pc = nn; 10 } else 10 } // JP NC, nn
            0xD3 -> { val port = fetch8(); memory.writePort(port, a); 11 } // OUT (n), A
            0xD4 -> { val nn = fetch16(); if ((f and FLAG_C) == 0) { push16(pc); pc = nn; 17 } else 10 } // CALL NC, nn
            0xD5 -> { push16(de); 11 } // PUSH DE
            0xD6 -> { val n = fetch8(); sub8(n); 7 } // SUB n
            0xD7 -> { push16(pc); pc = 0x0010; 11 } // RST 10H
            0xD8 -> { if ((f and FLAG_C) != 0) { pc = pop16(); 11 } else 5 } // RET C
            0xD9 -> { // EXX
                val tB = b; val tC = c; val tD = d; val tE = e; val tH = h; val tL = l
                b = bPrime; c = cPrime; d = dPrime; e = ePrime; h = hPrime; l = lPrime
                bPrime = tB; cPrime = tC; dPrime = tD; ePrime = tE; hPrime = tH; lPrime = tL
                4
            }
            0xDA -> { val nn = fetch16(); if ((f and FLAG_C) != 0) { pc = nn; 10 } else 10 } // JP C, nn
            0xDB -> { val port = fetch8(); a = memory.readPort(port); 11 } // IN A, (n)
            0xDC -> { val nn = fetch16(); if ((f and FLAG_C) != 0) { push16(pc); pc = nn; 17 } else 10 } // CALL C, nn
            0xDD -> executeDd() // IX Prefix
            0xDE -> { val n = fetch8(); sbc8(n); 7 } // SBC A, n
            0xDF -> { push16(pc); pc = 0x0018; 11 } // RST 18H

            0xE0 -> { if ((f and FLAG_PV) == 0) { pc = pop16(); 11 } else 5 } // RET PO
            0xE1 -> { hl = pop16(); 10 } // POP HL
            0xE2 -> { val nn = fetch16(); if ((f and FLAG_PV) == 0) { pc = nn; 10 } else 10 } // JP PO, nn
            0xE3 -> { val tmp = hl; hl = memory.read16(sp); memory.write16(sp, tmp); 19 } // EX (SP), HL
            0xE4 -> { val nn = fetch16(); if ((f and FLAG_PV) == 0) { push16(pc); pc = nn; 17 } else 10 } // CALL PO, nn
            0xE5 -> { push16(hl); 11 } // PUSH HL
            0xE6 -> { val n = fetch8(); and8(n); 7 } // AND n
            0xE7 -> { push16(pc); pc = 0x0020; 11 } // RST 20H
            0xE8 -> { if ((f and FLAG_PV) != 0) { pc = pop16(); 11 } else 5 } // RET PE
            0xE9 -> { pc = hl; 4 } // JP (HL)
            0xEA -> { val nn = fetch16(); if ((f and FLAG_PV) != 0) { pc = nn; 10 } else 10 } // JP PE, nn
            0xEB -> { val tD = d; val tE = e; d = h; e = l; h = tD; l = tE; 4 } // EX DE, HL
            0xEC -> { val nn = fetch16(); if ((f and FLAG_PV) != 0) { push16(pc); pc = nn; 17 } else 10 } // CALL PE, nn
            0xED -> executeEd() // Extended Instructions
            0xEE -> { val n = fetch8(); xor8(n); 7 } // XOR n
            0xEF -> { push16(pc); pc = 0x0028; 11 } // RST 28H

            0xF0 -> { if ((f and FLAG_S) == 0) { pc = pop16(); 11 } else 5 } // RET P
            0xF1 -> { af = pop16(); 10 } // POP AF
            0xF2 -> { val nn = fetch16(); if ((f and FLAG_S) == 0) { pc = nn; 10 } else 10 } // JP P, nn
            0xF3 -> { iff1 = false; iff2 = false; eiDelay = 0; 4 } // DI
            0xF4 -> { val nn = fetch16(); if ((f and FLAG_S) == 0) { push16(pc); pc = nn; 17 } else 10 } // CALL P, nn
            0xF5 -> { push16(af); 11 } // PUSH AF
            0xF6 -> { val n = fetch8(); or8(n); 7 } // OR n
            0xF7 -> { push16(pc); pc = 0x0030; 11 } // RST 30H
            0xF8 -> { if ((f and FLAG_S) != 0) { pc = pop16(); 11 } else 5 } // RET M
            0xF9 -> { sp = hl; 6 } // LD SP, HL
            0xFA -> { val nn = fetch16(); if ((f and FLAG_S) != 0) { pc = nn; 10 } else 10 } // JP M, nn
            0xFB -> { eiDelay = 2; 4 } // EI (delays interrupt by 1 instruction)
            0xFC -> { val nn = fetch16(); if ((f and FLAG_S) != 0) { push16(pc); pc = nn; 17 } else 10 } // CALL M, nn
            0xFD -> executeFd() // IY Prefix
            0xFE -> { val n = fetch8(); cp8(n); 7 } // CP n
            0xFF -> { push16(pc); pc = 0x0038; 11 } // RST 38H

            else -> 4
        }
    }

    private fun executeLd8(opcode: Int): Int {
        val srcVal = when (opcode and 0x07) {
            0 -> b
            1 -> c
            2 -> d
            3 -> e
            4 -> h
            5 -> l
            6 -> memory.read8(hl)
            7 -> a
            else -> 0
        }
        when ((opcode shr 3) and 0x07) {
            0 -> b = srcVal
            1 -> c = srcVal
            2 -> d = srcVal
            3 -> e = srcVal
            4 -> h = srcVal
            5 -> l = srcVal
            6 -> memory.write8(hl, srcVal)
            7 -> a = srcVal
        }
        return if ((opcode and 0x07) == 6 || ((opcode shr 3) and 0x07) == 6) 7 else 4
    }

    private fun executeAlu(opcode: Int): Int {
        val v = when (opcode and 0x07) {
            0 -> b
            1 -> c
            2 -> d
            3 -> e
            4 -> h
            5 -> l
            6 -> memory.read8(hl)
            7 -> a
            else -> 0
        }
        when ((opcode shr 3) and 0x07) {
            0 -> add8(v)
            1 -> adc8(v)
            2 -> sub8(v)
            3 -> sbc8(v)
            4 -> and8(v)
            5 -> xor8(v)
            6 -> or8(v)
            7 -> cp8(v)
        }
        return if ((opcode and 0x07) == 6) 7 else 4
    }

    private fun inc8(value: Int): Int {
        val res = (value + 1) and 0xFF
        f = (f and FLAG_C) or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if ((value and 0x0F) == 0x0F) FLAG_H else 0) or
                (if (value == 0x7F) FLAG_PV else 0)
        return res
    }

    private fun dec8(value: Int): Int {
        val res = (value - 1) and 0xFF
        f = (f and FLAG_C) or
                FLAG_N or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if ((value and 0x0F) == 0) FLAG_H else 0) or
                (if (value == 0x80) FLAG_PV else 0)
        return res
    }

    private fun add8(value: Int) {
        val sum = a + value
        val res = sum and 0xFF
        val half = ((a and 0x0F) + (value and 0x0F)) > 0x0F
        val overflow = ((a xor value).inv() and (a xor res) and 0x80) != 0
        f = (if (sum > 0xFF) FLAG_C else 0) or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
        a = res
    }

    private fun adc8(value: Int) {
        val carry = if ((f and FLAG_C) != 0) 1 else 0
        val sum = a + value + carry
        val res = sum and 0xFF
        val half = ((a and 0x0F) + (value and 0x0F) + carry) > 0x0F
        val overflow = ((a xor value).inv() and (a xor res) and 0x80) != 0
        f = (if (sum > 0xFF) FLAG_C else 0) or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
        a = res
    }

    private fun sub8(value: Int) {
        val diff = a - value
        val res = diff and 0xFF
        val half = (a and 0x0F) < (value and 0x0F)
        val overflow = ((a xor value) and (a xor res) and 0x80) != 0
        f = (if (diff < 0) FLAG_C else 0) or
                FLAG_N or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
        a = res
    }

    private fun sbc8(value: Int) {
        val carry = if ((f and FLAG_C) != 0) 1 else 0
        val diff = a - value - carry
        val res = diff and 0xFF
        val half = (a and 0x0F) < ((value and 0x0F) + carry)
        val overflow = ((a xor value) and (a xor res) and 0x80) != 0
        f = (if (diff < 0) FLAG_C else 0) or
                FLAG_N or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
        a = res
    }

    private fun and8(value: Int) {
        a = a and value
        f = FLAG_H or (if (a == 0) FLAG_Z else 0) or (a and FLAG_S) or (if (hasEvenParity(a)) FLAG_PV else 0)
    }

    private fun xor8(value: Int) {
        a = a xor value
        f = (if (a == 0) FLAG_Z else 0) or (a and FLAG_S) or (if (hasEvenParity(a)) FLAG_PV else 0)
    }

    private fun or8(value: Int) {
        a = a or value
        f = (if (a == 0) FLAG_Z else 0) or (a and FLAG_S) or (if (hasEvenParity(a)) FLAG_PV else 0)
    }

    private fun cp8(value: Int) {
        val diff = a - value
        val res = diff and 0xFF
        val half = (a and 0x0F) < (value and 0x0F)
        val overflow = ((a xor value) and (a xor res) and 0x80) != 0
        f = (if (diff < 0) FLAG_C else 0) or
                FLAG_N or
                (if (res == 0) FLAG_Z else 0) or
                (res and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
    }

    private fun add16(target: Int, value: Int): Int {
        val sum = target + value
        val res = sum and 0xFFFF
        val half = ((target and 0x0FFF) + (value and 0x0FFF)) > 0x0FFF
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or
                (if (sum > 0xFFFF) FLAG_C else 0) or
                (if (half) FLAG_H else 0)
        return res
    }

    private fun rlca() {
        val carry = (a shr 7) and 1
        a = ((a shl 1) or carry) and 0xFF
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or (if (carry != 0) FLAG_C else 0)
    }

    private fun rrca() {
        val carry = a and 1
        a = ((a shr 1) or (carry shl 7)) and 0xFF
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or (if (carry != 0) FLAG_C else 0)
    }

    private fun rla() {
        val carry = (a shr 7) and 1
        val oldCarry = if ((f and FLAG_C) != 0) 1 else 0
        a = ((a shl 1) or oldCarry) and 0xFF
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or (if (carry != 0) FLAG_C else 0)
    }

    private fun rra() {
        val carry = a and 1
        val oldCarry = if ((f and FLAG_C) != 0) 1 else 0
        a = ((a shr 1) or (oldCarry shl 7)) and 0xFF
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or (if (carry != 0) FLAG_C else 0)
    }

    private fun daa() {
        var correction = 0
        var carry = (f and FLAG_C) != 0
        val half = (f and FLAG_H) != 0
        val subtract = (f and FLAG_N) != 0

        if (half || (!subtract && (a and 0x0F) > 9)) {
            correction = correction or 0x06
        }
        if (carry || (!subtract && a > 0x99)) {
            correction = correction or 0x60
            carry = true
        }

        a = (if (subtract) a - correction else a + correction) and 0xFF
        f = (if (carry) FLAG_C else 0) or
                (if (subtract) FLAG_N else 0) or
                (if (a == 0) FLAG_Z else 0) or
                (a and FLAG_S) or
                (if (hasEvenParity(a)) FLAG_PV else 0)
    }

    private fun cpl() {
        a = a.inv() and 0xFF
        f = f or (FLAG_H or FLAG_N)
    }

    private fun scf() {
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or FLAG_C
    }

    private fun ccf() {
        val carry = (f and FLAG_C) != 0
        f = (f and (FLAG_Z or FLAG_S or FLAG_PV)) or
                (if (carry) FLAG_H else FLAG_C)
    }

    private fun hasEvenParity(v: Int): Boolean {
        var p = v xor (v shr 1)
        p = p xor (p shr 2)
        p = p xor (p shr 4)
        return (p and 1) == 0
    }

    private fun executeCb(): Int {
        val op = fetch8()
        val bit = (op shr 3) and 0x07
        val reg = op and 0x07

        var v = when (reg) {
            0 -> b; 1 -> c; 2 -> d; 3 -> e; 4 -> h; 5 -> l; 6 -> memory.read8(hl); 7 -> a; else -> 0
        }

        when (op shr 6) {
            0 -> { // Shifts / Rotates
                v = when (bit) {
                    0 -> { val c = (v shr 7) and 1; val r = ((v shl 1) or c) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RLC
                    1 -> { val c = v and 1; val r = ((v shr 1) or (c shl 7)) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RRC
                    2 -> { val c = (v shr 7) and 1; val oldC = if ((f and FLAG_C) != 0) 1 else 0; val r = ((v shl 1) or oldC) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RL
                    3 -> { val c = v and 1; val oldC = if ((f and FLAG_C) != 0) 1 else 0; val r = ((v shr 1) or (oldC shl 7)) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RR
                    4 -> { val c = (v shr 7) and 1; val r = (v shl 1) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SLA
                    5 -> { val c = v and 1; val r = ((v shr 1) or (v and 0x80)) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SRA
                    6 -> { val c = (v shr 7) and 1; val r = ((v shl 1) or 1) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SLL
                    7 -> { val c = v and 1; val r = (v shr 1) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SRL
                    else -> v
                }
            }
            1 -> { // BIT b, r
                val isSet = (v and (1 shl bit)) != 0
                f = (f and FLAG_C) or FLAG_H or (if (!isSet) (FLAG_Z or FLAG_PV) else 0) or (if (bit == 7 && isSet) FLAG_S else 0)
                return if (reg == 6) 12 else 8
            }
            2 -> { // RES b, r
                v = v and (1 shl bit).inv()
            }
            3 -> { // SET b, r
                v = v or (1 shl bit)
            }
        }

        when (reg) {
            0 -> b = v; 1 -> c = v; 2 -> d = v; 3 -> e = v; 4 -> h = v; 5 -> l = v; 6 -> memory.write8(hl, v); 7 -> a = v
        }
        return if (reg == 6) 15 else 8
    }

    private fun executeDd(): Int {
        val op = fetch8()
        when (op) {
            0x21 -> { ix = fetch16(); return 14 } // LD IX, nn
            0x22 -> { val nn = fetch16(); memory.write16(nn, ix); return 20 } // LD (nn), IX
            0x2A -> { val nn = fetch16(); ix = memory.read16(nn); return 20 } // LD IX, (nn)
            0xE1 -> { ix = pop16(); return 14 } // POP IX
            0xE5 -> { push16(ix); return 15 } // PUSH IX
            0xE9 -> { pc = ix; return 8 } // JP (IX)
            0xF9 -> { sp = ix; return 10 } // LD SP, IX
            0xE3 -> { val tmp = ix; ix = memory.read16(sp); memory.write16(sp, tmp); return 23 } // EX (SP), IX
            0x09 -> { ix = add16(ix, bc); return 15 } // ADD IX, BC
            0x19 -> { ix = add16(ix, de); return 15 } // ADD IX, DE
            0x29 -> { ix = add16(ix, ix); return 15 } // ADD IX, IX
            0x39 -> { ix = add16(ix, sp); return 15 } // ADD IX, SP
            0x23 -> { ix = (ix + 1) and 0xFFFF; return 10 } // INC IX
            0x2B -> { ix = (ix - 1) and 0xFFFF; return 10 } // DEC IX

            // 8-bit loads from (IX+d)
            0x46 -> { val disp = fetch8().toByte(); b = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD B, (IX+d)
            0x4E -> { val disp = fetch8().toByte(); c = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD C, (IX+d)
            0x56 -> { val disp = fetch8().toByte(); d = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD D, (IX+d)
            0x5E -> { val disp = fetch8().toByte(); e = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD E, (IX+d)
            0x66 -> { val disp = fetch8().toByte(); h = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD H, (IX+d)
            0x6E -> { val disp = fetch8().toByte(); l = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD L, (IX+d)
            0x7E -> { val disp = fetch8().toByte(); a = memory.read8((ix + disp) and 0xFFFF); return 19 } // LD A, (IX+d)

            // 8-bit stores to (IX+d)
            0x70 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, b); return 19 } // LD (IX+d), B
            0x71 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, c); return 19 } // LD (IX+d), C
            0x72 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, d); return 19 } // LD (IX+d), D
            0x73 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, e); return 19 } // LD (IX+d), E
            0x74 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, h); return 19 } // LD (IX+d), H
            0x75 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, l); return 19 } // LD (IX+d), L
            0x77 -> { val disp = fetch8().toByte(); memory.write8((ix + disp) and 0xFFFF, a); return 19 } // LD (IX+d), A
            0x36 -> { val disp = fetch8().toByte(); val n = fetch8(); memory.write8((ix + disp) and 0xFFFF, n); return 19 } // LD (IX+d), n

            // Arithmetic on (IX+d)
            0x34 -> { val disp = fetch8().toByte(); val addr = (ix + disp) and 0xFFFF; memory.write8(addr, inc8(memory.read8(addr))); return 23 } // INC (IX+d)
            0x35 -> { val disp = fetch8().toByte(); val addr = (ix + disp) and 0xFFFF; memory.write8(addr, dec8(memory.read8(addr))); return 23 } // DEC (IX+d)
            0x86 -> { val disp = fetch8().toByte(); add8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // ADD A, (IX+d)
            0x8E -> { val disp = fetch8().toByte(); adc8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // ADC A, (IX+d)
            0x96 -> { val disp = fetch8().toByte(); sub8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // SUB (IX+d)
            0x9E -> { val disp = fetch8().toByte(); sbc8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // SBC A, (IX+d)
            0xA6 -> { val disp = fetch8().toByte(); and8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // AND (IX+d)
            0xAE -> { val disp = fetch8().toByte(); xor8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // XOR (IX+d)
            0xB6 -> { val disp = fetch8().toByte(); or8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // OR (IX+d)
            0xBE -> { val disp = fetch8().toByte(); cp8(memory.read8((ix + disp) and 0xFFFF)); return 19 } // CP (IX+d)

            // DDCB prefix: bit instructions on (IX+d)
            0xCB -> return executeIndexedCb(ix)

            else -> {
                // If unrecognized DD prefix, rewind PC and execute standard opcode
                pc = (pc - 1) and 0xFFFF
                return step()
            }
        }
    }

    private fun executeFd(): Int {
        val op = fetch8()
        when (op) {
            0x21 -> { iy = fetch16(); return 14 } // LD IY, nn
            0x22 -> { val nn = fetch16(); memory.write16(nn, iy); return 20 } // LD (nn), IY
            0x2A -> { val nn = fetch16(); iy = memory.read16(nn); return 20 } // LD IY, (nn)
            0xE1 -> { iy = pop16(); return 14 } // POP IY
            0xE5 -> { push16(iy); return 15 } // PUSH IY
            0xE9 -> { pc = iy; return 8 } // JP (IY)
            0xF9 -> { sp = iy; return 10 } // LD SP, IY
            0xE3 -> { val tmp = iy; iy = memory.read16(sp); memory.write16(sp, tmp); return 23 } // EX (SP), IY
            0x09 -> { iy = add16(iy, bc); return 15 } // ADD IY, BC
            0x19 -> { iy = add16(iy, de); return 15 } // ADD IY, DE
            0x29 -> { iy = add16(iy, iy); return 15 } // ADD IY, IY
            0x39 -> { iy = add16(iy, sp); return 15 } // ADD IY, SP
            0x23 -> { iy = (iy + 1) and 0xFFFF; return 10 } // INC IY
            0x2B -> { iy = (iy - 1) and 0xFFFF; return 10 } // DEC IY

            // 8-bit loads from (IY+d)
            0x46 -> { val disp = fetch8().toByte(); b = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD B, (IY+d)
            0x4E -> { val disp = fetch8().toByte(); c = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD C, (IY+d)
            0x56 -> { val disp = fetch8().toByte(); d = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD D, (IY+d)
            0x5E -> { val disp = fetch8().toByte(); e = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD E, (IY+d)
            0x66 -> { val disp = fetch8().toByte(); h = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD H, (IY+d)
            0x6E -> { val disp = fetch8().toByte(); l = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD L, (IY+d)
            0x7E -> { val disp = fetch8().toByte(); a = memory.read8((iy + disp) and 0xFFFF); return 19 } // LD A, (IY+d)

            // 8-bit stores to (IY+d)
            0x70 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, b); return 19 } // LD (IY+d), B
            0x71 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, c); return 19 } // LD (IY+d), C
            0x72 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, d); return 19 } // LD (IY+d), D
            0x73 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, e); return 19 } // LD (IY+d), E
            0x74 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, h); return 19 } // LD (IY+d), H
            0x75 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, l); return 19 } // LD (IY+d), L
            0x77 -> { val disp = fetch8().toByte(); memory.write8((iy + disp) and 0xFFFF, a); return 19 } // LD (IY+d), A
            0x36 -> { val disp = fetch8().toByte(); val n = fetch8(); memory.write8((iy + disp) and 0xFFFF, n); return 19 } // LD (IY+d), n

            // Arithmetic on (IY+d)
            0x34 -> { val disp = fetch8().toByte(); val addr = (iy + disp) and 0xFFFF; memory.write8(addr, inc8(memory.read8(addr))); return 23 } // INC (IY+d)
            0x35 -> { val disp = fetch8().toByte(); val addr = (iy + disp) and 0xFFFF; memory.write8(addr, dec8(memory.read8(addr))); return 23 } // DEC (IY+d)
            0x86 -> { val disp = fetch8().toByte(); add8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // ADD A, (IY+d)
            0x8E -> { val disp = fetch8().toByte(); adc8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // ADC A, (IY+d)
            0x96 -> { val disp = fetch8().toByte(); sub8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // SUB (IY+d)
            0x9E -> { val disp = fetch8().toByte(); sbc8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // SBC A, (IY+d)
            0xA6 -> { val disp = fetch8().toByte(); and8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // AND (IY+d)
            0xAE -> { val disp = fetch8().toByte(); xor8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // XOR (IY+d)
            0xB6 -> { val disp = fetch8().toByte(); or8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // OR (IY+d)
            0xBE -> { val disp = fetch8().toByte(); cp8(memory.read8((iy + disp) and 0xFFFF)); return 19 } // CP (IY+d)

            // FDCB prefix: bit instructions on (IY+d)
            0xCB -> return executeIndexedCb(iy)

            else -> {
                // If unrecognized FD prefix, rewind PC and execute standard opcode
                pc = (pc - 1) and 0xFFFF
                return step()
            }
        }
    }

    private fun executeIndexedCb(baseReg: Int): Int {
        val d = fetch8().toByte()
        val op = fetch8()
        val addr = (baseReg + d) and 0xFFFF
        val bit = (op shr 3) and 0x07
        var v = memory.read8(addr)

        when (op shr 6) {
            0 -> { // Shifts / Rotates on (IX/IY+d)
                v = when (bit) {
                    0 -> { val c = (v shr 7) and 1; val r = ((v shl 1) or c) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RLC
                    1 -> { val c = v and 1; val r = ((v shr 1) or (c shl 7)) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RRC
                    2 -> { val c = (v shr 7) and 1; val oldC = if ((f and FLAG_C) != 0) 1 else 0; val r = ((v shl 1) or oldC) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RL
                    3 -> { val c = v and 1; val oldC = if ((f and FLAG_C) != 0) 1 else 0; val r = ((v shr 1) or (oldC shl 7)) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // RR
                    4 -> { val c = (v shr 7) and 1; val r = (v shl 1) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SLA
                    5 -> { val c = v and 1; val r = ((v shr 1) or (v and 0x80)) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SRA
                    6 -> { val c = (v shr 7) and 1; val r = ((v shl 1) or 1) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SLL
                    7 -> { val c = v and 1; val r = (v shr 1) and 0xFF; f = (if (c != 0) FLAG_C else 0) or (if (r == 0) FLAG_Z else 0) or (r and FLAG_S); r } // SRL
                    else -> v
                }
                memory.write8(addr, v)
                return 23
            }
            1 -> { // BIT b, (IX/IY+d)
                val isSet = (v and (1 shl bit)) != 0
                f = (f and FLAG_C) or FLAG_H or (if (!isSet) (FLAG_Z or FLAG_PV) else 0) or (if (bit == 7 && isSet) FLAG_S else 0)
                return 20
            }
            2 -> { // RES b, (IX/IY+d)
                v = v and (1 shl bit).inv()
                memory.write8(addr, v)
                return 23
            }
            3 -> { // SET b, (IX/IY+d)
                v = v or (1 shl bit)
                memory.write8(addr, v)
                return 23
            }
            else -> return 20
        }
    }

    private fun executeEd(): Int {
        val op = fetch8()
        when (op) {
            0x47 -> { i = a; return 9 } // LD I, A
            0x57 -> { a = i; return 9 } // LD A, I
            0x4F -> { r = a; return 9 } // LD R, A
            0x5F -> { a = r; return 9 } // LD A, R
            0x42 -> { hl = sbc16(hl, bc); return 15 } // SBC HL, BC
            0x52 -> { hl = sbc16(hl, de); return 15 } // SBC HL, DE
            0x62 -> { hl = sbc16(hl, hl); return 15 } // SBC HL, HL
            0x72 -> { hl = sbc16(hl, sp); return 15 } // SBC HL, SP
            0x4A -> { hl = adc16(hl, bc); return 15 } // ADC HL, BC
            0x5A -> { hl = adc16(hl, de); return 15 } // ADC HL, DE
            0x6A -> { hl = adc16(hl, hl); return 15 } // ADC HL, HL
            0x7A -> { hl = adc16(hl, sp); return 15 } // ADC HL, SP
            0x43 -> { val nn = fetch16(); memory.write16(nn, bc); return 20 } // LD (nn), BC
            0x53 -> { val nn = fetch16(); memory.write16(nn, de); return 20 } // LD (nn), DE
            0x63 -> { val nn = fetch16(); memory.write16(nn, hl); return 20 } // LD (nn), HL
            0x73 -> { val nn = fetch16(); memory.write16(nn, sp); return 20 } // LD (nn), SP
            0x4B -> { val nn = fetch16(); bc = memory.read16(nn); return 20 } // LD BC, (nn)
            0x5B -> { val nn = fetch16(); de = memory.read16(nn); return 20 } // LD DE, (nn)
            0x6B -> { val nn = fetch16(); hl = memory.read16(nn); return 20 } // LD HL, (nn)
            0x7B -> { val nn = fetch16(); sp = memory.read16(nn); return 20 } // LD SP, (nn)
            0x44, 0x4C, 0x54, 0x5C, 0x64, 0x6C, 0x74, 0x7C -> { // NEG
                val orig = a
                a = (0 - a) and 0xFF
                val overflow = orig == 0x80
                val half = (0 and 0x0F) < (orig and 0x0F)
                f = FLAG_N or (if (orig != 0) FLAG_C else 0) or (if (a == 0) FLAG_Z else 0) or (a and FLAG_S) or (if (half) FLAG_H else 0) or (if (overflow) FLAG_PV else 0)
                return 8
            }
            0x45, 0x55, 0x65, 0x75 -> { pc = pop16(); iff1 = iff2; return 14 } // RETN
            0x4D, 0x5D, 0x6D, 0x7D -> { pc = pop16(); return 14 } // RETI
            0x46, 0x66 -> { im = 0; return 8 } // IM 0
            0x56, 0x76 -> { im = 1; return 8 } // IM 1
            0x5E, 0x7E -> { im = 2; return 8 } // IM 2

            // IN r, (C)
            0x40 -> { b = memory.readPort(c); f = (f and FLAG_C) or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S); return 12 } // IN B, (C)
            0x48 -> { c = memory.readPort(c); f = (f and FLAG_C) or (if (c == 0) FLAG_Z else 0) or (c and FLAG_S); return 12 } // IN C, (C)
            0x50 -> { d = memory.readPort(c); f = (f and FLAG_C) or (if (d == 0) FLAG_Z else 0) or (d and FLAG_S); return 12 } // IN D, (C)
            0x58 -> { e = memory.readPort(c); f = (f and FLAG_C) or (if (e == 0) FLAG_Z else 0) or (e and FLAG_S); return 12 } // IN E, (C)
            0x60 -> { h = memory.readPort(c); f = (f and FLAG_C) or (if (h == 0) FLAG_Z else 0) or (h and FLAG_S); return 12 } // IN H, (C)
            0x68 -> { l = memory.readPort(c); f = (f and FLAG_C) or (if (l == 0) FLAG_Z else 0) or (l and FLAG_S); return 12 } // IN L, (C)
            0x70 -> { val temp = memory.readPort(c); f = (f and FLAG_C) or (if (temp == 0) FLAG_Z else 0) or (temp and FLAG_S); return 12 } // IN (HL)/(F), (C)
            0x78 -> { a = memory.readPort(c); f = (f and FLAG_C) or (if (a == 0) FLAG_Z else 0) or (a and FLAG_S); return 12 } // IN A, (C)

            // OUT (C), r
            0x41 -> { memory.writePort(c, b); return 12 } // OUT (C), B
            0x49 -> { memory.writePort(c, c); return 12 } // OUT (C), C
            0x51 -> { memory.writePort(c, d); return 12 } // OUT (C), D
            0x59 -> { memory.writePort(c, e); return 12 } // OUT (C), E
            0x61 -> { memory.writePort(c, h); return 12 } // OUT (C), H
            0x69 -> { memory.writePort(c, l); return 12 } // OUT (C), L
            0x71 -> { memory.writePort(c, 0); return 12 } // OUT (C), 0
            0x79 -> { memory.writePort(c, a); return 12 } // OUT (C), A

            // Block memory instructions
            0xA0 -> { // LDI
                memory.write8(de, memory.read8(hl))
                hl = (hl + 1) and 0xFFFF
                de = (de + 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and (FLAG_C or FLAG_Z or FLAG_S)) or (if (bc != 0) FLAG_PV else 0)
                return 16
            }
            0xA1 -> { // CPI
                val v = memory.read8(hl)
                val diff = a - v
                hl = (hl + 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and FLAG_C) or FLAG_N or (if (diff == 0) FLAG_Z else 0) or (diff and FLAG_S) or (if (bc != 0) FLAG_PV else 0)
                return 16
            }
            0xA2 -> { // INI
                val v = memory.readPort(c)
                memory.write8(hl, v)
                hl = (hl + 1) and 0xFFFF
                b = (b - 1) and 0xFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                return 16
            }
            0xA3 -> { // OUTI
                val v = memory.read8(hl)
                b = (b - 1) and 0xFF
                memory.writePort(c, v)
                hl = (hl + 1) and 0xFFFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                return 16
            }
            0xA8 -> { // LDD
                memory.write8(de, memory.read8(hl))
                hl = (hl - 1) and 0xFFFF
                de = (de - 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and (FLAG_C or FLAG_Z or FLAG_S)) or (if (bc != 0) FLAG_PV else 0)
                return 16
            }
            0xA9 -> { // CPD
                val v = memory.read8(hl)
                val diff = a - v
                hl = (hl - 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and FLAG_C) or FLAG_N or (if (diff == 0) FLAG_Z else 0) or (diff and FLAG_S) or (if (bc != 0) FLAG_PV else 0)
                return 16
            }
            0xAA -> { // IND
                val v = memory.readPort(c)
                memory.write8(hl, v)
                hl = (hl - 1) and 0xFFFF
                b = (b - 1) and 0xFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                return 16
            }
            0xAB -> { // OUTD
                val v = memory.read8(hl)
                b = (b - 1) and 0xFF
                memory.writePort(c, v)
                hl = (hl - 1) and 0xFFFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                return 16
            }

            0xB0 -> { // LDIR
                memory.write8(de, memory.read8(hl))
                hl = (hl + 1) and 0xFFFF
                de = (de + 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and (FLAG_C or FLAG_Z or FLAG_S))
                if (bc != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xB1 -> { // CPIR
                val v = memory.read8(hl)
                val diff = a - v
                hl = (hl + 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and FLAG_C) or FLAG_N or (if (diff == 0) FLAG_Z else 0) or (diff and FLAG_S) or (if (bc != 0) FLAG_PV else 0)
                if (bc != 0 && diff != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xB2 -> { // INIR
                val v = memory.readPort(c)
                memory.write8(hl, v)
                hl = (hl + 1) and 0xFFFF
                b = (b - 1) and 0xFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                if (b != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xB3 -> { // OTIR (VDP bulk uploads)
                val v = memory.read8(hl)
                b = (b - 1) and 0xFF
                memory.writePort(c, v)
                hl = (hl + 1) and 0xFFFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                if (b != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xB8 -> { // LDDR
                memory.write8(de, memory.read8(hl))
                hl = (hl - 1) and 0xFFFF
                de = (de - 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and (FLAG_C or FLAG_Z or FLAG_S))
                if (bc != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xB9 -> { // CPDR
                val v = memory.read8(hl)
                val diff = a - v
                hl = (hl - 1) and 0xFFFF
                bc = (bc - 1) and 0xFFFF
                f = (f and FLAG_C) or FLAG_N or (if (diff == 0) FLAG_Z else 0) or (diff and FLAG_S) or (if (bc != 0) FLAG_PV else 0)
                if (bc != 0 && diff != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xBA -> { // INDR
                val v = memory.readPort(c)
                memory.write8(hl, v)
                hl = (hl - 1) and 0xFFFF
                b = (b - 1) and 0xFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                if (b != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }
            0xBB -> { // OTDR
                val v = memory.read8(hl)
                b = (b - 1) and 0xFF
                memory.writePort(c, v)
                hl = (hl - 1) and 0xFFFF
                f = FLAG_N or (if (b == 0) FLAG_Z else 0) or (b and FLAG_S)
                if (b != 0) { pc = (pc - 2) and 0xFFFF; return 21 } else return 16
            }

            // Decimal/Nibble Rotate
            0x67 -> { // RRD
                val hlVal = memory.read8(hl)
                val lowA = a and 0x0F
                a = (a and 0xF0) or (hlVal and 0x0F)
                val newHl = ((hlVal shr 4) and 0x0F) or (lowA shl 4)
                memory.write8(hl, newHl)
                f = (f and FLAG_C) or (if (a == 0) FLAG_Z else 0) or (a and FLAG_S)
                return 18
            }
            0x6F -> { // RLD
                val hlVal = memory.read8(hl)
                val lowA = a and 0x0F
                a = (a and 0xF0) or ((hlVal shr 4) and 0x0F)
                val newHl = ((hlVal shl 4) and 0xF0) or lowA
                memory.write8(hl, newHl)
                f = (f and FLAG_C) or (if (a == 0) FLAG_Z else 0) or (a and FLAG_S)
                return 18
            }
            else -> return 8
        }
    }

    private fun adc16(target: Int, value: Int): Int {
        val carry = if ((f and FLAG_C) != 0) 1 else 0
        val sum = target + value + carry
        val res = sum and 0xFFFF
        val half = ((target and 0x0FFF) + (value and 0x0FFF) + carry) > 0x0FFF
        val overflow = ((target xor value).inv() and (target xor res) and 0x8000) != 0
        f = (if (sum > 0xFFFF) FLAG_C else 0) or
                (if (res == 0) FLAG_Z else 0) or
                ((res shr 8) and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
        return res
    }

    private fun sbc16(target: Int, value: Int): Int {
        val carry = if ((f and FLAG_C) != 0) 1 else 0
        val diff = target - value - carry
        val res = diff and 0xFFFF
        val half = (target and 0x0FFF) < ((value and 0x0FFF) + carry)
        val overflow = ((target xor value) and (target xor res) and 0x8000) != 0
        f = (if (diff < 0) FLAG_C else 0) or
                FLAG_N or
                (if (res == 0) FLAG_Z else 0) or
                ((res shr 8) and FLAG_S) or
                (if (half) FLAG_H else 0) or
                (if (overflow) FLAG_PV else 0)
        return res
    }

    fun serializeState(dos: DataOutputStream) {
        dos.writeInt(a); dos.writeInt(f); dos.writeInt(b); dos.writeInt(c)
        dos.writeInt(d); dos.writeInt(e); dos.writeInt(h); dos.writeInt(l)
        dos.writeInt(aPrime); dos.writeInt(fPrime); dos.writeInt(bPrime); dos.writeInt(cPrime)
        dos.writeInt(dPrime); dos.writeInt(ePrime); dos.writeInt(hPrime); dos.writeInt(lPrime)
        dos.writeInt(ix); dos.writeInt(iy); dos.writeInt(sp); dos.writeInt(pc)
        dos.writeInt(i); dos.writeInt(r)
        dos.writeBoolean(iff1); dos.writeBoolean(iff2); dos.writeInt(im); dos.writeBoolean(halted)
        dos.writeInt(eiDelay)
    }

    fun deserializeState(dis: DataInputStream) {
        a = dis.readInt(); f = dis.readInt(); b = dis.readInt(); c = dis.readInt()
        d = dis.readInt(); e = dis.readInt(); h = dis.readInt(); l = dis.readInt()
        aPrime = dis.readInt(); fPrime = dis.readInt(); bPrime = dis.readInt(); cPrime = dis.readInt()
        dPrime = dis.readInt(); ePrime = dis.readInt(); hPrime = dis.readInt(); lPrime = dis.readInt()
        ix = dis.readInt(); iy = dis.readInt(); sp = dis.readInt(); pc = dis.readInt()
        i = dis.readInt(); r = dis.readInt()
        iff1 = dis.readBoolean(); iff2 = dis.readBoolean(); im = dis.readInt(); halted = dis.readBoolean()
        eiDelay = dis.readInt()
    }
}
