package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.TravelEstimate
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.viami.aamirror.R
import com.viami.aamirror.browser.BrowserDisplay
import com.viami.aamirror.browser.TextField

/**
 * The buttons of the main mode. What is on the car screen below them is up
 * to the [Stage].
 */
abstract class ModeScreen(carContext: CarContext, private val mode: Mode) :
    Screen(carContext), DefaultLifecycleObserver {

    init {
        lifecycle.addObserver(this)
    }

    /** At most three, next to the one that goes back to the menu. */
    protected abstract fun buttons(): List<Action>

    /** One more, above the map controls. */
    protected open fun sideButton(): Action? = null

    /** The next turn and the arrival, while guiding. */
    protected open fun routing(): RoutingInfo? = null
    protected open fun estimate(): TravelEstimate? = null

    override fun onCreate(owner: LifecycleOwner) = mode.prepare(carContext)

    override fun onStart(owner: LifecycleOwner) {
        Stage.show(mode)
        // The browser may be the second app of any mode.
        BrowserDisplay.onTextField = ::openKeyboard
    }

    final override fun onGetTemplate(): Template {
        val strip = ActionStrip.Builder()
            .addAction(action(R.drawable.ic_menu) { screenManager.pop() })
        buttons().forEach(strip::addAction)

        val side = ActionStrip.Builder()
        // The host forwards drags on the surface only when the template
        // offers pan: the button has to be there, and a listener set.
        val pans = mode.pane.scrolls || Stage.second?.pane?.scrolls == true || mode == Mode.DASHBOARD || Stage.second == Mode.DASHBOARD
        if (pans) side.addAction(Action.PAN)
        sideButton()?.let(side::addAction)
        side.addAction(action(R.drawable.ic_split) {
            screenManager.push(SplitScreen(carContext, this))
        })
        // The host hides the buttons after ten seconds without a touch. This one
        // stays, and touching it is what brings the others back.
        side.addAction(action(R.drawable.ic_more, Action.FLAG_IS_PERSISTENT) { invalidate() })
        return NavigationTemplate.Builder()
            .setActionStrip(strip.build())
            .setMapActionStrip(side.build())
            .apply { if (pans) setPanModeListener { } }
            .apply { routing()?.let(::setNavigationInfo) }
            .apply { estimate()?.let(::setDestinationTravelEstimate) }
            .build()
    }

    private fun openKeyboard(field: TextField) {
        // Two quick taps must not open two keyboards.
        if (screenManager.top !== this) return
        val hint = if (field.secret) R.string.field_hint_secret else R.string.field_hint
        screenManager.push(
            SearchScreen(carContext, hint, field.value) { BrowserDisplay.typeText(it) }
        )
    }

    protected fun action(icon: Int, flags: Int = 0, onClick: () -> Unit): Action =
        Action.Builder()
            .setFlags(flags)
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, icon)).build())
            .setOnClickListener(onClick)
            .build()
}
