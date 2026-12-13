package com.viami.aamirror.share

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
}
