package com.orokichi.backtrack.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.orokichi.backtrack.geo.GeoMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/**
 * Single source of truth for the route, waypoints, settings and the last known fix.
 *
 * Everything stays on the device: positions are read from [LocationManager] and persisted as
 * JSON in the app's private storage.
 */
class BacktrackRepository private constructor(private val context: Context) {

    private val store = TrackStore(context)
    private val settingsStore = SettingsStore(context)
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    // Serial IO executor keeps file writes in submission order.
    private val ioScope = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher(),
    )

    private val _track = MutableStateFlow<Track?>(null)
    val track: StateFlow<Track?> = _track.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _currentLocation = MutableStateFlow<AppLocation?>(null)
    val currentLocation: StateFlow<AppLocation?> = _currentLocation.asStateFlow()

    private val _waypoints = MutableStateFlow<List<Waypoint>>(emptyList())
    val waypoints: StateFlow<List<Waypoint>> = _waypoints.asStateFlow()

    private val _selectedWaypointId = MutableStateFlow<String?>(null)
    val selectedWaypointId: StateFlow<String?> = _selectedWaypointId.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val locationLock = Any()
    private var locationUpdatesStarted = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }
    }

    init {
        restoreLastSession()
        _waypoints.value = store.loadWaypoints()
        _settings.value = settingsStore.load()
    }

    private fun restoreLastSession() {
        val recovered = store.loadActive()
        val restored = if (recovered != null) {
            // The process died mid-recording: keep the route for backtracking and close it.
            val closed = if (recovered.isRunning) {
                recovered.copy(
                    endedAt = recovered.lastPoint?.timestamp ?: recovered.startedAt,
                )
            } else {
                recovered
            }
            if (closed.points.isNotEmpty()) {
                saveToHistory(closed)
            }
            store.saveActive(null)
            closed
        } else {
            store.loadHistory().firstOrNull()
        }
        _track.value = restored
    }

    // ---------------------------------------------------------------- recording

    /** Starts a new recording. Returns false when location permission is missing. */
    fun startRecording(): Boolean {
        if (_isRecording.value) return true
        if (!hasLocationPermission(context)) return false
        val now = System.currentTimeMillis()
        val newTrack = Track(
            id = now.toString(36),
            name = GeoMath.formatClock(now),
            startedAt = now,
            endedAt = null,
            points = emptyList(),
            distanceMeters = 0.0,
        )
        _track.value = newTrack
        _isRecording.value = true
        persistActive(newTrack)
        startLocationUpdates()
        return true
    }

    fun finishRecording() {
        val current = _track.value ?: return
        if (!_isRecording.value) return
        _isRecording.value = false
        val closed = current.copy(
            endedAt = maxOf(System.currentTimeMillis(), current.startedAt),
        )
        _track.value = closed
        ioScope.launch {
            store.saveActive(null)
            if (closed.points.isNotEmpty()) {
                val history = store.loadHistory().filterNot { it.id == closed.id }
                store.saveHistory((listOf(closed) + history).take(MAX_HISTORY))
            }
        }
    }

    /** Removes the current route (after the UI confirmed with a dialog). */
    fun deleteTrack() {
        val current = _track.value ?: return
        if (_isRecording.value) return
        _track.value = null
        ioScope.launch {
            store.saveActive(null)
            store.saveHistory(store.loadHistory().filterNot { it.id == current.id })
        }
    }

    private fun handleLocation(location: Location) {
        val altitude = if (location.hasAltitude()) location.altitude else null
        _currentLocation.value = AppLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = altitude,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else -1f,
            timestamp = location.time,
            bearing = if (location.hasBearing()) location.bearing else null,
            speedMetersPerSecond = if (location.hasSpeed()) location.speed else null,
        )

        if (!_isRecording.value) return
        if (location.hasAccuracy() && location.accuracy > MAX_ACCURACY_METERS) return

        val current = _track.value ?: return
        if (!current.isRunning) return

        val last = current.lastPoint
        val distance = if (last != null) {
            GeoMath.distanceMeters(
                last.latitude,
                last.longitude,
                location.latitude,
                location.longitude,
            )
        } else {
            0.0
        }
        val shouldStore = last == null ||
            distance >= MIN_POINT_DISTANCE_METERS ||
            location.time - last.timestamp >= MAX_POINT_INTERVAL_MS

        if (!shouldStore) return

        val addedDistance = if (last != null && distance >= MIN_MOVEMENT_METERS) distance else 0.0
        val updated = current.copy(
            points = current.points + TrackPoint(
                latitude = location.latitude,
                longitude = location.longitude,
                altitude = altitude,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
                timestamp = location.time,
            ),
            distanceMeters = current.distanceMeters + addedDistance,
        )
        _track.value = updated
        persistActive(updated)
    }

    private fun persistActive(track: Track) {
        ioScope.launch { store.saveActive(track) }
    }

    private fun saveToHistory(track: Track) {
        val history = store.loadHistory().filterNot { it.id == track.id }
        store.saveHistory((listOf(track) + history).take(MAX_HISTORY))
    }

    // ---------------------------------------------------------------- waypoints

    fun addWaypointAtCurrentLocation(name: String? = null): Waypoint? {
        val location = _currentLocation.value ?: return null
        val waypoint = Waypoint(
            id = System.currentTimeMillis().toString(36),
            name = name?.trim()?.takeIf { it.isNotEmpty() }
                ?: "ウェイポイント ${_waypoints.value.size + 1}",
            latitude = location.latitude,
            longitude = location.longitude,
            createdAt = System.currentTimeMillis(),
        )
        val updated = _waypoints.value + waypoint
        _waypoints.value = updated
        ioScope.launch { store.saveWaypoints(updated) }
        return waypoint
    }

    fun renameWaypoint(id: String, name: String) {
        val trimmed = name.trim().take(24)
        if (trimmed.isEmpty()) return
        val updated = _waypoints.value.map {
            if (it.id == id) it.copy(name = trimmed) else it
        }
        _waypoints.value = updated
        ioScope.launch { store.saveWaypoints(updated) }
    }

    fun deleteWaypoint(id: String) {
        val updated = _waypoints.value.filterNot { it.id == id }
        _waypoints.value = updated
        if (_selectedWaypointId.value == id) _selectedWaypointId.value = null
        ioScope.launch { store.saveWaypoints(updated) }
    }

    fun selectWaypoint(id: String?) {
        _selectedWaypointId.value = id
    }

    // ---------------------------------------------------------------- settings

    fun setNorthMode(mode: NorthMode) {
        updateSettings(_settings.value.copy(northMode = mode))
    }

    fun setShowDms(show: Boolean) {
        updateSettings(_settings.value.copy(showDms = show))
    }

    private fun updateSettings(settings: AppSettings) {
        _settings.value = settings
        settingsStore.save(settings)
    }

    // ---------------------------------------------------------------- location

    fun startLocationUpdates() {
        if (!hasLocationPermission(context)) return
        synchronized(locationLock) {
            if (locationUpdatesStarted) return
            try {
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?.let { handleLocation(it) }
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    LOCATION_INTERVAL_MS,
                    0f,
                    locationListener,
                    Looper.getMainLooper(),
                )
                locationUpdatesStarted = true
            } catch (_: SecurityException) {
                // Permission was revoked while the app was running.
            } catch (_: IllegalArgumentException) {
                // Device without a GPS provider.
            }
        }
    }

    fun stopLocationUpdatesIfIdle() {
        if (_isRecording.value) return
        synchronized(locationLock) {
            if (!locationUpdatesStarted) return
            try {
                locationManager.removeUpdates(locationListener)
            } catch (_: SecurityException) {
                // Ignore; the updates are gone with the permission.
            }
            locationUpdatesStarted = false
        }
    }

    companion object {
        private const val MAX_ACCURACY_METERS = 60f
        private const val MIN_POINT_DISTANCE_METERS = 5.0
        private const val MIN_MOVEMENT_METERS = 0.8
        private const val MAX_POINT_INTERVAL_MS = 10_000L
        private const val LOCATION_INTERVAL_MS = 1_000L
        private const val MAX_HISTORY = 20

        @Volatile
        @SuppressLint("StaticFieldLeak") // holds the application context, which is process-wide
        private var instance: BacktrackRepository? = null

        fun get(context: Context): BacktrackRepository =
            instance ?: synchronized(this) {
                instance ?: BacktrackRepository(context.applicationContext).also { instance = it }
            }

        fun hasLocationPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
    }
}
