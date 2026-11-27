package com.orokichi.backtrack.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.AppScaffold
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.location.TrackRecordingService
import com.orokichi.backtrack.ui.screens.BacktrackScreen
import com.orokichi.backtrack.ui.screens.CompassScreen
import com.orokichi.backtrack.ui.screens.HomeScreen
import com.orokichi.backtrack.ui.screens.PermissionScreen
import com.orokichi.backtrack.ui.screens.RecordScreen
import com.orokichi.backtrack.ui.screens.SettingsScreen
import com.orokichi.backtrack.ui.screens.WaypointsScreen

private enum class Screen { Home, Compass, Record, Backtrack, Waypoints, Settings }

@Composable
fun BacktrackApp() {
    val context = LocalContext.current
    val repository = remember { BacktrackRepository.get(context) }
    var hasPermission by remember {
        mutableStateOf(BacktrackRepository.hasLocationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasPermission = BacktrackRepository.hasLocationPermission(context)
        if (hasPermission) repository.startLocationUpdates()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = BacktrackRepository.hasLocationPermission(context)
                if (hasPermission) repository.startLocationUpdates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var screenName by rememberSaveable { mutableStateOf(Screen.Home.name) }
    val isRecording by repository.isRecording.collectAsStateWithLifecycle()

    LaunchedEffect(isRecording) {
        if (isRecording) screenName = Screen.Record.name
    }

    fun navigate(target: Screen) {
        screenName = target.name
    }

    fun startRecording() {
        if (!BacktrackRepository.hasLocationPermission(context)) return
        try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, TrackRecordingService::class.java)
                    .setAction(TrackRecordingService.ACTION_START),
            )
        } catch (_: Exception) {
            // Starting a foreground service can be refused in rare states; the record screen
            // still shows that nothing is being recorded.
        }
    }

    fun stopRecording() {
        try {
            context.startService(
                Intent(context, TrackRecordingService::class.java)
                    .setAction(TrackRecordingService.ACTION_STOP),
            )
        } catch (_: Exception) {
            repository.finishRecording()
        }
    }

    BackHandler(enabled = screenName != Screen.Home.name) {
        screenName = Screen.Home.name
    }

    AppScaffold(timeText = {}) {
        if (!hasPermission) {
            PermissionScreen(
                onRequest = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ),
                    )
                },
                onOpenSettings = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    }
                },
            )
        } else {
            when (Screen.valueOf(screenName)) {
                Screen.Home -> HomeScreen(
                    repository = repository,
                    onStartRecording = {
                        startRecording()
                        navigate(Screen.Record)
                    },
                    onOpenRecord = { navigate(Screen.Record) },
                    onOpenCompass = { navigate(Screen.Compass) },
                    onOpenBacktrack = { navigate(Screen.Backtrack) },
                    onOpenWaypoints = { navigate(Screen.Waypoints) },
                    onOpenSettings = { navigate(Screen.Settings) },
                )

                Screen.Compass -> CompassScreen(repository = repository)

                Screen.Record -> RecordScreen(
                    repository = repository,
                    onStopRecording = {
                        stopRecording()
                        navigate(Screen.Backtrack)
                    },
                    onBack = { navigate(Screen.Home) },
                )

                Screen.Backtrack -> BacktrackScreen(
                    repository = repository,
                    onBack = { navigate(Screen.Home) },
                )

                Screen.Waypoints -> WaypointsScreen(repository = repository)

                Screen.Settings -> SettingsScreen(repository = repository)
            }
        }
    }
}
