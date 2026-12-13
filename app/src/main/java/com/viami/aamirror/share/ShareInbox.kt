package com.viami.aamirror.share

import com.viami.aamirror.core.Place
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Links on their way to the car. The last one waits, if the car is not there yet. */
object ShareInbox {
    private val box = Channel<String>(Channel.CONFLATED)
    val links: Flow<String> = box.receiveAsFlow()

    fun publish(url: String) {
        box.trySend(url)
    }

    private val placeBox = Channel<Place>(Channel.CONFLATED)
    val places: Flow<Place> = placeBox.receiveAsFlow()

    fun publish(place: Place) {
        placeBox.trySend(place)
    }
}
