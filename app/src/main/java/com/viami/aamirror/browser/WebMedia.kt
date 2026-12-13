package com.viami.aamirror.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.WebView
import com.viami.aamirror.R
import com.viami.aamirror.vehicle.DashboardCard
import com.viami.aamirror.car.Mode
import com.viami.aamirror.car.Stage
import java.net.URL
import kotlin.concurrent.thread
import org.json.JSONObject

/**
 * Presents what plays in the web modes as a media app would: the steering
 * wheel buttons, the card Android Auto keeps next to the map, the phone's
 * notification and the widget all come through here. Main thread only.
 *
 * ponytail: asks the page every two seconds instead of listening to its
 * events, and cannot see players inside frames of another site.
 */
object WebMedia {

    private const val TAG = "WebMedia"
    private const val POLL_MS = 2_000L
    private const val FORWARD_S = 30
    private const val BACK_S = -10

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private var session: MediaSession? = null

    /** The open pages that may play something; the buttons drive the first. */
    private val pages = mutableListOf<WebView>()
    private val page get() = pages.firstOrNull()
    private var artUrl = ""
    private var art: Bitmap? = null
    private var published: List<Any?> = emptyList()

    var playing = false
        private set

    /** The dashboard's figures in place of a page's, while the card shows it. */
    private var card: List<Any>? = null

    /** What is or was playing, or null when no page has played anything. */
    var title: String? = null
        private set

    private val poll = object : Runnable {
        override fun run() {
            val web = page ?: return
            web.evaluateJavascript(script(web.context, "now-playing.js")) { reply ->
                if (page === web) show(reply)
            }
            handler.postDelayed(this, POLL_MS)
        }
    }

    fun session(context: Context): MediaSession = session ?: run {
        app = context.applicationContext
        MediaSession(app, "AA Suite").also {
            session = it
            it.setCallback(Buttons, handler)
            publish(-1, 0)
        }
    }

    /** Puts [web] in charge of the media buttons, at once or after the pages open already. */
    fun follow(web: WebView, first: Boolean) {
        session(web.context)
        pages.add(if (first) 0 else pages.size, web)
        handler.removeCallbacks(poll)
        handler.postDelayed(poll, POLL_MS)
    }

    fun unfollow(web: WebView) {
        val inCharge = page === web
        pages.remove(web)
        if (!inCharge) return
        playing = false
        title = null
        artUrl = ""
        art = null
        publish(-1, 0)
        // Another page may take over, at the next look.
        if (page != null) return
        handler.removeCallbacks(poll)
        session?.isActive = false
        WebMediaService.rest()
    }

    fun playPause() = if (playing || card != null) pause() else play()

    fun showCard(title: String, subtitle: String, art: Bitmap) {
        session(app).isActive = true
        card = listOf(title, subtitle, art)
        publish(-1, 0)
    }

    fun hideCard() {
        card = null
        publish(-1, 0)
        if (page == null) WebMediaService.rest()
    }

    fun play() {
        if (DashboardCard.chosen) {
            DashboardCard.start(app)
            return
        }
        if (page == null) {
            // Asked from the media card, with Maps or another app in front.
            Stage.openUnseen(app, Mode.YOUTUBE)
        } else {
            run("var m=$MEDIA;if(m)m.play();")
        }
    }

    fun pause() {
        if (card != null) DashboardCard.stop()
        else run("document.querySelectorAll('video,audio').forEach(function(m){m.pause();});")
    }

    /** The next video where the site has one, else further on in this one. */
    fun next() = skip("nexttrack", FORWARD_S)

    fun previous() = skip("previoustrack", BACK_S)

    fun forward() = seekBy(FORWARD_S)

    fun back() = seekBy(BACK_S)

    private fun skip(action: String, otherwiseSeconds: Int) =
        run("if(window.__aaPress&&__aaPress('$action'))return;${seekJs(otherwiseSeconds)}")

    private fun seekBy(seconds: Int) = run(seekJs(seconds))

    private fun seekJs(seconds: Int) =
        "var m=$MEDIA;if(m)m.currentTime=Math.max(0,m.currentTime+($seconds));"

    private fun run(js: String) {
        page?.evaluateJavascript("(function(){$js})()", null)
        // The card should answer the press, not the next scheduled look.
        handler.removeCallbacks(poll)
        handler.postDelayed(poll, 300)
    }

    private fun show(reply: String) {
        if (reply == "null") {
            if (playing) {
                playing = false
                publish(-1, 0)
            }
            return
        }
        val info = JSONObject(reply)
        val starts = info.getBoolean("playing") && !playing
        playing = info.getBoolean("playing")
        title = info.getString("title")
        loadArt(info.getString("art"))
        if (starts) {
            DashboardCard.stop(forget = true)
            session?.isActive = true
            WebMediaService.hold(app)
        }
        publish(info.getLong("duration"), info.getLong("position"), info.getString("artist"))
    }

    private fun publish(durationMs: Long, positionMs: Long, artist: String = "") {
        val session = session ?: return
        val card = card
        val playing = playing || card != null
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP or
                        PlaybackState.ACTION_PLAY_FROM_MEDIA_ID or
                        PlaybackState.ACTION_PLAY_FROM_SEARCH or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS
                )
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    positionMs,
                    if (playing) 1f else 0f,
                )
                .build()
        )
        // The position moves at every look, the rest hardly ever.
        val details = listOf(playing, title, artist, durationMs, art, card)
        if (details == published) return
        published = details
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(
                    MediaMetadata.METADATA_KEY_TITLE,
                    card?.get(0) as String? ?: title ?: app.getString(R.string.menu_youtube),
                )
                .putString(
                    MediaMetadata.METADATA_KEY_ARTIST,
                    card?.get(1) as String?
                        ?: if (title == null) app.getString(R.string.media_idle) else artist,
                )
                .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, card?.get(2) as Bitmap? ?: art)
                .build()
        )
        WebMediaWidget.refresh(app)
    }

    /** Car and notification want the picture itself, not its address. */
    private fun loadArt(url: String) {
        if (url == artUrl) return
        artUrl = url
        art = null
        if (!url.startsWith("https://")) return
        thread(name = "media-art") {
            val picture = try {
                URL(url).openConnection().apply { connectTimeout = 5_000; readTimeout = 5_000 }
                    .getInputStream().use(BitmapFactory::decodeStream)
            } catch (e: Exception) {
                Log.i(TAG, "no artwork", e)
                null
            }
            handler.post { if (artUrl == url) art = picture }
        }
    }

    private object Buttons : MediaSession.Callback() {
        override fun onPlay() = play()
        override fun onPlayFromMediaId(mediaId: String?, extras: Bundle?) {
            if (mediaId == DashboardCard.ID) DashboardCard.start(app) else {
                DashboardCard.stop(forget = true)
                play()
            }
        }

        /** "Play AA Suite" by voice; a title to look for is ignored. */
        override fun onPlayFromSearch(query: String?, extras: Bundle?) = play()
        override fun onPause() = pause()
        override fun onStop() = pause()
        override fun onSkipToNext() = next()
        override fun onSkipToPrevious() = previous()
        override fun onFastForward() = forward()
        override fun onRewind() = back()
    }

    /** The one playing, else the first that has been played, else any. */
    private const val MEDIA =
        "(function(){var m=[].slice.call(document.querySelectorAll('video,audio'));" +
            "return m.filter(function(x){return !x.paused&&!x.muted;})[0]||" +
            "m.filter(function(x){return x.currentTime>0;})[0]||m[0];})()"
}

/** A script from the assets. */
internal fun script(context: Context, name: String): String =
    context.assets.open(name).bufferedReader().use { it.readText() }
