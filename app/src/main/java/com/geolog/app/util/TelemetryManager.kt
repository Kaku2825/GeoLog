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
import android.os.Handler
import android.os.Looper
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
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _telemetry = MutableStateFlow(LiveTelemetry())
    val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

    // Pre-allocated arrays to eliminate per-event GC allocations
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val inclinationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    // Duty-cycled GNSS state: active fix window (<=10s) followed by radio sleep (25s)
    private var locationSessionActive = false
    private var gpsListening = false
    private var lastFreshFixMs = 0L
    private var compassActive = false
    private var lastCompassEmitMs = 0L
    private var lastEmittedDeg = -1

    private val pauseWindowRunnable = Runnable {
        if (locationSessionActive) {
            pauseGpsHardware()
            scheduleNextFixWindow(SLEEP_INTERVAL_MS)
        }
    }

    private val wakeWindowRunnable = Runnable {
        if (locationSessionActive && !_telemetry.value.isManualLocation) {
            beginGpsFixWindow()
        }
    }

    @SuppressLint("MissingPermission")
    fun startLocation(hasLocationPermission: Boolean) {
        if (!hasLocationPermission || locationSessionActive) return
        locationSessionActive = true
        try {
            val gpsLast = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val netLast = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val best = listOfNotNull(gpsLast, netLast).maxByOrNull { it.time }
            if (best != null && !_telemetry.value.isManualLocation) {
                applyLocation(best)
            }
        } catch (_: Exception) {
        }
        if (!_telemetry.value.isManualLocation) {
            beginGpsFixWindow()
        }
    }

    fun requestImmediateFixIfStale() {
        if (!locationSessionActive || _telemetry.value.isManualLocation || gpsListening) return
        val age = SystemClock.elapsedRealtime() - lastFreshFixMs
        if (age > 10_000L) {
            mainHandler.removeCallbacks(wakeWindowRunnable)
            beginGpsFixWindow()
        }
    }

    @SuppressLint("MissingPermission")
    private fun beginGpsFixWindow() {
        if (!locationSessionActive || gpsListening) return
        gpsListening = true
        mainHandler.removeCallbacks(pauseWindowRunnable)
        mainHandler.removeCallbacks(wakeWindowRunnable)
        try {
            val gpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            if (gpsOn) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 1f, this)
            } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000L, 3f, this)
            } else {
                gpsListening = false
                return
            }
            // Hard cap on active radio window so GNSS never runs hot indefinitely
            mainHandler.postDelayed(pauseWindowRunnable, ACTIVE_WINDOW_MS)
        } catch (_: Exception) {
            gpsListening = false
        }
    }

    private fun pauseGpsHardware() {
        mainHandler.removeCallbacks(pauseWindowRunnable)
        if (!gpsListening) return
        gpsListening = false
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    private fun scheduleNextFixWindow(delayMs: Long) {
        mainHandler.removeCallbacks(wakeWindowRunnable)
        if (locationSessionActive && !_telemetry.value.isManualLocation) {
            mainHandler.postDelayed(wakeWindowRunnable, delayMs)
        }
    }

    fun stopLocation() {
        locationSessionActive = false
        mainHandler.removeCallbacks(wakeWindowRunnable)
        pauseGpsHardware()
    }

    fun startCompass() {
        if (compassActive) return
        compassActive = true
        // Hardware FIFO batching (500ms latency) cuts sensor CPU wakeups dramatically
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, 500_000)
        }
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, 500_000)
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
        mainHandler.removeCallbacks(wakeWindowRunnable)
        pauseGpsHardware()
    }

    fun clearManualLocation() {
        _telemetry.update { it.copy(isManualLocation = false) }
        if (locationSessionActive) {
            beginGpsFixWindow()
        }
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
        lastFreshFixMs = SystemClock.elapsedRealtime()
        // Once we obtain an accurate fix, sleep GNSS hardware immediately to save battery & heat
        if (locationSessionActive && (!location.hasAccuracy() || location.accuracy <= 15f)) {
            pauseGpsHardware()
            scheduleNextFixWindow(SLEEP_INTERVAL_MS)
        }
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

        val now = SystemClock.elapsedRealtime()
        if (now - lastCompassEmitMs < 500L) return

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

    companion object {
        private const val ACTIVE_WINDOW_MS = 10_000L
        private const val SLEEP_INTERVAL_MS = 25_000L
    }
}
