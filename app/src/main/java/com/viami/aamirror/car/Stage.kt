package com.viami.aamirror.car

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.Surface
import android.view.View
import android.widget.FrameLayout
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.connection.CarConnection
import com.viami.aamirror.core.FitRect
import com.viami.aamirror.core.MirrorSettings
import com.viami.aamirror.core.PaneLayout
import com.viami.aamirror.vehicle.VehicleMonitor

/** Something that can be on the car screen, alone or next to another. Main thread only. */
interface Pane {
    /** Whether dragging a finger on the car screen does anything here. */
    val scrolls: Boolean get() = true

    /** The width over height it would like in a corner of the screen. */
    fun aspect(context: Context): Float = 16f / 9

    fun open(context: Context): View

    /** The size the view is about to get; [whole] when it has the screen to itself. */
    fun resize(width: Int, height: Int, whole: Boolean)

    fun close()
    fun tap(x: Float, y: Float)
    fun scroll(distanceX: Float, distanceY: Float) {}
}

/**
 * The car screen as a window of the app's own, with one mode in it or two.
 * The car's Surface backs a private VirtualDisplay, a Presentation puts the
 * panes on it, and taps on the car screen are handed to the pane below them.
 *
 * The panes outlive the Surface. The car takes the screen back whenever it
 * likes (reversing camera, Maps in front) and they go on without one, until
 * the user leaves the mode or the car is gone. Main thread only.
 */
object Stage {

    private const val TAG = "Stage"

    private data class CarScreen(
        val surface: Surface?,
        val width: Int,
        val height: Int,
        val densityDpi: Int,
    )

    private class Window(
        val screen: CarScreen,
        val display: VirtualDisplay,
        val presentation: Presentation,
        val root: FrameLayout,
    ) {
        var surface = screen.surface
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private var carContext: CarContext? = null
    private var container: SurfaceContainer? = null

    /** The part of the surface the host never draws over. */
    private var stableArea: Rect? = null

    /** The part it is not drawing over right now. */
    private var freeArea: Rect? = null

    /** The last screen the car gave, for playing on without one. */
    private var lastScreen = CarScreen(null, 1280, 720, 160)
    private var window: Window? = null
    private val views = mutableMapOf<Mode, View>()
    private val places = mutableMapOf<Mode, FitRect>()

    /** What should be on the car screen; [arrange] makes it so. */
    var main: Mode? = null
        private set
    var second: Mode? = null
        private set

    /** A mode is in front, rather than the menu. */
    private var inFront = false
    private var lastTouched: Mode? = null
    private var watchingCar = false

    private val modes get() = listOfNotNull(main, second)

    /** How the two share the screen; next to another app the dashboard keeps a way of its own. */
    var layout: PaneLayout
        get() = if (second == Mode.DASHBOARD) MirrorSettings.dashboardLayout else MirrorSettings.paneLayout
        set(value) {
            if (second == Mode.DASHBOARD) MirrorSettings.dashboardLayout = value
            else MirrorSettings.paneLayout = value
        }

    /** The map above, the dashboard at its foot. */
    private val mapAbove: Boolean
        get() = main == Mode.MAP && second == Mode.DASHBOARD && layout == PaneLayout.STACKED

    /** The map is the road and the dashboard, on top of it, the car one drives. */
    val fromTheSeat: Boolean get() = mapAbove && VehicleMonitor.config.seated

    /** The list of the dashboards is open: it takes the whole screen, and the drags. */
    var choosing = false
        set(value) {
            if (field == value) return
            field = value
            refresh()
        }

    /** Whether anybody can see the panes. */
    val isVisible: Boolean get() = window?.surface != null

    /** Whether [mode] is on the car screen, rather than behind the menu. */
    fun isShowing(mode: Mode): Boolean = inFront && mode in modes

    private val callback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            container = surfaceContainer
            refresh()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) = surfaceLost()

        override fun onVisibleAreaChanged(visibleArea: Rect) {
            // ponytail: where the host hides its buttons after a while, pages move with them.
            // Android Auto 18 keeps them up; if one does not, shrink only after some seconds.
            if (visibleArea == freeArea) return
            Log.i(TAG, "free $visibleArea")
            freeArea = visibleArea
            refresh()
        }

        override fun onStableAreaChanged(stableArea: Rect) {
            this@Stage.stableArea = stableArea
            refresh()
        }

        override fun onClick(x: Float, y: Float) = tap(x, y)

        override fun onScroll(distanceX: Float, distanceY: Float) = scroll(distanceX, distanceY)
    }

    /**
     * Once per session: the host does not deliver onSurfaceAvailable again
     * when the callback changes.
     */
    fun register(carContext: CarContext) {
        app = carContext.applicationContext
        this.carContext = carContext
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(callback)
        closeWhenCarLeaves()
    }

    /** [owner] is whose session ended; the next one may have begun already. */
    fun unregister(owner: CarContext) {
        if (carContext !== owner) return
        carContext = null
        surfaceLost()
    }

    /** Puts [mode] in the main place; the two swap if it was the second. */
    fun show(mode: Mode) {
        inFront = true
        if (mode != main) {
            second = if (mode == second) main else null
            main = mode
        }
        refresh()
    }

    /** Puts [mode] next to the main one. */
    fun pair(mode: Mode) {
        second = mode
        lastTouched = mode
        refresh()
    }

    fun unpair() {
        second = null
        refresh()
    }

    /** Back to the menu: whatever was open is closed. */
    fun leave() {
        // Opened from the media card, it plays on behind the menu.
        if (!inFront) return
        close()
    }

    /** Opens [mode] with another app on the car screen: sound only. */
    fun openUnseen(context: Context, mode: Mode) {
        app = context.applicationContext
        if (main == null) main = mode
        closeWhenCarLeaves()
        refresh()
    }

    fun toast(text: Int) {
        val car = carContext ?: return
        CarToast.makeText(car, car.getString(text), CarToast.LENGTH_LONG).show()
    }

    /** Left, right and bottom margins the host keeps for itself, as shares of [mode]'s place. */
    fun margins(mode: Mode): List<Float> {
        val place = places[mode]
        val free = stableArea
        if (place == null || free == null || free.isEmpty) return listOf(0f, 0f, 0f)
        // The dashboard hides the foot of the map it stands on.
        val foot = if (mode == Mode.MAP && fromTheSeat) places[Mode.DASHBOARD]?.y else null
        return listOf(
            (free.left - place.x).toFloat() / place.width,
            (place.x + place.width - free.right).toFloat() / place.width,
            (place.y + place.height - minOf(free.bottom, foot ?: free.bottom)).toFloat() / place.height,
        ).map { it.coerceIn(0f, 0.6f) }
    }

    /**
     * Brings the window in line with what it should show. Put off until the
     * current event is over: going from one mode to another may pass through
     * the menu, and nothing should close for that.
     */
    fun refresh() {
        handler.removeCallbacks(arrange)
        handler.post(arrange)
    }

    private val arrange = Runnable {
        if (modes.isEmpty()) closeWindow() else fill()
    }

    private fun close() {
        inFront = false
        main = null
        second = null
        refresh()
    }

    private fun surfaceLost() {
        container = null
        // At once: after this the surface is no longer ours to draw on.
        window?.surface = null
        window?.display?.surface = null
    }

    private fun fill() {
        val screen = currentScreen()
        // A window cannot change size: its pages start over where they were.
        if (window?.screen?.copy(surface = null) != screen.copy(surface = null)) closeWindow()
        val window = window ?: openWindow(screen)
        if (window.surface !== screen.surface) {
            window.surface = screen.surface
            window.display.surface = screen.surface
        }
        for (gone in views.keys - modes.toSet()) close(window, gone)

        val whole = FitRect(0, 0, screen.width, screen.height)
        val other = second
        val layout = layout
        val alone = other == null || layout.isCorner || mapAbove
        // A dashboard or a map goes below the car's bars too, and keeps clear of them by itself.
        val reachesBelow = main == Mode.DASHBOARD || main == Mode.MAP || MirrorSettings.fillScreen
        val area = if (alone && reachesBelow) whole else freeArea.orElse(whole)
        val boxes = if (other == null) listOf(area)
        else if (fromTheSeat) listOf(area, PaneLayout.belowWindscreen(area))
        else if (mapAbove) PaneLayout.aboveInstruments(area, stableArea.orElse(area)).toList() else {
            layout.places(area, stableArea.orElse(area), other.pane.aspect(app)).toList()
        }
        modes.zip(boxes).forEach { (mode, itsBox) ->
            val box = if (choosing && mode == Mode.DASHBOARD) whole else itsBox
            val view = views.getOrPut(mode) {
                mode.pane.open(window.presentation.context).also(window.root::addView)
            }
            places[mode] = box
            mode.pane.resize(box.width, box.height, whole = box == whole)
            view.layoutParams =
                FrameLayout.LayoutParams(box.width, box.height, Gravity.TOP or Gravity.LEFT)
                    .apply { setMargins(box.x, box.y, 0, 0) }
            view.foreground = if (mode == other && layout.isCorner && box != whole) frame() else null
        }
        (Mode.DASHBOARD.takeIf { choosing && it in modes } ?: other)?.let { views.getValue(it).bringToFront() }
    }

    private fun Rect?.orElse(other: FitRect) =
        this?.takeUnless(Rect::isEmpty)?.let { FitRect(it.left, it.top, it.width(), it.height()) } ?: other

    private fun currentScreen(): CarScreen {
        val car = container.takeIf { inFront }
        val surface = car?.surface
            ?: return (window?.screen ?: lastScreen).copy(surface = null)
        return CarScreen(surface, car.width, car.height, car.dpi).also { lastScreen = it }
    }

    private fun openWindow(screen: CarScreen): Window {
        Log.i(TAG, "open ${screen.width}x${screen.height} dpi=${screen.densityDpi} $modes")
        // The host paints the virtual display pixel for pixel, so its
        // resolution must match the surface: a bigger one only crops.
        val display = app.getSystemService(DisplayManager::class.java).createVirtualDisplay(
            "AASuite",
            screen.width,
            screen.height,
            screen.densityDpi,
            screen.surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY,
        )
        val shown = Presentation(app, display.display)
        val root = FrameLayout(shown.context).apply { setBackgroundColor(Color.BLACK) }
        shown.setContentView(root)
        shown.show()
        return Window(screen, display, shown, root).also { window = it }
    }

    private fun closeWindow() {
        val window = window ?: return
        views.keys.toList().forEach { close(window, it) }
        window.presentation.dismiss()
        window.display.release()
        this.window = null
    }

    private fun close(window: Window, mode: Mode) {
        window.root.removeView(views.remove(mode))
        places.remove(mode)
        mode.pane.close()
    }

    private fun tap(x: Float, y: Float) {
        // The second may lie on top of the main one.
        val mode = (if (choosing) listOf(Mode.DASHBOARD) else modes.asReversed()).firstOrNull { places[it]?.contains(x, y) == true } ?: return
        val place = places.getValue(mode)
        lastTouched = mode
        mode.pane.tap(x - place.x, y - place.y)
    }

    /** The host does not say where the finger is: the pane touched last scrolls. */
    private fun scroll(distanceX: Float, distanceY: Float) {
        // With the list of the dashboards open there is nothing else to see.
        modes.sortedByDescending { if (choosing) it == Mode.DASHBOARD else it == lastTouched }.firstOrNull { it.pane.scrolls }
            ?.pane?.scroll(distanceX, distanceY)
    }

    private fun FitRect.contains(px: Float, py: Float) =
        px >= x && px < x + width && py >= y && py < y + height

    /** Sets a corner apart from the app below it. */
    private fun frame() = GradientDrawable().apply { setStroke(2, Color.LTGRAY) }

    /** Nobody wants the video to go on from the phone once the car is off. */
    private fun closeWhenCarLeaves() {
        if (watchingCar) return
        watchingCar = true
        var connected = false
        CarConnection(app).type.observeForever { type ->
            val now = type != CarConnection.CONNECTION_TYPE_NOT_CONNECTED
            if (connected && !now) close()
            connected = now
        }
    }
}
