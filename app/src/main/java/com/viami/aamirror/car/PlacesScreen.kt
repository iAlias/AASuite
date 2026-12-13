package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.viami.aamirror.R
import com.viami.aamirror.core.Place
import com.viami.aamirror.navigation.Navigation
import com.viami.aamirror.navigation.Places
import kotlin.concurrent.thread

/** Where to go: a search, the last places, or what was found. */
class PlacesScreen(carContext: CarContext) : Screen(carContext) {

    /** Null until something is looked for. */
    private var found: List<Place>? = null
    private var looking = false

    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        val shown = found
        if (shown == null) {
            list.addItem(
                Row.Builder()
                    .setTitle(carContext.getString(R.string.places_search))
                    .setImage(icon(R.drawable.ic_search))
                    .setOnClickListener(::search)
                    .build()
            )
        } else if (shown.isEmpty()) {
            list.setNoItemsMessage(carContext.getString(R.string.places_none))
        }
        (shown ?: Places.recent(carContext)).forEach { place ->
            list.addItem(
                Row.Builder()
                    .setTitle(place.name)
                    .setImage(icon(R.drawable.ic_place))
                    .setOnClickListener { go(place) }
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.places_title))
            .setHeaderAction(Action.BACK)
            .apply { if (looking) setLoading(true) else setSingleList(list.build()) }
            .build()
    }

    private fun search() {
        screenManager.push(SearchScreen(carContext, R.string.places_hint) { query ->
            looking = true
            invalidate()
            thread {
                val result = Places.look(carContext, query)
                ContextCompat.getMainExecutor(carContext).execute {
                    looking = false
                    found = result
                    invalidate()
                }
            }
        })
    }

    private fun go(place: Place) {
        Places.remember(carContext, place)
        Navigation.go(carContext, place)
        screenManager.pop()
    }

    private fun icon(res: Int) = CarIcon.Builder(IconCompat.createWithResource(carContext, res)).build()
}
