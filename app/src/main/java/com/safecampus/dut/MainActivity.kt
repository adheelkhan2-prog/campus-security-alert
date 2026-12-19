package com.safecampus.dut

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.safecampus.dut.data.model.EmergencyNumbers
import com.safecampus.dut.notify.AppNotifier
import com.safecampus.dut.panic.ShakeDetector
import com.safecampus.dut.ui.Routes
import com.safecampus.dut.ui.SafeCampusRoot
import com.safecampus.dut.ui.dial
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** A screen to open, from a notification, shortcut, Quick Settings tile or shake. */
    private val pendingRoute = MutableStateFlow<String?>(null)
    private var sensors: SensorManager? = null
    private val shake = ShakeDetector(onShake = { pendingRoute.value = Routes.PANIC })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handle(intent)
        val container = (application as SafeCampusApp).container
        sensors = getSystemService(SensorManager::class.java)
        setContent {
            SafeCampusRoot(container, pendingRoute)
        }
        // Listen for shakes only while the app is on screen and the setting is on; follows the setting live.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                container.settings.settings.map { it.shakeToPanic }.distinctUntilChanged().collect { on ->
                    sensors?.unregisterListener(shake)
                    if (on) sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensors?.registerListener(shake, it, SensorManager.SENSOR_DELAY_UI) }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        sensors?.unregisterListener(shake)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        when (intent?.action) {
            ACTION_PANIC -> pendingRoute.value = Routes.PANIC
            ACTION_REPORT -> pendingRoute.value = Routes.REPORT
            ACTION_CALL_SECURITY -> lifecycleScope.launch {
                // The Pietermaritzburg campuses have their own control room.
                val campus = (application as SafeCampusApp).container.session.current()?.campus
                dial(this@MainActivity, EmergencyNumbers.securityFor(campus).number)
            }
        }
        intent?.getStringExtra(AppNotifier.EXTRA_ROUTE)?.let { pendingRoute.value = it }
    }

    companion object {
        const val ACTION_PANIC = "com.safecampus.dut.PANIC"
        const val ACTION_REPORT = "com.safecampus.dut.REPORT"
        const val ACTION_CALL_SECURITY = "com.safecampus.dut.CALL_SECURITY"
    }
}
