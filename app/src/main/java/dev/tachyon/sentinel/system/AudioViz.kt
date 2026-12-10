package dev.tachyon.sentinel.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The phone's audio output as FFT frames, for the LIVE visualizer. Android only allows this with the microphone
 * permission, though nothing is recorded: it reads the levels of what is already playing. Shared by every
 * visualizer on screen and released when the last one goes.
 */
object AudioViz {
    private val _fft = MutableStateFlow<ByteArray?>(null)
    val fft: StateFlow<ByteArray?> = _fft
    private var visualizer: Visualizer? = null
    private var users = 0

    fun allowed(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** False when it cannot read the audio (no permission, or the device refuses); then the BEAT levels are used. */
    @Synchronized fun start(ctx: Context): Boolean {
        if (!allowed(ctx)) return false
        if (visualizer == null) visualizer = runCatching {
            Visualizer(0).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer, data: ByteArray, rate: Int) = Unit
                    override fun onFftDataCapture(v: Visualizer, data: ByteArray, rate: Int) { _fft.value = data.copyOf() }
                }, Visualizer.getMaxCaptureRate() / 2, false, true)
                enabled = true
            }
        }.getOrNull() ?: return false
        users++
        return true
    }

    @Synchronized fun stop() {
        if (--users > 0) return
        users = 0
        visualizer?.run { enabled = false; release() }
        visualizer = null; _fft.value = null
    }
}
