package com.proremote.app.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class TactileFeedback(context: Context) {

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val downSound: Int = soundPool.load(
        ClickSynth.ensure(appContext, "proremote_click_down_v2.wav", 9, 1_900.0, 0.32, 17).absolutePath,
        1
    )
    private val upSound: Int = soundPool.load(
        ClickSynth.ensure(appContext, "proremote_click_up_v2.wav", 15, 2_850.0, 0.22, 29).absolutePath,
        1
    )

    fun press(muted: Boolean, hapticsEnabled: Boolean) {
        if (hapticsEnabled) vibrate(7, 80)
        if (!muted) soundPool.play(downSound, 0.32f, 0.32f, 1, 0, 1.0f)
    }

    fun release(muted: Boolean, hapticsEnabled: Boolean) {
        if (hapticsEnabled) vibrate(15, 145)
        if (!muted) soundPool.play(upSound, 0.42f, 0.42f, 1, 0, 1.04f)
    }

    fun dispose() {
        soundPool.release()
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val target = vibrator ?: return
        if (!target.hasVibrator()) return
        val effect = if (target.hasAmplitudeControl()) {
            VibrationEffect.createOneShot(durationMs, amplitude)
        } else {
            VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        target.vibrate(effect)
    }
}

private object ClickSynth {

    fun ensure(
        context: Context,
        name: String,
        durationMs: Int,
        frequency: Double,
        noiseAmount: Double,
        seed: Int
    ): File {
        val file = File(context.cacheDir, name)
        if (file.exists() && file.length() > 44) return file

        val sampleRate = 44_100
        val count = sampleRate * durationMs / 1000
        val random = Random(seed)
        val samples = ShortArray(count)
        for (index in 0 until count) {
            val t = index.toDouble() / sampleRate
            val progress = index.toDouble() / count
            val envelope = exp(-5.2 * progress)
            val tone = sin(2.0 * PI * frequency * t) * 0.62
            val harmonic = sin(2.0 * PI * frequency * 1.83 * t) * 0.18
            val noise = (random.nextDouble() * 2.0 - 1.0) * noiseAmount
            val value = ((tone + harmonic + noise) * envelope * Short.MAX_VALUE)
                .coerceIn(Short.MIN_VALUE.toDouble(), Short.MAX_VALUE.toDouble())
            samples[index] = value.toInt().toShort()
        }
        writeWav(file, samples, sampleRate)
        return file
    }

    private fun writeWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        DataOutputStream(BufferedOutputStream(file.outputStream())).use { output ->
            output.writeAscii("RIFF")
            output.writeIntLe(36 + dataSize)
            output.writeAscii("WAVE")
            output.writeAscii("fmt ")
            output.writeIntLe(16)
            output.writeShortLe(1)
            output.writeShortLe(1)
            output.writeIntLe(sampleRate)
            output.writeIntLe(sampleRate * 2)
            output.writeShortLe(2)
            output.writeShortLe(16)
            output.writeAscii("data")
            output.writeIntLe(dataSize)
            samples.forEach { output.writeShortLe(it.toInt()) }
        }
    }

    private fun DataOutputStream.writeAscii(value: String) {
        write(value.toByteArray(Charsets.US_ASCII))
    }

    private fun DataOutputStream.writeIntLe(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
        write((value shr 16) and 0xFF)
        write((value shr 24) and 0xFF)
    }

    private fun DataOutputStream.writeShortLe(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }
}
