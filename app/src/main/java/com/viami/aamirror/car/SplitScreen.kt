package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import com.viami.aamirror.R
import com.viami.aamirror.navigation.Navigation
import com.viami.aamirror.core.PaneLayout
import com.viami.aamirror.setup.PhoneApps
import com.viami.aamirror.setup.SettingsStore

/**
 * Two apps on the car screen: which one to put next to the one in front, or,
 * once there are two, how they share it. [from] is the main mode's screen.
 */
class SplitScreen(carContext: CarContext, private val from: ModeScreen) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val paired = Stage.second != null
        val items = ItemList.Builder()
        (if (paired) arrangements() else companions()).forEach(items::addItem)
        return GridTemplate.Builder()
            .setSingleList(items.build())
            .setTitle(
                carContext.getString(if (paired) R.string.split_layout else R.string.split_pick)
            )
            .setHeaderAction(Action.BACK)
            .build()
    }

    private fun companions(): List<GridItem> =
        Mode.entries.filter {
            Stage.main?.goesWith(it) == true &&
                (it != Mode.APP || PhoneApps.chosen(carContext).isNotEmpty()) &&
                (it != Mode.MAP || Navigation.available(carContext))
        }.map { mode ->
            val pair = {
                Stage.pair(mode)
                mode.prepare(carContext)
                screenManager.pop()
            }
            item(mode.shortTitle, mode.icon) {
                // These ask for a site or an app first.
                val choice = when (mode) {
                    Mode.BROWSER -> BookmarksScreen(carContext, pair)
                    Mode.APP -> PhoneAppsScreen(carContext, pair)
                    else -> null
                }
                if (choice == null) pair() else {
                    screenManager.push(choice)
                    screenManager.remove(this)
                }
            }
        }

    private fun arrangements(): List<GridItem> = listOf(
        layout(PaneLayout.STACKED, R.string.split_stacked, R.drawable.ic_split_stacked),
        layout(PaneLayout.HALVES, R.string.split_halves, R.drawable.ic_split),
        layout(PaneLayout.THIRDS, R.string.split_thirds, R.drawable.ic_split_thirds),
        layout(PaneLayout.CORNER_RIGHT, R.string.split_corner_right, R.drawable.ic_corner_right),
        layout(PaneLayout.CORNER_LEFT, R.string.split_corner_left, R.drawable.ic_corner_left),
        item(R.string.split_swap, R.drawable.ic_swap) {
            // The other mode's screen puts it in front as it starts.
            Stage.second?.let { screenManager.push(it.screen(carContext)) }
            screenManager.remove(from)
            screenManager.remove(this)
        },
        item(R.string.split_close, R.drawable.ic_close) {
            Stage.unpair()
            screenManager.pop()
        },
    )

    private fun layout(layout: PaneLayout, title: Int, icon: Int) = item(
        title, icon, inUse = layout == Stage.layout,
    ) {
        Stage.layout = layout
        SettingsStore.save(carContext)
        Stage.refresh()
        screenManager.pop()
    }

    private fun item(title: Int, icon: Int, inUse: Boolean = false, onClick: () -> Unit) =
        GridItem.Builder()
            .setTitle(carContext.getString(title))
            .setImage(CarIcon.Builder(IconCompat.createWithResource(carContext, icon)).build())
            .apply { if (inUse) setText(carContext.getString(R.string.split_in_use)) }
            .setOnClickListener(onClick)
            .build()
}
