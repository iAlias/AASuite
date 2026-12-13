package com.viami.aamirror.car

import androidx.car.app.CarContext
import com.viami.aamirror.R
import com.viami.aamirror.navigation.MapPane
import com.viami.aamirror.browser.BrowserDisplay
import com.viami.aamirror.browser.YouTubeDisplay
import com.viami.aamirror.mirror.MirrorPane

/**
 * What AA Suite can do, in the order of the menu: each mode is a [pane] on
 * the [Stage] and a [screen] with its buttons. Grid cells truncate long
 * titles, so they carry a [shortTitle] of their own.
 */
enum class Mode(
    val title: Int,
    val shortTitle: Int,
    val icon: Int,
    val pane: Pane,
    val screen: (CarContext) -> ModeScreen,
) {
    MIRROR(
        R.string.menu_mirror, R.string.menu_mirror_short, R.drawable.ic_app,
        MirrorPane(), { MirrorScreen(it, MIRROR) },
    ),
    BROWSER(
        R.string.menu_browser, R.string.menu_browser_short, R.drawable.ic_globe,
        BrowserDisplay, { BrowserScreen(it) },
    ),
    YOUTUBE(
        R.string.menu_youtube, R.string.menu_youtube_short, R.drawable.ic_cast,
        YouTubeDisplay, { YouTubeScreen(it) },
    ),

    // EZVIZ has no web player a WebView could show (its portal needs a
    // browser plugin), so its own app is opened and mirrored.
    EZVIZ(
        R.string.menu_ezviz, R.string.menu_ezviz_short, R.drawable.ic_camera,
        MirrorPane(launchPackage = "com.ezviz"), { MirrorScreen(it, EZVIZ) },
    ),

    // The same with any app of the phone: PhoneAppsScreen says which.
    APP(
        R.string.menu_app, R.string.menu_app_short, R.drawable.ic_grid,
        MirrorPane(), { MirrorScreen(it, APP) },
    ),
    DASHBOARD(
        R.string.menu_dashboard, R.string.menu_dashboard, R.drawable.ic_speed,
        DashboardPane, { DashboardScreen(it) },
    ),

    // Google's navigator, opened from the dashboard: there is no room in the menu.
    MAP(
        R.string.menu_map, R.string.menu_map, R.drawable.ic_map,
        MapPane, { MapScreen(it) },
    );

    /** There is one phone screen, and one page per web mode. */
    fun goesWith(other: Mode): Boolean =
        this != other && !(pane is MirrorPane && other.pane is MirrorPane)

    /** Asks on the phone for what the mode cannot do without. */
    fun prepare(carContext: CarContext) {
        when (pane) {
            is MirrorPane -> pane.ensureProjection(carContext)
            DashboardPane -> DashboardPane.askAccess(carContext)
        }
    }
}
