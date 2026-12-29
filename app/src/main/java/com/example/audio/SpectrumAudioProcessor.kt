package com.example.audio

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.model.RadioConstants
import com.example.model.SpectrumFrame
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-permission Media3 AudioProcessor that taps decoded PCM audio bytes directly from ExoPlayer's
 * audio pipeline, computes a 1024-point Hann-windowed Radix-2 FFT, and publishes smoothed 32-band
 * spectrum magnitudes without altering the audio signal or requesting RECORD_AUDIO.
 */
@UnstableApi
class SpectrumAudioProcessor(
    private val onSpectrumFrame: (SpectrumFrame) -> Unit,
) : BaseAudioProcessor() {

    private val fftSize = 1024
    private val bandCount = RadioConstants.SPECTRUM_BANDS
    private val ringBuffer = FloatArray(fftSize)
    private var ringWriteIndex = 0
    private var samplesAccumulated = 0

    private val real = DoubleArray(fftSize)
    private val imag = DoubleArray(fftSize)
    private val window = DoubleArray(fftSize) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))
    }

    private val smoothedBands = FloatArray(bandCount)
    private val peakBands = FloatArray(bandCount)
    private var lastEmitMs = 0L

    @Volatile
    var sensitivity: Float = 1.25f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        return if (supported && inputAudioFormat.channelCount > 0 && inputAudioFormat.sampleRate > 0) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val duplicate = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val encoding = inputAudioFormat.encoding
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(44100)

        when (encoding) {
            C.ENCODING_PCM_16BIT -> consumePcm16(duplicate, channels, sampleRate)
            C.ENCODING_PCM_FLOAT -> consumePcmFloat(duplicate, channels, sampleRate)
        }
    }

    private fun consumePcm16(buffer: ByteBuffer, channels: Int, sampleRate: Int) {
        val frameBytes = channels * 2
        var energySum = 0.0
        var framesRead = 0

        while (buffer.remaining() >= frameBytes) {
            var mixed = 0f
            for (c in 0 until channels) {
                mixed += buffer.short / 32768f
            }
            val mono = mixed / channels
            ringBuffer[ringWriteIndex] = mono
            ringWriteIndex = (ringWriteIndex + 1) % fftSize
            energySum += mono * mono
            framesRead++
            samplesAccumulated++
        }

        if (samplesAccumulated >= 512) {
            samplesAccumulated = 0
            val rms = if (framesRead > 0) sqrt(energySum / framesRead).toFloat() else 0f
            maybeRunFftAndEmit(sampleRate, rms)
        }
    }

    private fun consumePcmFloat(buffer: ByteBuffer, channels: Int, sampleRate: Int) {
        val frameBytes = channels * 4
        var energySum = 0.0
        var framesRead = 0

        while (buffer.remaining() >= frameBytes) {
            var mixed = 0f
            for (c in 0 until channels) {
                mixed += buffer.float.coerceIn(-1f, 1f)
            }
            val mono = mixed / channels
            ringBuffer[ringWriteIndex] = mono
            ringWriteIndex = (ringWriteIndex + 1) % fftSize
            energySum += mono * mono
            framesRead++
            samplesAccumulated++
        }

        if (samplesAccumulated >= 512) {
            samplesAccumulated = 0
            val rms = if (framesRead > 0) sqrt(energySum / framesRead).toFloat() else 0f
            maybeRunFftAndEmit(sampleRate, rms)
        }
    }

    private fun maybeRunFftAndEmit(sampleRate: Int, rms: Float) {
        val now = SystemClock.elapsedRealtime()
        // Cap emissions at ~36 FPS to keep UI smooth and battery usage minimal.
        if (now - lastEmitMs < 26L) return
        lastEmitMs = now

        for (i in 0 until fftSize) {
            val idx = (ringWriteIndex + i) % fftSize
            real[i] = ringBuffer[idx] * window[i]
            imag[i] = 0.0
        }

        fftInPlace(real, imag)

        val nyquist = sampleRate / 2.0
        val minFreq = 45.0
        val maxFreq = min(16000.0, nyquist * 0.95)
        val logRatio = ln(maxFreq / minFreq)
        val sens = PlaybackStateHub.visualizerSensitivity.coerceIn(0.6f, 2.2f)
        val halfSize = fftSize / 2

        val bandsOut = FloatArray(bandCount)
        val peaksOut = FloatArray(bandCount)

        for (b in 0 until bandCount) {
            val fLow = minFreq * kotlin.math.exp(logRatio * b / bandCount)
            val fHigh = minFreq * kotlin.math.exp(logRatio * (b + 1) / bandCount)

            val binStart = ((fLow / nyquist) * halfSize).toInt().coerceIn(1, halfSize - 1)
            val binEnd = max(binStart, ((fHigh / nyquist) * halfSize).toInt().coerceIn(1, halfSize - 1))

            var magSum = 0.0
            var peakMag = 0.0
            var count = 0
            for (k in binStart..binEnd) {
                val m = sqrt(real[k] * real[k] + imag[k] * imag[k])
                magSum += m
                if (m > peakMag) peakMag = m
                count++
            }
            val avgMag = if (count > 0) (magSum * 0.45 + peakMag * 0.55) / fftSize * 4.0 else 0.0
            val tiltBoost = 1.0 + (b.toDouble() / bandCount) * 1.45
            val db = 20.0 * log10(max(avgMag * tiltBoost * sens, 1e-6))
            val normalized = ((db + 54.0) / 48.0).toFloat().pow(1.18f).coerceIn(0f, 1f)

            val prev = smoothedBands[b]
            val smoothed = if (normalized > prev) {
                prev + (normalized - prev) * 0.62f
            } else {
                prev * 0.78f + normalized * 0.22f
            }
            smoothedBands[b] = smoothed

            val currentPeak = peakBands[b]
            val nextPeak = if (smoothed >= currentPeak) {
                smoothed
            } else {
                (currentPeak - 0.018f).coerceAtLeast(smoothed)
            }
            peakBands[b] = nextPeak

            bandsOut[b] = smoothed
            peaksOut[b] = nextPeak
        }

        val scaledRms = (rms * 2.8f * sens).coerceIn(0f, 1f)
        onSpectrumFrame(
            SpectrumFrame(
                bands = bandsOut,
                peaks = peaksOut,
                rmsLevel = scaledRms,
                isLiveAudio = true,
                timestampMs = now,
            )
        )
    }

    override fun onReset() {
        ringBuffer.fill(0f)
        smoothedBands.fill(0f)
        peakBands.fill(0f)
        ringWriteIndex = 0
        samplesAccumulated = 0
    }

    override fun onFlush() {
        samplesAccumulated = 0
    }

    private fun fftInPlace(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
            if (i < j) {
                val tr = re[i]
                re[i] = re[j]
                re[j] = tr
                val ti = im[i]
                im[i] = im[j]
                im[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val half = len shr 1
            val angle = -2.0 * PI / len
            val wLenRe = cos(angle)
            val wLenIm = sin(angle)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + half] * wRe - im[i + k + half] * wIm
                    val vIm = re[i + k + half] * wIm + im[i + k + half] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + half] = uRe - vRe
                    im[i + k + half] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
