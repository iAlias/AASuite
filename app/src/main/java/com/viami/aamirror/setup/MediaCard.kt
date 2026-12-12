package com.viami.aamirror.setup

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.viami.aamirror.browser.WebMediaService

/**
 * Whether Android Auto sees AA Suite as a media app too. Google does not
 * document what its launcher does with an app that is both a navigation and
 * a media one, so the media half can be switched off from the phone.
 */
object MediaCard {

    fun isOn(context: Context): Boolean =
        context.packageManager.getComponentEnabledSetting(component(context)) !=
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    fun set(context: Context, on: Boolean) = context.packageManager.setComponentEnabledSetting(
        component(context),
        if (on) {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        },
        PackageManager.DONT_KILL_APP,
    )

    private fun component(context: Context) = ComponentName(context, WebMediaService::class.java)
}
