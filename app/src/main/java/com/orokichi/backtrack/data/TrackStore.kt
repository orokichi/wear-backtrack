package com.orokichi.backtrack.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Tiny JSON file store. Keeping the active track in its own file means a route survives
 * process death or an app restart without any database dependency (fully offline).
 */
class TrackStore(context: Context) {

    private val activeFile = File(context.filesDir, "active_track.json")
    private val historyFile = File(context.filesDir, "track_history.json")
    private val waypointsFile = File(context.filesDir, "waypoints.json")

    fun loadActive(): Track? = runCatching {
        if (!activeFile.exists()) null else trackFromJson(JSONObject(activeFile.readText()))
    }.getOrNull()

    fun saveActive(track: Track?) {
        if (track == null) {
            activeFile.delete()
        } else {
            write(activeFile, track.toJson().toString())
        }
    }

    fun loadHistory(): List<Track> = runCatching {
        if (!historyFile.exists()) {
            emptyList()
        } else {
            val array = JSONArray(historyFile.readText())
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { trackFromJson(it) }
            }
        }
    }.getOrDefault(emptyList())

    fun saveHistory(tracks: List<Track>) {
        val array = JSONArray()
        tracks.forEach { array.put(it.toJson()) }
        write(historyFile, array.toString())
    }

    fun loadWaypoints(): List<Waypoint> = runCatching {
        if (!waypointsFile.exists()) {
            emptyList()
        } else {
            val array = JSONArray(waypointsFile.readText())
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { json ->
                    Waypoint(
                        id = json.optString("id"),
                        name = json.optString("name", "ウェイポイント"),
                        latitude = json.optDouble("lat"),
                        longitude = json.optDouble("lon"),
                        createdAt = json.optLong("createdAt"),
                    )
                }
            }
        }
    }.getOrDefault(emptyList())

    fun saveWaypoints(waypoints: List<Waypoint>) {
        val array = JSONArray()
        waypoints.forEach { waypoint ->
            array.put(
                JSONObject().apply {
                    put("id", waypoint.id)
                    put("name", waypoint.name)
                    put("lat", waypoint.latitude)
                    put("lon", waypoint.longitude)
                    put("createdAt", waypoint.createdAt)
                },
            )
        }
        write(waypointsFile, array.toString())
    }

    private fun write(file: File, content: String) {
        runCatching {
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(content)
            if (!temp.renameTo(file)) {
                file.writeText(content)
                temp.delete()
            }
        }
    }

    private fun trackFromJson(json: JSONObject): Track? {
        val id = json.optString("id")
        if (id.isBlank()) return null
        val points = mutableListOf<TrackPoint>()
        val array = json.optJSONArray("points") ?: JSONArray()
        for (index in 0 until array.length()) {
            val item = array.optJSONArray(index) ?: continue
            points += TrackPoint(
                latitude = item.optDouble(0),
                longitude = item.optDouble(1),
                altitude = if (item.isNull(2)) null else item.optDouble(2),
                accuracyMeters = item.optDouble(3).toFloat(),
                timestamp = item.optLong(4),
            )
        }
        return Track(
            id = id,
            name = json.optString("name", "記録"),
            startedAt = json.optLong("startedAt"),
            endedAt = if (json.isNull("endedAt")) null else json.optLong("endedAt"),
            points = points,
            distanceMeters = json.optDouble("distance", 0.0),
        )
    }

    private fun Track.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("startedAt", startedAt)
        put("endedAt", endedAt ?: JSONObject.NULL)
        put("distance", distanceMeters)
        val array = JSONArray()
        points.forEach { point ->
            array.put(
                JSONArray().apply {
                    put(point.latitude)
                    put(point.longitude)
                    put(point.altitude ?: JSONObject.NULL)
                    put(point.accuracyMeters.toDouble())
                    put(point.timestamp)
                },
            )
        }
        put("points", array)
    }
}
