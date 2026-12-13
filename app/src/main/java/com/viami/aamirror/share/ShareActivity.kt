package com.viami.aamirror.share

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.viami.aamirror.R
import com.viami.aamirror.core.MapsLink
import com.viami.aamirror.core.SharedTextParser
import com.viami.aamirror.navigation.Navigation
import com.viami.aamirror.navigation.Places
import kotlin.concurrent.thread

/**
 * AA Suite in the phone's share menu: a link goes to the car screen, a place
 * from Google Maps or an address to the navigator. Shows nothing of its own.
 */
class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val url = SharedTextParser.firstUrl(text)
        when {
            Navigation.available(this) && (url == null || MapsLink.isMaps(url)) && text.isNotBlank() ->
                guide(applicationContext, text)
            url != null -> {
                ShareInbox.publish(url)
                say(this, R.string.share_sent)
            }
            else -> say(this, R.string.share_no_link)
        }
        finish()
    }

    /** Finding the place may take the network a moment: the window does not wait for it. */
    private fun guide(app: Context, text: String) {
        say(app, R.string.share_looking)
        thread {
            val place = Places.fromSharedText(app, text)
            ContextCompat.getMainExecutor(app).execute {
                if (place == null) say(app, R.string.share_no_place) else {
                    Places.remember(app, place)
                    ShareInbox.publish(place)
                    say(app, R.string.share_place_sent)
                }
            }
        }
    }

    private fun say(context: Context, text: Int) =
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
}
