package com.example.emulator.core

/**
 * Sega Game Gear / Master System PSG (Programmable Sound Generator - SN76489)
 * Features 3 square-wave tone channels and 1 white/periodic noise channel,
 * with Game Gear stereo panning support (Port $06).
 */
class GameGearPsg {
    // 3 Tone channels + 1 Noise channel
    private val toneRegisters = IntArray(3) { 0 }
    private val toneCounters = FloatArray(3) { 0f }
    private val toneOutputs = FloatArray(3) { 1f }
    private val volumeRegisters = IntArray(4) { 0x0F } // 0 = max volume, 15 = silence

    // Noise channel
    private var noiseRegister = 0
    private var noiseCounter = 0f
    private var noiseShiftRegister = 0x8000
    private var noiseOutput = 1f

    // Game Gear Stereo Panning Register (Port $06)
    // Bits 7-4: Left enable (Noise, Tone 3, Tone 2, Tone 1)
    // Bits 3-0: Right enable (Noise, Tone 3, Tone 2, Tone 1)
    private var stereoRegister = 0xFF

    private var latchedChannel = 0
    private var latchedType = 0 // 0 = Tone/Noise frequency, 1 = Volume

    // Volume table for 2dB logarithmic attenuation steps
    private val volumeTable = FloatArray(16) { i ->
        if (i >= 15) 0.0f
        else Math.pow(10.0, -0.1 * i * 2.0).toFloat() * 0.35f
    }

    fun reset() {
        toneRegisters.fill(0)
        toneCounters.fill(0f)
        toneOutputs.fill(1f)
        volumeRegisters.fill(0x0F)
        noiseRegister = 0
        noiseCounter = 0f
        noiseShiftRegister = 0x8000
        noiseOutput = 1f
        stereoRegister = 0xFF
        latchedChannel = 0
        latchedType = 0
    }

    /**
     * Port $7F / $7E write (Standard SN76489 data)
     */
    fun writePsg(data: Int) {
        val value = data and 0xFF

        if ((value and 0x80) != 0) {
            // Latch / First byte
            latchedChannel = (value shr 5) and 0x03
            latchedType = (value shr 4) and 0x01
            val lowData = value and 0x0F

            if (latchedType == 1) {
                // Volume write
                volumeRegisters[latchedChannel] = lowData
            } else {
                // Frequency low 4 bits (or noise config)
                if (latchedChannel == 3) {
                    noiseRegister = lowData
                    noiseShiftRegister = 0x8000
                } else {
                    toneRegisters[latchedChannel] = (toneRegisters[latchedChannel] and 0x03F0) or lowData
                }
            }
        } else {
            // Second byte (or repeated data)
            val highData = value and 0x3F
            if (latchedType == 0) {
                if (latchedChannel < 3) {
                    toneRegisters[latchedChannel] = (toneRegisters[latchedChannel] and 0x000F) or (highData shl 4)
                } else {
                    noiseRegister = value and 0x07
                    noiseShiftRegister = 0x8000
                }
            } else {
                // Repeated volume byte
                volumeRegisters[latchedChannel] = value and 0x0F
            }
        }
    }

    fun writeData(data: Int) = writePsg(data)

    /**
     * Port $06 write (Game Gear Stereo Panning)
     */
    fun writeStereo(data: Int) {
        stereoRegister = data and 0xFF
    }

    fun readStereo(): Int = stereoRegister

    /**
     * Synthesize audio samples for current frame slice (at 44.1kHz)
     */
    fun generateSamples(count: Int, leftOut: FloatArray, rightOut: FloatArray, offset: Int = 0) {
        // PSG master clock: 3.579545 MHz / 16 = 223721.5 Hz
        val psgClockRate = 223721.5f
        val sampleRate = 44100.0f
        val clocksPerSample = psgClockRate / sampleRate

        for (s in 0 until count) {
            val outIndex = offset + s
            if (outIndex >= leftOut.size || outIndex >= rightOut.size) break

            var sampleLeft = 0.0f
            var sampleRight = 0.0f

            // Clock 3 Tone channels
            for (ch in 0..2) {
                val rawPeriod = toneRegisters[ch]
                val period = if (rawPeriod <= 1) 1 else rawPeriod

                if (rawPeriod <= 1) {
                    // Direct PCM output mode (used by SEGA voice chimes)
                    val vol = volumeTable[volumeRegisters[ch]]
                    val sig = vol
                    if ((stereoRegister and (1 shl (ch + 4))) != 0) sampleLeft += sig
                    if ((stereoRegister and (1 shl ch)) != 0) sampleRight += sig
                } else {
                    toneCounters[ch] += clocksPerSample
                    while (toneCounters[ch] >= period) {
                        toneCounters[ch] -= period
                        toneOutputs[ch] = -toneOutputs[ch]
                    }

                    val vol = volumeTable[volumeRegisters[ch]]
                    val sig = toneOutputs[ch] * vol

                    if ((stereoRegister and (1 shl (ch + 4))) != 0) sampleLeft += sig
                    if ((stereoRegister and (1 shl ch)) != 0) sampleRight += sig
                }
            }

            // Clock Noise channel
            val noisePeriod = when (noiseRegister and 0x03) {
                0 -> 16
                1 -> 32
                2 -> 64
                else -> {
                    val p2 = toneRegisters[2]
                    if (p2 == 0) 1024 else p2
                }
            }

            noiseCounter += clocksPerSample
            while (noiseCounter >= noisePeriod) {
                noiseCounter -= noisePeriod
                val isWhite = (noiseRegister and 0x04) != 0
                val tappedBit = if (isWhite) {
                    (noiseShiftRegister and 1) xor ((noiseShiftRegister shr 3) and 1)
                } else {
                    noiseShiftRegister and 1
                }
                noiseShiftRegister = (noiseShiftRegister shr 1) or (tappedBit shl 15)
                if (noiseShiftRegister == 0) noiseShiftRegister = 0x8000
                noiseOutput = if ((noiseShiftRegister and 1) != 0) 1f else -1f
            }

            val noiseVol = volumeTable[volumeRegisters[3]]
            val noiseSig = noiseOutput * noiseVol
            if ((stereoRegister and 0x80) != 0) sampleLeft += noiseSig
            if ((stereoRegister and 0x08) != 0) sampleRight += noiseSig

            leftOut[outIndex] = sampleLeft.coerceIn(-1.0f, 1.0f)
            rightOut[outIndex] = sampleRight.coerceIn(-1.0f, 1.0f)
        }
    }

    fun serializeState(dos: java.io.DataOutputStream) {
        dos.writeInt(0x50534731) // 'PSG1'
        for (i in 0..2) dos.writeInt(toneRegisters[i])
        for (i in 0..2) dos.writeFloat(toneCounters[i])
        for (i in 0..2) dos.writeFloat(toneOutputs[i])
        for (i in 0..3) dos.writeInt(volumeRegisters[i])
        dos.writeInt(noiseRegister)
        dos.writeFloat(noiseCounter)
        dos.writeInt(noiseShiftRegister)
        dos.writeFloat(noiseOutput)
        dos.writeInt(stereoRegister)
        dos.writeInt(latchedChannel)
        dos.writeInt(latchedType)
    }

    fun deserializeState(dis: java.io.DataInputStream) {
        val magic = dis.readInt()
        if (magic == 0x50534731) {
            for (i in 0..2) toneRegisters[i] = dis.readInt()
            for (i in 0..2) toneCounters[i] = dis.readFloat()
            for (i in 0..2) toneOutputs[i] = dis.readFloat()
            for (i in 0..3) volumeRegisters[i] = dis.readInt()
            noiseRegister = dis.readInt()
            noiseCounter = dis.readFloat()
            noiseShiftRegister = dis.readInt()
            noiseOutput = dis.readFloat()
            stereoRegister = dis.readInt()
            latchedChannel = dis.readInt()
            latchedType = dis.readInt()
        }
    }
}
