package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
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

    /** The browser starts from the favorites, every other mode right away. */
    private fun open(mode: Mode) = screenManager.push(
        if (mode == Mode.BROWSER) BookmarksScreen(carContext) else mode.screen(carContext)
    )

    override fun onGetTemplate(): Template =
        if (MirrorSettings.menuLayout == MenuLayout.GRID) gridTemplate() else listTemplate()

    private fun gridTemplate(): Template {
        val items = ItemList.Builder()
        for (mode in Mode.entries) {
            items.addItem(
                GridItem.Builder()
                    .setTitle(carContext.getString(mode.shortTitle))
                    .setImage(icon(mode.icon))
                    .setOnClickListener { open(mode) }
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
        for (mode in Mode.entries) {
            items.addItem(
                Row.Builder()
                    .setTitle(carContext.getString(mode.title))
                    .setImage(icon(mode.icon))
                    .setOnClickListener { open(mode) }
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
