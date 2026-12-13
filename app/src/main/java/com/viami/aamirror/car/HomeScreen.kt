package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.viami.aamirror.R
import com.viami.aamirror.core.MenuLayout
import com.viami.aamirror.core.MirrorSettings
import com.viami.aamirror.setup.PhoneApps
import com.viami.aamirror.setup.SettingsStore

/** Root menu of AA Suite: pick a mode, or open the settings. */
class HomeScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        SettingsStore.load(carContext)
    }

    override fun onStart(owner: LifecycleOwner) {
        Stage.leave()
        // The settings screen may have changed the layout while we were away.
        invalidate()
    }

    private class Entry(
        val title: String,
        val shortTitle: String,
        val icon: CarIcon,
        val open: () -> Unit,
    )

    /** The browser starts from the favorites, every other mode right away. */
    private fun entry(mode: Mode) = Entry(
        carContext.getString(mode.title), carContext.getString(mode.shortTitle), icon(mode.icon),
    ) {
        screenManager.push(
            when (mode) {
                Mode.BROWSER -> BookmarksScreen(carContext)
                Mode.APP -> PhoneAppsScreen(carContext)
                else -> mode.screen(carContext)
            }
        )
    }

    /**
     * The modes, then the phone's apps chosen for the car: each on its own if
     * the car shows that many entries, or else all in a page behind one.
     */
    private fun entries(limitType: Int): List<Entry> {
        val modes = (Mode.entries - Mode.APP - Mode.MAP).map(::entry)
        val apps = PhoneApps.chosen(carContext)
        if (apps.isEmpty()) return modes
        val limit = carContext.getCarService(ConstraintManager::class.java).getContentLimit(limitType)
        if (modes.size + apps.size > limit) return modes + entry(Mode.APP)
        return modes + apps.map { app ->
            val name = app.loadLabel(carContext.packageManager).toString()
            Entry(name, name, PhoneAppsScreen.icon(carContext, app)) {
                PhoneAppsScreen.pick(app)
                screenManager.push(Mode.APP.screen(carContext))
            }
        }
    }

    override fun onGetTemplate(): Template =
        if (MirrorSettings.menuLayout == MenuLayout.GRID) gridTemplate() else listTemplate()

    private fun gridTemplate(): Template {
        val items = ItemList.Builder()
        for (entry in entries(ConstraintManager.CONTENT_LIMIT_TYPE_GRID)) {
            items.addItem(
                GridItem.Builder()
                    .setTitle(entry.shortTitle)
                    .setImage(entry.icon)
                    .setOnClickListener { entry.open() }
                    .build()
            )
        }
        return GridTemplate.Builder()
            .setSingleList(items.build())
            .setTitle(carContext.getString(R.string.app_name))
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(settingsStrip())
            .build()
    }

    private fun listTemplate(): Template {
        val items = ItemList.Builder()
        for (entry in entries(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)) {
            items.addItem(
                Row.Builder()
                    .setTitle(entry.title)
                    .setImage(entry.icon)
                    .setOnClickListener { entry.open() }
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setSingleList(items.build())
            .setTitle(carContext.getString(R.string.app_name))
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(settingsStrip())
            .build()
    }

    private fun settingsStrip(): ActionStrip =
        ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setIcon(icon(R.drawable.ic_settings))
                    .setOnClickListener { screenManager.push(SettingsScreen(carContext)) }
                    .build()
            )
            .build()

    private fun icon(iconRes: Int): CarIcon =
        CarIcon.Builder(IconCompat.createWithResource(carContext, iconRes)).build()
}
