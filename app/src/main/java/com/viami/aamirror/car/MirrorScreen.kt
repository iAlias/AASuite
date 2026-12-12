package com.viami.aamirror.car

import androidx.car.app.CarContext
import com.viami.aamirror.R
import com.viami.aamirror.input.MirrorAccessibilityService
import com.viami.aamirror.input.PhoneKeys
import com.viami.aamirror.mirror.MirrorPane

/** The phone screen on the car display, as it is or with an app opened on it. */
class MirrorScreen(carContext: CarContext, mode: Mode) : ModeScreen(carContext, mode) {

    override fun buttons() = listOf(
        action(R.drawable.ic_play_pause) { PhoneKeys.playPause(carContext) },
        action(R.drawable.ic_back) { MirrorPane.press { MirrorAccessibilityService.pressBack() } },
        action(R.drawable.ic_home) { MirrorPane.press { MirrorAccessibilityService.pressHome() } },
    )
}
