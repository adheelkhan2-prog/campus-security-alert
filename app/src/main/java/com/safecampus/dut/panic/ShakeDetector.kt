package com.safecampus.dut.panic

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/** Calls [onShake] when the phone is shaken hard three times within two seconds. */
class ShakeDetector(private val onShake: () -> Unit, private val clock: () -> Long = System::currentTimeMillis) : SensorEventListener {
    private val shakes = ArrayDeque<Long>()
    private var lastTrigger = -COOLDOWN_MS

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = Triple(event.values[0], event.values[1], event.values[2])
        onAcceleration(x, y, z)
    }

    fun onAcceleration(x: Float, y: Float, z: Float) {
        val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (g < THRESHOLD_G) return
        val now = clock()
        if (shakes.isNotEmpty() && now - shakes.last() < MIN_GAP_MS) return
        shakes.addLast(now)
        while (shakes.isNotEmpty() && now - shakes.first() > WINDOW_MS) shakes.removeFirst()
        if (shakes.size >= SHAKES && now - lastTrigger > COOLDOWN_MS) {
            lastTrigger = now
            shakes.clear()
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        const val THRESHOLD_G = 2.7f
        const val MIN_GAP_MS = 250L
        const val WINDOW_MS = 2_000L
        const val SHAKES = 3
        const val COOLDOWN_MS = 10_000L
    }
}
