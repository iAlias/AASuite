package com.viami.aamirror.setup

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo

/** The phone's apps that the car menu offers, as chosen in [PhoneAppsActivity]. */
object PhoneApps {

    private const val PREFS = "phoneApps"
    private const val KEY = "packages"

    /** Every app with an icon to tap, by name. */
    fun installed(context: Context): List<ResolveInfo> {
        val manager = context.packageManager
        return manager.queryIntentActivities(launcher(), 0)
            .filter { it.activityInfo.packageName != context.packageName }
            // Some have more icons than one: the app opens all the same.
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(manager).toString().lowercase() }
    }

    /** The chosen ones that are still there, by name. */
    fun chosen(context: Context): List<ResolveInfo> {
        val manager = context.packageManager
        return packages(context)
            .mapNotNull { manager.resolveActivity(launcher().setPackage(it), 0) }
            .sortedBy { it.loadLabel(manager).toString().lowercase() }
    }

    fun packages(context: Context): Set<String> =
        prefs(context).getStringSet(KEY, null).orEmpty()

    fun save(context: Context, packages: Set<String>) =
        prefs(context).edit().putStringSet(KEY, packages).apply()

    private fun launcher() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
