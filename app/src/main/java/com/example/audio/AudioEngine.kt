package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build

class AudioEngine {
    private var audioTrack: AudioTrack? = null
    private val sampleRate = 44100
    private var isPlaying = false
    private var volume = 1.0f
    private var isMuted = false

    private val pcmBuffer = ShortArray(1470) // 735 * 2 (L+R stereo)

    fun start() {
        if (isPlaying && audioTrack != null) return
        try {
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val bufferSize = maxOf(minBufferSize, pcmBuffer.size * 4)

            audioTrack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                    AudioTrack.MODE_STREAM
                )
            }

            audioTrack?.play()
            isPlaying = true
            updateVolume()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        isPlaying = false
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
            audioTrack = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
        updateVolume()
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        updateVolume()
    }

    private fun updateVolume() {
        val effectiveVol = if (isMuted) 0f else volume
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                audioTrack?.setVolume(effectiveVol)
            } else {
                @Suppress("DEPRECATION")
                audioTrack?.setStereoVolume(effectiveVol, effectiveVol)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun writeStereoSamples(left: FloatArray, right: FloatArray) {
        if (!isPlaying || audioTrack == null || isMuted) return

        val count = minOf(left.size, right.size, pcmBuffer.size / 2)
        for (i in 0 until count) {
            val l = (left[i] * 32767f).toInt().coerceIn(-32768, 32767)
            val r = (right[i] * 32767f).toInt().coerceIn(-32768, 32767)
            pcmBuffer[i * 2] = l.toShort()
            pcmBuffer[i * 2 + 1] = r.toShort()
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                audioTrack?.write(pcmBuffer, 0, count * 2, AudioTrack.WRITE_NON_BLOCKING)
            } else {
                audioTrack?.write(pcmBuffer, 0, count * 2)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
