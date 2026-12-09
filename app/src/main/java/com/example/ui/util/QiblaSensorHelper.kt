package com.example.ui.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaSensorHelper {

    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262

    /**
     * Computes great-circle initial bearing from user coordinates to the Kaaba (degrees 0..360 clockwise from True North).
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearingDeg = Math.toDegrees(atan2(y, x))
        return (((bearingDeg % 360.0) + 360.0) % 360.0).toFloat()
    }

    /**
     * Haversine distance in kilometers to Makkah.
     */
    fun calculateDistanceToMakkahKm(latitude: Double, longitude: Double): Int {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusKm * c).toInt()
    }

    fun cardinalDirectionBangla(degrees: Float): String {
        val normalized = ((degrees % 360f) + 360f) % 360f
        return when {
            normalized < 22.5f || normalized >= 337.5f -> "উত্তর (N)"
            normalized < 67.5f -> "উত্তর-পূর্ব (NE)"
            normalized < 112.5f -> "পূর্ব (E)"
            normalized < 157.5f -> "দক্ষিণ-পূর্ব (SE)"
            normalized < 202.5f -> "দক্ষিণ (S)"
            normalized < 247.5f -> "দক্ষিণ-পশ্চিম (SW)"
            normalized < 292.5f -> "পশ্চিম (W)"
            else -> "উত্তর-পশ্চিম (NW)"
        }
    }

    fun hasCompassHardware(context: Context): Boolean {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        val rot = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        return rot != null || (accel != null && mag != null)
    }

    class CompassTracker(
        context: Context,
        private val onAzimuthChanged: (Float) -> Unit
    ) : SensorEventListener {
        private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        private val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        private val gravity = FloatArray(3)
        private val geomagnetic = FloatArray(3)
        private var hasGravity = false
        private var hasMag = false
        private var smoothedAzimuth = 0f

        val isSensorAvailable: Boolean
            get() = rotationSensor != null || (accelSensor != null && magSensor != null)

        fun start() {
            val sm = sensorManager ?: return
            if (rotationSensor != null) {
                sm.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                accelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
                magSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            }
        }

        fun stop() {
            sensorManager?.unregisterListener(this)
        }

        override fun onSensorChanged(event: SensorEvent?) {
            event ?: return
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    val rotMatrix = FloatArray(9)
                    val orientation = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val rawDeg = ((Math.toDegrees(orientation[0].toDouble()).toFloat() % 360f) + 360f) % 360f
                    smoothedAzimuth = smoothAngle(smoothedAzimuth, rawDeg, 0.22f)
                    onAzimuthChanged(smoothedAzimuth)
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                    updateFromAccelMag()
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasMag = true
                    updateFromAccelMag()
                }
            }
        }

        private fun updateFromAccelMag() {
            if (!hasGravity || !hasMag) return
            val r = FloatArray(9)
            val i = FloatArray(9)
            if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(r, orientation)
                val rawDeg = ((Math.toDegrees(orientation[0].toDouble()).toFloat() % 360f) + 360f) % 360f
                smoothedAzimuth = smoothAngle(smoothedAzimuth, rawDeg, 0.2f)
                onAzimuthChanged(smoothedAzimuth)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

        private fun smoothAngle(current: Float, target: Float, alpha: Float): Float {
            var diff = target - current
            while (diff > 180f) diff -= 360f
            while (diff < -180f) diff += 360f
            return (((current + diff * alpha) % 360f) + 360f) % 360f
        }
    }
}
