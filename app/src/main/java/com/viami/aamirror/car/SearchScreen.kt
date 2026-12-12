package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.SearchTemplate
import androidx.car.app.model.Template
import com.viami.aamirror.R

/** Car-native keyboard input: a URL, a search query, or text for the page. */
class SearchScreen(
    carContext: CarContext,
    private val hintRes: Int = R.string.search_hint,
    private val initialText: String = "",
    private val onQuery: (String) -> Unit,
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val callback = object : SearchTemplate.SearchCallback {
            override fun onSearchTextChanged(searchText: String) = Unit

            override fun onSearchSubmitted(searchText: String) {
                screenManager.pop()
                onQuery(searchText)
            }
        }
        return SearchTemplate.Builder(callback)
            .setHeaderAction(Action.BACK)
            .setSearchHint(carContext.getString(hintRes))
            .setInitialSearchText(initialText)
            .setShowKeyboardByDefault(true)
            .setItemList(ItemList.Builder().build())
            .build()
    }
}
