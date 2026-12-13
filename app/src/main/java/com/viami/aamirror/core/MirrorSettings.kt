package com.viami.aamirror.core

/** Mode flags, toggled from the car settings screen. */
object MirrorSettings {
    /** true = center-crop the phone screen so it fills the whole car display. */
    @Volatile
    var fillScreen: Boolean = false

    /** How the car home screen lists the modes. */
    @Volatile
    var menuLayout: MenuLayout = MenuLayout.GRID

    /** How a second app shares the car screen with the main one. */
    @Volatile
    var paneLayout: PaneLayout = PaneLayout.HALVES

    /** The same when the second is the dashboard: it suits a band or a corner. */
    @Volatile
    var dashboardLayout: PaneLayout = PaneLayout.STACKED

    /** Sites the browser opens in their computer version. */
    @Volatile
    var desktopSites: Set<String> = DesktopSites.DEFAULT
}
