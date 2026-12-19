package com.safecampus.dut.panic

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The loud siren, torch strobe and vibration used while an SOS is active, to draw attention. */
class EmergencySignals(private val context: Context) {
    private var tone: ToneGenerator? = null
    private var sirenJob: Job? = null
    private var strobeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    val sirenOn get() = sirenJob?.isActive == true
    val strobeOn get() = strobeJob?.isActive == true

    fun startSiren() {
        if (sirenOn) return
        sirenJob = scope.launch {
            val gen = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME) }.getOrNull() ?: return@launch
            tone = gen
            try {
                while (isActive) {
                    gen.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 1500)
                    delay(1600)
                }
            } finally {
                // Released here, after the loop has stopped, so a tone is never started on a released generator.
                runCatching { gen.stopTone(); gen.release() }
                tone = null
            }
        }
    }

    fun stopSiren() {
        sirenJob?.cancel(); sirenJob = null
    }

    fun startStrobe() {
        if (strobeOn) return
        val cm = context.getSystemService(CameraManager::class.java) ?: return
        val id = runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull() ?: return
        strobeJob = scope.launch {
            var on = false
            try {
                while (isActive) {
                    on = !on
                    runCatching { cm.setTorchMode(id, on) }
                    delay(250)
                }
            } finally {
                runCatching { cm.setTorchMode(id, false) }
            }
        }
    }

    fun stopStrobe() {
        strobeJob?.cancel(); strobeJob = null
    }

    fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 150, 400, 150, 400), -1))
    }

    fun stopAll() {
        stopSiren(); stopStrobe()
    }
}
