package com.orokichi.backtrack.data

import android.content.Context
import androidx.core.content.edit

/** User preferences, stored in SharedPreferences (no network, no DataStore dependency). */
class SettingsStore(context: Context) {

    private val preferences =
        context.getSharedPreferences("backtrack_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        northMode = if (preferences.getBoolean(KEY_TRUE_NORTH, true)) {
            NorthMode.TRUE
        } else {
            NorthMode.MAGNETIC
        },
        showDms = preferences.getBoolean(KEY_SHOW_DMS, false),
    )

    fun save(settings: AppSettings) {
        preferences.edit {
            putBoolean(KEY_TRUE_NORTH, settings.northMode == NorthMode.TRUE)
            putBoolean(KEY_SHOW_DMS, settings.showDms)
        }
    }

    private companion object {
        const val KEY_TRUE_NORTH = "true_north"
        const val KEY_SHOW_DMS = "show_dms"
    }
}
