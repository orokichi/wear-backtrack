package com.orokichi.backtrack.location

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import com.orokichi.backtrack.MainActivity
import com.orokichi.backtrack.R
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.data.Track
import com.orokichi.backtrack.geo.GeoMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps the route recording while the watch screen is off or the app is in the background.
 * It is a location foreground service and only reads the GPS provider (no network).
 */
class TrackRecordingService : Service() {

    private lateinit var repository: BacktrackRepository
    private lateinit var notificationManager: NotificationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foregroundStarted = false
    private var lastNotificationSecond = -1L

    override fun onCreate() {
        super.onCreate()
        repository = BacktrackRepository.get(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        createChannel()
        scope.launch {
            repository.track.collect { track -> updateNotification(track) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                repository.finishRecording()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                if (!repository.isRecording.value && !repository.startRecording()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundInternal()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundInternal() {
        val notification = buildNotification(repository.track.value)
        startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        foregroundStarted = true
    }

    private fun updateNotification(track: Track?) {
        if (!foregroundStarted) return
        // Refresh roughly once a second at most.
        val second = System.currentTimeMillis() / 1_000L
        if (second == lastNotificationSecond) return
        lastNotificationSecond = second
        notificationManager.notify(NOTIFICATION_ID, buildNotification(track))
    }

    private fun buildNotification(track: Track?): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TrackRecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = if (track == null) {
            "スタート地点を待っています"
        } else {
            "${GeoMath.formatDistance(track.distanceMeters)} · ${GeoMath.formatDuration(track.durationMillis())}"
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_backtrack)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.notification_stop), stopIntent)
            .build()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        if (repository.isRecording.value) {
            repository.finishRecording()
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.orokichi.backtrack.action.START"
        const val ACTION_STOP = "com.orokichi.backtrack.action.STOP"
        private const val CHANNEL_ID = "track_recording"
        private const val NOTIFICATION_ID = 1001
    }
}
