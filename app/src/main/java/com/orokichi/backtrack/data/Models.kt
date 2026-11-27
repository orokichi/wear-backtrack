package com.orokichi.backtrack.data

/** A single recorded position. */
data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracyMeters: Float,
    val timestamp: Long,
)

/** A recorded route. [points] is immutable; the repository replaces it on every append. */
data class Track(
    val id: String,
    val name: String,
    val startedAt: Long,
    val endedAt: Long?,
    val points: List<TrackPoint>,
    val distanceMeters: Double,
) {
    val startPoint: TrackPoint? get() = points.firstOrNull()
    val lastPoint: TrackPoint? get() = points.lastOrNull()

    /** Elapsed time in milliseconds; a running track keeps counting. */
    fun durationMillis(now: Long = System.currentTimeMillis()): Long =
        ((endedAt ?: now) - startedAt).coerceAtLeast(0L)

    val isRunning: Boolean get() = endedAt == null
}

/** A named place the user saved with the current position. */
data class Waypoint(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val createdAt: Long,
)

enum class NorthMode { TRUE, MAGNETIC }

data class AppSettings(
    val northMode: NorthMode = NorthMode.TRUE,
    val showDms: Boolean = false,
)

/** Latest device fix, used by the compass and the map. */
data class AppLocation(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracyMeters: Float,
    val timestamp: Long,
    val bearing: Float?,
    val speedMetersPerSecond: Float?,
)
