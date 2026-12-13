package com.viami.aamirror.car

import android.content.pm.ResolveInfo
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.viami.aamirror.R
import com.viami.aamirror.mirror.MirrorPane
import com.viami.aamirror.setup.PhoneApps

/**
 * The phone's apps chosen for the car, when the menu has no room for them.
 * Picking one opens it, or calls [onPicked] with [Mode.APP] ready to show it.
 */
class PhoneAppsScreen(
    carContext: CarContext,
    private val onPicked: (() -> Unit)? = null,
) : Screen(carContext), DefaultLifecycleObserver {

    init {
        lifecycle.addObserver(this)
    }

    /** Back from an app: the next one starts from nothing, as from the menu. */
    override fun onStart(owner: LifecycleOwner) {
        if (onPicked == null) Stage.leave()
    }

    override fun onGetTemplate(): Template {
        val items = ItemList.Builder()
        for (app in PhoneApps.chosen(carContext)) {
            items.addItem(
                GridItem.Builder()
                    .setTitle(app.loadLabel(carContext.packageManager))
                    .setImage(icon(carContext, app))
                    .setOnClickListener {
                        pick(app)
                        onPicked?.invoke() ?: screenManager.push(Mode.APP.screen(carContext))
                    }
                    .build()
            )
        }
        return GridTemplate.Builder()
            .setSingleList(items.build())
            .setTitle(carContext.getString(R.string.menu_app))
            .setHeaderAction(Action.BACK)
            .build()
    }

    companion object {
        private const val ICON_SIZE = 128

        /** Makes [app] the one that [Mode.APP] opens. */
        fun pick(app: ResolveInfo) {
            (Mode.APP.pane as MirrorPane).launchPackage = app.activityInfo.packageName
        }

        fun icon(carContext: CarContext, app: ResolveInfo): CarIcon {
            val picture = app.loadIcon(carContext.packageManager).toBitmap(ICON_SIZE, ICON_SIZE)
            return CarIcon.Builder(IconCompat.createWithBitmap(picture)).build()
        }
    }
}
