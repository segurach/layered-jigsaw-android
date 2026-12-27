package com.layeredjigsaw.app.core.ui.effects

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private const val MAX_TILT_ACCEL = 3.2f
private const val SMOOTHING_ALPHA = 0.16f
private const val BASELINE_ADAPT_ALPHA = 0.015f
private const val DEAD_ZONE = 0.008f

/**
 * Normalized device tilt in [-1f, 1f] along screen X (roll) and Y (pitch),
 * relative to the user's current comfortable holding posture.
 */
@Immutable
data class DeviceTilt(
    val tiltX: Float = 0f,
    val tiltY: Float = 0f
)

/**
 * Pure low-pass + auto-centering filter converting raw gravity/accelerometer axes (m/s^2)
 * into smooth normalized parallax offsets without snapping when the user shifts posture.
 */
internal class TiltParallaxFilter(
    private val maxTiltAccel: Float = MAX_TILT_ACCEL,
    private val smoothingAlpha: Float = SMOOTHING_ALPHA,
    private val baselineAdaptAlpha: Float = BASELINE_ADAPT_ALPHA
) {
    private var calibrated = false
    private var baseX = 0f
    private var baseY = 0f
    private var smoothX = 0f
    private var smoothY = 0f

    fun reset() {
        calibrated = false
        baseX = 0f
        baseY = 0f
        smoothX = 0f
        smoothY = 0f
    }

    fun update(rawX: Float, rawY: Float): DeviceTilt {
        if (!calibrated) {
            baseX = rawX
            baseY = rawY
            calibrated = true
            return DeviceTilt()
        }

        // Gently adapt neutral posture so the card never gets stuck off-center.
        baseX += (rawX - baseX) * baselineAdaptAlpha
        baseY += (rawY - baseY) * baselineAdaptAlpha

        // On Android portrait, tilting right decreases gravity X; invert so tiltX > 0 means right.
        val targetX = (-(rawX - baseX) / maxTiltAccel).coerceIn(-1f, 1f)
        val targetY = ((rawY - baseY) / maxTiltAccel).coerceIn(-1f, 1f)

        smoothX += (targetX - smoothX) * smoothingAlpha
        smoothY += (targetY - smoothY) * smoothingAlpha

        val outX = if (kotlin.math.abs(smoothX) < DEAD_ZONE) 0f else smoothX
        val outY = if (kotlin.math.abs(smoothY) < DEAD_ZONE) 0f else smoothY
        return DeviceTilt(tiltX = outX, tiltY = outY)
    }
}

/**
 * Observes device gravity (with accelerometer fallback) while [enabled] is true and the host
 * lifecycle is resumed. Automatically unregisters on pause or disposal (Rule 4).
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean): State<DeviceTilt> {
    val tiltState = remember { mutableStateOf(DeviceTilt()) }
    if (!enabled) {
        tiltState.value = DeviceTilt()
        return tiltState
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(context, lifecycleOwner, enabled) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            tiltState.value = DeviceTilt()
            return@DisposableEffect onDispose {}
        }

        val filter = TiltParallaxFilter()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size >= 2) {
                    tiltState.value = filter.update(event.values[0], event.values[1])
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun startListening() {
            filter.reset()
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }

        fun stopListening() {
            sensorManager.unregisterListener(listener)
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startListening()
                Lifecycle.Event.ON_PAUSE -> stopListening()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startListening()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            stopListening()
        }
    }

    return tiltState
}
