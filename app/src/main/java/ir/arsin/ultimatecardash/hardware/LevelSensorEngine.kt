package ir.arsin.ultimatecardash.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import ir.arsin.ultimatecardash.core.LevelState
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Real-time Pitch & Roll Inclinometer using the Android head unit's built-in
 * Gravity or Accelerometer sensor with low-pass smoothing and zero calibration.
 */
class LevelSensorEngine(
    context: Context,
    private val onUpdate: (LevelState) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var smoothPitch = 0f
    private var smoothRoll = 0f
    private var pitchOffset = 0f
    private var rollOffset = 0f
    private var hasSensorData = false

    fun setOffsets(pitch: Float, roll: Float) {
        pitchOffset = pitch
        rollOffset = roll
    }

    fun calibrateZero(): Pair<Float, Float> {
        pitchOffset = smoothPitch
        rollOffset = smoothRoll
        emit()
        return pitchOffset to rollOffset
    }

    fun start() {
        val s = sensor ?: return
        sensorManager?.registerListener(this, s, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]
        val rawPitch = Math.toDegrees(atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble()))).toFloat()
        val rawRoll = Math.toDegrees(atan2(-ax.toDouble(), az.toDouble())).toFloat()

        // Smooth exponential filter for steady dashboard gauge
        val alpha = 0.16f
        if (!hasSensorData) {
            smoothPitch = rawPitch
            smoothRoll = rawRoll
            hasSensorData = true
        } else {
            smoothPitch += alpha * (rawPitch - smoothPitch)
            smoothRoll += alpha * (rawRoll - smoothRoll)
        }
        emit()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun emit() {
        onUpdate(
            LevelState(
                pitchDeg = (smoothPitch - pitchOffset).coerceIn(-45f, 45f),
                rollDeg = (smoothRoll - rollOffset).coerceIn(-45f, 45f),
                pitchOffset = pitchOffset,
                rollOffset = rollOffset,
                usingRealSensor = hasSensorData
            )
        )
    }
}
