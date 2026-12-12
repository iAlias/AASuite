package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import com.viami.aamirror.R
import com.viami.aamirror.browser.BrowserDisplay
import com.viami.aamirror.core.DesktopSites
import com.viami.aamirror.core.MirrorSettings
import com.viami.aamirror.core.UrlResolver
import com.viami.aamirror.setup.SettingsStore

class BrowserScreen(carContext: CarContext) : ModeScreen(carContext, Mode.BROWSER) {

    override fun buttons() = listOf(
        action(R.drawable.ic_back) { BrowserDisplay.goBack() },
        action(R.drawable.ic_reload) { BrowserDisplay.reload() },
        action(R.drawable.ic_search) { openSearch() },
    )

    override fun sideButton() = action(R.drawable.ic_desktop) { switchSiteVersion() }

    /** Computer or phone version, remembered for the site. */
    private fun switchSiteVersion() {
        val url = BrowserDisplay.currentUrl
        MirrorSettings.desktopSites = DesktopSites.toggled(url, MirrorSettings.desktopSites)
        SettingsStore.save(carContext)
        val desktop = DesktopSites.wants(url, MirrorSettings.desktopSites)
        CarToast.makeText(
            carContext,
            carContext.getString(if (desktop) R.string.site_desktop else R.string.site_mobile),
            CarToast.LENGTH_SHORT,
        ).show()
        BrowserDisplay.loadUrl(url)
    }

    private fun openSearch() {
        screenManager.push(
            SearchScreen(carContext) { query ->
                BrowserDisplay.loadUrl(UrlResolver.resolve(query))
            }
        )
    }
}
