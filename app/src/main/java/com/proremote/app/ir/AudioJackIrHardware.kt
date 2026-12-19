package com.proremote.app.ir

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.proremote.app.data.IrSignal
import com.proremote.app.data.SignalSource
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class AudioJackIrHardware(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun hasWiredOutput(): Boolean {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())
        return outputs.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
    }

    fun hasAudioInput(): Boolean {
        if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) return false
        return AudioRecord.getMinBufferSize(
            48_000,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) > 0
    }

    suspend fun transmit(signal: IrSignal) = withContext(Dispatchers.Default) {
        if (signal.pattern.isEmpty()) throw IrHardwareException("This button has no IR signal yet.")
        val sampleRate = chooseOutputSampleRate()
        val pcm = render(signal, sampleRate)
        if (pcm.isEmpty()) throw IrHardwareException("That IR pattern is too long for the audio jack output.")

        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            throw IrHardwareUnavailable("This device cannot open an audio output for a 3.5 mm IR emitter.")
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()

        try {
            val written = track.write(pcm, 0, pcm.size)
            if (written <= 0) throw IrHardwareException("The audio jack rejected the IR waveform.")
            track.play()
            delay((signal.durationMicros / 1000L) + 140L)
            track.stop()
        } catch (error: Exception) {
            if (error is IrHardwareException) throw error
            throw IrHardwareException("Audio jack IR failed: ${error.message ?: "unknown error"}")
        } finally {
            runCatching { track.release() }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun learn(timeoutMs: Long = 8_000L): IrSignal? = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw AudioPermissionRequired()
        }

        val sampleRate = 48_000
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) throw IrHardwareUnavailable("No audio input is available for the 3.5 mm receiver.")

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            max(minBuffer, 4096 * 2)
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            throw IrHardwareUnavailable("The microphone input could not be opened.")
        }

        val buffer = ShortArray(512)
        val window = 32
        val pattern = ArrayList<Int>()
        var sampleCursor = 0L
        var started = false
        var lastHigh = false
        var lastChangeSample = 0L
        var noiseFloor = 0f
        val startedAt = SystemClock.elapsedRealtime()

        try {
            record.startRecording()
            while (SystemClock.elapsedRealtime() - startedAt < timeoutMs) {
                ensureActive()
                val read = record.read(buffer, 0, buffer.size)
                if (read <= 0) continue

                var offset = 0
                while (offset + window <= read) {
                    var energy = 0.0
                    for (index in offset until offset + window) {
                        val value = buffer[index].toDouble()
                        energy += value * value
                    }
                    val rms = sqrt(energy / window).toFloat()
                    val timeUs = (sampleCursor + offset + window) * 1_000_000L / sampleRate
                    val threshold = max(900f, noiseFloor * 4.5f)

                    if (!started) {
                        noiseFloor = if (noiseFloor == 0f) rms else noiseFloor * 0.96f + rms * 0.04f
                        if (rms > threshold) {
                            started = true
                            lastHigh = true
                            lastChangeSample = timeUs
                            pattern.clear()
                        }
                    } else {
                        val high = rms > threshold
                        if (high != lastHigh) {
                            val duration = (timeUs - lastChangeSample).toInt()
                            if (duration in 80..200_000) pattern += duration
                            lastChangeSample = timeUs
                            lastHigh = high
                        }
                        if (!high && timeUs - lastChangeSample > 150_000L && pattern.size >= 4) {
                            return@withContext finishLearned(pattern)
                        }
                    }
                    offset += window
                }
                sampleCursor += read
            }
            null
        } finally {
            runCatching { record.stop() }
            record.release()
        }
    }

    private fun finishLearned(pattern: List<Int>): IrSignal? {
        val even = if (pattern.size % 2 == 0) pattern else pattern.dropLast(1)
        if (even.size < 6) return null
        val duration = even.sumOf { it.toLong() }
        val meaningful = even.count { it >= 150 }
        if (duration < 2_000L || meaningful < 4) return null
        return IrSignal(
            frequencyHz = 38_000,
            pattern = even,
            source = SignalSource.LearnedAudio,
            label = "LEARNED · 3.5 mm"
        )
    }

    private fun chooseOutputSampleRate(): Int {
        for (rate in intArrayOf(192_000, 96_000, 48_000, 44_100)) {
            val size = AudioTrack.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (size > 0) return rate
        }
        return 48_000
    }

    private fun render(signal: IrSignal, sampleRate: Int): ShortArray {
        val maxDurationUs = 2_000_000L
        var remaining = maxDurationUs
        val totalSamples = min(
            (signal.durationMicros.coerceAtMost(maxDurationUs) * sampleRate / 1_000_000L).toInt(),
            sampleRate * 2
        )
        if (totalSamples <= 0) return ShortArray(0)

        val output = ShortArray(totalSamples)
        var writeIndex = 0
        var mark = true
        var phase = 0.0
        val phaseStep = signal.frequencyHz.toDouble() / sampleRate.toDouble()

        for (duration in signal.pattern) {
            if (writeIndex >= totalSamples) break
            val samples = min(
                (duration.toLong() * sampleRate / 1_000_000L).toInt(),
                totalSamples - writeIndex
            )
            if (mark) {
                for (index in 0 until samples) {
                    phase += phaseStep
                    if (phase >= 1.0) phase -= 1.0
                    val envelope = when {
                        index < 4 -> index / 4.0
                        index > samples - 5 -> max(0.0, (samples - index) / 4.0)
                        else -> 1.0
                    }
                    val wave = if (phase < 0.5) 1.0 else -1.0
                    output[writeIndex + index] =
                        (wave * envelope * 0.72 * Short.MAX_VALUE).toInt().toShort()
                }
            }
            writeIndex += samples
            remaining -= duration.toLong()
            mark = !mark
            if (remaining <= 0) break
        }
        return output
    }
}
