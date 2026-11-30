package com.geolog.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock
import com.geolog.app.data.LiveTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.roundToInt

class TelemetryManager(context: Context) : LocationListener, SensorEventListener {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val _telemetry = MutableStateFlow(LiveTelemetry())
    val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

    // Pre-allocated arrays to avoid per-event GC allocations and reduce thermal load
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val inclinationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    private var locationActive = false
    private var compassActive = false
    private var lastCompassEmitMs = 0L
    private var lastEmittedDeg = -1

    @SuppressLint("MissingPermission")
    fun startLocation(hasLocationPermission: Boolean) {
        if (!hasLocationPermission || locationActive) return
        locationActive = true
        try {
            val gpsLast = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val netLast = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val best = listOfNotNull(gpsLast, netLast).maxByOrNull { it.time }
            if (best != null && !_telemetry.value.isManualLocation) {
                applyLocation(best)
            }
            val gpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            if (gpsOn) {
                // Single GPS listener at 5s / 3m interval avoids dual-radio heat
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000L, 3f, this)
            } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 6000L, 5f, this)
            }
        } catch (_: Exception) {
        }
    }

    fun stopLocation() {
        if (!locationActive) return
        locationActive = false
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    fun startCompass() {
        if (compassActive) return
        compassActive = true
        // Use hardware FIFO batching (400ms max report latency) to drastically reduce CPU wakeups
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, 400_000)
        }
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, 400_000)
        }
    }

    fun stopCompass() {
        if (!compassActive) return
        compassActive = false
        sensorManager.unregisterListener(this)
    }

    fun stopAll() {
        stopLocation()
        stopCompass()
    }

    fun setManualLocation(lat: Double, lon: Double) {
        _telemetry.update {
            it.copy(latitude = lat, longitude = lon, accuracy = 0f, isManualLocation = true)
        }
    }

    fun clearManualLocation() {
        _telemetry.update { it.copy(isManualLocation = false) }
    }

    private fun applyLocation(location: Location) {
        _telemetry.update {
            if (it.isManualLocation) it else it.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracy = if (location.hasAccuracy()) location.accuracy else null
            )
        }
    }

    override fun onLocationChanged(location: Location) {
        applyLocation(location)
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasGeomagnetic = true
            }
        }
        if (!hasGravity || !hasGeomagnetic) return

        // Throttle to ~2Hz and >= 4 degree delta to minimize UI work and heat
        val now = SystemClock.elapsedRealtime()
        if (now - lastCompassEmitMs < 450L) return

        if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            var deg = Math.toDegrees(orientationAngles[0].toDouble()).roundToInt()
            deg = ((deg % 360) + 360) % 360
            val delta = if (lastEmittedDeg < 0) 999 else {
                val diff = abs(deg - lastEmittedDeg)
                minOf(diff, 360 - diff)
            }
            if (delta >= 4) {
                lastEmittedDeg = deg
                lastCompassEmitMs = now
                _telemetry.update { it.copy(azimuth = deg) }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
