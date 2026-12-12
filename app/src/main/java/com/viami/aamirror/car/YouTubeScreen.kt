package com.viami.aamirror.car

import androidx.car.app.CarContext
import com.viami.aamirror.R
import com.viami.aamirror.browser.YouTubeDisplay

/**
 * YouTube's TV interface on the car display. Pair once from the second
 * phone (YouTube app -> Watch on TV -> enter the code shown under the TV
 * interface settings) and the cast button works like a real TV.
 */
class YouTubeScreen(carContext: CarContext) : ModeScreen(carContext, Mode.YOUTUBE) {

    override fun buttons() = listOf(
        action(R.drawable.ic_back) { YouTubeDisplay.goBack() },
        action(R.drawable.ic_reload) { YouTubeDisplay.reload() },
    )
}
