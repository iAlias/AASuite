package com.viami.aamirror.setup

import android.content.Context
import com.viami.aamirror.core.DesktopSites
import com.viami.aamirror.core.MenuLayout
import com.viami.aamirror.core.MirrorSettings
import com.viami.aamirror.core.PaneLayout

/**
 * SharedPreferences behind [MirrorSettings], which stays a plain in-memory
 * holder so the renderers can read it without a Context.
 */
object SettingsStore {

    private const val PREFS = "settings"
    private const val KEY_FILL = "fillScreen"
    private const val KEY_LAYOUT = "menuLayout"
    private const val KEY_PANES = "paneLayout"
    private const val KEY_DASHBOARD_PANES = "dashboardLayout"
    private const val KEY_DESKTOP = "desktopSites"

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        MirrorSettings.fillScreen = prefs.getBoolean(KEY_FILL, false)
        MirrorSettings.menuLayout = MenuLayout.fromKey(prefs.getString(KEY_LAYOUT, null))
        MirrorSettings.paneLayout = PaneLayout.fromKey(prefs.getString(KEY_PANES, null))
        MirrorSettings.dashboardLayout =
            PaneLayout.fromKey(prefs.getString(KEY_DASHBOARD_PANES, null), PaneLayout.STACKED)
        MirrorSettings.desktopSites =
            prefs.getStringSet(KEY_DESKTOP, null)?.toSet() ?: DesktopSites.DEFAULT
    }

    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FILL, MirrorSettings.fillScreen)
            .putString(KEY_LAYOUT, MirrorSettings.menuLayout.key)
            .putString(KEY_PANES, MirrorSettings.paneLayout.key)
            .putString(KEY_DASHBOARD_PANES, MirrorSettings.dashboardLayout.key)
            .putStringSet(KEY_DESKTOP, MirrorSettings.desktopSites)
            .apply()
    }
}
